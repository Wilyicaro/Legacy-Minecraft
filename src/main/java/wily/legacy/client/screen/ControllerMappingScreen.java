package wily.legacy.client.screen;

import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import org.apache.commons.lang3.ArrayUtils;
import wily.factoryapi.base.ArbitrarySupplier;
import wily.legacy.Legacy4JClient;
import wily.legacy.client.control.ControlType;
import wily.legacy.client.LegacyOptions;
import wily.legacy.client.control.*;
import wily.legacy.client.control.tooltip.CommonIcon;
import wily.legacy.client.control.tooltip.ComponentIcon;
import wily.legacy.util.LegacyComponents;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public class ControllerMappingScreen extends LegacyKeyMappingScreen {
    public static final Section ADVANCED_CONTROLLER_OPTIONS = new Section(
            Component.translatable("legacy.menu.settings.advanced_options", LegacyControlsOptions.selectedController.getDisplay().name()),
            screen -> Panel.centered(screen, 250, 180),
            List.of(
                    o -> o.getRenderableVList().addOptions(
                            LegacyControlsOptions.selectedController,
                            LegacyControlsOptions.selectedControllerHandler,
                            LegacyControlsOptions.controllerPollingRate,
                            LegacyControlsOptions.controllerDoubleClick,
                            LegacyControlsOptions.controllerVirtualCursor,
                            LegacyControlsOptions.legacyCursor,
                            LegacyControlsOptions.limitCursor,
                            LegacyControlsOptions.leftStickDeadZone,
                            LegacyControlsOptions.rightStickDeadZone,
                            LegacyControlsOptions.leftTriggerDeadZone,
                            LegacyControlsOptions.rightTriggerDeadZone),
                    o -> o.getRenderableVList().addOptionsCategory(KeyMapping.Category.MISC.label(),
                            LegacyControlsOptions.controllerLedRed,
                            LegacyControlsOptions.controllerLedGreen,
                            LegacyControlsOptions.controllerLedBlue),
                    o -> o.getRenderableVList().addRenderable(new RGBPreviewWidget(0, 0, 241, 20))));

    private final Set<ControllerBinding<?>> recordedBindings = new ObjectOpenHashSet<>();

    public ControllerMappingScreen(Screen parent) {
        super(parent, LegacyControlsOptions.selectedController.getDisplay().name());
        advancedOptionsScreen = ADVANCED_CONTROLLER_OPTIONS.build(this);
    }

    @Override
    public void addButtons() {
        KeyMapping[] keyMappings = ArrayUtils.clone(Minecraft.getInstance().options.keyMappings);
        Arrays.sort(keyMappings);
        KeyMapping.Category lastCategory = null;
        renderableVList.addRenderable(Button.builder(Component.translatable("legacy.menu.reset_defaults"), button -> minecraft.gui.setScreen(new ConfirmationScreen(this, Component.translatable("legacy.menu.reset_controls"), Component.translatable("legacy.menu.reset_controls_message"), b -> {
            for (KeyMapping keyMapping : keyMappings)
                LegacyKeyMapping.of(keyMapping).setBinding(LegacyKeyMapping.of(keyMapping).getDefaultBinding());
            LegacyControlsOptions.STORAGE.save();
            minecraft.gui.setScreen(this);
        }))).size(240, 20).build());
        renderableVList.addOptions(
                LegacyOptions.unbindConflictingButtons,
                LegacyControlsOptions.controllerToasts,
                LegacyControlsOptions.controllerToggleCrouch,
                LegacyControlsOptions.controllerToggleSprint,
                LegacyControlsOptions.controllerToggleUse,
                LegacyControlsOptions.controllerToggleAttack,
                LegacyControlsOptions.invertControllerButtons,
                LegacyControlsOptions.controllerCursorAtFirstInventorySlot);

        for (KeyMapping keyMapping : keyMappings) {
            if (Legacy4JClient.isMenuNavigationKey(keyMapping)) continue;
            KeyMapping.Category category = keyMapping.getCategory();
            if (!Objects.equals(lastCategory, category)) {
                renderableVList.addCategory(category.label());
                if (category.equals(KeyMapping.Category.MOVEMENT)) {
                    renderableVList.addOptions(
                            LegacyControlsOptions.invertYController,
                            LegacyControlsOptions.smoothMovement,
                            LegacyControlsOptions.forceSmoothMovement,
                            LegacyControlsOptions.linearCameraMovement);
                    renderableVList.addMultSliderOption(LegacyControlsOptions.controllerSensitivity, 2);
                    AbstractWidget gyroSensitivity = LegacyConfigWidgets.createWidget(LegacyControlsOptions.gyroSensitivity);
                    AbstractWidget invertGyroY = LegacyConfigWidgets.createWidget(LegacyControlsOptions.invertGyroY);
                    Runnable updateGyroOptions = () -> gyroSensitivity.active = invertGyroY.active = LegacyControlsOptions.gyroElytraControls.get() || LegacyControlsOptions.gyroAimControls.get();
                    updateGyroOptions.run();
                    renderableVList.addRenderables(
                            LegacyConfigWidgets.createWidget(LegacyControlsOptions.gyroElytraControls, b -> updateGyroOptions.run()),
                            LegacyConfigWidgets.createWidget(LegacyControlsOptions.gyroAimControls, b -> updateGyroOptions.run()),
                            gyroSensitivity,
                            invertGyroY);
                }
            }
            lastCategory = keyMapping.getCategory();
            renderableVList.addRenderable(new MappingButton(0, 0, 240, 20, LegacyKeyMapping.of(keyMapping)) {
                @Override
                public ComponentIcon getIcon() {
                    return mapping.getBinding().getIcon();
                }

                @Override
                public boolean isNone() {
                    return mapping.getBinding() == null;
                }

                @Override
                public void onPress(InputWithModifiers input) {
                    if (input.hasShiftDown() || ControllerBinding.LEFT_STICK_BUTTON.state().pressed) {
                        mapping.setBinding(mapping.getDefaultBinding());
                        LegacyOptions.CLIENT_STORAGE.save();
                        setAndUpdateMappingTooltip(ArbitrarySupplier.empty());
                    } else if (!ControlType.getActiveType().isKbm()) {
                        setSelectedMapping(mapping);
                        setAndUpdateMappingTooltip(ControllerMappingScreen.this::getCancelTooltip);
                    }
                }
            });
        }
    }

    @Override
    protected boolean areConflicting(LegacyKeyMapping keyMapping, LegacyKeyMapping comparison) {
        return keyMapping.getBinding() == comparison.getBinding();
    }

    protected void setNone(LegacyKeyMapping keyMapping) {
        keyMapping.setBinding(null);
        LegacyControlsOptions.STORAGE.save();
    }

    public boolean unbindConflictingBindings() {
        return LegacyOptions.unbindConflictingButtons.get();
    }

    @Override
    public boolean keyPressed(KeyEvent keyEvent) {
        if (keyEvent.isEscape() && selectedMapping != null && !ControllerManager.getInstance().isControllerSimulatingInput) {
            setSelectedMapping(null);
            setAndUpdateMappingTooltip(ArbitrarySupplier.empty());
            return true;
        }
        if (selectedMapping != null) return false;
        return super.keyPressed(keyEvent);
    }

    @Override
    public boolean allowsKey() {
        return false;
    }

    @Override
    public Component getCancelTooltip() {
        return Component.translatable("legacy.options.controllerMappingTooltip", CommonIcon.CANCEL_BINDING.get().getComponent());
    }

    @Override
    public Component getConflictingTooltip() {
        return LegacyComponents.CONFLICTING_BUTTONS;
    }

    public void applyBinding(ControllerBinding<?> binding) {
        selectedMapping.setBinding(binding);
        LegacyControlsOptions.STORAGE.save();
        setAndUpdateMappingTooltip(ArbitrarySupplier.empty());
        resolveConflictingMappings();
        setSelectedMapping(null);
    }

    @Override
    public boolean onceClickBindings(BindingState state) {
        return selectedMapping == null && super.onceClickBindings(state);
    }

    @Override
    public void bindingStateTick(BindingState state) {
        if (selectedMapping != null) {
            if (state.is(ControllerBinding.BACK)) {
                if (state.crossedTime(state.getDefaultDelay()))
                    applyBinding(ControllerBinding.BACK);
                else if (state.released) applyBinding(null);
            }
        }
    }

    @Override
    public void controllerTick(Controller controller) {
        if (selectedMapping != null) {
            for (ControllerBinding<?> binding : ControllerBinding.map.values()) {
                if (binding.state().justPressed && binding.isBindable && !binding.state().isBlocked() && !binding.equals(ControllerBinding.BACK) && !binding.isSpecial())
                    recordedBindings.add(binding);
            }

            if (!recordedBindings.isEmpty() && recordedBindings.stream().noneMatch(binding -> binding.state().pressed)) {
                BindingState state = CompoundControllerBinding.getOrCreateAndUpdate(controller, recordedBindings.toArray(ControllerBinding[]::new)).state();
                applyBinding(state.binding);
                recordedBindings.clear();
                state.block();
            }
        }
    }
}
