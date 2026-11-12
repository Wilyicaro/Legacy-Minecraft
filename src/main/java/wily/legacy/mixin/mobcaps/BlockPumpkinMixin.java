package wily.legacy.mixin.mobcaps;

import net.minecraft.block.BlockPumpkin;
import net.minecraft.block.state.pattern.BlockPattern;
import net.minecraft.entity.monster.EntityIronGolem;
import net.minecraft.entity.monster.EntitySnowman;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wily.legacy.mobcaps.ConsoleMobCaps;

@Mixin(BlockPumpkin.class)
public abstract class BlockPumpkinMixin {
    @Shadow
    protected abstract BlockPattern getSnowmanPattern();

    @Shadow
    protected abstract BlockPattern getGolemPattern();

    @Inject(method = "trySpawnGolem", at = @At("HEAD"), cancellable = true)
    private void legacy$capGolems(World world, BlockPos pos, CallbackInfo ci) {
        if (world.isRemote) return;
        boolean snowman = !ConsoleMobCaps.canPlace(world, EntitySnowman.class) && getSnowmanPattern().match(world, pos) != null;
        if (snowman || !ConsoleMobCaps.canPlace(world, EntityIronGolem.class) && getGolemPattern().match(world, pos) != null) ci.cancel();
    }
}
