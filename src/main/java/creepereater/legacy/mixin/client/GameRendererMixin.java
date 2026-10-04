package creepereater.legacy.mixin.client;

import creepereater.legacy.client.LegacyGamma;
import creepereater.legacy.client.LegacyWater;
import net.minecraft.client.render.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @Inject(method = "render(FJ)V", at = @At("TAIL"))
    private void legacy$renderGamma(float tickDelta, long timeLimit, CallbackInfo ci) {
        LegacyWater.init();
        LegacyGamma.render();
    }
}
