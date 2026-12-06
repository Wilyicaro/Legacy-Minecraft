package wily.legacy.client;

import net.minecraft.block.BlockFenceGate;
import net.minecraft.block.BlockTrapDoor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderItem;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBanner;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemBow;
import net.minecraft.item.ItemCarrotOnAStick;
import net.minecraft.item.ItemFishingRod;
import net.minecraft.item.ItemHoe;
import net.minecraft.item.ItemShears;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraft.item.ItemTool;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.potion.PotionType;
import net.minecraft.potion.PotionUtils;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

import java.util.List;

public final class LegacyRenderUtil {
    public static final ResourceLocation PANORAMA_DAY = new ResourceLocation("legacy", "textures/gui/title/panorama_day.png");
    public static final ResourceLocation LOGO = new ResourceLocation("textures/gui/title/minecraft.png");
    public static final ResourceLocation EDITION = new ResourceLocation("textures/gui/title/edition.png");
    public static final ResourceLocation PANEL = new ResourceLocation("legacy", "textures/gui/tiles/panel.png");
    public static final ResourceLocation BUTTON = new ResourceLocation("legacy", "textures/gui/widget/button.png");
    public static final ResourceLocation BUTTON_HIGHLIGHTED = new ResourceLocation("legacy", "textures/gui/widget/button_highlighted.png");
    public static final ResourceLocation SMALL_PANEL = new ResourceLocation("legacy", "textures/gui/tiles/small_panel.png");
    public static final ResourceLocation SAVE_CHEST = new ResourceLocation("legacy", "textures/gui/hud/save_chest.png");
    public static final ResourceLocation SAVE_ARROW = new ResourceLocation("legacy", "textures/gui/hud/save_arrow.png");
    public static final ResourceLocation POINTER = new ResourceLocation("legacy", "textures/gui/container/pointer.png");
    public static final ResourceLocation SMALL_POINTER = new ResourceLocation("legacy", "textures/gui/container/small_pointer.png");
    public static final ResourceLocation POINTER_PANEL = new ResourceLocation("legacy", "textures/gui/tiles/pointer_panel.png");
    public static final ResourceLocation PANEL_RECESS = new ResourceLocation("legacy", "textures/gui/tiles/panel_recess.png");
    public static final ResourceLocation SQUARE_RECESSED_PANEL = new ResourceLocation("legacy", "textures/gui/tiles/square_recessed_panel.png");
    public static final ResourceLocation SCROLL_UP = new ResourceLocation("legacy", "textures/gui/widget/scroll_up.png");
    public static final ResourceLocation SCROLL_DOWN = new ResourceLocation("legacy", "textures/gui/widget/scroll_down.png");
    public static final ResourceLocation LOADING_BLOCK = new ResourceLocation("legacy", "textures/gui/widget/loading_block.png");
    public static final int GRAY_TEXT = 0x323232;

    private LegacyRenderUtil() {
    }

    public static int getStandardHeight() {
        return Math.round(Minecraft.getMinecraft().displayHeight / 180f) * 180;
    }

	public static float getTextScale() {
		return LegacyOptions.legacyItemTooltipScaling && LegacyOptions.getUIMode().isFHD() ? 2 / 3f : 1.0f;
	}

    public static void renderPanel(int x, int y, int width, int height, boolean thin) {
        if (thin) blitNineSlice(PANEL, x, y, width, height, 48, 48, 8, 8, 8, 8, 2.0f);
        else blitNineSlice(SMALL_PANEL, x, y, width, height, 159, 159, 16, 16, 16, 16, 159.0f / 48.0f);
    }

    public static void renderPanelRecess(int x, int y, int width, int height, boolean square) {
        if (square) blitNineSlice(SQUARE_RECESSED_PANEL, x, y, width, height, 66, 66, 8, 8, 8, 8, 2.75f);
        else blitNineSlice(PANEL_RECESS, x, y, width, height, 48, 48, 8, 8, 8, 8, 2.0f);
    }

    public static void renderPointerPanel(int x, int y, int width, int height) {
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        blitNineSlice(POINTER_PANEL, x, y, width, height, 24, 24, 4, 4, 4, 4, 2.0f);
    }

