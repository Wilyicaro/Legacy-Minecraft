package wily.legacy.client.screen;

import net.minecraft.client.gui.GuiScreen;

public class ControlsScreen extends LegacyMenuScreen {
    public ControlsScreen(GuiScreen parent) {
        super(parent);
    }

    @Override
    protected void addMenuButtons() {
        addMenuButton("legacy.menu.mouse_settings", () -> new MouseSettingsScreen(this));
        addMenuButton("legacy.menu.key_binds", () -> new LegacyKeyMappingScreen(this));
        addMenuButton("legacy.options.selectedController", () -> new ControllerMappingScreen(this));
    }
}
