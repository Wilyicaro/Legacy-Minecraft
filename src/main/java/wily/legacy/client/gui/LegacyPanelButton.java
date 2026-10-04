package wily.legacy.client.gui;

import net.minecraft.client.Minecraft;
import wily.legacy.client.LegacyRenderUtil;

public class LegacyPanelButton extends LegacyWidget {
    private final Runnable action;

    public LegacyPanelButton(String message, Runnable action) {
        super(20, message);
        this.action = action;
    }

    @Override
    public void drawButton(Minecraft minecraft, int mouseX, int mouseY, float delta) {
        if (!visible) return;
        updateHovered(mouseX, mouseY);
        LegacyRenderUtil.renderButton(x, y, width, height, hovered, enabled ? 1.0f : 0.8f);
        drawCenteredString(minecraft.fontRenderer, displayString, x + width / 2, y + (height - 8) / 2, hovered ? 0xFFFF00 : enabled ? 0xFFFFFF : 0xA0A0A0);
    }

    @Override
    public boolean mousePressed(Minecraft minecraft, int mouseX, int mouseY) {
        if (!super.mousePressed(minecraft, mouseX, mouseY)) return false;
        action.run();
        return true;
    }
}
