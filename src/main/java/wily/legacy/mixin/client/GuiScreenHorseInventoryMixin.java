package wily.legacy.mixin.client;

import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.gui.inventory.GuiInventory;
import net.minecraft.client.gui.inventory.GuiScreenHorseInventory;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.passive.AbstractChestHorse;
import net.minecraft.entity.passive.AbstractHorse;
import net.minecraft.entity.passive.EntityLlama;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.IInventory;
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

@Mixin(GuiScreenHorseInventory.class)
public abstract class GuiScreenHorseInventoryMixin extends GuiContainer {
    @Unique
    private static final ResourceLocation SADDLE_SLOT = new ResourceLocation("legacy", "textures/gui/container/saddle_slot.png");
    @Unique
    private static final ResourceLocation ARMOR_SLOT = new ResourceLocation("legacy", "textures/gui/container/armor_slot.png");
    @Unique
    private static final ResourceLocation LLAMA_ARMOR_SLOT = new ResourceLocation("legacy", "textures/gui/container/llama_armor_slot.png");
    @Unique
    private static final ResourceLocation SQUARE_ENTITY_PANEL = new ResourceLocation("legacy", "textures/gui/tiles/square_entity_panel.png");
    @Shadow
    @Final
    private IInventory horseInventory;
    @Shadow
    @Final
    private AbstractHorse horseEntity;

    public GuiScreenHorseInventoryMixin(Container container) {
        super(container);
    }

    @Override
    public void initGui() {
        boolean sd = LegacyOptions.getUIMode().isSD();
        xSize = sd ? 130 : 215;
        ySize = sd ? 140 : 203;
        super.initGui();
        int size = sd ? 13 : 21;
        int labelX = sd ? 7 : 14;
        float equipmentOffset = sd ? 0.5f : 0.0f;
        int columns = horseEntity instanceof AbstractChestHorse ? ((AbstractChestHorse) horseEntity).getInventoryColumns() : 1;
        LegacySlotDisplay normal = new LegacySlotDisplay(size);
        LegacySlotDisplay saddle = new LegacySlotDisplay(size, equipmentOffset, equipmentOffset, true, SADDLE_SLOT);
        LegacySlotDisplay armor = new LegacySlotDisplay(size, equipmentOffset, equipmentOffset, true, horseEntity instanceof EntityLlama ? LLAMA_ARMOR_SLOT : ARMOR_SLOT);
        int playerStart = inventorySlots.inventorySlots.size() - 36;
        int hotbarStart = inventorySlots.inventorySlots.size() - 9;
        for (int i = 0; i < inventorySlots.inventorySlots.size(); i++) {
            Slot slot = inventorySlots.inventorySlots.get(i);
            int index = slot.getSlotIndex();
            if (i == 0) LegacySlotDisplay.override(slot, labelX, sd ? 16 : 21, saddle);
            else if (i == 1) LegacySlotDisplay.override(slot, labelX, sd ? 29 : 42, armor);
            else if (i < playerStart) LegacySlotDisplay.override(slot, (sd ? 60 : 98) + (index - 2) % columns * size, (sd ? 18 : 21) + (index - 2) / columns * size, normal);
            else if (i < hotbarStart) LegacySlotDisplay.override(slot, labelX + (index - 9) % 9 * size, (sd ? 76 : 104) + (index - 9) / 9 * size, normal);
            else LegacySlotDisplay.override(slot, labelX + index * size, sd ? 120 : 174, normal);
        }
    }

    @Inject(method = "drawGuiContainerBackgroundLayer", at = @At("HEAD"), cancellable = true)
    private void legacy$drawBackground(float partialTicks, int mouseX, int mouseY, CallbackInfo ci) {
        ci.cancel();
        boolean sd = LegacyOptions.getUIMode().isSD();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(770, 771);
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        LegacyRenderUtil.renderPanel(guiLeft, guiTop, xSize, ySize, sd);
        int panelX = guiLeft + (sd ? 20 : 34);
        int panelY = guiTop + (sd ? 16 : 20);
        int panelSize = sd ? 39 : 63;
        LegacyRenderUtil.blitNineSlice(SQUARE_ENTITY_PANEL, panelX, panelY, panelSize, panelSize, 66, 66, 8, 8, 8, 8, 2.75f);
        LegacyRenderUtil.renderPanelRecess(guiLeft + (sd ? 59 : 97), guiTop + (sd ? 16 : 20), sd ? 65 : 105, sd ? 39 : 63, true);
        int scale = sd ? 15 : 25;
        int centerX = panelX + panelSize / 2;
        int centerY = panelY + panelSize / 2;
        GlStateManager.disableBlend();
        GlStateManager.enableDepth();
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        LegacyRenderUtil.enableScissor(panelX + 2, panelY + 2, panelX + panelSize - 2, panelY + panelSize - 2);
        GuiInventory.drawEntityOnScreen(centerX, centerY + Math.round(scale * (horseEntity.height / 2 + 0.0625f)), scale, centerX - mouseX, centerY - mouseY, horseEntity);
        LegacyRenderUtil.disableScissor();
    }

    @Inject(method = "drawGuiContainerForegroundLayer", at = @At("HEAD"), cancellable = true)
    private void legacy$drawLabels(int mouseX, int mouseY, CallbackInfo ci) {
        ci.cancel();
        boolean sd = LegacyOptions.getUIMode().isSD();
        int labelX = sd ? 7 : 14;
        fontRenderer.drawString(horseInventory.getDisplayName().getUnformattedText(), labelX, sd ? 6 : 8, LegacyRenderUtil.GRAY_TEXT);
        fontRenderer.drawString(I18n.format("container.inventory"), labelX, sd ? 66 : 91, LegacyRenderUtil.GRAY_TEXT);
    }
}
