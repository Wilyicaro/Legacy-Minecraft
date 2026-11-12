package wily.legacy.mixin.mobcaps;

import net.minecraft.entity.item.EntityPainting;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemHangingEntity;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import wily.legacy.mobcaps.ConsoleMobCaps;

@Mixin(ItemHangingEntity.class)
public abstract class ItemHangingEntityMixin {
    @Inject(method = "onItemUse", at = @At("HEAD"), cancellable = true)
    private void legacy$capHanging(EntityPlayer player, World world, BlockPos pos, EnumHand hand, EnumFacing facing, float hitX, float hitY, float hitZ, CallbackInfoReturnable<EnumActionResult> cir) {
        if (world.isRemote || ConsoleMobCaps.canPlace(world, EntityPainting.class)) return;
        ConsoleMobCaps.sendFailure(player, ConsoleMobCaps.MAX_HANGING);
        cir.setReturnValue(EnumActionResult.FAIL);
    }
}
