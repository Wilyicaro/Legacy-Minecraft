package wily.legacy.client.screen;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import wily.legacy.client.LegacyOptions;

public class SettingsScreen extends LegacyMenuScreen {
    public SettingsScreen(GuiScreen parent) {
        super(parent);
    }

    @Override
    protected void addMenuButtons() {
        addMenuButton("legacy.menu.game_options", () -> new GameOptionsScreen(this));
        addMenuButton("legacy.menu.audio", () -> new AudioScreen(this));
        addMenuButton("legacy.menu.graphics", () -> new GraphicsScreen(this));
        addMenuButton("legacy.menu.user_interface", () -> new UserInterfaceScreen(this));
        addMenuButton("legacy.menu.reset_defaults", () -> LegacyConfirmationScreen.confirm(this, I18n.format("legacy.menu.reset_settings"), I18n.format("legacy.menu.reset_message"), () -> {
            LegacyOptions.resetSettings();
            mc.displayGuiScreen(this);
        }));
    }
}
