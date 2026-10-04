package creepereater.legacy.mixin.client;

import creepereater.legacy.client.LegacyWater;
import net.minecraft.client.render.block.BlockLayer;
import net.minecraft.client.render.world.WorldRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WorldRenderer.class)
public abstract class WorldRendererMixin {
    @Inject(method = "renderLastChunks", at = @At("HEAD"))
    private void legacy$beginWater(BlockLayer layer, CallbackInfo ci) {
        if (layer == BlockLayer.TRANSLUCENT) LegacyWater.begin();
    }

    @Inject(method = "renderLastChunks", at = @At("RETURN"))
    private void legacy$endWater(BlockLayer layer, CallbackInfo ci) {
        if (layer == BlockLayer.TRANSLUCENT) LegacyWater.end();
    }
}
