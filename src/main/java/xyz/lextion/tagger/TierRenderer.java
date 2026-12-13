package xyz.lextion.tagger;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

public final class TierRenderer {
    private TierRenderer() {
    }

    public static Component append(UUID uuid, Component original) {
        if (original == null) return null;

        Optional<String> tier = TierCache.tier(uuid);
        if (tier.isEmpty()) return original;

        String value = tier.get().toUpperCase(Locale.ROOT);
        MutableComponent tag = Component.literal(value)
                .withStyle(style -> style.withColor(color(value)));
        return tag.append(Component.literal(" | ").withStyle(ChatFormatting.DARK_GRAY))
                .append(original);
    }

    private static int color(String tier) {
        return switch (tier) {
            case "HT1" -> 0x8AD7D2;
            case "LT1" -> 0x5FB3AE;
            case "HT2" -> 0x7ACB9C;
            case "LT2" -> 0x5A9E78;
            case "HT3" -> 0xD9B564;
            case "LT3" -> 0xB38F48;
            case "HT4" -> 0xB7C0C8;
            case "LT4" -> 0x8F99A2;
            case "HT5" -> 0xC08A63;
            case "LT5" -> 0x8D6549;
            default -> 0xAAAAAA;
        };
    }
}
