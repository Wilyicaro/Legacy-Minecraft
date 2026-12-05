package wily.legacy.client.control;

import com.studiohartman.jamepad.Configuration;
import com.studiohartman.jamepad.ControllerIndex;
import com.studiohartman.jamepad.ControllerState;
import java.io.IOException;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Locale;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiIngameMenu;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.gui.toasts.SystemToast;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ScreenShotHelper;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextComponentTranslation;
import org.lwjgl.opengl.Display;
import wily.legacy.Legacy4J;
import wily.legacy.client.LegacyClientEvents;
import wily.legacy.client.LegacyOptions;
import wily.legacy.client.LegacySounds;
import wily.legacy.client.ScreenshotToast;
import wily.legacy.client.screen.LegacyPauseScreen;
import wily.legacy.mixin.client.GuiScreenAccessor;
import wily.legacy.mixin.client.KeyBindingAccessor;

public final class ControllerManager {
    private static final ControllerManager INSTANCE = new ControllerManager();
    private static final int MAX_INPUT_TICKS = 32;
    private static boolean quickMoving;
    private final Minecraft minecraft = Minecraft.getMinecraft();
    private com.studiohartman.jamepad.ControllerManager jamepad;
    private boolean initFailed;
    private String connectedName;
    private long lastUpdateMillis;
    private int inputTicks = 1;
    private boolean controllerTheLastInput;
    private final ScreenNavigation navigation = new ScreenNavigation(minecraft);
    private final KeyboardOverlay keyboard = new KeyboardOverlay(minecraft);
    private final Set<KeyBinding> toggledKeys = Collections.newSetFromMap(new IdentityHashMap<>());
    private boolean wasRiding;
    private boolean sneakReleased;

    private ControllerManager() {
    }

    public static ControllerManager getInstance() {
        return INSTANCE;
    }

    public static boolean isQuickMoving() {
        return quickMoving;
    }

    static void setQuickMoving(boolean moving) {
        quickMoving = moving;
    }

    public KeyboardOverlay getKeyboard() {
        return keyboard;
    }

    public float[] getPointer(GuiScreen screen) {
        return navigation.getPointer(screen);
    }

    public void focus(Object target) {
        navigation.setFocused(target);
    }

    public int[] getVirtualMouse(GuiScreen screen) {
        return navigation.getVirtualMouse(screen);
    }

    public int getInputTicks() {
        return inputTicks;
    }

    public boolean isConnected() {
        return connectedName != null;
    }

    public String getConnectedName() {
        return connectedName;
    }

    public String getControllerName(int index) {
        if (jamepad == null || index < 0 || index >= jamepad.getNumControllers()) return null;
        try {
            return jamepad.getControllerIndex(index).getName();
        } catch (Throwable throwable) {
            return null;
        }
    }

    public void selectController(int index) {
        if (LegacyOptions.selectedController == index) return;
        LegacyOptions.selectedController = index;
        connectedName = null;
    }

    public String getGlyphSet() {
        if (LegacyOptions.controllerIcons != null && !"auto".equals(LegacyOptions.controllerIcons)) return LegacyOptions.controllerIcons;
        String name = connectedName == null ? "" : connectedName.toLowerCase(Locale.ROOT);
        if (name.contains("ps5") || name.contains("dualsense")) return "ps5";
        if (name.contains("ps4") || name.contains("dualshock 4")) return "ps4";
        if (name.contains("ps3") || name.contains("dualshock 3") || name.contains("playstation 3")) return "ps3";
        if (name.contains("vita")) return "psvita";
        if (name.contains("xbox 360")) return "x360";
        if (name.contains("xbox")) return "xone";
        if (name.contains("wii u")) return "wii_u";
        if (name.contains("switch") || name.contains("joy-con") || name.contains("nintendo")) return "switch";
        if (name.contains("stadia")) return "stadia";
        if (name.contains("steam")) return "steam";
        return "x360";
    }

    public boolean showsControllerIcons() {
        if (LegacyOptions.lockControlTypeChange) return isConnected() || !"auto".equals(LegacyOptions.controllerIcons);
        return isConnected() && controllerTheLastInput;
    }

    public boolean isControllerTheLastInput() {
        return controllerTheLastInput;
    }

    public void setControllerTheLastInput(boolean controllerTheLastInput) {
        this.controllerTheLastInput = controllerTheLastInput;
    }

