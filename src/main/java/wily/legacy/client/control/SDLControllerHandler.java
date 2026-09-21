package wily.legacy.client.control;

import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;
import org.lwjgl.sdl.SDLGamepad;
import org.lwjgl.sdl.SDLJoystick;
import org.lwjgl.sdl.SDLSensor;
import org.lwjgl.sdl.SDLStdinc;
import org.lwjgl.system.MemoryUtil;
import wily.legacy.Legacy4J;

import java.io.BufferedReader;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.util.stream.Collectors;

public class SDLControllerHandler implements ControllerHandler {
    public static final Component TITLE = Component.literal("SDL3 (isXander's libsdl4j)");
    private static final SDLControllerHandler INSTANCE = new SDLControllerHandler();
    private @Nullable IntBuffer actualIds = null;
    private boolean init = false;
    private boolean loaded = false;

    public static SDLControllerHandler getInstance() {
        return INSTANCE;
    }

    @Override
    public Component getName() {
        return TITLE;
    }

    public void init() {
        if (!init) {
            tryDownloadAndApplyNewMappings();
            loaded = init = true;
        }
    }
    
    @Override
    public boolean update() {
        if (!init) return false;
        SDLGamepad.SDL_UpdateGamepads();
        SDLJoystick.SDL_UpdateJoysticks();
		IntBuffer oldActualIds = actualIds;
        actualIds = SDLGamepad.SDL_GetGamepads();
        if (oldActualIds != null) SDLStdinc.SDL_free(oldActualIds);
        return true;
    }

    @Override
    public Controller getController(int jid) {
        if (actualIds == null || actualIds.limit() <= jid) return Controller.EMPTY;
        long controller = SDLGamepad.SDL_OpenGamepad(actualIds.get(jid));
        return new Controller() {
            String name;
            private final FloatBuffer gyroData = SDLGamepad.SDL_GamepadHasSensor(controller, SDLSensor.SDL_SENSOR_GYRO) ? MemoryUtil.memAllocFloat(3) : null;
            private boolean gyroRequested;
            private boolean gyroEnabled;

            @Override
            public void setGyroEnabled(boolean enabled) {
                if (gyroData == null || gyroRequested == enabled) return;
                gyroRequested = enabled;
                gyroEnabled = SDLGamepad.SDL_SetGamepadSensorEnabled(controller, SDLSensor.SDL_SENSOR_GYRO, enabled) && enabled;
            }

            @Override
            public boolean readGyro(float[] angularVelocity) {
                if (!gyroEnabled || !SDLGamepad.SDL_GetGamepadSensorData(controller, SDLSensor.SDL_SENSOR_GYRO, gyroData)) return false;
                gyroData.get(angularVelocity, 0, 3);
                return true;
            }

            @Override
            public String getName() {
                if (name == null) name = SDLGamepad.SDL_GetGamepadName(controller);
                return name == null ? "Unknown" : name;
            }

            @Override
            public ControlType getType() {
                int type = SDLGamepad.SDL_GetGamepadType(controller);
                return switch (type) {
                    case SDLGamepad.SDL_GAMEPAD_TYPE_PS3 -> ControlType.getOrEmpty(ControlType.PS3);
                    case SDLGamepad.SDL_GAMEPAD_TYPE_PS4 -> ControlType.getOrEmpty(ControlType.PS4);
                    case SDLGamepad.SDL_GAMEPAD_TYPE_PS5 -> ControlType.getOrEmpty(ControlType.PS5);
                    case SDLGamepad.SDL_GAMEPAD_TYPE_XBOX360 -> ControlType.getOrEmpty(ControlType.x360);
                    case SDLGamepad.SDL_GAMEPAD_TYPE_XBOXONE -> ControlType.getOrEmpty(ControlType.xONE);
                    case SDLGamepad.SDL_GAMEPAD_TYPE_NINTENDO_SWITCH_PRO,
                         SDLGamepad.SDL_GAMEPAD_TYPE_NINTENDO_SWITCH_JOYCON_PAIR ->
                            ControlType.getOrEmpty(ControlType.SWITCH);
                    default -> ControlType.getOrEmpty(ControlType.STEAM);
                };
            }

            @Override
            public boolean buttonPressed(int i) {
                return SDLGamepad.SDL_GetGamepadButton(controller, i);
            }

            @Override
            public float axisValue(int i) {
                return SDLGamepad.SDL_GetGamepadAxis(controller, i) / (float) Short.MAX_VALUE;
            }

            @Override
            public boolean hasLED() {
                return true;
            }

            @Override
            public void setLED(byte r, byte g, byte b) {
                SDLGamepad.SDL_SetGamepadLED(controller, r, g, b);
            }

            @Override
            public void rumble(char low_frequency_rumble, char high_frequency_rumble, int duration_ms) {
                SDLGamepad.SDL_RumbleGamepad(controller, (short) low_frequency_rumble, (short) high_frequency_rumble, duration_ms);
            }

            @Override
            public void rumbleTriggers(char left_rumble, char right_rumble, int duration_ms) {
                SDLGamepad.SDL_RumbleGamepadTriggers(controller, (short) left_rumble, (short) right_rumble, duration_ms);
            }

            @Override
            public int getTouchpadsCount() {
                return SDLGamepad.SDL_GetNumGamepadTouchpads(controller);
            }

            @Override
            public int getTouchpadFingersCount(int touchpad) {
                return SDLGamepad.SDL_GetNumGamepadTouchpadFingers(controller, touchpad);
            }

            @Override
            public boolean hasFingerInTouchpad(int touchpad, int finger, Byte state, Float x, Float y, Float pressure) {
                ByteBuffer stateBuffer = state == null ? null : MemoryUtil.memAlloc(1).put(state).reset();
                FloatBuffer xBuffer = x == null ? null : MemoryUtil.memAllocFloat(1).put(x).reset();
                FloatBuffer yBuffer = y == null ? null : MemoryUtil.memAllocFloat(1).put(y).reset();
                FloatBuffer pressureBuffer = pressure == null ? null : MemoryUtil.memAllocFloat(1).put(pressure).reset();
                try {
                    return SDLGamepad.SDL_GetGamepadTouchpadFinger(controller, touchpad, finger, stateBuffer, xBuffer, yBuffer, pressureBuffer);
                } finally {
                    MemoryUtil.memFree(stateBuffer);
                    MemoryUtil.memFree(xBuffer);
                    MemoryUtil.memFree(yBuffer);
                    MemoryUtil.memFree(pressureBuffer);
                }
            }

            @Override
            public boolean hasButton(ControllerBinding.Button button) {
                int index = getButtonIndex(button);
                return index != -1 && SDLGamepad.SDL_GamepadHasButton(controller, index);
            }

            @Override
            public boolean hasAxis(ControllerBinding.Axis axis) {
                int index = getAxisIndex(axis);
                return index != -1 && SDLGamepad.SDL_GamepadHasAxis(controller, index);
            }

            @Override
            public void disconnect(ControllerManager manager) {
                Controller.super.disconnect(manager);
                SDLGamepad.SDL_CloseGamepad(controller);
                if (gyroData != null) MemoryUtil.memFree(gyroData);
            }

            @Override
            public ControllerHandler getHandler() {
                return SDLControllerHandler.this;
            }
        };
    }

