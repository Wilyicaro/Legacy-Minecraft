package wily.legacy.client.screen;

import net.minecraft.client.gui.GuiCustomizeSkin;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiWinGame;

public class HelpAndOptionsScreen extends LegacyMenuScreen {
    public HelpAndOptionsScreen(GuiScreen parent) {
        super(parent);
    }

    @Override
    protected void addMenuButtons() {
        addMenuButton("legacy.menu.change_skin", () -> new GuiCustomizeSkin(this));
        addMenuButton("legacy.menu.how_to_play", () -> new HowToPlayScreen(this));
        addMenuButton("controls.title", () -> new ControlsScreen(this));
        addMenuButton("legacy.menu.settings", () -> new SettingsScreen(this));
        addMenuButton("legacy.menu.credits", () -> new GuiWinGame(false, () -> mc.displayGuiScreen(this)));
    }
}
