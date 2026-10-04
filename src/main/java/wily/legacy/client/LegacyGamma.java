package wily.legacy.client;

import java.nio.ByteBuffer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;

public final class LegacyGamma {
    private static int program = -1;
    private static int gammaUniform;
    private static int texture = -1;
    private static int textureWidth;
    private static int textureHeight;

    private LegacyGamma() {
    }

    public static void render() {
        if (program == -1) {
            program = LegacyShaders.createProgram("gamma");
            if (program != 0) gammaUniform = GL20.glGetUniformLocation(program, "gamma");
        }
        if (program == 0) return;
        Minecraft minecraft = Minecraft.getMinecraft();
        int width = minecraft.displayWidth;
        int height = minecraft.displayHeight;
        if (width <= 0 || height <= 0) return;
        if (texture == -1) texture = GlStateManager.generateTexture();
        GlStateManager.bindTexture(texture);
        if (width != textureWidth || height != textureHeight) {
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGB8, width, height, 0, GL11.GL_RGB, GL11.GL_UNSIGNED_BYTE, (ByteBuffer) null);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
            textureWidth = width;
            textureHeight = height;
        }
        GL11.glCopyTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, 0, 0, width, height);
        GlStateManager.disableDepth();
        GlStateManager.depthMask(false);
        GlStateManager.disableBlend();
        GlStateManager.disableAlpha();
        GlStateManager.enableTexture2D();
        GL20.glUseProgram(program);
        GL20.glUniform1f(gammaUniform, LegacyOptions.gamma * 1.5f + 0.5f);
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glVertex2f(-1.0f, -1.0f);
        GL11.glVertex2f(1.0f, -1.0f);
        GL11.glVertex2f(1.0f, 1.0f);
        GL11.glVertex2f(-1.0f, 1.0f);
        GL11.glEnd();
        GL20.glUseProgram(0);
        GlStateManager.depthMask(true);
        GlStateManager.enableDepth();
        GlStateManager.enableAlpha();
    }
}
