package wily.legacy.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.ResourceLocation;
import wily.legacy.client.LegacyRenderUtil;

public class LegacyBookPageButton extends GuiButton {
    private static final ResourceLocation BOOK = new ResourceLocation("textures/gui/book.png");
    private final boolean forward;
    private final float scale;
    private long lastPressTime;

    public LegacyBookPageButton(int id, int x, int y, boolean forward, float scale) {
        super(id, x, y, 23, 13, "");
        this.forward = forward;
        this.scale = scale;
    }

    public boolean isOver(int mouseX, int mouseY) {
        return enabled && visible && mouseX >= x && mouseY >= y && mouseX < x + width * scale && mouseY < y + height * scale;
    }

    public void press() {
        lastPressTime = Minecraft.getSystemTime();
    }

    @Override
    public boolean mousePressed(Minecraft mc, int mouseX, int mouseY) {
        return isOver(mouseX, mouseY);
    }

    @Override
    public void drawButton(Minecraft mc, int mouseX, int mouseY, float partialTicks) {
        if (!visible) return;
        hovered = Minecraft.getSystemTime() - lastPressTime <= 300 || isOver(mouseX, mouseY);
        float u = hovered ? 23 : 0;
        float v = forward ? 192 : 205;
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        LegacyRenderUtil.blit(BOOK, x, y, width * scale, height * scale, u / 256f, v / 256f, (u + 23) / 256f, (v + 13) / 256f);
    }
}
