package xyz.lextion.tagger;

import com.google.gson.Gson;
import com.google.gson.JsonObject;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Batched tier lookups: players seen in a lobby are collected briefly and
 * fetched in ONE bulk request instead of one request per player.
 *
 * TTLs: ranked players 10 min, unranked 30 min, errors retry after 30s
 * (doubling, capped). Cache is capped and evicts the oldest entries.
 */
public final class TierCache {
    private static final String BULK_API = "https://lextion.xyz/api/minecraft/bulk";
    private static final long HIT_TTL_MS = 10 * 60 * 1000L;
    private static final long MISS_TTL_MS = 30 * 60 * 1000L;
    private static final long ERROR_RETRY_MS = 30 * 1000L;
    private static final long BATCH_WINDOW_MS = 400L;
    private static final int BATCH_MAX = 100;
    private static final int CACHE_MAX = 512;
    private static final Gson GSON = new Gson();
    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();
    private static final Map<UUID, Entry> CACHE = new ConcurrentHashMap<>();
    private static final List<UUID> PENDING = new ArrayList<>();
    private static long pendingSince;
    private static boolean flushing;

    private TierCache() {
    }

    public record Tag(String tier, String mode, int rank, String peak, String accent) {
    }

    public static Optional<Tag> tag(UUID uuid) {
        TaggerConfig config = LextionTagger.config();
        if (!config.enabled) return Optional.empty();

        Entry entry = CACHE.computeIfAbsent(uuid, ignored -> new Entry());
        long now = System.currentTimeMillis();
        if (entry.expired(now)) {
            queue(uuid, entry, now);
        }
        maybeFlush(now);

        Payload payload = entry.payload;
        if (payload == null) return Optional.empty();

        String requested = config.mode == null ? "best" : config.mode.trim().toLowerCase(Locale.ROOT);
        boolean best = requested.isEmpty() || "best".equals(requested);
        String tier = best ? payload.best
                : payload.tiers == null ? null : payload.tiers.get(requested);
        if (tier == null || tier.isBlank()) return Optional.empty();
        return Optional.of(new Tag(
                tier.toUpperCase(Locale.ROOT),
                best ? null : requested,
                payload.rank,
                payload.peak,
                payload.accent));
    }

    private static void queue(UUID uuid, Entry entry, long now) {
        synchronized (PENDING) {
            if (entry.queued || entry.loading) return;
            entry.queued = true;
            if (PENDING.isEmpty()) pendingSince = now;
            PENDING.add(uuid);
        }
    }

    private static void maybeFlush(long now) {
        List<UUID> batch;
        synchronized (PENDING) {
            if (flushing || PENDING.isEmpty()) return;
            if (PENDING.size() < BATCH_MAX && now - pendingSince < BATCH_WINDOW_MS) return;
            batch = new ArrayList<>(PENDING.subList(0, Math.min(BATCH_MAX, PENDING.size())));
            PENDING.subList(0, batch.size()).clear();
            if (!PENDING.isEmpty()) pendingSince = now;
            flushing = true;
        }
        for (UUID uuid : batch) {
            Entry entry = CACHE.get(uuid);
            if (entry != null) {
                entry.queued = false;
                entry.loading = true;
            }
        }

        JsonObject body = new JsonObject();
        com.google.gson.JsonArray uuids = new com.google.gson.JsonArray();
        batch.forEach(uuid -> uuids.add(uuid.toString()));
        body.add("uuids", uuids);

        HttpRequest request = HttpRequest.newBuilder(URI.create(BULK_API))
                .timeout(Duration.ofSeconds(8))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(GSON.toJson(body)))
                .build();

        HTTP.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                .whenComplete((response, error) -> {
                    synchronized (PENDING) {
                        flushing = false;
                    }
                    long doneAt = System.currentTimeMillis();
                    Map<String, Payload> players = null;
                    if (error == null && response.statusCode() == 200) {
                        try {
                            BulkPayload parsed = GSON.fromJson(response.body(), BulkPayload.class);
                            players = parsed == null ? null : parsed.players;
                        } catch (Exception parseError) {
                            LextionTagger.LOGGER.debug("Tier bulk parse failed", parseError);
                        }
                    } else if (error != null) {
                        LextionTagger.LOGGER.debug("Tier bulk lookup failed", error);
                    }

                    for (UUID uuid : batch) {
                        Entry entry = CACHE.get(uuid);
                        if (entry == null) continue;
                        entry.loading = false;
                        if (players == null) {
                            // Error: keep any stale payload, retry with backoff.
                            entry.failures++;
                            long retry = Math.min(
                                    ERROR_RETRY_MS << Math.min(entry.failures - 1, 4),
                                    MISS_TTL_MS);
                            entry.expiresAt = doneAt + retry;
                        } else {
                            entry.failures = 0;
                            Payload payload = players.get(uuid.toString());
                            if (payload == null) {
                                payload = players.get(uuid.toString().replace("-", ""));
                            }
                            entry.payload = payload;
                            entry.expiresAt = doneAt + (payload == null ? MISS_TTL_MS : HIT_TTL_MS);
                        }
                    }
                    evict();
                });
    }

    private static void evict() {
        if (CACHE.size() <= CACHE_MAX) return;
        CACHE.entrySet().stream()
                .sorted((a, b) -> Long.compare(a.getValue().expiresAt, b.getValue().expiresAt))
                .limit(CACHE.size() - CACHE_MAX)
                .forEach(e -> CACHE.remove(e.getKey(), e.getValue()));
    }

    private static final class Entry {
        private volatile Payload payload;
        private volatile long expiresAt;
        private volatile boolean loading;
        private volatile boolean queued;
        private volatile int failures;

        boolean expired(long now) {
            return now >= expiresAt && !loading && !queued;
        }
    }

    private static final class BulkPayload {
        private Map<String, Payload> players;
    }

    private static final class Payload {
        private String best;
        private String peak;
        private String accent;
        private int rank;
        private Map<String, String> tiers;
    }
}
