package wily.legacy.client;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

public class LegacyTip {
    private static final ResourceLocation ICON_HOLDER = new ResourceLocation("legacy", "textures/gui/container/icon_holder.png");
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
            int holderX = (width - 32) / 2;
            int holderY = textY + lines.size() * lineHeight;
            LegacyRenderUtil.blit(ICON_HOLDER, holderX, holderY, 32, 32);
            GlStateManager.pushMatrix();
            GlStateManager.translate(holderX + 32 / 18.0f, holderY + 32 / 18.0f, 0.0f);
            GlStateManager.scale(32 / 18.0f, 32 / 18.0f, 1.0f);
            RenderHelper.enableGUIStandardItemLighting();
            GlStateManager.enableRescaleNormal();
            GlStateManager.enableDepth();
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240.0f, 240.0f);
            LegacyRenderUtil.renderSlotItem(minecraft.getRenderItem(), minecraft.player, stack, 0, 0);
            RenderHelper.disableStandardItemLighting();
            GlStateManager.disableRescaleNormal();
            GlStateManager.disableDepth();
            GlStateManager.popMatrix();
        }
        GlStateManager.popMatrix();
    }
}
