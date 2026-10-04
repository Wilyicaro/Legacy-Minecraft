package creepereater.legacy.client.screen;

import creepereater.legacy.client.LegacyOptions;
import creepereater.legacy.client.gui.LegacySlider;
import creepereater.legacy.client.gui.TickBox;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.options.GameOptions;
import net.minecraft.client.resource.language.I18n;

public class GraphicsScreen extends LegacyOptionsScreen {
    public GraphicsScreen(Screen parent) {
        super(parent);
    }

    @Override
    protected void addOptions() {
        GameOptions settings = minecraft.options;
        options.add(new TickBox(I18n.translate("legacy.options.renderClouds"), () -> settings.cloudRenderMode != 0, () -> settings.cloudRenderMode = settings.cloudRenderMode != 0 ? 0 : 2));
        options.add(new LegacySlider(LegacyOptions.gamma, value -> LegacyOptions.gamma = (float) value, () -> I18n.translate("legacy.options.gamma") + ": " + Math.round(LegacyOptions.gamma * 100.0f) + "%"));
    }

    @Override
    protected boolean fitsContent() {
        return true;
    }

    @Override
    protected Screen createAdvancedOptions() {
        return new AdvancedGraphicsScreen(this);
    }
}
