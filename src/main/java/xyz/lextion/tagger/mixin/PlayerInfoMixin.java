package xyz.lextion.tagger.mixin;

import com.mojang.authlib.GameProfile;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import xyz.lextion.tagger.LextionTagger;
import xyz.lextion.tagger.TierRenderer;

/** Tags in the tab list, not just above heads. */
@Mixin(PlayerInfo.class)
public abstract class PlayerInfoMixin {
    @Shadow
    @Final
    private GameProfile profile;

    @Inject(method = "getTabListDisplayName", at = @At("RETURN"), cancellable = true)
    private void lextion$appendTierTab(CallbackInfoReturnable<Component> cir) {
        if (!LextionTagger.config().tabList) return;
        Component original = cir.getReturnValue();
        if (original == null) {
            original = Component.literal(profile.name());
        }
        cir.setReturnValue(TierRenderer.append(profile.id(), original));
    }
}
