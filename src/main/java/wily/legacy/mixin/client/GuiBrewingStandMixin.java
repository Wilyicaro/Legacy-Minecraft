package wily.legacy.mixin.client;

import net.minecraft.client.gui.inventory.GuiBrewingStand;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.Slot;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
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

@Mixin(GuiBrewingStand.class)
public abstract class GuiBrewingStandMixin extends GuiContainer {
    @Unique
    private static final ResourceLocation BREWING_SLOTS = new ResourceLocation("legacy", "textures/gui/container/brewing_slots.png");
    @Unique
    private static final ResourceLocation BREWING_COIL_FLAME = new ResourceLocation("legacy", "textures/gui/container/brewing_coil_flame.png");
    @Unique
    private static final ResourceLocation BREWING_FUEL_SLOT = new ResourceLocation("legacy", "textures/gui/container/brewing_fuel_slot.png");
    @Unique
    private static final ResourceLocation BREW_PROGRESS = new ResourceLocation("legacy", "textures/gui/container/brew_progress.png");
    @Unique
    private static final ResourceLocation BREWING_BUBBLES = new ResourceLocation("legacy", "textures/gui/container/brewing_bubbles.png");
    @Unique
    private static final ResourceLocation FUEL_LENGTH = new ResourceLocation("legacy", "textures/gui/container/fuel_length.png");
    @Unique
    private static final int[] LEGACY_BUBBLE_LENGTHS = {29, 24, 20, 16, 11, 6, 0};
    @Shadow
    @Final
    private IInventory tileBrewingStand;

    public GuiBrewingStandMixin(Container container) {
        super(container);
    }

    @Override
    public void initGui() {
        boolean sd = LegacyOptions.getUIMode().isSD();
        xSize = sd ? 130 : 213;
        ySize = sd ? 145 : 225;
        super.initGui();
        if (!sd) guiTop -= 20;
        int size = sd ? 13 : 21;
        int brewingSize = sd ? 18 : 27;
        float half = sd ? 0.0f : 0.5f;
        int inventoryX = sd ? 7 : 13;
        LegacySlotDisplay normal = new LegacySlotDisplay(size);
        LegacySlotDisplay outerBottle = new LegacySlotDisplay(brewingSize, 0.0f, half, true, null, false);
        LegacySlotDisplay centerBottle = new LegacySlotDisplay(brewingSize, half, 0.0f, true, null, false);
        LegacySlotDisplay ingredient = new LegacySlotDisplay(brewingSize, half, half, true, null, false);
        LegacySlotDisplay fuel = new LegacySlotDisplay(brewingSize, 0.0f, half, true, BREWING_FUEL_SLOT);
        int hotbarStart = inventorySlots.inventorySlots.size() - 9;
        for (int i = 0; i < inventorySlots.inventorySlots.size(); i++) {
            Slot slot = inventorySlots.inventorySlots.get(i);
            int index = slot.getSlotIndex();
            if (i == 0) LegacySlotDisplay.override(slot, sd ? 34 : 60, sd ? 48 : 76, outerBottle);
            else if (i == 1) LegacySlotDisplay.override(slot, sd ? 57 : 94, sd ? 55 : 87, centerBottle);
            else if (i == 2) LegacySlotDisplay.override(slot, sd ? 80 : 129, sd ? 48 : 76, outerBottle);
            else if (i == 3) LegacySlotDisplay.override(slot, sd ? 57 : 94, sd ? 14 : 25, ingredient);
            else if (i == 4) LegacySlotDisplay.override(slot, sd ? 7 : 19, sd ? 16 : 25, fuel);
            else if (i < hotbarStart) LegacySlotDisplay.override(slot, inventoryX + (index - 9) % 9 * size, (sd ? 84 : 126) + (index - 9) / 9 * size, normal);
            else LegacySlotDisplay.override(slot, inventoryX + index * size, sd ? 126 : 195, normal);
        }
    }

    @Inject(method = "drawGuiContainerBackgroundLayer", at = @At("HEAD"), cancellable = true)
    private void legacy$drawBackground(float partialTicks, int mouseX, int mouseY, CallbackInfo ci) {
        ci.cancel();
        boolean sd = LegacyOptions.getUIMode().isSD();
        float scale = sd ? 1.0f : 1.5f;
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(770, 771);
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        LegacyRenderUtil.renderPanel(guiLeft, guiTop, xSize, ySize, sd);
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        float slotsSize = 64 * scale;
        LegacyRenderUtil.blit(BREWING_SLOTS, guiLeft + (sd ? 33 : 58.5f), guiTop + (sd ? 12 : 22.4f), slotsSize, slotsSize, 0.0f, 0.0f, 1.0f, 1.0f);
        int brewTime = tileBrewingStand.getField(0);
        if (brewTime <= 0) return;
        float progress = 1.0f - brewTime / 400.0f;
        if (progress > 0.0f) LegacyRenderUtil.blit(BREW_PROGRESS, guiLeft + (sd ? 75 : 121.5f), guiTop + (sd ? 12 : 22.4f), 9 * scale, 27 * scale * progress, 0.0f, 0.0f, 1.0f, progress);
        int bubbles = LEGACY_BUBBLE_LENGTHS[brewTime / 2 % 7];
        if (bubbles > 0) LegacyRenderUtil.blit(BREWING_BUBBLES, guiLeft + (sd ? 41 : 71), guiTop + (sd ? 11 : 21) + (29 - bubbles) * scale, 12 * scale, bubbles * scale, 0.0f, (29 - bubbles) / 29.0f, 1.0f, 1.0f);
    }

    @Inject(method = "drawGuiContainerForegroundLayer", at = @At("HEAD"), cancellable = true)
    private void legacy$drawLabels(int mouseX, int mouseY, CallbackInfo ci) {
        ci.cancel();
        boolean sd = LegacyOptions.getUIMode().isSD();
        String title = tileBrewingStand.getDisplayName().getUnformattedText();
        fontRenderer.drawString(title, (xSize - fontRenderer.getStringWidth(title)) / 2, sd ? 4 : 11, LegacyRenderUtil.GRAY_TEXT);
        fontRenderer.drawString(I18n.format("container.inventory"), sd ? 7 : 13, sd ? 74 : 115, LegacyRenderUtil.GRAY_TEXT);
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(770, 771);
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        LegacyRenderUtil.blit(BREWING_COIL_FLAME, sd ? 23 : 43, sd ? 25 : 42, sd ? 34 : 51, sd ? 22 : 33, 0.0f, 0.0f, 1.0f, 1.0f);
        int fuelWidth = sd ? 18 : 27;
        int fuelLength = MathHelper.clamp((fuelWidth * tileBrewingStand.getField(1) + 19) / 20, 0, fuelWidth);
        if (fuelLength > 0) LegacyRenderUtil.blit(FUEL_LENGTH, sd ? 38 : 65.5f, sd ? 41 : 66, fuelLength, sd ? 4 : 6, 0.0f, 0.0f, (float) fuelLength / fuelWidth, 1.0f);
    }
}
