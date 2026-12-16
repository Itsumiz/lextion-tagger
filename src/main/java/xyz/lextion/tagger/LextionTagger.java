package xyz.lextion.tagger;

import net.fabricmc.api.ClientModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class LextionTagger implements ClientModInitializer {
    public static final String MOD_ID = "lextion-tagger";
    public static final String VERSION = /*$ mod_version*/ "0.1.0";
    public static final String MINECRAFT = /*$ minecraft*/ "26.4";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private static TaggerConfig config;

    @Override
    public void onInitializeClient() {
        config = TaggerConfig.load();
        LOGGER.info("Lextion Tagger {} loaded for Minecraft {}", VERSION, MINECRAFT);
    }

    public static TaggerConfig config() {
        if (config == null) config = TaggerConfig.load();
        config = config.reloadIfChanged();
        return config;
    }
}