    public static void renderScrollArrows(int listX, int listY, int listWidth, int listHeight, boolean up, boolean down) {
        GlStateManager.enableBlend();
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        if (up) blit(SCROLL_UP, listX + listWidth - 29, listY + listHeight - 8, 13, 7);
        if (down) blit(SCROLL_DOWN, listX + listWidth - 13, listY + listHeight - 8, 13, 7);
    }

    public static int getAutoGuiScale() {
        return Math.max(1, Math.round(getStandardHeight() / (LegacyOptions.getUIMode().isSD() ? 240.0f : 360.0f)));
    }

    public static float getLogoScale() {
        return LegacyOptions.getUIMode().isSD() ? 321 / 571f : 1.0f;
    }

    public static int getMenuTop(int screenHeight) {
        return LegacyOptions.getUIMode().isSD() ? 55 : screenHeight / 3 + 5;
    }

    public static int getMenuButtonPitch() {
        return LegacyOptions.getUIMode().isSD() ? 22 : 25;
    }

    public static GuiButton createMenuButton(int id, int screenWidth, int y, String label) {
        boolean sd = LegacyOptions.getUIMode().isSD();
        int width = sd ? 135 : 225;
        return new GuiButton(id, sd ? (screenWidth - width) / 2 : screenWidth / 2 - 112, y, width, sd ? 18 : 20, label);
    }

    public static void renderLogo(int screenWidth) {
        float scale = getLogoScale();
        int x = screenWidth / 2 - 137;
        GlStateManager.pushMatrix();
        if (scale != 1.0f) {
            GlStateManager.translate(screenWidth / 2.0f, 5.0f, 0.0f);
            GlStateManager.scale(scale, scale, 1.0f);
            GlStateManager.translate(-screenWidth / 2.0f, -30.0f, 0.0f);
        }
        GlStateManager.enableAlpha();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(770, 771);
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        Minecraft.getMinecraft().getTextureManager().bindTexture(LOGO);
        Gui.drawModalRectWithCustomSizedTexture(x, 30, 0.0f, 0.0f, 155, 44, 256.0f, 256.0f);
        Gui.drawModalRectWithCustomSizedTexture(x + 155, 30, 0.0f, 45.0f, 155, 44, 256.0f, 256.0f);
        Minecraft.getMinecraft().getTextureManager().bindTexture(EDITION);
        Gui.drawModalRectWithCustomSizedTexture(x + 88, 67, 0.0f, 0.0f, 98, 14, 128.0f, 16.0f);
        GlStateManager.popMatrix();
    }

    public static void renderLegacyPanorama(int width, int height) {
        float textureWidth = height * 820 / 144.0f;
        float offset = (float) (Minecraft.getSystemTime() * height / 360.0 / 66.32 % textureWidth);
        Minecraft.getMinecraft().getTextureManager().bindTexture(PANORAMA_DAY);
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        Gui.drawModalRectWithCustomSizedTexture(0, 0, offset, 1.0f, width, height + 2, textureWidth, height + 2);
    }

    public static void renderDefaultBackground(GuiScreen screen) {
        renderDefaultBackground(screen, true);
    }

    public static void renderDefaultBackground(GuiScreen screen, boolean logo) {
        if (Minecraft.getMinecraft().world == null) renderLegacyPanorama(screen.width, screen.height);
        else screen.drawDefaultBackground();
        if (logo) renderLogo(screen.width);
    }

    public static void renderScrollingString(FontRenderer font, String text, int minX, int minY, int maxX, int maxY, int color, boolean shadow) {
        int textWidth = font.getStringWidth(text);
        int y = (minY + maxY - font.FONT_HEIGHT) / 2 + 1;
        int available = maxX - minX;
        if (textWidth <= available) {
            font.drawString(text, minX, y, color, shadow);
            return;
        }
        int overflow = textWidth - available;
        double seconds = Minecraft.getSystemTime() / 1000.0;
        double period = Math.max(overflow * 0.5, 3.0);
        double progress = Math.sin(Math.PI / 2.0 * Math.cos(Math.PI * 2.0 * seconds / period)) / 2.0 + 0.5;
        enableScissor(minX, minY, maxX, maxY);
        font.drawString(text, minX - (int) (progress * overflow), y, color, shadow);
        disableScissor();
    }

    public static void enableScissor(int minX, int minY, int maxX, int maxY) {
        Minecraft minecraft = Minecraft.getMinecraft();
        int scale = new ScaledResolution(minecraft).getScaleFactor();
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor(minX * scale, minecraft.displayHeight - maxY * scale, Math.max(0, (maxX - minX) * scale), Math.max(0, (maxY - minY) * scale));
    }