    @Override
    public boolean isValidController(int jid) {
        if (actualIds == null || actualIds.limit() <= jid) return false;
        return SDLGamepad.SDL_IsGamepad(actualIds.get(jid));
    }

    @Override
    public int getButtonIndex(ControllerBinding.Button button) {
        return switch (button) {
            case DOWN -> SDLGamepad.SDL_GAMEPAD_BUTTON_SOUTH;
            case RIGHT -> SDLGamepad.SDL_GAMEPAD_BUTTON_EAST;
            case LEFT -> SDLGamepad.SDL_GAMEPAD_BUTTON_WEST;
            case UP -> SDLGamepad.SDL_GAMEPAD_BUTTON_NORTH;
            case BACK -> SDLGamepad.SDL_GAMEPAD_BUTTON_BACK;
            case GUIDE -> SDLGamepad.SDL_GAMEPAD_BUTTON_GUIDE;
            case START -> SDLGamepad.SDL_GAMEPAD_BUTTON_START;
            case LEFT_STICK -> SDLGamepad.SDL_GAMEPAD_BUTTON_LEFT_STICK;
            case RIGHT_STICK -> SDLGamepad.SDL_GAMEPAD_BUTTON_RIGHT_STICK;
            case LEFT_BUMPER -> SDLGamepad.SDL_GAMEPAD_BUTTON_LEFT_SHOULDER;
            case RIGHT_BUMPER -> SDLGamepad.SDL_GAMEPAD_BUTTON_RIGHT_SHOULDER;
            case DPAD_UP -> SDLGamepad.SDL_GAMEPAD_BUTTON_DPAD_UP;
            case DPAD_DOWN -> SDLGamepad.SDL_GAMEPAD_BUTTON_DPAD_DOWN;
            case DPAD_LEFT -> SDLGamepad.SDL_GAMEPAD_BUTTON_DPAD_LEFT;
            case DPAD_RIGHT -> SDLGamepad.SDL_GAMEPAD_BUTTON_DPAD_RIGHT;
            case TOUCHPAD -> SDLGamepad.SDL_GAMEPAD_BUTTON_TOUCHPAD;
            case CAPTURE -> SDLGamepad.SDL_GAMEPAD_BUTTON_MISC1;
            case LSL -> SDLGamepad.SDL_GAMEPAD_BUTTON_LEFT_PADDLE1;
            case LSR -> SDLGamepad.SDL_GAMEPAD_BUTTON_LEFT_PADDLE2;
            case RSL -> SDLGamepad.SDL_GAMEPAD_BUTTON_RIGHT_PADDLE2;
            case RSR -> SDLGamepad.SDL_GAMEPAD_BUTTON_RIGHT_PADDLE1;
        };
    }

    @Override
    public int getAxisIndex(ControllerBinding.Axis axis) {
        return switch (axis) {
            case LEFT_STICK_X -> SDLGamepad.SDL_GAMEPAD_AXIS_LEFTX;
            case LEFT_STICK_Y -> SDLGamepad.SDL_GAMEPAD_AXIS_LEFTY;
            case RIGHT_STICK_X -> SDLGamepad.SDL_GAMEPAD_AXIS_RIGHTX;
            case RIGHT_STICK_Y -> SDLGamepad.SDL_GAMEPAD_AXIS_RIGHTY;
            case LEFT_TRIGGER -> SDLGamepad.SDL_GAMEPAD_AXIS_LEFT_TRIGGER;
            case RIGHT_TRIGGER -> SDLGamepad.SDL_GAMEPAD_AXIS_RIGHT_TRIGGER;
        };
    }

    @Override
    public void applyGamePadMappingsFromBuffer(BufferedReader reader) {
        // too much data to allocate normally?
        String s = reader.lines().collect(Collectors.joining());
        ByteBuffer buffer = MemoryUtil.memUTF8(s);
        try {
            int i = SDLGamepad.SDL_AddGamepadMapping(buffer);
            Legacy4J.LOGGER.warn("Added SDL Controller Mappings: {} Code", i);
        } finally {
            MemoryUtil.memFree(buffer);
        }
    }
}
