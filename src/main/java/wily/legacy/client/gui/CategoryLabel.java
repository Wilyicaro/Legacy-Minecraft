package wily.legacy.client.gui;

import net.minecraft.client.Minecraft;
import wily.legacy.client.LegacyOptions;
import wily.legacy.client.LegacyRenderUtil;

public class CategoryLabel extends LegacyWidget {
    public CategoryLabel(String message) {
        super(LegacyOptions.getUIMode().isSD() ? 9 : 13, message);
        enabled = false;
    }

    @Override
    public void drawButton(Minecraft minecraft, int mouseX, int mouseY, float delta) {
        if (!visible) return;
        minecraft.fontRenderer.drawString(displayString, x + 1, y + height - 9, LegacyRenderUtil.GRAY_TEXT);
    }

    @Override
    public boolean mousePressed(Minecraft minecraft, int mouseX, int mouseY) {
        return false;
    }
}
