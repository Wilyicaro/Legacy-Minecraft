package wily.legacy.mixin.client;

import net.minecraft.client.gui.GuiRepair;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.ContainerRepair;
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

@Mixin(GuiRepair.class)
public abstract class GuiRepairMixin extends GuiContainer {
    @Unique
    private static final ResourceLocation ANVIL_HAMMER = new ResourceLocation("legacy", "textures/gui/container/anvil_hammer.png");
    @Unique
    private static final ResourceLocation COMBINER_PLUS = new ResourceLocation("legacy", "textures/gui/container/combiner_plus.png");
    @Unique
    private static final ResourceLocation ARROW = new ResourceLocation("legacy", "textures/gui/container/arrow.png");
    @Unique
    private static final ResourceLocation SMALL_ARROW = new ResourceLocation("legacy", "textures/gui/container/small_arrow.png");
    @Unique
    private static final ResourceLocation ERROR_CROSS = new ResourceLocation("legacy", "textures/gui/container/error_cross.png");
    @Unique
    private static final int EXPERIENCE_TEXT = 0x80FF20;
    @Unique
    private static final int ERROR_TEXT = 0xFF6060;
    @Shadow
    @Final
    private ContainerRepair anvil;
    @Shadow
    private GuiTextField nameField;
    @Unique
    private String legacy$keptName;

    public GuiRepairMixin(Container container) {
        super(container);
    }

    @Shadow
    protected abstract void renameItem();

    @Inject(method = "initGui", at = @At("HEAD"))
    private void legacy$setSize(CallbackInfo ci) {
        boolean sd = LegacyOptions.getUIMode().isSD();
        xSize = sd ? 130 : 207;
        ySize = sd ? 140 : 215;
        legacy$keptName = nameField == null ? null : nameField.getText();
    }

    @Inject(method = "initGui", at = @At("TAIL"))
    private void legacy$layout(CallbackInfo ci) {
        boolean sd = LegacyOptions.getUIMode().isSD();
        nameField.x = guiLeft + (sd ? 47 : 72);
        nameField.y = guiTop + (sd ? 16 : 26);
        nameField.width = sd ? 70 : 120;
        nameField.height = sd ? 13 : 18;
        nameField.setEnableBackgroundDrawing(true);
        if (legacy$keptName != null && anvil.getSlot(0).getHasStack() && !legacy$keptName.equals(nameField.getText())) {
            nameField.setText(legacy$keptName);
            renameItem();
        }
        legacy$keptName = null;
        nameField.setCursorPositionEnd();
        int size = sd ? 13 : 21;
        int inventoryX = sd ? 7 : 10;
        LegacySlotDisplay normal = new LegacySlotDisplay(size);
        LegacySlotDisplay large = new LegacySlotDisplay(sd ? 20 : 30);
        int hotbarStart = inventorySlots.inventorySlots.size() - 9;
        for (int i = 0; i < inventorySlots.inventorySlots.size(); i++) {
            Slot slot = inventorySlots.inventorySlots.get(i);
            int index = slot.getSlotIndex();
            if (i == 0) LegacySlotDisplay.override(slot, sd ? 10 : 15, sd ? 36 : 56, large);
            else if (i == 1) LegacySlotDisplay.override(slot, sd ? 53 : 84, sd ? 36 : 56, large);
            else if (i == 2) LegacySlotDisplay.override(slot, sd ? 104 : 167, sd ? 36 : 56, large);
            else if (i < hotbarStart) LegacySlotDisplay.override(slot, inventoryX + (index - 9) % 9 * size, (sd ? 77 : 116) + (index - 9) / 9 * size, normal);
            else LegacySlotDisplay.override(slot, inventoryX + index * size, sd ? 122 : 185, normal);
        }
    }