    public static void disableScissor() {
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
    }

    public static void drawOutlinedString(FontRenderer font, String text, float outline) {
        drawOutlinedString(font, text, 0.0f, 0.0f, 0xFFFFFFFF, 0xFF000000, outline);
    }

    public static void drawOutlinedString(FontRenderer font, String text, float textX, float textY, int color, int outlineColor, float outline) {
        for (int x = -1; x <= 1; x++) {
            for (int y = -1; y <= 1; y++) {
                if (x != 0 || y != 0) font.drawString(text, textX + x * outline, textY + y * outline, outlineColor, false);
            }
        }
        font.drawString(text, textX, textY, color, false);
    }

    public static void drawAutoSavingIcon(int x, int y) {
        GlStateManager.enableBlend();
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        Minecraft.getMinecraft().getTextureManager().bindTexture(SAVE_CHEST);
        Gui.drawModalRectWithCustomSizedTexture(x, y, 0.0f, 0.0f, 24, 24, 24.0f, 24.0f);
        float bounce = Minecraft.getSystemTime() % 550L / 50.0f;
        GlStateManager.pushMatrix();
        float scale = new ScaledResolution(Minecraft.getMinecraft()).getScaleFactor();
        GlStateManager.translate(Math.round((x + 5.5f) * scale) / scale, Math.round((y - 8.0f - (bounce > 5.0f ? 10.0f - bounce : bounce)) * scale) / scale, 0.0f);
        blit(SAVE_ARROW, 0, 0, 13, 16);
        GlStateManager.popMatrix();
    }

    public static void drawGenericLoading(int x, int y, int blockSize, int blockDistance) {
        int step = blockSize + blockDistance;
        float time = Minecraft.getSystemTime() % 4000L / 4.0f;
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        Minecraft.getMinecraft().getTextureManager().bindTexture(LOADING_BLOCK);
        for (int i = 0; i < 8; i++) {
            int start = (i + 1) * 100;
            int end = (i + 3) * 100;
            float alpha = time >= start - 100 ? (time <= start ? time / start : (end - time) / 200.0f) : 0.0f;
            if (alpha <= 0.0f) continue;
            GlStateManager.color(1.0f, 1.0f, 1.0f, alpha);
            int column = i <= 2 ? i : i >= 4 ? i == 7 ? 0 : 6 - i : 2;
            int row = i <= 2 ? 0 : i == 3 || i == 7 ? 1 : 2;
            Gui.drawScaledCustomSizeModalRect(x + column * step, y + row * step, 0.0f, 0.0f, 21, 21, blockSize, blockSize, 21.0f, 21.0f);
        }
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
    }

    public static void renderSlotItem(RenderItem renderer, EntityLivingBase entity, ItemStack stack, int x, int y) {
        if (!usesSlotPadding(stack)) {
            renderer.renderItemAndEffectIntoGUI(entity, stack, x, y);
            return;
        }
        boolean trapdoor = stack.getItem() instanceof ItemBlock && ((ItemBlock) stack.getItem()).getBlock() instanceof BlockTrapDoor;
        GlStateManager.pushMatrix();
        GlStateManager.translate(x + 1.0f, y + (trapdoor ? -1.0f : 1.0f), 0.0f);
        GlStateManager.scale(14.0f / 16.0f, 14.0f / 16.0f, 1.0f);
        renderer.renderItemAndEffectIntoGUI(entity, stack, 0, 0);
        GlStateManager.popMatrix();
    }

    public static boolean usesSlotPadding(ItemStack stack) {
        Item item = stack.getItem();
        if (item instanceof ItemTool || item instanceof ItemHoe || item instanceof ItemSword || item instanceof ItemShears || item instanceof ItemBow || item instanceof ItemFishingRod || item instanceof ItemCarrotOnAStick || item instanceof ItemBanner) return false;
        return !(item instanceof ItemBlock && ((ItemBlock) item).getBlock() instanceof BlockFenceGate);
    }

    public static void renderButton(int x, int y, int width, int height, boolean highlighted, float alpha) {
        GlStateManager.color(1.0f, 1.0f, 1.0f, alpha);
        blitNineSlice(highlighted ? BUTTON_HIGHLIGHTED : BUTTON, x, y, width, height, 200, 20, 3, 3, 3, 3, 1);
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
    }

