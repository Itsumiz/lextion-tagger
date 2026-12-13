package xyz.lextion.tagger;

import com.google.gson.Gson;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class TierCache {
    private static final String API = "https://lextion.xyz/api/minecraft/";
    private static final long TTL_MS = 5 * 60 * 1000L;
    private static final Gson GSON = new Gson();
    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();
    private static final Map<UUID, Entry> CACHE = new ConcurrentHashMap<>();

    private TierCache() {
    }

    public static Optional<String> tier(UUID uuid) {
        TaggerConfig config = LextionTagger.config();
        if (!config.enabled) return Optional.empty();

        Entry entry = CACHE.computeIfAbsent(uuid, ignored -> new Entry());
        long now = System.currentTimeMillis();
        if ((!entry.loaded || now - entry.fetchedAt > TTL_MS) && !entry.loading) {
            entry.loading = true;
            HttpRequest request = HttpRequest.newBuilder(URI.create(API + uuid))
                    .timeout(Duration.ofSeconds(5))
                    .GET()
                    .build();

            HTTP.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                    .thenApply(response -> response.statusCode() == 200
                            ? GSON.fromJson(response.body(), Payload.class)
                            : null)
                    .whenComplete((payload, error) -> {
                        if (error != null) {
                            LextionTagger.LOGGER.debug("Tier lookup failed for {}", uuid, error);
                        }
                        entry.payload = payload;
                        entry.fetchedAt = System.currentTimeMillis();
                        entry.loaded = true;
                        entry.loading = false;
                    });
        }

        Payload payload = entry.payload;
        if (payload == null) return Optional.empty();

        String requested = config.mode == null ? "best" : config.mode.trim().toLowerCase(Locale.ROOT);
        String tier = requested.isEmpty() || "best".equals(requested)
                ? payload.best
                : payload.tiers == null ? null : payload.tiers.get(requested);

        return tier == null || tier.isBlank() ? Optional.empty() : Optional.of(tier);
    }

    private static final class Entry {
        private volatile Payload payload;
        private volatile long fetchedAt;
        private volatile boolean loading;
        private volatile boolean loaded;
    }

    private static final class Payload {
        private String best;
        private Map<String, String> tiers;
    }
}
