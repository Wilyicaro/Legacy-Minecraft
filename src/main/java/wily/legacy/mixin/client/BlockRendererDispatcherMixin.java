package wily.legacy.mixin.client;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.BlockModelRenderer;
import net.minecraft.client.renderer.BlockRendererDispatcher;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import wily.legacy.client.LegacyLeaves;

@Mixin(BlockRendererDispatcher.class)
public abstract class BlockRendererDispatcherMixin {
    @Shadow
    @Final
    private BlockModelRenderer blockModelRenderer;

    @Inject(method = "renderBlock", at = @At("HEAD"), cancellable = true)
    private void legacy$renderFastLeaves(IBlockState state, BlockPos pos, IBlockAccess blockAccess, BufferBuilder buffer, CallbackInfoReturnable<Boolean> cir) {
        IBakedModel model = LegacyLeaves.getFastModel(state, blockAccess, pos);
        if (model != null) cir.setReturnValue(blockModelRenderer.renderModel(blockAccess, model, state, pos, buffer, true));
    }
}
