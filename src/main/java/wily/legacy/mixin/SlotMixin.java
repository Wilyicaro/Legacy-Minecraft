package wily.legacy.mixin;

import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import wily.legacy.entity.LegacyOffhand;

@Mixin(Slot.class)
public abstract class SlotMixin {
    @Shadow
    @Final
    public IInventory inventory;

    @Shadow(remap = false)
    public abstract int getSlotIndex();

    @Inject(method = "isItemValid", at = @At("HEAD"), cancellable = true)
    private void legacy$limitOffhand(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (inventory instanceof InventoryPlayer && getSlotIndex() == 40 && LegacyOffhand.rejectsSlot(stack, ((InventoryPlayer) inventory).player)) cir.setReturnValue(false);
    }
}
