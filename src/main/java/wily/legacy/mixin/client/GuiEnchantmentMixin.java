package wily.legacy.mixin.client;

import com.google.common.collect.Lists;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiEnchantment;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.model.ModelBook;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.ContainerEnchantment;
import net.minecraft.inventory.Slot;
import net.minecraft.util.EnchantmentNameParts;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.IWorldNameable;
import org.lwjgl.opengl.GL11;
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

import java.io.IOException;
import java.util.Collections;
import java.util.List;

@Mixin(GuiEnchantment.class)
public abstract class GuiEnchantmentMixin extends GuiContainer {
    @Unique
    private static final ResourceLocation ENCHANTING_SLOT = new ResourceLocation("legacy", "textures/gui/container/enchanting_slot.png");
    @Unique
    private static final ResourceLocation BUTTON_EMPTY = new ResourceLocation("legacy", "textures/gui/container/enchantment_button_empty.png");
    @Unique
    private static final ResourceLocation BUTTON_ACTIVE = new ResourceLocation("legacy", "textures/gui/container/enchantment_button_active.png");
    @Unique
    private static final ResourceLocation BUTTON_SELECTED = new ResourceLocation("legacy", "textures/gui/container/enchantment_button_selected.png");
    @Unique
    private static final ResourceLocation SMALL_BUTTON_EMPTY = new ResourceLocation("legacy", "textures/gui/container/small_enchantment_button_empty.png");
    @Unique
    private static final ResourceLocation SMALL_BUTTON_ACTIVE = new ResourceLocation("legacy", "textures/gui/container/small_enchantment_button_active.png");
    @Unique
    private static final ResourceLocation SMALL_BUTTON_SELECTED = new ResourceLocation("legacy", "textures/gui/container/small_enchantment_button_selected.png");
    @Unique
    private static final ResourceLocation[] ENABLED_LEVELS = {
            new ResourceLocation("legacy", "textures/gui/container/enchanting_table/level_1.png"),
            new ResourceLocation("legacy", "textures/gui/container/enchanting_table/level_2.png"),
            new ResourceLocation("legacy", "textures/gui/container/enchanting_table/level_3.png")
    };
    @Unique
    private static final ResourceLocation[] DISABLED_LEVELS = {
            new ResourceLocation("legacy", "textures/gui/container/enchanting_table/level_1_disabled.png"),
            new ResourceLocation("legacy", "textures/gui/container/enchanting_table/level_2_disabled.png"),
            new ResourceLocation("legacy", "textures/gui/container/enchanting_table/level_3_disabled.png")
    };
    @Unique
    private static final int ENCHANTMENT_TEXT = 0x685E4A;
    @Unique
    private static final int INVALID_ENCHANTMENT_TEXT = 0x383222;
    @Unique
    private static final int HIGHLIGHTED_ENCHANTMENT_TEXT = 0xFFFF80;
    @Unique
    private static final int EXPERIENCE_TEXT = 0x80FF20;
    @Unique
    private static final int INSUFFICIENT_EXPERIENCE_TEXT = 0xCF1F1D;
    @Shadow
    @Final
    private static ResourceLocation ENCHANTMENT_TABLE_BOOK_TEXTURE;
    @Shadow
    @Final
    private static ModelBook MODEL_BOOK;
    @Shadow
    @Final
    private ContainerEnchantment container;
    @Shadow
    @Final
    private IWorldNameable nameable;
    @Shadow
    public float flip;
    @Shadow
    public float oFlip;
    @Shadow
    public float open;
    @Shadow
    public float oOpen;

    public GuiEnchantmentMixin(Container container) {
        super(container);
    }

    @Override
    public void initGui() {
        boolean sd = LegacyOptions.getUIMode().isSD();
        xSize = sd ? 130 : 215;
        ySize = sd ? 140 : 217;
        super.initGui();
        int size = sd ? 13 : 21;
        int inventoryX = sd ? 7 : 14;
        LegacySlotDisplay normal = new LegacySlotDisplay(size);
        int hotbarStart = inventorySlots.inventorySlots.size() - 9;
        for (int i = 0; i < inventorySlots.inventorySlots.size(); i++) {
            Slot slot = inventorySlots.inventorySlots.get(i);
            int index = slot.getSlotIndex();
            if (i == 0) LegacySlotDisplay.override(slot, sd ? 10 : 19, sd ? 49 : 66, new LegacySlotDisplay(sd ? 16 : 21, 0.0f, 0.0f, true, ENCHANTING_SLOT));
            else if (i == 1) LegacySlotDisplay.override(slot, sd ? 31 : 50, sd ? 49 : 66, new LegacySlotDisplay(sd ? 16 : 21));
            else if (i < hotbarStart) LegacySlotDisplay.override(slot, inventoryX + (index - 9) % 9 * size, (sd ? 77 : 115) + (index - 9) / 9 * size, normal);
            else LegacySlotDisplay.override(slot, inventoryX + index * size, sd ? 122 : 185, normal);
        }
    }

