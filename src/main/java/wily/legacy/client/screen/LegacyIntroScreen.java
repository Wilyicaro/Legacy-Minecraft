package wily.legacy.client.screen;

import net.minecraft.client.gui.GuiScreen;
import org.lwjgl.input.Keyboard;
import wily.legacy.client.LegacyIntro;

public class LegacyIntroScreen extends GuiScreen {
    private final GuiScreen next;

    public LegacyIntroScreen(GuiScreen next) {
        this.next = next;
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) {
        if (keyCode == Keyboard.KEY_RETURN || keyCode == Keyboard.KEY_NUMPADENTER || keyCode == Keyboard.KEY_ESCAPE || keyCode == Keyboard.KEY_SPACE) LegacyIntro.skip();
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) {
        if (mouseButton == 0) LegacyIntro.skip();
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        LegacyIntro.render(width, height);
        if (!LegacyIntro.isFinished()) return;
        LegacyIntro.release();
        mc.displayGuiScreen(next);
    }
}
