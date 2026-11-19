package wily.legacy.mixin.client;

import net.minecraft.client.gui.GuiHopper;
import net.minecraft.client.gui.inventory.GuiChest;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.gui.inventory.GuiDispenser;
import net.minecraft.client.gui.inventory.GuiShulkerBox;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.ContainerDispenser;
import net.minecraft.inventory.ContainerHopper;
import net.minecraft.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wily.legacy.client.LegacyOptions;
import wily.legacy.client.LegacyRenderUtil;
import wily.legacy.client.gui.LegacySlotDisplay;

@Mixin({GuiChest.class, GuiShulkerBox.class, GuiHopper.class, GuiDispenser.class})
public abstract class GuiChestMixin extends GuiContainer {
    @Unique
    private int legacy$yDiff;
    @Unique
    private boolean legacy$centeredTitle;

    public GuiChestMixin(Container container) {
        super(container);
    }

    @Override
    public void initGui() {
        boolean sd = LegacyOptions.getUIMode().isSD();
        boolean hopper = inventorySlots instanceof ContainerHopper;
        boolean dispenser = inventorySlots instanceof ContainerDispenser;
        int slotCount = inventorySlots.inventorySlots.size();
        int rows = hopper ? 1 : dispenser ? 3 : (slotCount - 36) / 9;
        int columns = hopper ? 5 : dispenser ? 3 : 9;
        int size = sd ? 13 : 21;
        int inventoryX = sd ? 7 : 14;
        legacy$yDiff = (rows - 3) * size;
        legacy$centeredTitle = hopper || dispenser;
        xSize = sd ? 130 : 215;
        ySize = (sd ? 128 : 207) + legacy$yDiff;
        super.initGui();
        int containerX = legacy$centeredTitle ? (xSize - columns * size) / 2 : inventoryX;
        int containerSlots = rows * columns;
        LegacySlotDisplay display = new LegacySlotDisplay(size);
        for (int i = 0; i < slotCount; i++) {
            Slot slot = inventorySlots.inventorySlots.get(i);
            int index = slot.getSlotIndex();
            if (i < containerSlots) LegacySlotDisplay.override(slot, containerX + index % columns * size, (sd ? 15 : 26) + index / columns * size, display);
            else if (i < slotCount - 9) LegacySlotDisplay.override(slot, inventoryX + (index - 9) % 9 * size, (sd ? 66 : 107) + (index - 9) / 9 * size + legacy$yDiff, display);
            else LegacySlotDisplay.override(slot, inventoryX + index * size, (sd ? 111 : 177) + legacy$yDiff, display);
        }
    }

    @Inject(method = "drawGuiContainerBackgroundLayer", at = @At("HEAD"), cancellable = true)
    private void legacy$drawBackground(float partialTicks, int mouseX, int mouseY, CallbackInfo ci) {
        ci.cancel();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(770, 771);
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        LegacyRenderUtil.renderPanel(guiLeft, guiTop, xSize, ySize, LegacyOptions.getUIMode().isSD());
    }

    @Inject(method = "drawGuiContainerForegroundLayer", at = @At("HEAD"), cancellable = true)
    private void legacy$drawLabels(int mouseX, int mouseY, CallbackInfo ci) {
        ci.cancel();
        boolean sd = LegacyOptions.getUIMode().isSD();
        int inventoryX = sd ? 7 : 14;
        String title = inventorySlots.getSlot(0).inventory.getDisplayName().getUnformattedText();
        fontRenderer.drawString(title, legacy$centeredTitle ? (xSize - fontRenderer.getStringWidth(title)) / 2 : inventoryX, sd ? 5 : 11, LegacyRenderUtil.GRAY_TEXT);
        fontRenderer.drawString(I18n.format("container.inventory"), inventoryX, (sd ? 56 : 94) + legacy$yDiff, LegacyRenderUtil.GRAY_TEXT);
    }
}
