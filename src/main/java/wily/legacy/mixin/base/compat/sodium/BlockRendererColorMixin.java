//? if fabric && <1.21 {
/*package wily.legacy.mixin.base.compat.sodium;

import me.jellysquid.mods.sodium.client.model.color.ColorProvider;
import me.jellysquid.mods.sodium.client.model.quad.BakedQuadView;
import me.jellysquid.mods.sodium.client.render.chunk.compile.pipeline.BlockRenderContext;
import me.jellysquid.mods.sodium.client.render.chunk.compile.pipeline.BlockRenderer;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import wily.legacy.client.BedrockSnowyLeaves;

@Mixin(value = BlockRenderer.class, remap = false)
public class BlockRendererColorMixin {
    @Inject(method = "getVertexColors", at = @At("RETURN"))
    private void applySnowyLeaves(BlockRenderContext ctx, ColorProvider<BlockState> provider, BakedQuadView quad, CallbackInfoReturnable<int[]> cir) {
        if (provider != null && quad.hasColor()) BedrockSnowyLeaves.applyTint(ctx.state(), ctx.world(), ctx.pos(), cir.getReturnValue());
    }
}
*///?}
