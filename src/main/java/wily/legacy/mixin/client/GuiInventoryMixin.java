package wily.legacy.mixin.client;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiButtonImage;
import net.minecraft.client.gui.inventory.GuiInventory;
import net.minecraft.client.gui.recipebook.GuiRecipeBook;
import net.minecraft.client.multiplayer.PlayerControllerMP;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.InventoryEffectRenderer;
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
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wily.legacy.client.LegacyOptions;
import wily.legacy.client.LegacyRenderUtil;
import wily.legacy.client.gui.LegacySlotDisplay;
import wily.legacy.client.screen.SurvivalInventory;

@Mixin(GuiInventory.class)
public abstract class GuiInventoryMixin extends InventoryEffectRenderer implements SurvivalInventory {
    @Unique
    private static final ResourceLocation[] EQUIPMENT_SLOT_ICONS = {legacy$sprite("container/head_slot"), legacy$sprite("container/chest_slot"), legacy$sprite("container/legs_slot"), legacy$sprite("container/feet_slot")};
    @Unique
    private static final ResourceLocation SHIELD_SLOT_ICON = legacy$sprite("container/shield_slot");
    @Unique
    private static final ResourceLocation ENTITY_PANEL = legacy$sprite("tiles/entity_panel");
    @Unique
    private static final ResourceLocation SQUARE_ENTITY_PANEL = legacy$sprite("tiles/square_entity_panel");
    @Unique
    private static final ResourceLocation SMALL_ARROW = legacy$sprite("container/small_arrow");
    @Shadow
    private GuiButtonImage recipeButton;
    @Shadow
    @Final
    private GuiRecipeBook recipeBookGui;
    @Shadow
    private boolean widthTooNarrow;
    @Unique
    private boolean legacy$keepSurvival;

    public GuiInventoryMixin(Container container) {
        super(container);
    }

    @Unique
    private static ResourceLocation legacy$sprite(String path) {
        return new ResourceLocation("legacy", "textures/gui/" + path + ".png");
    }

    @Override
    public void legacy$keepSurvival() {
        legacy$keepSurvival = true;
    }

