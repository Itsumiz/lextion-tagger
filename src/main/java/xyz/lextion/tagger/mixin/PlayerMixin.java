package xyz.lextion.tagger.mixin;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import xyz.lextion.tagger.TierRenderer;

@Mixin(Player.class)
public abstract class PlayerMixin {
    @Inject(method = "getDisplayName", at = @At("RETURN"), cancellable = true)
    private void lextion$appendTier(CallbackInfoReturnable<Component> cir) {
        Player self = (Player) (Object) this;
        cir.setReturnValue(TierRenderer.append(self.getUUID(), cir.getReturnValue()));
    }
}