    @Redirect(method = "mouseClicked", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiTextField;mouseClicked(III)Z"))
    private boolean legacy$clickName(GuiTextField field, int mouseX, int mouseY, int button) {
        if (anvil.getSlot(0).getHasStack()) return field.mouseClicked(mouseX, mouseY, button);
        field.setFocused(false);
        return false;
    }

    @Redirect(method = "drawScreen", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiRepair;renderHoveredToolTip(II)V"))
    private void legacy$skipEarlyTooltip(GuiRepair screen, int mouseX, int mouseY) {
    }

    @Inject(method = "drawScreen", at = @At("TAIL"))
    private void legacy$drawTooltip(int mouseX, int mouseY, float partialTicks, CallbackInfo ci) {
        renderHoveredToolTip(mouseX, mouseY);
    }

    @Inject(method = "drawGuiContainerBackgroundLayer", at = @At("HEAD"), cancellable = true)
    private void legacy$drawBackground(float partialTicks, int mouseX, int mouseY, CallbackInfo ci) {
        ci.cancel();
        boolean sd = LegacyOptions.getUIMode().isSD();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(770, 771);
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        LegacyRenderUtil.renderPanel(guiLeft, guiTop, xSize, ySize, sd);
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        float hammerSize = sd ? 30 : 37.5f;
        LegacyRenderUtil.blit(ANVIL_HAMMER, guiLeft + (sd ? 6.5f : 13.5f), guiTop + (sd ? 3.5f : 9.5f), hammerSize, hammerSize, 0.0f, 0.0f, 1.0f, 1.0f);
        float plusSize = sd ? 13 : 19.5f;
        LegacyRenderUtil.blit(COMBINER_PLUS, guiLeft + (sd ? 34.5f : 53), guiTop + (sd ? 39 : 60), plusSize, plusSize, 0.0f, 0.0f, 1.0f, 1.0f);
        float scale = sd ? 1.0f : 1.5f;
        float arrowX = guiLeft + (sd ? 81 : 122);
        float arrowY = guiTop + (sd ? 38 : 59);
        LegacyRenderUtil.blit(sd ? SMALL_ARROW : ARROW, arrowX, arrowY, (sd ? 16 : 22) * scale, (sd ? 14 : 15) * scale, 0.0f, 0.0f, 1.0f, 1.0f);
        if ((anvil.getSlot(0).getHasStack() || anvil.getSlot(1).getHasStack()) && !anvil.getSlot(2).getHasStack())
            LegacyRenderUtil.blit(ERROR_CROSS, arrowX + 4 * scale, arrowY, 15 * scale, 15 * scale, 0.0f, 0.0f, 1.0f, 1.0f);
    }

    @Inject(method = "drawGuiContainerForegroundLayer", at = @At("HEAD"), cancellable = true)
    private void legacy$drawLabels(int mouseX, int mouseY, CallbackInfo ci) {
        ci.cancel();
        boolean sd = LegacyOptions.getUIMode().isSD();
        GlStateManager.disableLighting();
        fontRenderer.drawString(I18n.format("container.repair"), sd ? 54 : 73, sd ? 6 : 11, LegacyRenderUtil.GRAY_TEXT);
        fontRenderer.drawString(I18n.format("container.inventory"), sd ? 7 : 10, sd ? 67 : 105, LegacyRenderUtil.GRAY_TEXT);
        int cost = anvil.maximumCost;
        if (cost <= 0) return;
        String text;
        int color = EXPERIENCE_TEXT;
        if (cost >= 40 && !mc.player.capabilities.isCreativeMode) {
            text = I18n.format("container.repair.expensive");
            color = ERROR_TEXT;
        } else if (!anvil.getSlot(2).getHasStack()) {
            return;
        } else {
            text = I18n.format("container.repair.cost", cost);
            if (!anvil.getSlot(2).canTakeStack(mc.player)) color = ERROR_TEXT;
        }
        fontRenderer.drawStringWithShadow(text, xSize - 8 - fontRenderer.getStringWidth(text) - 2, sd ? 58 : 90, color);
    }
}