    private boolean init() {
        if (jamepad != null) return true;
        if (initFailed) return false;
        try {
            Configuration configuration = new Configuration();
            configuration.maxNumControllers = 4;
            jamepad = new com.studiohartman.jamepad.ControllerManager(configuration, "/assets/legacy/gamecontrollerdb.txt");
            jamepad.initSDLGamepad();
            return true;
        } catch (Throwable throwable) {
            initFailed = true;
            jamepad = null;
            Legacy4J.LOGGER.warn("Controller support is unavailable", throwable);
            return false;
        }
    }

    public void update() {
        long now = Minecraft.getSystemTime();
        inputTicks = lastUpdateMillis == 0 ? 1 : MathHelper.clamp((int) (now - lastUpdateMillis), 1, MAX_INPUT_TICKS);
        lastUpdateMillis = now;
        ControllerState state = null;
        if (LegacyOptions.controllerSupport && init()) {
            try {
                jamepad.update();
                state = readController();
            } catch (Throwable throwable) {
                Legacy4J.LOGGER.warn("Controller update failed", throwable);
            }
        } else if (connectedName != null) {
            onDisconnected();
        }
        if (!Display.isActive()) state = null;
        for (ControllerBinding binding : ControllerBinding.ALL) {
            binding.update(state);
            if (binding.state().pressed) controllerTheLastInput = true;
        }
        handleBindings();
    }

    private ControllerState readController() {
        int index = Math.max(0, LegacyOptions.selectedController);
        if (index >= jamepad.getNumControllers()) {
            if (connectedName != null) onDisconnected();
            return null;
        }
        ControllerState state = jamepad.getState(index);
        if (!state.isConnected) {
            if (connectedName != null) onDisconnected();
            return null;
        }
        if (connectedName == null) onConnected(jamepad.getControllerIndex(index));
        return state;
    }

    private void onConnected(ControllerIndex index) {
        try {
            connectedName = index.getName();
        } catch (Throwable throwable) {
            connectedName = "";
        }
        Legacy4J.LOGGER.info("Controller connected: {}", connectedName);
        if (LegacyOptions.controllerToasts) SystemToast.addOrUpdate(minecraft.getToastGui(), SystemToast.Type.TUTORIAL_HINT, new TextComponentTranslation("legacy.controller.detected"), new TextComponentString(connectedName));
    }

    private void onDisconnected() {
        Legacy4J.LOGGER.info("Controller disconnected: {}", connectedName);
        if (LegacyOptions.controllerToasts) SystemToast.addOrUpdate(minecraft.getToastGui(), SystemToast.Type.TUTORIAL_HINT, new TextComponentTranslation("legacy.controller.disconnected"), new TextComponentString(connectedName));
        connectedName = null;
    }

    private void handleBindings() {
        GuiScreen screen = minecraft.currentScreen;
        if (!keyboard.isOpen(screen)) keyboard.close();
        if (ControllerBinding.START.state().justPressed && !keyboard.isOpen(screen)) {
            if (screen == null) {
                if (minecraft.player != null) minecraft.displayInGameMenu();
            } else if (screen instanceof GuiContainer) {
                minecraft.player.closeScreen();
            } else if (screen instanceof GuiIngameMenu || screen instanceof LegacyPauseScreen) {
                minecraft.displayGuiScreen(null);
                minecraft.setIngameFocus();
            }
            screen = minecraft.currentScreen;
        }
        if (screen instanceof ControllerScreen && ((ControllerScreen) screen).captureControllerInput()) return;
        if (screen != null) ScreenNavigation.blockDiagonalDpad();
        navigation.update(screen);
        if (minecraft.player == null) {
            toggledKeys.clear();
            wasRiding = false;
            return;
        }
        if (screen != null) {
            if (!canToggleCrouch(minecraft.player)) toggledKeys.remove(minecraft.gameSettings.keyBindSneak);
            return;
        }
        boolean riding = minecraft.player.isRiding();
        if (wasRiding && !riding) releaseSneak();
        wasRiding = riding;
        updateCamera();
        if (ControllerBinding.CAPTURE.state().justPressed) ScreenshotToast.handle(ScreenShotHelper.saveScreenshot(minecraft.gameDir, minecraft.displayWidth, minecraft.displayHeight, minecraft.getFramebuffer()));
        for (KeyBinding keyBinding : minecraft.gameSettings.keyBindings) {
            ControllerBinding binding = ControllerMappings.get(keyBinding);
            if (binding != null) applyKeyBinding(binding.state(), keyBinding);
        }
        LegacyClientEvents.handleLegacyKeys(minecraft);
    }

