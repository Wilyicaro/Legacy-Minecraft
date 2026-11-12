package wily.legacy.mixin.mobcaps;

import net.minecraft.block.BlockSkull;
import net.minecraft.block.state.pattern.BlockPattern;
import net.minecraft.entity.boss.EntityWither;
import net.minecraft.tileentity.TileEntitySkull;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wily.legacy.mobcaps.ConsoleMobCaps;

@Mixin(BlockSkull.class)
public abstract class BlockSkullMixin {
    @Shadow
    protected abstract BlockPattern getWitherPattern();

    @Inject(method = "checkWitherSpawn", at = @At("HEAD"), cancellable = true)
    private void legacy$capWithers(World world, BlockPos pos, TileEntitySkull skull, CallbackInfo ci) {
        if (!world.isRemote && !ConsoleMobCaps.canPlace(world, EntityWither.class) && getWitherPattern().match(world, pos) != null) ci.cancel();
    }
}
