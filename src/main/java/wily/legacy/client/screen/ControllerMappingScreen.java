package wily.legacy.client.screen;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.input.Keyboard;
import wily.legacy.client.LegacyOptions;
import wily.legacy.client.control.BindingState;
import wily.legacy.client.control.ControlTooltips;
import wily.legacy.client.control.ControllerBinding;
import wily.legacy.client.control.ControllerManager;
import wily.legacy.client.control.ControllerMappings;
import wily.legacy.client.gui.LegacySlider;
import wily.legacy.client.gui.TickBox;

public class ControllerMappingScreen extends LegacyKeyMappingScreen {
    private static final int BACK_HOLD_MILLIS = 400;
    private ControllerBinding recorded;

    public ControllerMappingScreen(GuiScreen parent) {
        super(parent);
    }

    @Override
    protected String getResetTitle() {
        return "legacy.menu.reset_controls";
    }

    @Override
    protected void resetAll() {
        ControllerMappings.resetAll();
    }

    @Override
    protected void addToggles() {
        options.add(new TickBox(I18n.format("legacy.options.unbindConflictingButtons"), () -> LegacyOptions.unbindConflictingButtons, () -> LegacyOptions.unbindConflictingButtons = !LegacyOptions.unbindConflictingButtons));
        options.add(new TickBox(I18n.format("legacy.options.controllerToasts"), () -> LegacyOptions.controllerToasts, () -> LegacyOptions.controllerToasts = !LegacyOptions.controllerToasts));
        options.add(new TickBox(I18n.format("legacy.options.controllerToggleCrouch"), () -> LegacyOptions.controllerToggleCrouch, () -> LegacyOptions.controllerToggleCrouch = !LegacyOptions.controllerToggleCrouch));
        options.add(new TickBox(I18n.format("legacy.options.controllerToggleSprint"), () -> LegacyOptions.controllerToggleSprint, () -> LegacyOptions.controllerToggleSprint = !LegacyOptions.controllerToggleSprint));
        options.add(new TickBox(I18n.format("legacy.options.controllerToggleUse"), () -> LegacyOptions.controllerToggleUse, () -> LegacyOptions.controllerToggleUse = !LegacyOptions.controllerToggleUse));
        options.add(new TickBox(I18n.format("legacy.options.controllerToggleAttack"), () -> LegacyOptions.controllerToggleAttack, () -> LegacyOptions.controllerToggleAttack = !LegacyOptions.controllerToggleAttack));
        options.add(new TickBox(I18n.format("legacy.options.invertControllerButtons"), () -> LegacyOptions.invertControllerButtons, () -> LegacyOptions.invertControllerButtons = !LegacyOptions.invertControllerButtons));
    }

    @Override
    protected void addCategoryOptions(String category) {
        if (!"key.categories.movement".equals(category)) return;
        options.add(new TickBox(I18n.format("legacy.options.invertYController"), () -> LegacyOptions.invertYController, () -> LegacyOptions.invertYController = !LegacyOptions.invertYController));
        options.add(new TickBox(I18n.format("legacy.options.smoothMovement"), () -> LegacyOptions.smoothMovement, () -> LegacyOptions.smoothMovement = !LegacyOptions.smoothMovement));
        options.add(new TickBox(I18n.format("legacy.options.linearCameraMovement"), () -> LegacyOptions.linearCameraMovement, () -> LegacyOptions.linearCameraMovement = !LegacyOptions.linearCameraMovement));
        options.add(new LegacySlider(LegacyOptions.controllerSensitivity, value -> LegacyOptions.controllerSensitivity = (float) value, () -> I18n.format("options.sensitivity") + ": " + (int) (LegacyOptions.controllerSensitivity * 200) + "%"));
    }

    @Override
    protected boolean unbindConflicting() {
        return LegacyOptions.unbindConflictingButtons;
    }

    @Override
    protected boolean allowsKey() {
        return false;
    }

    @Override
    protected String getCancelTooltip() {
        return "legacy.options.controllerMappingTooltip";
    }

    @Override
    protected ResourceLocation getCancelIcon() {
        return ControlTooltips.glyph(ControllerBinding.BACK);
    }

    @Override
    protected String getConflictTooltip() {
        return "legacy.options.controllerMappingConflicting";
    }

    @Override
    protected GuiScreen createAdvancedOptions() {
        return new AdvancedControllerScreen(this);
    }

    @Override
    protected MappingButton createMappingButton(KeyBinding keyBinding) {
        return new MappingButton(keyBinding) {
            @Override
            protected boolean isNone() {
                return ControllerMappings.get(keyBinding) == null;
            }

            @Override
            protected ResourceLocation getIcon() {
                return ControlTooltips.glyph(ControllerMappings.get(keyBinding));
            }

            @Override
            protected String getText() {
                return "";
            }

            @Override
            protected void resetToDefault() {
                ControllerMappings.set(keyBinding, ControllerMappings.getDefault(keyBinding));
            }

            @Override
            protected void setNone() {
                ControllerMappings.set(keyBinding, null);
            }

            @Override
            protected boolean conflictsWith(MappingButton other) {
                return ControllerMappings.get(keyBinding) == ControllerMappings.get(other.keyBinding);
            }

            @Override
            protected boolean canSelect() {
                return ControllerManager.getInstance().isControllerTheLastInput();
            }
        };
    }

    private void applyBinding(ControllerBinding binding) {
        recorded = null;
        ControllerMappings.set(selected.keyBinding, binding);
        finishMapping();
    }

    @Override
    protected void cancelMapping() {
        recorded = null;
        super.cancelMapping();
    }

    @Override
    public boolean captureControllerInput() {
        if (selected == null) {
            recorded = null;
            return false;
        }
        BindingState back = ControllerBinding.BACK.state();
        if (recorded == null && back.pressed && back.crossedTime(BACK_HOLD_MILLIS)) {
            applyBinding(ControllerBinding.BACK);
            return true;
        }
        if (recorded == null && back.released) {
            applyBinding(null);
            return true;
        }
        if (recorded == null) {
            for (ControllerBinding binding : ControllerBinding.ALL) {
                if (binding != ControllerBinding.BACK && binding.isBindable() && binding.state().justPressed) {
                    recorded = binding;
                    break;
                }
            }
        } else if (!recorded.state().pressed) {
            applyBinding(recorded);
        }
        return true;
    }

    @Override
    protected void keyTyped(char character, int keyCode) {
        if (selected != null) {
            if (keyCode == Keyboard.KEY_ESCAPE) cancelMapping();
            return;
        }
        super.keyTyped(character, keyCode);
    }
}
