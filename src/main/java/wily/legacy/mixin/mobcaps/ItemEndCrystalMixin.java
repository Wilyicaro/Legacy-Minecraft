package wily.legacy.mixin.mobcaps;

import net.minecraft.entity.item.EntityEnderCrystal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemEndCrystal;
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

@Mixin(ItemEndCrystal.class)
public abstract class ItemEndCrystalMixin {
    @Inject(method = "onItemUse", at = @At(value = "NEW", target = "net/minecraft/entity/item/EntityEnderCrystal"), cancellable = true)
    private void legacy$capEndCrystals(EntityPlayer player, World world, BlockPos pos, EnumHand hand, EnumFacing facing, float hitX, float hitY, float hitZ, CallbackInfoReturnable<EnumActionResult> cir) {
        if (ConsoleMobCaps.canPlace(world, EntityEnderCrystal.class)) return;
        ConsoleMobCaps.sendFailure(player, ConsoleMobCaps.MAX_END_CRYSTALS);
        cir.setReturnValue(EnumActionResult.FAIL);
    }
}
