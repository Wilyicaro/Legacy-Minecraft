//? if fabric {
package wily.legacy.mixin.base.compat.indigo;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.fabricmc.fabric.impl.client.indigo.renderer.render.BlockRenderInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import wily.legacy.client.BedrockSnowyLeaves;

@Mixin(value = BlockRenderInfo.class, remap = false)
public abstract class BlockRenderInfoMixin {
    @ModifyReturnValue(method = "blockColor", at = @At("RETURN"))
    private int applySnowyLeaves(int color) {
        BlockRenderInfo info = (BlockRenderInfo) (Object) this;
        return BedrockSnowyLeaves.applyTint(info.blockState, info.blockView, info.blockPos, color);
    }
}
//?}
