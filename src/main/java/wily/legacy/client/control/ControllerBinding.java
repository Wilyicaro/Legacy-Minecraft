package wily.legacy.client.control;

import com.studiohartman.jamepad.ControllerState;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.settings.KeyBinding;
import wily.legacy.client.Legacy4JClient;
import wily.legacy.client.LegacyOptions;

public final class ControllerBinding {
    private static final List<ControllerBinding> BINDINGS = new ArrayList<>();
    public static final List<ControllerBinding> ALL = Collections.unmodifiableList(BINDINGS);

    public static final ControllerBinding DOWN_BUTTON = button("down_button", s -> LegacyOptions.invertControllerButtons ? s.b : s.a, o -> o.keyBindJump);
    public static final ControllerBinding RIGHT_BUTTON = button("right_button", s -> LegacyOptions.invertControllerButtons ? s.a : s.b, o -> o.keyBindDrop);
    public static final ControllerBinding LEFT_BUTTON = button("left_button", s -> s.x, o -> Legacy4JClient.keyCrafting);
    public static final ControllerBinding UP_BUTTON = button("up_button", s -> s.y, o -> o.keyBindInventory);
    public static final ControllerBinding BACK = button("back", s -> s.back, o -> Legacy4JClient.keyHostOptions);
    public static final ControllerBinding GUIDE = button("guide", s -> s.guide, null);
    public static final ControllerBinding START = button("start", s -> s.start, null);
    public static final ControllerBinding LEFT_STICK_BUTTON = button("left_stick_button", s -> s.leftStickClick, o -> o.keyBindTogglePerspective);
    public static final ControllerBinding RIGHT_STICK_BUTTON = button("right_stick_button", s -> s.rightStickClick, o -> o.keyBindSneak);
    public static final ControllerBinding LEFT_BUMPER = button("left_bumper", s -> s.lb, o -> Legacy4JClient.keyCycleHeldLeft);
    public static final ControllerBinding RIGHT_BUMPER = button("right_bumper", s -> s.rb, o -> Legacy4JClient.keyCycleHeldRight);
    public static final ControllerBinding LEFT_TRIGGER = trigger("left_trigger", s -> s.leftTrigger, () -> LegacyOptions.leftTriggerDeadZone, o -> o.keyBindUseItem);
    public static final ControllerBinding RIGHT_TRIGGER = trigger("right_trigger", s -> s.rightTrigger, () -> LegacyOptions.rightTriggerDeadZone, o -> o.keyBindAttack);
    public static final ControllerBinding DPAD_UP = button("dpad_up", s -> s.dpadUp, null);
    public static final ControllerBinding DPAD_DOWN = button("dpad_down", s -> s.dpadDown, null);
    public static final ControllerBinding DPAD_LEFT = button("dpad_left", s -> s.dpadLeft, null);
    public static final ControllerBinding DPAD_RIGHT = button("dpad_right", s -> s.dpadRight, null);
    public static final ControllerBinding TOUCHPAD_BUTTON = button("touchpad_button", s -> s.touchpadButton, o -> o.keyBindChat);
    public static final ControllerBinding CAPTURE = button("capture", s -> s.misc1, null);
    public static final ControllerBinding LEFT_STICK = stick("left_stick", true, LegacyOptions::getLeftStickDeadZone);
    public static final ControllerBinding RIGHT_STICK = stick("right_stick", false, () -> LegacyOptions.rightStickDeadZone);
    public static final ControllerBinding LEFT_STICK_UP = direction("left_stick_up", LEFT_STICK, a -> a.y <= -a.getDeadZone(), o -> o.keyBindForward);
    public static final ControllerBinding LEFT_STICK_DOWN = direction("left_stick_down", LEFT_STICK, a -> a.y >= a.getDeadZone(), o -> o.keyBindBack);
    public static final ControllerBinding LEFT_STICK_LEFT = direction("left_stick_left", LEFT_STICK, a -> a.x <= -a.getDeadZone(), o -> o.keyBindLeft);
    public static final ControllerBinding LEFT_STICK_RIGHT = direction("left_stick_right", LEFT_STICK, a -> a.x >= a.getDeadZone(), o -> o.keyBindRight);
    public static final ControllerBinding RIGHT_STICK_UP = direction("right_stick_up", RIGHT_STICK, a -> a.y <= -a.getDeadZone(), null);
    public static final ControllerBinding RIGHT_STICK_DOWN = direction("right_stick_down", RIGHT_STICK, a -> a.y >= a.getDeadZone(), null);
    public static final ControllerBinding RIGHT_STICK_LEFT = direction("right_stick_left", RIGHT_STICK, a -> a.x <= -a.getDeadZone(), null);
    public static final ControllerBinding RIGHT_STICK_RIGHT = direction("right_stick_right", RIGHT_STICK, a -> a.x >= a.getDeadZone(), null);

    public final String key;
    private final BindingState state;
    private final StateUpdater updater;
    private final Function<GameSettings, KeyBinding> defaultKey;

    private ControllerBinding(String key, Function<ControllerBinding, BindingState> state, StateUpdater updater, Function<GameSettings, KeyBinding> defaultKey) {
        this.key = key;
        this.state = state.apply(this);
        this.updater = updater;
        this.defaultKey = defaultKey;
        BINDINGS.add(this);
    }

    private static ControllerBinding button(String key, Predicate<ControllerState> pressed, Function<GameSettings, KeyBinding> defaultKey) {
        return new ControllerBinding(key, BindingState::new, (binding, s) -> binding.state.update(s != null && s.isConnected && pressed.test(s)), defaultKey);
    }

    private static ControllerBinding trigger(String key, Function<ControllerState, Float> value, Supplier<Float> deadZone, Function<GameSettings, KeyBinding> defaultKey) {
        return new ControllerBinding(key, b -> new BindingState.Axis(b, deadZone), (binding, s) -> ((BindingState.Axis) binding.state).update(0, s != null && s.isConnected ? value.apply(s) : 0), defaultKey);
    }

    private static ControllerBinding stick(String key, boolean left, Supplier<Float> deadZone) {
        return new ControllerBinding(key, b -> new BindingState.Axis(b, deadZone), (binding, s) -> {
            boolean connected = s != null && s.isConnected;
            ((BindingState.Axis) binding.state).update(connected ? left ? s.leftStickX : s.rightStickX : 0, connected ? left ? s.leftStickY : s.rightStickY : 0);
        }, null);
    }

    private static ControllerBinding direction(String key, ControllerBinding stick, Predicate<BindingState.Axis> pressed, Function<GameSettings, KeyBinding> defaultKey) {
        return new ControllerBinding(key, BindingState::new, (binding, s) -> binding.state.update(stick.state.pressed && pressed.test(stick.axis())), defaultKey);
    }

    public BindingState state() {
        return state;
    }

    public BindingState.Axis axis() {
        return (BindingState.Axis) state;
    }

    public KeyBinding getDefaultKeyBinding() {
        return defaultKey == null ? null : defaultKey.apply(Minecraft.getMinecraft().gameSettings);
    }

    public boolean isBindable() {
        return this != LEFT_STICK && this != RIGHT_STICK && this != START && this != GUIDE && this != CAPTURE;
    }

    public static ControllerBinding byKey(String key) {
        for (ControllerBinding binding : BINDINGS) {
            if (binding.key.equals(key)) return binding;
        }
        return null;
    }

    void update(ControllerState controllerState) {
        updater.update(this, controllerState);
    }

    private interface StateUpdater {
        void update(ControllerBinding binding, ControllerState state);
    }
}
