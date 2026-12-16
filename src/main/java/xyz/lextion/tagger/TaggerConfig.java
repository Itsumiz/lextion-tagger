package xyz.lextion.tagger;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;

public final class TaggerConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path PATH = FabricLoader.getInstance()
            .getConfigDir()
            .resolve("lextion-tagger.json");
    private static final long RELOAD_CHECK_MS = 5_000L;

    public boolean enabled = true;
    /** "best" or a mode slug: vanilla, sword, mace, axe, smp, diapot, nethpot, uhc. */
    public String mode = "best";
    public boolean tabList = true;
    public boolean showRank = true;
    public boolean showPeak = true;
    public boolean useCardColor = true;

    private transient long loadedMtime;
    private transient long lastCheck;

    public static TaggerConfig load() {
        if (!Files.exists(PATH)) {
            TaggerConfig defaults = new TaggerConfig();
            defaults.save();
            defaults.loadedMtime = mtime();
            return defaults;
        }
        TaggerConfig loaded = read();
        loaded.loadedMtime = mtime();
        return loaded;
    }

    private static TaggerConfig read() {
        try (Reader reader = Files.newBufferedReader(PATH)) {
            TaggerConfig loaded = GSON.fromJson(reader, TaggerConfig.class);
            return loaded == null ? new TaggerConfig() : loaded;
        } catch (Exception error) {
            LextionTagger.LOGGER.warn("Could not read {}", PATH, error);
            return new TaggerConfig();
        }
    }

    private static long mtime() {
        try {
            return Files.getLastModifiedTime(PATH).toMillis();
        } catch (Exception error) {
            return 0L;
        }
    }

    /** Hot-reload: editing the config file applies within a few seconds. */
    public TaggerConfig reloadIfChanged() {
        long now = System.currentTimeMillis();
        if (now - lastCheck < RELOAD_CHECK_MS) return this;
        lastCheck = now;
        long current = mtime();
        if (current != 0L && current != loadedMtime) {
            TaggerConfig fresh = read();
            fresh.loadedMtime = current;
            fresh.lastCheck = now;
            LextionTagger.LOGGER.info("Lextion Tagger config reloaded");
            return fresh;
        }
        return this;
    }

    private void save() {
        try {
            Files.createDirectories(PATH.getParent());
            Files.writeString(PATH, GSON.toJson(this));
        } catch (Exception error) {
            LextionTagger.LOGGER.warn("Could not write {}", PATH, error);
        }
    }
}
