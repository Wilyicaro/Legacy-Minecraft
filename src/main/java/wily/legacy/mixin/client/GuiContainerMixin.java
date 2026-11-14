package wily.legacy.mixin.client;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderItem;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import org.lwjgl.input.Keyboard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import wily.legacy.client.LegacyRenderUtil;
import wily.legacy.client.LegacyTips;
import wily.legacy.client.control.ControlTooltips;
import wily.legacy.client.control.ControllerManager;
import wily.legacy.client.gui.LegacySlotDisplay;

import java.util.List;

@Mixin(GuiContainer.class)
public abstract class GuiContainerMixin extends GuiScreen implements ControlTooltips.Provider {
    @Shadow
    protected int guiLeft;
    @Shadow
    protected int guiTop;
    @Shadow
    private Slot hoveredSlot;
    @Shadow
    public Container inventorySlots;
    @Shadow
    protected boolean dragSplitting;
    @Unique
    private boolean legacy$slotTransformed;

    @Shadow
    protected abstract boolean isPointInRegion(int rectX, int rectY, int rectWidth, int rectHeight, int pointX, int pointY);

    @Shadow
    protected abstract boolean hasClickedOutside(int mouseX, int mouseY, int left, int top);

    @Override
    public void addControlTooltips(List<ControlTooltips.Entry> tooltips) {
        int mouseX = LegacyTips.getMouseX(this);
        int mouseY = LegacyTips.getMouseY(this);
        ControlTooltips.addContainerTooltips(tooltips, inventorySlots, hoveredSlot, hoveredSlot == null && hasClickedOutside(mouseX, mouseY, guiLeft, guiTop), dragSplitting);
    }

    @Redirect(method = "drawSlot", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/RenderItem;renderItemAndEffectIntoGUI(Lnet/minecraft/entity/EntityLivingBase;Lnet/minecraft/item/ItemStack;II)V"))
    private void legacy$renderPaddedItem(RenderItem renderer, EntityLivingBase entity, ItemStack stack, int x, int y) {
        LegacyRenderUtil.renderSlotItem(renderer, entity, stack, x, y);
    }

    @Inject(method = "drawSlot", at = @At("HEAD"), cancellable = true)
    private void legacy$drawSlotBackground(Slot slot, CallbackInfo ci) {
        LegacySlotDisplay display = LegacySlotDisplay.of(slot);
        if (display == null) return;
        if (!display.visible) {
            ci.cancel();
            return;
        }
        display.renderBackground(slot);
        GlStateManager.pushMatrix();
        display.applyItemTransform(slot);
        legacy$slotTransformed = true;
    }

    @Inject(method = "drawSlot", at = @At("RETURN"))
    private void legacy$drawSlotEnd(Slot slot, CallbackInfo ci) {
        if (!legacy$slotTransformed) return;
        legacy$slotTransformed = false;
        GlStateManager.popMatrix();
    }

    @Redirect(method = "drawSlot", at = @At(value = "INVOKE", target = "Lnet/minecraft/inventory/Slot;getBackgroundSprite()Lnet/minecraft/client/renderer/texture/TextureAtlasSprite;", remap = false))
    private TextureAtlasSprite legacy$hideVanillaSlotIcon(Slot slot) {
        LegacySlotDisplay display = LegacySlotDisplay.of(slot);
        return display != null ? null : slot.getBackgroundSprite();
    }

    @Inject(method = "isMouseOverSlot", at = @At("HEAD"), cancellable = true)
    private void legacy$isMouseOverSlot(Slot slot, int mouseX, int mouseY, CallbackInfoReturnable<Boolean> cir) {
        LegacySlotDisplay display = LegacySlotDisplay.of(slot);
        if (display == null) return;
        // the 1x1 region always contains the mouse, so this only keeps screen-specific overrides (e.g. the recipe book covering the inventory)
        cir.setReturnValue(display.visible && display.isMouseOver(slot, mouseX - guiLeft, mouseY - guiTop) && isPointInRegion(mouseX - guiLeft, mouseY - guiTop, 1, 1, mouseX, mouseY));
    }

    @Redirect(method = "drawScreen", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/inventory/GuiContainer;drawGradientRect(IIIIII)V"))
    private void legacy$drawSlotHighlight(GuiContainer screen, int left, int top, int right, int bottom, int startColor, int endColor) {
        LegacySlotDisplay display = hoveredSlot == null ? null : LegacySlotDisplay.of(hoveredSlot);
        if (display == null) drawGradientRect(left, top, right, bottom, startColor, endColor);
        else display.renderHighlight(hoveredSlot, startColor);
    }

    @Redirect(method = {"mouseClicked", "mouseReleased"}, at = @At(value = "INVOKE", target = "Lorg/lwjgl/input/Keyboard;isKeyDown(I)Z", remap = false))
    private boolean legacy$controllerQuickMove(int key) {
        return Keyboard.isKeyDown(key) || ControllerManager.isQuickMoving() && (key == Keyboard.KEY_LSHIFT || key == Keyboard.KEY_RSHIFT);
    }
}
