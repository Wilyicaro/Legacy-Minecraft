package wily.legacy.client.screen;

import net.minecraft.client.gui.GuiOptions;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiScreenOptionsSounds;
import net.minecraft.client.gui.ScreenChatOptions;

public class SettingsScreen extends LegacyMenuScreen {
    public SettingsScreen(GuiScreen parent) {
        super(parent);
    }

    @Override
    protected void addMenuButtons() {
        addMenuButton("legacy.menu.game_options", () -> new GuiOptions(this, mc.gameSettings));
        addMenuButton("legacy.menu.audio", () -> new GuiScreenOptionsSounds(this, mc.gameSettings));
        addMenuButton("legacy.menu.graphics", () -> new GraphicsScreen(this));
        addMenuButton("legacy.menu.user_interface", () -> new ScreenChatOptions(this, mc.gameSettings));
        addMenuButton("legacy.menu.reset_defaults", null);
    }
}
