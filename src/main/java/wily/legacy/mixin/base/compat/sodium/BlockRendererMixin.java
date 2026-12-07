//? if >=1.21 && (fabric || neoforge) {
package wily.legacy.mixin.base.compat.sodium;

import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import net.caffeinemc.mods.sodium.client.render.chunk.compile.pipeline.BlockRenderer;
import net.caffeinemc.mods.sodium.client.render.frapi.render.AbstractBlockRenderContext;
//? if <1.21.5 {
import net.minecraft.client.resources.model.BakedModel;
 //?} else {
/*import net.minecraft.client.renderer.block.model.BlockStateModel;
*///?}
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wily.legacy.Legacy4JClient;
import wily.legacy.client.BedrockSnowyLeaves;

@Mixin(value = BlockRenderer.class, remap = false)
public abstract class BlockRendererMixin extends AbstractBlockRenderContext {
    @Shadow @Final private int[] vertexColors;

    @Inject(method = "renderModel", at = @At("HEAD"))
    public void renderModel(/*? if <1.21.5 {*/BakedModel/*?} else {*//*BlockStateModel*//*?}*/ model, BlockState state, BlockPos pos, BlockPos origin, CallbackInfo ci, @Local(argsOnly = true) LocalRef</*? if <1.21.5 {*/BakedModel/*?} else {*//*BlockStateModel*//*?}*/> bakedModelLocalRef) {
        bakedModelLocalRef.set(Legacy4JClient.getBlockModelReplacement(slice, pos, state, model));
    }

    @Inject(method = {"colorizeQuad", "tintQuad"}, at = @At(value = "INVOKE", target = "Lnet/caffeinemc/mods/sodium/client/model/color/ColorProvider;getColors", shift = At.Shift.AFTER))
    private void applySnowyLeaves(CallbackInfo ci) {
        BedrockSnowyLeaves.applyTint(state, slice, pos, vertexColors);
    }
}
//?}
