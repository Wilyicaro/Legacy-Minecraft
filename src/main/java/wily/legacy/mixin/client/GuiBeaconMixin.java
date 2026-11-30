package wily.legacy.mixin.client;

import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.inventory.GuiBeacon;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.init.Items;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntityBeacon;
import net.minecraft.util.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wily.legacy.client.LegacyOptions;
import wily.legacy.client.LegacyRenderUtil;
import wily.legacy.client.gui.LegacySlotDisplay;

@Mixin(GuiBeacon.class)
public abstract class GuiBeaconMixin extends GuiContainer {
    @Unique
    private static final ResourceLocation[] PYRAMIDS = {
        new ResourceLocation("legacy", "textures/gui/container/beacon_1.png"),
        new ResourceLocation("legacy", "textures/gui/container/beacon_2.png"),
        new ResourceLocation("legacy", "textures/gui/container/beacon_3.png"),
        new ResourceLocation("legacy", "textures/gui/container/beacon_4.png")
    };
    @Unique
    private static final ItemStack[] PAYMENT_ITEMS = {new ItemStack(Items.EMERALD), new ItemStack(Items.DIAMOND), new ItemStack(Items.GOLD_INGOT), new ItemStack(Items.IRON_INGOT)};

    public GuiBeaconMixin(Container container) {
        super(container);
    }

    @Inject(method = "initGui", at = @At("HEAD"))
    private void legacy$setSize(CallbackInfo ci) {
        boolean sd = LegacyOptions.getUIMode().isSD();
        xSize = sd ? 160 : 260;
        ySize = sd ? 160 : 255;
    }

    @Inject(method = "initGui", at = @At("TAIL"))
    private void legacy$layout(CallbackInfo ci) {
        boolean sd = LegacyOptions.getUIMode().isSD();
        int size = sd ? 13 : 21;
        LegacySlotDisplay normal = new LegacySlotDisplay(size);
        int hotbarStart = inventorySlots.inventorySlots.size() - 9;
        for (int i = 0; i < inventorySlots.inventorySlots.size(); i++) {
            Slot slot = inventorySlots.inventorySlots.get(i);
            int index = slot.getSlotIndex();
            if (i == 0) LegacySlotDisplay.override(slot, sd ? 87 : 141, sd ? 82 : 129, normal);
            else if (i < hotbarStart) LegacySlotDisplay.override(slot, (sd ? 22 : 36) + (index - 9) % 9 * size, (sd ? 98 : 155) + (index - 9) / 9 * size, normal);
            else LegacySlotDisplay.override(slot, (sd ? 22 : 36) + index * size, sd ? 140 : 223, normal);
        }
        buttonList.removeIf(button -> button.id == -2);
        for (GuiButton button : buttonList) {
            if (button.id != -1) continue;
            button.x = guiLeft + (sd ? 112 : 202);
            button.y = guiTop + (sd ? 80 : 127);
            button.width = button.height = sd ? 16 : 22;
        }
    }

    @Inject(method = "updateScreen", at = @At("TAIL"))
    private void legacy$layoutPowers(CallbackInfo ci) {
        boolean sd = LegacyOptions.getUIMode().isSD();
        int buttonSize = sd ? 16 : 22;
        int[] placed = new int[TileEntityBeacon.EFFECTS_LIST.length];
        int secondaryCount = TileEntityBeacon.EFFECTS_LIST[3].length + 1;
        int secondaryOffset = secondaryCount > 1 ? 0 : sd ? 10 : 13;
        for (GuiButton button : buttonList) {
            if (!(button instanceof GuiBeaconPowerButtonAccessor)) continue;
            int tier = ((GuiBeaconPowerButtonAccessor) button).legacy$getTier();
            int index = placed[tier]++;
            button.width = button.height = buttonSize;
            if (tier < 3) {
                int count = TileEntityBeacon.EFFECTS_LIST[tier].length;
                button.x = guiLeft + (sd ? 29 : 59) + (count > 1 ? index * (sd ? 20 : 27) : sd ? 10 : 13);
                button.y = guiTop + (sd ? 19 : 38) + tier * (sd ? 18 : 30);
            } else {
                if (index < secondaryCount - 1) button.x = guiLeft + (sd ? 98 : 164) + index * (sd ? 20 : 27) + secondaryOffset;
                else button.x = guiLeft + (sd ? 98 : 165) + (secondaryCount - 1) * 24 - secondaryOffset / 2;
                button.y = guiTop + (sd ? 37 : 68);
            }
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
        int panelWidth = sd ? 75 : 120;
        int panelHeight = sd ? 75 : 115;
        LegacyRenderUtil.renderPanelRecess(guiLeft + (sd ? 4 : 8), guiTop + (sd ? 4 : 9), panelWidth, panelHeight, true);
        LegacyRenderUtil.renderPanelRecess(guiLeft + (sd ? 80 : 132), guiTop + (sd ? 4 : 9), panelWidth, panelHeight, true);
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        float pyramidScale = sd ? 0.5f : 1.0f;
        for (int tier = 0; tier < 3; tier++)
            LegacyRenderUtil.blit(PYRAMIDS[tier], guiLeft + (sd ? 12 : 32), guiTop + (sd ? 22 + tier * 18 : tier == 2 ? 97 : 39 + tier * 30), 20 * pyramidScale, 19 * pyramidScale, 0.0f, 0.0f, 1.0f, 1.0f);
        LegacyRenderUtil.blit(PYRAMIDS[3], guiLeft + (sd ? 112 : 180), guiTop + (sd ? 22 : 42), 20 * pyramidScale, 19 * pyramidScale, 0.0f, 0.0f, 1.0f, 1.0f);
        float itemScale = sd ? 13 / 18.0f : 1.125f;
        float itemStep = 18 * itemScale;
        GlStateManager.pushMatrix();
        GlStateManager.translate(guiLeft + (sd ? 9 : 15) + itemStep / 2, guiTop + (sd ? 81 : 129), 0.0f);
        GlStateManager.scale(itemScale, itemScale, 1.0f);
        RenderHelper.enableGUIStandardItemLighting();
        for (int i = 0; i < PAYMENT_ITEMS.length; i++) itemRender.renderItemAndEffectIntoGUI(PAYMENT_ITEMS[i], i * 18, 0);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.popMatrix();
    }

    @Redirect(method = "drawGuiContainerForegroundLayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/inventory/GuiBeacon;drawCenteredString(Lnet/minecraft/client/gui/FontRenderer;Ljava/lang/String;III)V"))
    private void legacy$drawLabel(GuiBeacon screen, FontRenderer font, String text, int x, int y, int color) {
        boolean sd = LegacyOptions.getUIMode().isSD();
        int panelWidth = sd ? 75 : 120;
        int panelX = x < 100 ? sd ? 4 : 8 : sd ? 80 : 132;
        float scale = sd ? 2 / 3.0f : 1.0f;
        GlStateManager.pushMatrix();
        GlStateManager.translate(panelX + (panelWidth - font.getStringWidth(text) * scale) / 2, sd ? 8 : 13, 0.0f);
        GlStateManager.scale(scale, scale, 1.0f);
        font.drawString(text, 0, 0, LegacyRenderUtil.GRAY_TEXT);
        GlStateManager.popMatrix();
    }
}
