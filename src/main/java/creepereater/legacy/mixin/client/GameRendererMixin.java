package creepereater.legacy.mixin.client;

import creepereater.legacy.client.LegacyGamma;
import creepereater.legacy.client.LegacyOptions;
import creepereater.legacy.client.LegacyWater;
import net.minecraft.client.render.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @Inject(method = "render(FJ)V", at = @At("TAIL"))
    private void legacy$renderGamma(float tickDelta, long timeLimit, CallbackInfo ci) {
        LegacyWater.init();
        LegacyGamma.render();
    }

    @ModifyArg(method = "setupFog", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/platform/GlStateManager;fogStart(F)V", ordinal = 3))
    private float legacy$terrainFogStart(float start) {
        return LegacyOptions.overrideTerrainFogStart ? LegacyOptions.getTerrainFogStart() * 16.0f : start;
    }

    @ModifyArg(method = "setupFog", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/platform/GlStateManager;fogEnd(F)V", ordinal = 3))
    private float legacy$terrainFogEnd(float end) {
        return LegacyOptions.overrideTerrainFogEnd ? LegacyOptions.terrainFogEnd * 16.0f : end;
    }

    @ModifyArg(method = "setupFog", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/platform/GlStateManager;fogEnd(F)V", ordinal = 2))
    private float legacy$skyFogEnd(float end) {
        return LegacyOptions.overrideTerrainFogEnd ? Math.min(LegacyOptions.terrainFogEnd * 16.0f, end) : end;
    }
}
