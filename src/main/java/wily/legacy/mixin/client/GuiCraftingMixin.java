package wily.legacy.mixin.client;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiButtonImage;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.gui.inventory.GuiCrafting;
import net.minecraft.client.gui.recipebook.GuiRecipeBook;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.util.ResourceLocation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wily.legacy.client.LegacyOptions;
import wily.legacy.client.LegacyRenderUtil;
import wily.legacy.client.gui.LegacySlotDisplay;

@Mixin(GuiCrafting.class)
public abstract class GuiCraftingMixin extends GuiContainer {
    @Unique
    private static final ResourceLocation ARROW = new ResourceLocation("legacy", "textures/gui/container/arrow.png");
    @Unique
    private static final ResourceLocation SMALL_ARROW = new ResourceLocation("legacy", "textures/gui/container/small_arrow.png");
    @Shadow
    private GuiButtonImage recipeButton;
    @Shadow
    @Final
    private GuiRecipeBook recipeBookGui;
    @Shadow
    private boolean widthTooNarrow;

    public GuiCraftingMixin(Container container) {
        super(container);
    }

    @Inject(method = "initGui", at = @At("HEAD"))
    private void legacy$initSize(CallbackInfo ci) {
        boolean sd = LegacyOptions.getUIMode().isSD();
        xSize = sd ? 130 : 215;
        ySize = sd ? 140 : 202;
    }

    @Inject(method = "initGui", at = @At("TAIL"))
    private void legacy$initSlots(CallbackInfo ci) {
        boolean sd = LegacyOptions.getUIMode().isSD();
        int size = sd ? 13 : 21;
        int inventoryX = sd ? 7 : 14;
        LegacySlotDisplay normal = new LegacySlotDisplay(size);
        for (int i = 0; i < inventorySlots.inventorySlots.size(); i++) {
            Slot slot = inventorySlots.inventorySlots.get(i);
            int index = slot.getSlotIndex();
            if (i == 0) {
                LegacySlotDisplay.override(slot, sd ? 90 : 150, sd ? 28 : 39, new LegacySlotDisplay(sd ? 21 : 32));
            } else if (i < 10) {
                LegacySlotDisplay.override(slot, (sd ? 19 : 34) + index % 3 * size, (sd ? 18 : 23) + index / 3 * size, normal);
            } else if (i < inventorySlots.inventorySlots.size() - 9) {
                LegacySlotDisplay.override(slot, inventoryX + (index - 9) % 9 * size, (sd ? 76 : 102) + (index - 9) / 9 * size, normal);
            } else {
                LegacySlotDisplay.override(slot, inventoryX + index * size, sd ? 120 : 171, normal);
            }
        }
        if (LegacyOptions.showVanillaRecipeBook) {
            legacy$positionRecipeButton();
            return;
        }
        buttonList.remove(recipeButton);
        if (recipeBookGui.isVisible()) {
            recipeBookGui.toggleVisibility();
            guiLeft = recipeBookGui.updateScreenPosition(widthTooNarrow, width, xSize);
        }
    }

    @Inject(method = "actionPerformed", at = @At("TAIL"))
    private void legacy$keepRecipeButtonPosition(GuiButton button, CallbackInfo ci) {
        legacy$positionRecipeButton();
    }

    @Unique
    private void legacy$positionRecipeButton() {
        boolean sd = LegacyOptions.getUIMode().isSD();
        recipeButton.setPosition(guiLeft + (sd ? 63 : 9), guiTop + (sd ? 48 : 44));
    }

    @Inject(method = "drawGuiContainerBackgroundLayer", at = @At("HEAD"), cancellable = true)
    private void legacy$drawBackground(float partialTicks, int mouseX, int mouseY, CallbackInfo ci) {
        ci.cancel();
        boolean sd = LegacyOptions.getUIMode().isSD();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(770, 771);
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        LegacyRenderUtil.renderPanel(guiLeft, guiTop, xSize, ySize, sd);
        if (sd) {
            LegacyRenderUtil.blit(SMALL_ARROW, guiLeft + 65, guiTop + 31, 16, 13);
        } else {
            GlStateManager.pushMatrix();
            GlStateManager.translate(guiLeft + 105, guiTop + 43, 0.0f);
            GlStateManager.scale(1.5f, 1.5f, 1.0f);
            LegacyRenderUtil.blit(ARROW, 0, 0, 22, 16);
            GlStateManager.popMatrix();
        }
    }

    @Inject(method = "drawGuiContainerForegroundLayer", at = @At("HEAD"), cancellable = true)
    private void legacy$drawLabels(int mouseX, int mouseY, CallbackInfo ci) {
        ci.cancel();
        boolean sd = LegacyOptions.getUIMode().isSD();
        String title = I18n.format("container.crafting");
        fontRenderer.drawString(title, (xSize - fontRenderer.getStringWidth(title)) / 2, sd ? 5 : 11, LegacyRenderUtil.GRAY_TEXT);
        fontRenderer.drawString(I18n.format("container.inventory"), sd ? 7 : 14, sd ? 66 : 90, LegacyRenderUtil.GRAY_TEXT);
    }
}
