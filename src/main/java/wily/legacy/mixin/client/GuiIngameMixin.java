package wily.legacy.mixin.client;

import net.minecraft.client.gui.GuiIngame;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderItem;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import wily.legacy.client.LegacyOptions;
import wily.legacy.client.LegacyRenderUtil;

@Mixin(GuiIngame.class)
public abstract class GuiIngameMixin {
    @Redirect(method = "renderHotbarItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/RenderItem;renderItemAndEffectIntoGUI(Lnet/minecraft/entity/EntityLivingBase;Lnet/minecraft/item/ItemStack;II)V"))
    private void legacy$renderPaddedItem(RenderItem renderer, EntityLivingBase entity, ItemStack stack, int x, int y) {
        LegacyRenderUtil.renderSlotItem(renderer, entity, stack, x, y);
    }

    @Redirect(method = "renderAttackIndicator", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GlStateManager;tryBlendFuncSeparate(Lnet/minecraft/client/renderer/GlStateManager$SourceFactor;Lnet/minecraft/client/renderer/GlStateManager$DestFactor;Lnet/minecraft/client/renderer/GlStateManager$SourceFactor;Lnet/minecraft/client/renderer/GlStateManager$DestFactor;)V"))
    private void legacy$crosshairBlend(GlStateManager.SourceFactor srcColor, GlStateManager.DestFactor dstColor, GlStateManager.SourceFactor srcAlpha, GlStateManager.DestFactor dstAlpha) {
        if (LegacyOptions.invertedCrosshair) GlStateManager.tryBlendFuncSeparate(srcColor, dstColor, srcAlpha, dstAlpha);
        else GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
    }
}
