package creepereater.legacy.client.screen;

import net.minecraft.client.gui.screen.CreditsScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.menu.options.ControlsOptionsScreen;
import net.minecraft.client.gui.screen.menu.options.SkinCustomizationScreen;

public class HelpAndOptionsScreen extends LegacyMenuScreen {
    public HelpAndOptionsScreen(Screen parent) {
        super(parent);
    }

    @Override
    protected void addMenuButtons() {
        addMenuButton("legacy.menu.change_skin", () -> new SkinCustomizationScreen(this));
        addMenuButton("legacy.menu.how_to_play", null);
        addMenuButton("controls.title", () -> new ControlsOptionsScreen(this, minecraft.options));
        addMenuButton("legacy.menu.settings", () -> new SettingsScreen(this));
        addMenuButton("legacy.menu.credits", () -> new CreditsScreen(false, () -> minecraft.openScreen(this)));
    }
}
