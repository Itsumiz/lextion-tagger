package xyz.lextion.tagger;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.Optional;
import java.util.UUID;

/**
 * Tag format: [#rank] TIER[·mode][ peak] | name
 * e.g. "#3 HT2 | Itsumiz", "LT3·sword | name". HT tiers are bold.
 * If the player customized their profile card, its accent colors the tier.
 */
public final class TierRenderer {
    private TierRenderer() {
    }

    public static Component append(UUID uuid, Component original) {
        if (original == null) return null;
        TaggerConfig config = LextionTagger.config();
        Optional<TierCache.Tag> found = TierCache.tag(uuid);
        if (found.isEmpty()) return original;
        TierCache.Tag tag = found.get();

        int color = color(tag.tier());
        if (config.useCardColor && tag.accent() != null) {
            Integer accent = parseHex(tag.accent());
            if (accent != null) color = accent;
        }
        boolean bold = tag.tier().startsWith("HT");
        int tierColor = color;

        MutableComponent out = Component.empty();
        if (config.showRank && tag.rank() > 0 && tag.rank() <= 10) {
            out.append(Component.literal("#" + tag.rank() + " ")
                    .withStyle(style -> style.withColor(0xFFD700).withBold(true)));
        }
        out.append(Component.literal(tag.tier())
                .withStyle(style -> style.withColor(tierColor).withBold(bold)));
        if (tag.mode() != null) {
            out.append(Component.literal("·" + tag.mode())
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
        if (config.showPeak && tag.peak() != null && !tag.peak().equalsIgnoreCase(tag.tier())) {
            out.append(Component.literal(" peak " + tag.peak().toUpperCase(java.util.Locale.ROOT))
                    .withStyle(ChatFormatting.GRAY));
        }
        out.append(Component.literal(" | ").withStyle(ChatFormatting.DARK_GRAY));
        out.append(original);
        return out;
    }

    private static Integer parseHex(String value) {
        try {
            String hex = value.trim();
            if (hex.startsWith("#")) hex = hex.substring(1);
            if (hex.length() != 6) return null;
            return Integer.parseInt(hex, 16);
        } catch (NumberFormatException error) {
            return null;
        }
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
