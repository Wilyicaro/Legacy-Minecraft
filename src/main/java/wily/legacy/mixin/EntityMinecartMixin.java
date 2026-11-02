package wily.legacy.mixin;

import net.minecraft.block.BlockRailBase;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.entity.item.EntityMinecartFurnace;
import net.minecraft.util.math.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(EntityMinecart.class)
public abstract class EntityMinecartMixin {
    @Shadow
    protected abstract void moveAlongTrack(BlockPos pos, IBlockState state);

    @Shadow(remap = false)
    private BlockPos getCurrentRailPosition() {
        throw new AssertionError();
    }

    @Redirect(method = "onUpdate", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/item/EntityMinecart;moveAlongTrack(Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/block/state/IBlockState;)V"))
    private void legacy$doubleTrackMovement(EntityMinecart minecart, BlockPos pos, IBlockState state) {
        moveAlongTrack(pos, state);
        if (minecart instanceof EntityMinecartFurnace) return;
        BlockPos railPos = getCurrentRailPosition();
        IBlockState railState = minecart.world.getBlockState(railPos);
        if (BlockRailBase.isRailBlock(railState)) moveAlongTrack(railPos, railState);
    }
}
