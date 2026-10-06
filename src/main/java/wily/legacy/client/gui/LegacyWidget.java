package wily.legacy.client.gui;

import java.util.function.BooleanSupplier;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.renderer.GlStateManager;

public abstract class LegacyWidget extends GuiButton {
    private BooleanSupplier enabledCondition = () -> true;

    protected LegacyWidget(int height, String message) {
        super(0, 0, 0, 200, height, message);
    }

    public int getHeight() {
        return height;
    }

    public void setHeight(int height) {
        this.height = height;
    }

    public LegacyWidget enabledWhen(BooleanSupplier condition) {
        this.enabledCondition = condition;
        return this;
    }

    protected void updateHovered(int mouseX, int mouseY) {
        enabled = enabledCondition.getAsBoolean();
        hovered = enabled && mouseX >= x && mouseY >= y && mouseX < x + width && mouseY < y + height;
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(770, 771);
        GlStateManager.color(1.0f, 1.0f, 1.0f, enabled ? 1.0f : 0.5f);
    }
}
