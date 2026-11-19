package wily.legacy.client.screen;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.settings.GameSettings;
import wily.legacy.client.gui.LegacySlider;
import wily.legacy.client.gui.TickBox;

public class MouseSettingsScreen extends LegacyOptionsScreen {
    public MouseSettingsScreen(GuiScreen parent) {
        super(parent);
    }

    @Override
    protected void addOptions() {
        options.add(LegacySlider.of(mc.gameSettings, GameSettings.Options.SENSITIVITY));
        options.add(TickBox.of(mc.gameSettings, GameSettings.Options.INVERT_MOUSE));
        options.add(TickBox.of(mc.gameSettings, GameSettings.Options.TOUCHSCREEN));
    }

    @Override
    protected boolean fitsContent() {
        return true;
    }
}
