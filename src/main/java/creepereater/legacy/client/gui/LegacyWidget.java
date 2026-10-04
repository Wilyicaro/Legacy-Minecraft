package creepereater.legacy.client.gui;

import java.util.function.BooleanSupplier;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.render.platform.GlStateManager;

public abstract class LegacyWidget extends ButtonWidget {
    private BooleanSupplier enabled = () -> true;

    protected LegacyWidget(int height, String message) {
        super(0, 0, 0, 200, height, message);
    }

    public int getHeight() {
        return height;
    }

    public LegacyWidget enabledWhen(BooleanSupplier enabled) {
        this.enabled = enabled;
        return this;
    }

    protected void updateHovered(int mouseX, int mouseY) {
        active = enabled.getAsBoolean();
        hovered = active && mouseX >= x && mouseY >= y && mouseX < x + width && mouseY < y + height;
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(770, 771);
        GlStateManager.color4f(1.0f, 1.0f, 1.0f, active ? 1.0f : 0.5f);
    }
}
