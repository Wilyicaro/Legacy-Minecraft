package wily.legacy.mixin.client;

import wily.legacy.client.LegacyWater;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.util.BlockRenderLayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(RenderGlobal.class)
public abstract class RenderGlobalMixin {
    @Inject(method = "renderBlockLayer(Lnet/minecraft/util/BlockRenderLayer;)V", at = @At("HEAD"))
    private void legacy$beginWater(BlockRenderLayer layer, CallbackInfo ci) {
        if (layer == BlockRenderLayer.TRANSLUCENT) LegacyWater.begin();
    }

    @Inject(method = "renderBlockLayer(Lnet/minecraft/util/BlockRenderLayer;)V", at = @At("RETURN"))
    private void legacy$endWater(BlockRenderLayer layer, CallbackInfo ci) {
        if (layer == BlockRenderLayer.TRANSLUCENT) LegacyWater.end();
    }
}
