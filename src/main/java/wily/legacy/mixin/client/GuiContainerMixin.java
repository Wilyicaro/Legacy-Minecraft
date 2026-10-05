package wily.legacy.mixin.client;

import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.RenderItem;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import wily.legacy.client.LegacyRenderUtil;

@Mixin(GuiContainer.class)
public abstract class GuiContainerMixin {
    @Redirect(method = "drawSlot", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/RenderItem;renderItemAndEffectIntoGUI(Lnet/minecraft/entity/EntityLivingBase;Lnet/minecraft/item/ItemStack;II)V"))
    private void legacy$renderPaddedItem(RenderItem renderer, EntityLivingBase entity, ItemStack stack, int x, int y) {
        LegacyRenderUtil.renderSlotItem(renderer, entity, stack, x, y);
    }
}
