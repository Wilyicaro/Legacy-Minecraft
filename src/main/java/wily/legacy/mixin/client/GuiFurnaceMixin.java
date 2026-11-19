package wily.legacy.mixin.client;

import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.gui.inventory.GuiFurnace;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.Slot;
import net.minecraft.tileentity.TileEntityFurnace;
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

@Mixin(GuiFurnace.class)
public abstract class GuiFurnaceMixin extends GuiContainer {
    @Unique
    private static final ResourceLocation LIT = new ResourceLocation("legacy", "textures/gui/container/lit.png");
    @Unique
    private static final ResourceLocation LIT_PROGRESS = new ResourceLocation("legacy", "textures/gui/container/lit_progress.png");
    @Unique
    private static final ResourceLocation ARROW = new ResourceLocation("legacy", "textures/gui/container/arrow.png");
    @Unique
    private static final ResourceLocation SMALL_ARROW = new ResourceLocation("legacy", "textures/gui/container/small_arrow.png");
    @Unique
    private static final ResourceLocation FULL_ARROW = new ResourceLocation("legacy", "textures/gui/container/full_arrow.png");
    @Unique
    private static final ResourceLocation FULL_ARROW_1080 = new ResourceLocation("legacy", "textures/gui/container/full_arrow_1080.png");
    @Unique
    private static final ResourceLocation FULL_SMALL_ARROW = new ResourceLocation("legacy", "textures/gui/container/full_small_arrow.png");
    @Shadow
    @Final
    private IInventory tileFurnace;

    public GuiFurnaceMixin(Container container) {
        super(container);
    }

    @Override
    public void initGui() {
        boolean sd = LegacyOptions.getUIMode().isSD();
        xSize = sd ? 130 : 214;
        ySize = sd ? 145 : 215;
        super.initGui();
        int size = sd ? 13 : 21;
        int inventoryX = sd ? 7 : 14;
        LegacySlotDisplay normal = new LegacySlotDisplay(size);
        LegacySlotDisplay furnace = new LegacySlotDisplay(sd ? 17 : 21);
        LegacySlotDisplay result = new LegacySlotDisplay(sd ? 21 : 32);
        int hotbarStart = inventorySlots.inventorySlots.size() - 9;
        for (int i = 0; i < inventorySlots.inventorySlots.size(); i++) {
            Slot slot = inventorySlots.inventorySlots.get(i);
            int index = slot.getSlotIndex();
            if (i == 0) LegacySlotDisplay.override(slot, sd ? 62 : 77, sd ? 16 : 25, furnace);
            else if (i == 1) LegacySlotDisplay.override(slot, sd ? 62 : 77, sd ? 50 : 72, furnace);
            else if (i == 2) LegacySlotDisplay.override(slot, sd ? 102 : 155, sd ? 30 : 44, result);
            else if (i < hotbarStart) LegacySlotDisplay.override(slot, inventoryX + (index - 9) % 9 * size, (sd ? 81 : 111) + (index - 9) / 9 * size, normal);
            else LegacySlotDisplay.override(slot, inventoryX + index * size, sd ? 125 : 180, normal);
        }
    }

    @Inject(method = "drawGuiContainerBackgroundLayer", at = @At("HEAD"), cancellable = true)
    private void legacy$drawBackground(float partialTicks, int mouseX, int mouseY, CallbackInfo ci) {
        ci.cancel();
        boolean sd = LegacyOptions.getUIMode().isSD();
        boolean fhd = LegacyOptions.getUIMode().isFHD();
        int guiScale = new ScaledResolution(mc).getScaleFactor();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(770, 771);
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        LegacyRenderUtil.renderPanel(guiLeft, guiTop, xSize, ySize, sd);
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        float flameX = guiLeft + (sd ? 63 : 75.4f);
        float flameY = guiTop + (sd ? 34 : 46.4f);
        int flameSize = sd ? 14 : 21;
        LegacyRenderUtil.blit(LIT, flameX, flameY, flameSize, flameSize, 0.0f, 0.0f, 1.0f, 1.0f);
        if (TileEntityFurnace.isBurning(tileFurnace)) {
            int burnDuration = tileFurnace.getField(1);
            float litProgress = MathHelper.clamp(tileFurnace.getField(0) / (float) (burnDuration == 0 ? 200 : burnDuration), 0.0f, 1.0f);
            int scaledSize = flameSize * guiScale;
            float visible = (MathHelper.ceil(litProgress * (scaledSize - guiScale)) + guiScale) / (float) scaledSize;
            LegacyRenderUtil.blit(LIT_PROGRESS, flameX, flameY + flameSize * (1.0f - visible), flameSize, flameSize * visible, 0.0f, 1.0f - visible, 1.0f, 1.0f);
        }
        float arrowX = guiLeft + (sd ? 82 : fhd ? 109 : 114);
        float arrowY = guiTop + (sd ? 33 : 47);
        int arrowWidth = sd ? 16 : 33;
        int arrowHeight = sd ? 14 : 24;
        LegacyRenderUtil.blit(sd ? SMALL_ARROW : ARROW, arrowX, arrowY, arrowWidth, arrowHeight, 0.0f, 0.0f, 1.0f, 1.0f);
        int cookTime = tileFurnace.getField(2);
        int totalCookTime = tileFurnace.getField(3);
        if (cookTime <= 0 || totalCookTime <= 0) return;
        float progress = MathHelper.clamp(cookTime / (float) totalCookTime, 0.0f, 1.0f);
        float filled = (float) Math.ceil(progress * arrowWidth * guiScale) / (arrowWidth * guiScale);
        LegacyRenderUtil.blit(sd ? FULL_SMALL_ARROW : fhd ? FULL_ARROW_1080 : FULL_ARROW, arrowX, arrowY, arrowWidth * filled, arrowHeight, 0.0f, 0.0f, filled, 1.0f);
    }

    @Inject(method = "drawGuiContainerForegroundLayer", at = @At("HEAD"), cancellable = true)
    private void legacy$drawLabels(int mouseX, int mouseY, CallbackInfo ci) {
        ci.cancel();
        boolean sd = LegacyOptions.getUIMode().isSD();
        int labelX = sd ? 7 : 14;
        int slotLabelRight = sd ? 57 : 70;
        fontRenderer.drawString(tileFurnace.getDisplayName().getUnformattedText(), labelX, sd ? 5 : 11, LegacyRenderUtil.GRAY_TEXT);
        fontRenderer.drawString(I18n.format("container.inventory"), labelX, sd ? 71 : 98, LegacyRenderUtil.GRAY_TEXT);
        String ingredient = I18n.format("legacy.container.ingredient");
        fontRenderer.drawString(ingredient, slotLabelRight - fontRenderer.getStringWidth(ingredient), sd ? 19 : 32, LegacyRenderUtil.GRAY_TEXT);
        String fuel = I18n.format("legacy.container.fuel");
        fontRenderer.drawString(fuel, slotLabelRight - fontRenderer.getStringWidth(fuel), sd ? 53 : 79, LegacyRenderUtil.GRAY_TEXT);
    }
}
