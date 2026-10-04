package creepereater.legacy.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiElement;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.render.platform.GlStateManager;
import net.minecraft.resource.Identifier;

public final class LegacyRenderUtil {
    public static final Identifier PANORAMA_DAY = new Identifier("legacy", "textures/gui/title/panorama_day.png");
    public static final Identifier LOGO = new Identifier("textures/gui/title/minecraft.png");
    public static final Identifier EDITION = new Identifier("textures/gui/title/edition.png");
    public static final Identifier PANEL = new Identifier("legacy", "textures/gui/tiles/panel.png");
    public static final Identifier BUTTON = new Identifier("legacy", "textures/gui/widget/button.png");
    public static final Identifier BUTTON_HIGHLIGHTED = new Identifier("legacy", "textures/gui/widget/button_highlighted.png");

    private LegacyRenderUtil() {
    }

    public static int getStandardHeight() {
        return Math.round(Minecraft.getInstance().height / 180f) * 180;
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

    public static ButtonWidget createMenuButton(int id, int screenWidth, int y, String label) {
        boolean sd = isSD();
        int width = sd ? 135 : 225;
        return new ButtonWidget(id, sd ? (screenWidth - width) / 2 : screenWidth / 2 - 112, y, width, sd ? 18 : 20, label);
    }

    public static void renderLogo(int screenWidth) {
        float scale = getLogoScale();
        int x = screenWidth / 2 - 137;
        GlStateManager.pushMatrix();
        if (scale != 1.0f) {
            GlStateManager.translatef(screenWidth / 2.0f, 5.0f, 0.0f);
            GlStateManager.scalef(scale, scale, 1.0f);
            GlStateManager.translatef(-screenWidth / 2.0f, -30.0f, 0.0f);
        }
        GlStateManager.enableAlphaTest();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(770, 771);
        GlStateManager.color4f(1.0f, 1.0f, 1.0f, 1.0f);
        Minecraft.getInstance().getTextureManager().bind(LOGO);
        GuiElement.drawTexture(x, 30, 0.0f, 0.0f, 155, 44, 256.0f, 256.0f);
        GuiElement.drawTexture(x + 155, 30, 0.0f, 45.0f, 155, 44, 256.0f, 256.0f);
        Minecraft.getInstance().getTextureManager().bind(EDITION);
        GuiElement.drawTexture(x + 88, 67, 0.0f, 0.0f, 98, 14, 128.0f, 16.0f);
        GlStateManager.popMatrix();
    }

    public static void renderLegacyPanorama(int width, int height) {
        float textureWidth = height * 820 / 144.0f;
        float offset = (float) (Minecraft.getTime() * height / 360.0 / 66.32 % textureWidth);
        Minecraft.getInstance().getTextureManager().bind(PANORAMA_DAY);
        GlStateManager.color4f(1.0f, 1.0f, 1.0f, 1.0f);
        GuiElement.drawTexture(0, 0, offset, 1.0f, width, height + 2, textureWidth, height + 2);
    }

    public static void renderDefaultBackground(Screen screen) {
        if (Minecraft.getInstance().world == null) renderLegacyPanorama(screen.width, screen.height);
        else screen.renderBackground();
        renderLogo(screen.width);
    }

    public static void renderButton(int x, int y, int width, int height, boolean highlighted, float alpha) {
        GlStateManager.color4f(1.0f, 1.0f, 1.0f, alpha);
        blitNineSlice(highlighted ? BUTTON_HIGHLIGHTED : BUTTON, x, y, width, height, 200, 20, 3, 3, 3, 3, 1);
        GlStateManager.color4f(1.0f, 1.0f, 1.0f, 1.0f);
    }

    public static void blit(Identifier texture, int x, int y, int width, int height) {
        Minecraft.getInstance().getTextureManager().bind(texture);
        GuiElement.drawTexture(x, y, 0.0f, 0.0f, width, height, width, height);
    }

    public static void blitNineSlice(Identifier texture, int x, int y, int width, int height, int textureWidth, int textureHeight, int left, int top, int right, int bottom, int textureScale) {
        Minecraft.getInstance().getTextureManager().bind(texture);
        int[] sourceX = {0, left * textureScale, textureWidth - right * textureScale, textureWidth};
        int[] sourceY = {0, top * textureScale, textureHeight - bottom * textureScale, textureHeight};
        int[] targetX = {0, left, width - right, width};
        int[] targetY = {0, top, height - bottom, height};
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 3; column++) {
                GuiElement.drawTexture(x + targetX[column], y + targetY[row], sourceX[column], sourceY[row],
                    sourceX[column + 1] - sourceX[column], sourceY[row + 1] - sourceY[row],
                    targetX[column + 1] - targetX[column], targetY[row + 1] - targetY[row], textureWidth, textureHeight);
            }
        }
    }
}