    private void applyKeyBinding(BindingState state, KeyBinding keyBinding) {
        KeyBindingAccessor accessor = (KeyBindingAccessor) keyBinding;
        boolean sneak = keyBinding == minecraft.gameSettings.keyBindSneak;
        if (sneak && sneakReleased) {
            if (state.pressed) return;
            sneakReleased = false;
        }
        boolean toggled = toggledKeys.contains(keyBinding);
        if (isToggle(keyBinding)) {
            if (state.justPressed) {
                if (toggled) {
                    toggledKeys.remove(keyBinding);
                    accessor.legacy$setPressed(false);
                } else {
                    toggledKeys.add(keyBinding);
                    accessor.legacy$setPressTime(accessor.legacy$getPressTime() + 1);
                }
            } else if (state.released && !toggled) {
                accessor.legacy$setPressed(false);
            }
            if (toggledKeys.contains(keyBinding)) accessor.legacy$setPressed(true);
            return;
        }
        if (toggled && sneak && LegacyOptions.controllerToggleCrouch && !state.released) {
            accessor.legacy$setPressed(true);
            return;
        }
        if (toggledKeys.remove(keyBinding)) accessor.legacy$setPressed(false);
        boolean attack = keyBinding == minecraft.gameSettings.keyBindAttack;
        boolean creativeBlock = attack && minecraft.player.capabilities.isCreativeMode && minecraft.objectMouseOver != null && minecraft.objectMouseOver.typeOfHit == RayTraceResult.Type.BLOCK;
        if (state.canClick() && (!creativeBlock || state.justPressed)) accessor.legacy$setPressTime(accessor.legacy$getPressTime() + 1);
        if (state.pressed && (state.canClick() || state.crossedTime(0))) accessor.legacy$setPressed(true);
        else if (state.released) accessor.legacy$setPressed(false);
        if (!state.pressed) return;
        if (keyBinding == minecraft.gameSettings.keyBindTogglePerspective || keyBinding == minecraft.gameSettings.keyBindUseItem) state.block();
        else if (attack) state.onceClick(-state.getDefaultDelay() * (minecraft.player.capabilities.disableDamage ? 3 : 5));
    }

    private boolean isToggle(KeyBinding keyBinding) {
        GameSettings settings = minecraft.gameSettings;
        if (keyBinding == settings.keyBindSneak) return LegacyOptions.controllerToggleCrouch && canToggleCrouch(minecraft.player);
        if (keyBinding == settings.keyBindSprint) return LegacyOptions.controllerToggleSprint;
        if (keyBinding == settings.keyBindUseItem) return LegacyOptions.controllerToggleUse;
        if (keyBinding == settings.keyBindAttack) return LegacyOptions.controllerToggleAttack;
        return false;
    }

    public static boolean canToggleCrouch(EntityPlayer player) {
        return player == null || !player.capabilities.isFlying && !player.isRiding() && (!player.isInWater() || player.onGround);
    }

    public boolean keepsCrouch(EntityPlayer player) {
        return toggledKeys.contains(minecraft.gameSettings.keyBindSneak) && canToggleCrouch(player);
    }

    public void releaseSneak() {
        KeyBinding sneak = minecraft.gameSettings.keyBindSneak;
        toggledKeys.remove(sneak);
        ((KeyBindingAccessor) sneak).legacy$setPressed(false);
        ControllerBinding binding = ControllerMappings.get(sneak);
        sneakReleased = binding != null && binding.state().pressed;
    }

    private void updateCamera() {
        BindingState.Axis stick = ControllerBinding.RIGHT_STICK.axis();
        if (!stick.pressed || !minecraft.inGameHasFocus || !Display.isActive()) return;
        double speed = Math.pow(LegacyOptions.controllerSensitivity * 0.6 + 0.2, 3) * 7.5 * inputTicks;
        minecraft.player.turn((float) (getCameraCurve(stick.getSmoothX()) * speed), (float) (-getCameraCurve(stick.getSmoothY()) * speed * (LegacyOptions.invertYController ? -1 : 1)));
    }

    private static float getCameraCurve(float value) {
        return LegacyOptions.linearCameraMovement ? value : value * value * Math.signum(value);
    }

    public static void simulateScreenKey(GuiScreen screen, int key) {
        try {
            ((GuiScreenAccessor) screen).legacy$keyTyped('\0', key);
            LegacySounds.afterKey(screen, key);
        } catch (IOException exception) {
            Legacy4J.LOGGER.warn("Failed to simulate key {}", key, exception);
        }
    }
}
