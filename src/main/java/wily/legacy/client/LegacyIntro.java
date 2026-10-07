package wily.legacy.client;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.IntBuffer;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.Display;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

public final class LegacyIntro {
    private static final String[] BRANDS = {"mojang", "kyubion", "4j"};
    private static final int[] TEXTURES = new int[BRANDS.length];
    private static final float BRAND_DURATION = 3000.0f;
    private static final float FADE = 0.1f;
    private static volatile long startTime = -1L;

    private LegacyIntro() {
    }

    private static float getTimer() {
        if (startTime < 0L) startTime = Minecraft.getSystemTime();
        return (Minecraft.getSystemTime() - startTime) / BRAND_DURATION;
    }

    public static boolean isFinished() {
        return LegacyOptions.skipIntro || startTime >= 0L && getTimer() >= BRANDS.length;
    }

    public static void skip() {
        startTime = Minecraft.getSystemTime() - (long) (BRAND_DURATION * BRANDS.length);
    }

    private static float getAlpha(float timer) {
        float last = (float) Math.ceil(timer) - timer;
        return last <= FADE ? last / FADE : last > 1.0f - FADE ? (1.0f - last) / FADE : 1.0f;
    }

    private static void bind(int texture, boolean stateManager) {
        if (stateManager) GlStateManager.bindTexture(texture);
        else GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
    }

    private static int getTexture(int index, boolean stateManager) {
        if (TEXTURES[index] != 0) return TEXTURES[index];
        int texture = stateManager ? GlStateManager.generateTexture() : GL11.glGenTextures();
        TEXTURES[index] = texture;
        bind(texture, stateManager);
        try (InputStream stream = LegacyIntro.class.getResourceAsStream("/assets/legacy/textures/gui/intro/" + BRANDS[index] + ".png")) {
            BufferedImage image = ImageIO.read(stream);
            int width = image.getWidth();
            int height = image.getHeight();
            IntBuffer pixels = BufferUtils.createIntBuffer(width * height);
            pixels.put(image.getRGB(0, 0, width, height, null, 0, width)).flip();
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA, width, height, 0, GL12.GL_BGRA, GL12.GL_UNSIGNED_INT_8_8_8_8_REV, pixels);
        } catch (IOException | RuntimeException exception) {
            skip();
        }
        return texture;
    }

    public static void renderSplash() {
        if (LegacyOptions.skipIntro) return;
        float timer = getTimer();
        if (timer >= BRANDS.length) return;
        int width = Display.getWidth();
        int height = Display.getHeight();
        int brandWidth = height * 320 / 180;
        int x = (width - brandWidth) / 2;
        GL11.glMatrixMode(GL11.GL_PROJECTION);
        GL11.glLoadIdentity();
        GL11.glOrtho(0.0, width, height, 0.0, -1.0, 1.0);
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
        GL11.glLoadIdentity();
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glColor4f(1.0f, 1.0f, 1.0f, 1.0f);
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glVertex2f(0, 0);
        GL11.glVertex2f(0, height);
        GL11.glVertex2f(width, height);
        GL11.glVertex2f(width, 0);
        GL11.glEnd();
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        bind(getTexture((int) timer, false), false);
        GL11.glColor4f(1.0f, 1.0f, 1.0f, getAlpha(timer));
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glTexCoord2f(0.0f, 0.0f);
        GL11.glVertex2f(x, 0);
        GL11.glTexCoord2f(0.0f, 1.0f);
        GL11.glVertex2f(x, height);
        GL11.glTexCoord2f(1.0f, 1.0f);
        GL11.glVertex2f(x + brandWidth, height);
        GL11.glTexCoord2f(1.0f, 0.0f);
        GL11.glVertex2f(x + brandWidth, 0);
        GL11.glEnd();
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glColor4f(1.0f, 1.0f, 1.0f, 1.0f);
    }

    public static void render(int width, int height) {
        float timer = getTimer();
        Gui.drawRect(0, 0, width, height, 0xFFFFFFFF);
        if (timer >= BRANDS.length) return;
        int brandWidth = height * 320 / 180;
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        bind(getTexture((int) timer, true), true);
        GlStateManager.color(1.0f, 1.0f, 1.0f, getAlpha(timer));
        Gui.drawModalRectWithCustomSizedTexture((width - brandWidth) / 2, 0, 0.0f, 0.0f, brandWidth, height, brandWidth, height);
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
    }

    public static void release() {
        for (int i = 0; i < TEXTURES.length; i++) {
            if (TEXTURES[i] != 0) GlStateManager.deleteTexture(TEXTURES[i]);
            TEXTURES[i] = 0;
        }
    }
}