    @Redirect(method = {"initGui", "updateScreen"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/PlayerControllerMP;isInCreativeMode()Z"))
    private boolean legacy$stayInSurvivalInventory(PlayerControllerMP controller) {
        return !legacy$keepSurvival && controller.isInCreativeMode();
    }

    @Inject(method = "initGui", at = @At("HEAD"))
    private void legacy$initSize(CallbackInfo ci) {
        boolean sd = LegacyOptions.getUIMode().isSD();
        xSize = sd ? 130 : 215;
        ySize = sd ? 140 : 217;
    }

    @Inject(method = "initGui", at = @At("TAIL"))
    private void legacy$initSlots(CallbackInfo ci) {
        boolean sd = LegacyOptions.getUIMode().isSD();
        boolean classic = LegacyOptions.classicCrafting;
        int size = sd ? 13 : 21;
        int inventoryX = sd ? 7 : 14;
        float equipmentOffset = classic ? 0.0f : sd ? 31.0f : 50.0f;
        LegacySlotDisplay crafting = new LegacySlotDisplay(size, 0.0f, 0.0f, classic, null);
        LegacySlotDisplay normal = new LegacySlotDisplay(size);
        for (int i = 0; i < inventorySlots.inventorySlots.size(); i++) {
            Slot slot = inventorySlots.inventorySlots.get(i);
            int index = slot.getSlotIndex();
            if (i == 0) {
                LegacySlotDisplay.override(slot, sd ? 110 : 180, sd ? 25 : 40, crafting);
            } else if (i < 5) {
                LegacySlotDisplay.override(slot, (sd ? 64 : 111) + index % 2 * size, (sd ? 19 : 30) + index / 2 * size, crafting);
            } else if (i < 9) {
                int armor = 39 - index;
                LegacySlotDisplay.override(slot, inventoryX, (sd ? 9 : 14) + armor * size, new LegacySlotDisplay(size, equipmentOffset, 0.0f, true, EQUIPMENT_SLOT_ICONS[armor]));
            } else if (i < 36) {
                LegacySlotDisplay.override(slot, inventoryX + (index - 9) % 9 * size, (sd ? 76 : 116) + (index - 9) / 9 * size, normal);
            } else if (i < 45) {
                LegacySlotDisplay.override(slot, inventoryX + index * size, sd ? 120 : 186, normal);
            } else {
                // LegacySlotDisplay.override(slot, sd ? 64 : 111, sd ? 48 : 77, new LegacySlotDisplay(size, equipmentOffset, 0.0f, true, SHIELD_SLOT_ICON));
                LegacySlotDisplay.override(slot, sd ? 64 : 111, sd ? 48 : 77, new LegacySlotDisplay(size, equipmentOffset, 0.0f, true, null));
            }
        }
        if (classic && LegacyOptions.showVanillaRecipeBook) {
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
        if (LegacyOptions.classicCrafting && LegacyOptions.showVanillaRecipeBook) legacy$positionRecipeButton();
    }

    @Unique
    private void legacy$positionRecipeButton() {
        boolean sd = LegacyOptions.getUIMode().isSD();
        recipeButton.setPosition(guiLeft + (sd ? 90 : 180), guiTop + (sd ? 50 : 71));
    }

    @Inject(method = "drawGuiContainerBackgroundLayer", at = @At("HEAD"), cancellable = true)
    private void legacy$drawBackground(float partialTicks, int mouseX, int mouseY, CallbackInfo ci) {
        ci.cancel();
        boolean sd = LegacyOptions.getUIMode().isSD();
        boolean classic = LegacyOptions.classicCrafting;
        int panelX = guiLeft + (sd ? 23 : 40) + (classic ? 0 : sd ? 31 : 50);
        int panelY = guiTop + (sd ? 8 : 13);
        int panelWidth = sd ? 39 : 63;
        int panelHeight = sd ? 52 : 84;
        int scale = sd ? 20 : 35;
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(770, 771);
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        LegacyRenderUtil.renderPanel(guiLeft, guiTop, xSize, ySize, sd);
        if (sd) LegacyRenderUtil.blitNineSlice(SQUARE_ENTITY_PANEL, panelX, panelY, panelWidth, panelHeight, 66, 66, 8, 8, 8, 8, 2.75f);
        else LegacyRenderUtil.blitNineSlice(ENTITY_PANEL, panelX, panelY, panelWidth, panelHeight, 48, 48, 8, 8, 8, 8, 2.0f);
        if (classic) {
            fontRenderer.drawString(I18n.format("container.crafting"), guiLeft + (sd ? 64 : 111), guiTop + (sd ? 9 : 16), LegacyRenderUtil.GRAY_TEXT);
            GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
            LegacyRenderUtil.blit(SMALL_ARROW, guiLeft + (sd ? 92 : 158), guiTop + (sd ? 24 : 42), 16, 14);
        }
        int centerX = panelX + panelWidth / 2;
        int centerY = panelY + panelHeight / 2;
        GlStateManager.disableBlend();
        GlStateManager.enableDepth();
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        GuiInventory.drawEntityOnScreen(centerX, centerY + Math.round(scale * (0.9f + 0.0625f)), scale, centerX - mouseX, centerY - mouseY, mc.player);
    }

    @Inject(method = "drawGuiContainerForegroundLayer", at = @At("HEAD"), cancellable = true)
    private void legacy$drawLabels(int mouseX, int mouseY, CallbackInfo ci) {
        ci.cancel();
        boolean sd = LegacyOptions.getUIMode().isSD();
        fontRenderer.drawString(I18n.format("container.inventory"), sd ? 7 : 14, sd ? 65 : 103, LegacyRenderUtil.GRAY_TEXT);
    }
}