    public static void blit(ResourceLocation texture, int x, int y, int width, int height) {
        Minecraft.getMinecraft().getTextureManager().bindTexture(texture);
        Gui.drawModalRectWithCustomSizedTexture(x, y, 0.0f, 0.0f, width, height, width, height);
    }

    public static void renderControllerPointer(float x, float y) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 500.0f);
        GlStateManager.disableDepth();
        GlStateManager.disableLighting();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(770, 771);
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        blit(LegacyOptions.getUIMode().isFHD() ? POINTER : SMALL_POINTER, -8.0f, -8.0f, 16.0f, 16.0f, 0.0f, 0.0f, 1.0f, 1.0f);
        GlStateManager.enableDepth();
        GlStateManager.popMatrix();
    }

    public static void blit(ResourceLocation texture, float x, float y, float width, float height, float u0, float v0, float u1, float v1) {
        Minecraft.getMinecraft().getTextureManager().bindTexture(texture);
        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        buffer.begin(7, DefaultVertexFormats.POSITION_TEX);
        buffer.pos(x, y + height, 0.0).tex(u0, v1).endVertex();
        buffer.pos(x + width, y + height, 0.0).tex(u1, v1).endVertex();
        buffer.pos(x + width, y, 0.0).tex(u1, v0).endVertex();
        buffer.pos(x, y, 0.0).tex(u0, v0).endVertex();
        tessellator.draw();
    }

    public static void blitNineSlice(ResourceLocation texture, int x, int y, int width, int height, int textureWidth, int textureHeight, int left, int top, int right, int bottom, float textureScale) {
        Minecraft.getMinecraft().getTextureManager().bindTexture(texture);
        left = Math.min(left, width / 2);
        right = Math.min(right, width / 2);
        top = Math.min(top, height / 2);
        bottom = Math.min(bottom, height / 2);
        int[] sourceX = {0, Math.round(left * textureScale), textureWidth - Math.round(right * textureScale), textureWidth};
        int[] sourceY = {0, Math.round(top * textureScale), textureHeight - Math.round(bottom * textureScale), textureHeight};
        int[] targetX = {0, left, width - right, width};
        int[] targetY = {0, top, height - bottom, height};
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 3; column++) {
                Gui.drawScaledCustomSizeModalRect(x + targetX[column], y + targetY[row], sourceX[column], sourceY[row],
                    sourceX[column + 1] - sourceX[column], sourceY[row + 1] - sourceY[row],
                    targetX[column + 1] - targetX[column], targetY[row + 1] - targetY[row], textureWidth, textureHeight);
            }
        }
    }

	public static void renderPotionLevel(int i, int j, ItemStack itemStack) {
		if (!LegacyOptions.legacyPotionsBar) return;
		int potionLevel = Math.min(getPotionLevel(itemStack), 4);
		if (potionLevel > 0) {
			GlStateManager.disableLighting();
			GlStateManager.disableDepth();
			GlStateManager.disableTexture2D();
			int x = i + 3;
			int y = j + 13;
			Gui.drawRect(x, y, x + 11, y + 2, -16777216);
			for (int k = 0; k < potionLevel; k++) {
				Gui.drawRect(x + k * 3, y, x + k * 3 + 2, y + 2, 0xFF00DDE5);
			}
			GlStateManager.enableTexture2D();
			GlStateManager.enableLighting();
			GlStateManager.enableDepth();
		}
	}

	public static int getPotionLevel(ItemStack stack) {
		PotionType potion = PotionUtils.getPotionFromItem(stack);
		List<PotionEffect> customEffects = PotionUtils.getEffectsFromStack(stack);
		if (potion.getRegistryName().getPath().equals("empty")) return customEffects.stream().mapToInt(PotionEffect::getAmplifier).max().orElse(-1) + 1;
		if (potion.getRegistryName().getPath().startsWith("strong_")) return 2;
		if (potion.getRegistryName().getPath().startsWith("long_")) return 3;
		if (!customEffects.isEmpty()) return customEffects.stream().mapToInt(PotionEffect::getAmplifier).max().orElse(0) + 1;
		return potion.getEffects().isEmpty() ? 0 : 1;
	}
}
