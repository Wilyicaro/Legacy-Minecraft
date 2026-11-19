package wily.legacy.client.screen;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import wily.legacy.client.LegacyOptions;
import wily.legacy.client.control.ControllerManager;
import wily.legacy.client.gui.LegacySlider;
import wily.legacy.client.gui.TickBox;

public class AdvancedControllerScreen extends LegacyOptionsScreen {
    public AdvancedControllerScreen(GuiScreen parent) {
        super(parent);
    }

    @Override
    protected void addOptions() {
        options.add(new TickBox(I18n.format("legacy.options.controllerSupport"), () -> LegacyOptions.controllerSupport, () -> LegacyOptions.controllerSupport = !LegacyOptions.controllerSupport));
        options.add(LegacySlider.ofInt(0, () -> 3, () -> LegacyOptions.selectedController, ControllerManager.getInstance()::selectController, () -> I18n.format("legacy.options.selectedController") + ": " + getControllerName(LegacyOptions.selectedController)));
        options.add(new LegacySlider(LegacyOptions.leftStickDeadZone, value -> LegacyOptions.leftStickDeadZone = (float) value, () -> percent("legacy.options.leftStickDeadZone", LegacyOptions.leftStickDeadZone)));
        options.add(new LegacySlider(LegacyOptions.rightStickDeadZone, value -> LegacyOptions.rightStickDeadZone = (float) value, () -> percent("legacy.options.rightStickDeadZone", LegacyOptions.rightStickDeadZone)));
        options.add(new LegacySlider(LegacyOptions.leftTriggerDeadZone, value -> LegacyOptions.leftTriggerDeadZone = (float) value, () -> percent("legacy.options.leftTriggerDeadZone", LegacyOptions.leftTriggerDeadZone)));
        options.add(new LegacySlider(LegacyOptions.rightTriggerDeadZone, value -> LegacyOptions.rightTriggerDeadZone = (float) value, () -> percent("legacy.options.rightTriggerDeadZone", LegacyOptions.rightTriggerDeadZone)));
    }

    private static String getControllerName(int index) {
        String name = ControllerManager.getInstance().getControllerName(index);
        return (index + 1) + " - " + (name == null ? I18n.format("legacy.options.none") : name);
    }

    private static String percent(String key, float value) {
        return I18n.format(key) + ": " + Math.round(value * 100) + "%";
    }

    @Override
    protected boolean fitsContent() {
        return true;
    }
}