    @Unique
    private boolean legacy$isOverButton(int button, int mouseX, int mouseY, boolean sd) {
        int buttonHeight = sd ? 15 : 21;
        double x = mouseX - (guiLeft + (sd ? 52.5 : 80.5));
        double y = mouseY - (guiTop + (sd ? 17.5 : 23.5) + buttonHeight * button);
        return x >= 0 && y >= 0 && x < (sd ? 70 : 120) && y < buttonHeight;
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void legacy$mouseClicked(int mouseX, int mouseY, int mouseButton, CallbackInfo ci) throws IOException {
        ci.cancel();
        boolean sd = LegacyOptions.getUIMode().isSD();
        for (int button = 0; button < 3; button++) {
            if (legacy$isOverButton(button, mouseX, mouseY, sd) && container.enchantItem(mc.player, button)) {
                mc.playerController.sendEnchantPacket(container.windowId, button);
                return;
            }
        }
        super.mouseClicked(mouseX, mouseY, mouseButton);
    }

    @Unique
    private void legacy$renderBook(float partialTicks, boolean sd) {
        int x0 = guiLeft + (sd ? 9 : 22);
        int y0 = guiTop + (sd ? 14 : 26);
        int width = sd ? 38 : 44;
        int height = sd ? 31 : 40;
        float scale = sd ? 40.0f : 50.0f;
        float bookOpen = oOpen + (open - oOpen) * partialTicks;
        float bookFlip = oFlip + (flip - oFlip) * partialTicks;
        float pageFlip1 = MathHelper.clamp((bookFlip + 0.25f - MathHelper.floor(bookFlip + 0.25f)) * 1.6f - 0.3f, 0.0f, 1.0f);
        float pageFlip2 = MathHelper.clamp((bookFlip + 0.75f - MathHelper.floor(bookFlip + 0.75f)) * 1.6f - 0.3f, 0.0f, 1.0f);
        boolean depth = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
        boolean cull = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        LegacyRenderUtil.enableScissor(x0, y0, x0 + width, y0 + height);
        GlStateManager.enableDepth();
        GlStateManager.depthMask(true);
        GlStateManager.clear(GL11.GL_DEPTH_BUFFER_BIT);
        GlStateManager.disableCull();
        GlStateManager.pushMatrix();
        GlStateManager.translate(x0 + width / 2.0f, y0 + 17.0f, 100.0f);
        GlStateManager.pushMatrix();
        GlStateManager.scale(1.0f, -1.0f, 1.0f);
        RenderHelper.enableStandardItemLighting();
        GlStateManager.popMatrix();
        GlStateManager.scale(scale, scale, -scale);
        GlStateManager.rotate(180.0f, 0.0f, 1.0f, 0.0f);
        GlStateManager.rotate(25.0f, 1.0f, 0.0f, 0.0f);
        GlStateManager.translate((1.0f - bookOpen) * 0.2f, (1.0f - bookOpen) * 0.1f, (1.0f - bookOpen) * 0.25f);
        GlStateManager.rotate(-(1.0f - bookOpen) * 90.0f - 90.0f, 0.0f, 1.0f, 0.0f);
        GlStateManager.rotate(180.0f, 1.0f, 0.0f, 0.0f);
        GlStateManager.enableRescaleNormal();
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        mc.getTextureManager().bindTexture(ENCHANTMENT_TABLE_BOOK_TEXTURE);
        MODEL_BOOK.render(null, 0.0f, pageFlip1, pageFlip2, bookOpen, 0.0f, 0.0625f);
        GlStateManager.disableRescaleNormal();
        GlStateManager.popMatrix();
        RenderHelper.disableStandardItemLighting();
        if (cull) GlStateManager.enableCull();
        if (!depth) GlStateManager.disableDepth();
        LegacyRenderUtil.disableScissor();
    }

    @Inject(method = "drawGuiContainerBackgroundLayer", at = @At("HEAD"), cancellable = true)
    private void legacy$drawBackground(float partialTicks, int mouseX, int mouseY, CallbackInfo ci) {
        ci.cancel();
        boolean sd = LegacyOptions.getUIMode().isSD();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(770, 771);
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        LegacyRenderUtil.renderPanel(guiLeft, guiTop, xSize, ySize, sd);
        LegacyRenderUtil.renderPanelRecess(guiLeft + (sd ? 51 : 79), guiTop + (sd ? 16 : 22), sd ? 73 : 123, sd ? 48 : 66, true);
        legacy$renderBook(partialTicks, sd);
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(770, 771);
        EnchantmentNameParts.getInstance().reseedRandomGenerator(container.xpSeed);
        FontRenderer galactic = mc.standardGalacticFontRenderer;
        int lapis = container.getLapisAmount();
        boolean creative = mc.player.capabilities.isCreativeMode;
        int buttonWidth = sd ? 70 : 120;
        int buttonHeight = sd ? 15 : 21;
        int levelSize = sd ? 16 : 24;
        int levelOffset = sd ? 0 : -1;
        for (int button = 0; button < 3; button++) {
            GlStateManager.pushMatrix();
            GlStateManager.translate(guiLeft + (sd ? 52.5f : 80.5f), guiTop + (sd ? 17.4f : 23.4f) + buttonHeight * button, 0.0f);
            GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
            LegacyRenderUtil.blit(sd ? SMALL_BUTTON_EMPTY : BUTTON_EMPTY, 0.0f, 0.0f, buttonWidth, buttonHeight, 0.0f, 0.0f, 1.0f, 1.0f);
            LegacyRenderUtil.blit(DISABLED_LEVELS[button], levelOffset, levelOffset, levelSize, levelSize, 0.0f, 0.0f, 1.0f, 1.0f);
            int cost = container.enchantLevels[button];
            if (cost > 0) {
                String costText = String.valueOf(cost);
                int nameWidth = (sd ? 58 : 86) - fontRenderer.getStringWidth(costText);
                String name = galactic.trimStringToWidth(EnchantmentNameParts.getInstance().generateNewRandomName(galactic, nameWidth), nameWidth);
                int costColor;
                if ((lapis < button + 1 || mc.player.experienceLevel < cost) && !creative || container.enchantClue[button] == -1) {
                    galactic.drawString(name, sd ? 16 : 24, sd ? 2 : 3, INVALID_ENCHANTMENT_TEXT);
                    costColor = INSUFFICIENT_EXPERIENCE_TEXT;
                } else {
                    boolean hovered = legacy$isOverButton(button, mouseX, mouseY, sd);
                    GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
                    LegacyRenderUtil.blit(hovered ? sd ? SMALL_BUTTON_SELECTED : BUTTON_SELECTED : sd ? SMALL_BUTTON_ACTIVE : BUTTON_ACTIVE, 0.0f, 0.0f, buttonWidth, buttonHeight, 0.0f, 0.0f, 1.0f, 1.0f);
                    LegacyRenderUtil.blit(ENABLED_LEVELS[button], levelOffset, levelOffset, levelSize, levelSize, 0.0f, 0.0f, 1.0f, 1.0f);
                    galactic.drawString(name, sd ? 16 : 24, sd ? 2 : 3, hovered ? HIGHLIGHTED_ENCHANTMENT_TEXT : ENCHANTMENT_TEXT);
                    costColor = EXPERIENCE_TEXT;
                }
                fontRenderer.drawStringWithShadow(costText, buttonWidth - fontRenderer.getStringWidth(costText) - (sd ? 2 : 0), sd ? 8 : 12, costColor);
            }
            GlStateManager.popMatrix();
        }
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
    }

    @Inject(method = "drawGuiContainerForegroundLayer", at = @At("HEAD"), cancellable = true)
    private void legacy$drawLabels(int mouseX, int mouseY, CallbackInfo ci) {
        ci.cancel();
        boolean sd = LegacyOptions.getUIMode().isSD();
        int labelX = sd ? 7 : 14;
        fontRenderer.drawString(nameable.getDisplayName().getUnformattedText(), labelX, sd ? 5 : 10, LegacyRenderUtil.GRAY_TEXT);
        fontRenderer.drawString(I18n.format("container.inventory"), labelX, sd ? 67 : 104, LegacyRenderUtil.GRAY_TEXT);
    }

    @Inject(method = "drawScreen", at = @At("HEAD"), cancellable = true)
    private void legacy$drawScreen(int mouseX, int mouseY, float partialTicks, CallbackInfo ci) {
        ci.cancel();
        drawDefaultBackground();
        super.drawScreen(mouseX, mouseY, mc.getTickLength());
        renderHoveredToolTip(mouseX, mouseY);
        boolean sd = LegacyOptions.getUIMode().isSD();
        boolean creative = mc.player.capabilities.isCreativeMode;
        int lapis = container.getLapisAmount();
        for (int button = 0; button < 3; button++) {
            int cost = container.enchantLevels[button];
            if (cost <= 0 || !legacy$isOverButton(button, mouseX, mouseY, sd)) continue;
            Enchantment enchantment = Enchantment.getEnchantmentByID(container.enchantClue[button]);
            int required = button + 1;
            List<String> lines = Lists.newArrayList();
            lines.add(TextFormatting.WHITE + I18n.format("container.enchant.clue", enchantment == null ? "" : enchantment.getTranslatedName(container.worldClue[button])));
            if (enchantment == null) {
                Collections.addAll(lines, "", TextFormatting.RED + I18n.format("forge.container.enchant.limitedEnchantability"));
            } else if (!creative) {
                lines.add("");
                if (mc.player.experienceLevel < cost) {
                    lines.add(TextFormatting.RED + I18n.format("container.enchant.level.requirement", cost));
                } else {
                    lines.add((lapis >= required ? TextFormatting.GRAY : TextFormatting.RED) + I18n.format(required == 1 ? "container.enchant.lapis.one" : "container.enchant.lapis.many", required));
                    lines.add(TextFormatting.GRAY + I18n.format(required == 1 ? "container.enchant.level.one" : "container.enchant.level.many", required));
                }
            }
            drawHoveringText(lines, mouseX, mouseY);
            break;
        }
    }
}
