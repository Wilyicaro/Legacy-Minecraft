package wily.legacy.client;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.item.ItemStack;

public class LegacyTip {
    private final Minecraft minecraft = Minecraft.getMinecraft();
    private final GuiScreen screen = minecraft.currentScreen;
    private final String title;
    private final List<String> lines;
    private final ItemStack stack;
    private final boolean sd = LegacyOptions.getUIMode().isSD();
    private final int width = sd ? 136 : 250;
    private final int lineHeight = sd ? 9 : 12;
    private final long createdTime = Minecraft.getSystemTime();
    private final long duration;

    public LegacyTip(String title, String text, ItemStack stack) {
        this.title = title;
        this.stack = stack;
        text = text.replace("\\n", "\n");
        lines = minecraft.fontRenderer.listFormattedStringToWidth(text, width - (sd ? 10 : 26));
        duration = text.length() * 80L;
    }

    public int getWidth() {
        return width;
    }

    private int getTextY() {
        return title == null ? sd ? 5 : 13 : sd ? 13 : 25;
    }

    public int getHeight() {
        return getTextY() + lines.size() * lineHeight + (stack.isEmpty() ? 0 : 32) + (sd ? 9 : 13);
    }

    public boolean isExpired(GuiScreen currentScreen) {
        return currentScreen != screen || Minecraft.getSystemTime() - createdTime >= duration;
    }

    public void render(int x, int y) {
        FontRenderer font = minecraft.fontRenderer;
        int margin = sd ? 5 : 13;
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 400.0f);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.disableLighting();
        GlStateManager.disableDepth();
        GlStateManager.enableBlend();
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        LegacyRenderUtil.renderPointerPanel(0, 0, width, getHeight());
        if (title != null) font.drawStringWithShadow(title, margin, margin, 0xFFFFFF);
        int textY = getTextY();
        for (int i = 0; i < lines.size(); i++) font.drawString(lines.get(i), margin, textY + i * lineHeight, 0xFFFFFF);
        if (!stack.isEmpty()) {
            GlStateManager.pushMatrix();
            GlStateManager.translate((width - 32) / 2.0f, textY + lines.size() * lineHeight, 0.0f);
            GlStateManager.scale(2.0f, 2.0f, 1.0f);
            RenderHelper.enableGUIStandardItemLighting();
            GlStateManager.enableRescaleNormal();
            GlStateManager.enableDepth();
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240.0f, 240.0f);
            minecraft.getRenderItem().renderItemAndEffectIntoGUI(stack, 0, 0);
            RenderHelper.disableStandardItemLighting();
            GlStateManager.disableDepth();
            GlStateManager.popMatrix();
        }
        GlStateManager.popMatrix();
    }
}
