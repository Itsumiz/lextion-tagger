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

    public boolean enabled = true;
    public String mode = "best";

    public static TaggerConfig load() {
        if (!Files.exists(PATH)) {
            TaggerConfig defaults = new TaggerConfig();
            defaults.save();
            return defaults;
        }

        try (Reader reader = Files.newBufferedReader(PATH)) {
            TaggerConfig loaded = GSON.fromJson(reader, TaggerConfig.class);
            return loaded == null ? new TaggerConfig() : loaded;
        } catch (Exception error) {
            LextionTagger.LOGGER.warn("Could not read {}", PATH, error);
            return new TaggerConfig();
        }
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
