package wily.legacy.client.screen;

import wily.legacy.client.LegacyRenderUtil;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import org.lwjgl.input.Keyboard;

public abstract class LegacyMenuScreen extends GuiScreen {
    protected final GuiScreen parent;
    private final List<Supplier<GuiScreen>> actions = new ArrayList<>();

    protected LegacyMenuScreen(GuiScreen parent) {
        this.parent = parent;
    }

    protected abstract void addMenuButtons();

    protected void addMenuButton(String key, Supplier<GuiScreen> screen) {
        int id = actions.size();
        GuiButton button = LegacyRenderUtil.createMenuButton(id, width, LegacyRenderUtil.getMenuTop(height) + id * LegacyRenderUtil.getMenuButtonPitch(), I18n.format(key));
        button.enabled = screen != null;
        buttonList.add(button);
        actions.add(screen);
    }

    @Override
    public void initGui() {
        actions.clear();
        addMenuButtons();
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        mc.displayGuiScreen(actions.get(button.id).get());
    }

    @Override
    protected void keyTyped(char character, int keyCode) {
        if (keyCode == Keyboard.KEY_ESCAPE) mc.displayGuiScreen(parent);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float delta) {
        LegacyRenderUtil.renderDefaultBackground(this);
        super.drawScreen(mouseX, mouseY, delta);
    }
}
