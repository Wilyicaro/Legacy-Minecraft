package wily.legacy.client.screen;

import wily.legacy.client.LegacyOptions;
import wily.legacy.client.gui.LegacySlider;
import wily.legacy.client.gui.TickBox;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.settings.GameSettings;

public class GraphicsScreen extends LegacyOptionsScreen {
    public GraphicsScreen(GuiScreen parent) {
        super(parent);
    }

    @Override
    protected void addOptions() {
        GameSettings settings = mc.gameSettings;
        options.add(new TickBox(I18n.format("legacy.options.renderClouds"), () -> settings.clouds != 0, () -> settings.clouds = settings.clouds != 0 ? 0 : 2));
        options.add(new LegacySlider(LegacyOptions.gamma, value -> LegacyOptions.gamma = (float) value, () -> I18n.format("legacy.options.gamma") + ": " + Math.round(LegacyOptions.gamma * 100.0f) + "%"));
    }

    @Override
    protected boolean fitsContent() {
        return true;
    }

    @Override
    protected GuiScreen createAdvancedOptions() {
        return new AdvancedGraphicsScreen(this);
    }
}
