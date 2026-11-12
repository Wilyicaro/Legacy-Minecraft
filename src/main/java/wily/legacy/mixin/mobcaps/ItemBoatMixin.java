package wily.legacy.mixin.mobcaps;

import net.minecraft.entity.item.EntityBoat;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBoat;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import wily.legacy.mobcaps.ConsoleMobCaps;

@Mixin(ItemBoat.class)
public abstract class ItemBoatMixin {
    @Inject(method = "onItemRightClick", at = @At("HEAD"), cancellable = true)
    private void legacy$capBoats(World world, EntityPlayer player, EnumHand hand, CallbackInfoReturnable<ActionResult<ItemStack>> cir) {
        if (world.isRemote || ConsoleMobCaps.canPlace(world, EntityBoat.class)) return;
        ConsoleMobCaps.sendFailure(player, ConsoleMobCaps.MAX_BOATS);
        cir.setReturnValue(new ActionResult<>(EnumActionResult.FAIL, player.getHeldItem(hand)));
    }
}
