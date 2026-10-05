package wily.legacy.client;

import net.minecraft.block.BlockFenceGate;
import net.minecraft.block.BlockTrapDoor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderItem;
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
import net.minecraft.util.ResourceLocation;

public final class LegacyRenderUtil {
    public static final ResourceLocation PANORAMA_DAY = new ResourceLocation("legacy", "textures/gui/title/panorama_day.png");
    public static final ResourceLocation LOGO = new ResourceLocation("textures/gui/title/minecraft.png");
    public static final ResourceLocation EDITION = new ResourceLocation("textures/gui/title/edition.png");
    public static final ResourceLocation PANEL = new ResourceLocation("legacy", "textures/gui/tiles/panel.png");
    public static final ResourceLocation BUTTON = new ResourceLocation("legacy", "textures/gui/widget/button.png");
    public static final ResourceLocation BUTTON_HIGHLIGHTED = new ResourceLocation("legacy", "textures/gui/widget/button_highlighted.png");

    private LegacyRenderUtil() {
    }

    public static int getStandardHeight() {
        return Math.round(Minecraft.getMinecraft().displayHeight / 180f) * 180;
    }

    public static boolean isSD() {
        return getStandardHeight() <= 540;
    }

    public static int getAutoGuiScale() {
        return Math.max(1, Math.round(getStandardHeight() / (isSD() ? 240.0f : 360.0f)));
    }

    public static float getLogoScale() {
        return isSD() ? 321 / 571f : 1.0f;
    }

    public static int getMenuTop(int screenHeight) {
        return isSD() ? 55 : screenHeight / 3 + 5;
    }

    public static int getMenuButtonPitch() {
        return isSD() ? 22 : 25;
    }

    public static GuiButton createMenuButton(int id, int screenWidth, int y, String label) {
        boolean sd = isSD();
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
        if (Minecraft.getMinecraft().world == null) renderLegacyPanorama(screen.width, screen.height);
        else screen.drawDefaultBackground();
        renderLogo(screen.width);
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

    public static void blitNineSlice(ResourceLocation texture, int x, int y, int width, int height, int textureWidth, int textureHeight, int left, int top, int right, int bottom, float textureScale) {
        Minecraft.getMinecraft().getTextureManager().bindTexture(texture);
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
}