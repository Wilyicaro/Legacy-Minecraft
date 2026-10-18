package wily.legacy.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.GlStateManager;
import wily.legacy.client.LegacyOptions;
import wily.legacy.client.LegacyRenderUtil;

public abstract class LegacyListButton extends LegacyWidget {
    public boolean selected;

    protected LegacyListButton(String message) {
        super(30, message);
    }

    public int getIconSize() {
        return LegacyOptions.getUIMode().isSD() ? 11 : 20;
    }

    public int getMessageOffset() {
        return LegacyOptions.getUIMode().isSD() ? 22 : 35;
    }

    public int getIconPos() {
        return (height - getIconSize()) / 2;
    }

    public boolean isHighlighted() {
        return enabled && (hovered || selected);
    }

    public boolean isMouseOverIcon(int mouseX, int mouseY) {
        int iconX = x + getIconPos();
        int iconY = y + getIconPos();
        int size = getIconSize();
        return mouseX >= iconX && mouseY >= iconY && mouseX < iconX + size && mouseY < iconY + size;
    }

    public abstract void onClick(int mouseX, int mouseY);

    public abstract void onPress();

    @Override
    public void drawButton(Minecraft minecraft, int mouseX, int mouseY, float delta) {
        if (!visible) return;
        updateHovered(mouseX, mouseY);
        LegacyRenderUtil.renderButton(x, y, width, height, isHighlighted(), 1.0f);
        renderMessage(minecraft.fontRenderer, isHighlighted() ? 0xFFFF00 : 0xFFFFFF);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        int iconPos = getIconPos();
        renderIcon(minecraft, x + iconPos, y + iconPos, getIconSize());
        if (minecraft.gameSettings.touchscreen || hovered) renderIconHighlight(minecraft, mouseX, mouseY, x + iconPos, y + iconPos, getIconSize());
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
    }

    protected void renderMessage(FontRenderer font, int color) {
        LegacyRenderUtil.renderScrollingString(font, displayString, x + getMessageOffset(), y, x + width - 2, y + height, color, true);
    }

    protected void renderIcon(Minecraft minecraft, int iconX, int iconY, int size) {
    }

    protected void renderIconHighlight(Minecraft minecraft, int mouseX, int mouseY, int iconX, int iconY, int size) {
        drawRect(iconX, iconY, iconX + size, iconY + size, 0xA0909090);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
    }

    @Override
    public boolean mousePressed(Minecraft minecraft, int mouseX, int mouseY) {
        return enabled && visible && mouseX >= x && mouseY >= y && mouseX < x + width && mouseY < y + height;
    }
}
