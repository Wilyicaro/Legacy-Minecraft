package creepereater.legacy.client.screen;

import creepereater.legacy.client.LegacyRenderUtil;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.resource.language.I18n;
import org.lwjgl.input.Keyboard;

public abstract class LegacyMenuScreen extends Screen {
    protected final Screen parent;
    private final List<Supplier<Screen>> actions = new ArrayList<>();

    protected LegacyMenuScreen(Screen parent) {
        this.parent = parent;
    }

    protected abstract void addMenuButtons();

    protected void addMenuButton(String key, Supplier<Screen> screen) {
        int id = actions.size();
        ButtonWidget button = LegacyRenderUtil.createMenuButton(id, width, LegacyRenderUtil.getMenuTop(height) + id * LegacyRenderUtil.getMenuButtonPitch(), I18n.translate(key));
        button.active = screen != null;
        buttons.add(button);
        actions.add(screen);
    }

    @Override
    public void init() {
        actions.clear();
        addMenuButtons();
    }

    @Override
    protected void buttonClicked(ButtonWidget button) {
        minecraft.openScreen(actions.get(button.id).get());
    }

    @Override
    protected void keyPressed(char character, int keyCode) {
        if (keyCode == Keyboard.KEY_ESCAPE) minecraft.openScreen(parent);
    }

    @Override
    public void render(int mouseX, int mouseY, float delta) {
        if (minecraft.world == null) LegacyRenderUtil.renderLegacyPanorama(width, height);
        else renderBackground();
        LegacyRenderUtil.renderLogo(width);
        super.render(mouseX, mouseY, delta);
    }
}
