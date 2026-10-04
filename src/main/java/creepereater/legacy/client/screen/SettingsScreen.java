package creepereater.legacy.client.screen;

import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.menu.options.ChatOptionsScreen;
import net.minecraft.client.gui.screen.menu.options.OptionsScreen;
import net.minecraft.client.gui.screen.menu.options.SoundsScreen;
import net.minecraft.client.gui.screen.menu.options.VideoOptionsScreen;

public class SettingsScreen extends LegacyMenuScreen {
    public SettingsScreen(Screen parent) {
        super(parent);
    }

    @Override
    protected void addMenuButtons() {
        addMenuButton("legacy.menu.game_options", () -> new OptionsScreen(this, minecraft.options));
        addMenuButton("legacy.menu.audio", () -> new SoundsScreen(this, minecraft.options));
        addMenuButton("legacy.menu.graphics", () -> new VideoOptionsScreen(this, minecraft.options));
        addMenuButton("legacy.menu.user_interface", () -> new ChatOptionsScreen(this, minecraft.options));
        addMenuButton("legacy.menu.reset_defaults", null);
    }
}
