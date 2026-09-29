package wily.legacy.client.control;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import net.minecraft.client.InputType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.ComponentPath;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.Util;
import net.minecraft.util.Mth;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import org.lwjgl.sdl.SDLMouse;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import wily.factoryapi.FactoryEvent;
import wily.factoryapi.base.Stocker;
import wily.factoryapi.base.client.UIAccessor;
import wily.factoryapi.util.ListMap;
import wily.legacy.Legacy4J;
import wily.legacy.Legacy4JClient;
import wily.legacy.client.LegacyOptions;
import wily.legacy.client.LegacyTipManager;
import wily.legacy.client.ReplayCompat;
import wily.legacy.client.control.navigation.LegacyMenuAccess;
import wily.legacy.mixin.base.client.KeyboardHandlerAccessor;
import wily.legacy.mixin.base.client.MouseHandlerAccessor;
import wily.legacy.util.client.LegacySoundUtil;

import java.util.*;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;
import java.util.function.Predicate;


public class ControllerManager {
    public static final ListMap<String, ControllerHandler> handlers = ListMap.<String, ControllerHandler>builder().put("none", ControllerHandler.EMPTY).put("sdl3", SDLControllerHandler.getInstance()).build();
    public static final Codec<ControllerHandler> HANDLER_CODEC = Codec.either(handlers.createCodec(Codec.STRING), Codec.INT.xmap(handlers::getByIndex, handlers::indexOf)).xmap(e -> e.left().orElseGet(e.right()::get), Either::left);

    private static final ControllerManager instance = new ControllerManager();

    public static final Component CONTROLLER_DETECTED = Component.translatable("legacy.controller.detected");
    public static final Component CONTROLLER_DISCONNECTED = Component.translatable("legacy.controller.disconnected");
    private static final float FAST_MOVE_SPEED = 0.09F;
    private static final float MINIMUM_SPEED = 0.04F;
    private static final float DIAGONAL_SPEED = 0.4F;
    private static final float ANGLE8 = 45F * Mth.DEG_TO_RAD;
    private static final float ANGLE16 = 22.5F * Mth.DEG_TO_RAD;
    private static final int MAX_INPUT_TICKS = 32;
    private static final long MAX_QUEUED_UPDATE_TIME = 1000L;
    public Controller connectedController = null;
    private final Map<Integer, String> controllerNames = new HashMap<>();
    private int activeControllerSlot = -1;
    public boolean isCursorDisabled = false;
    public boolean resetCursor = false;
    public boolean simulateShift = false;
    public boolean canChangeSlidersValue = true;
    public boolean isControllerSimulatingInput = false;
    public boolean blockNextCharType = false;
    protected Minecraft minecraft;
    protected boolean isControllerTheLastInput = false;
    private KeyMapping[] orderedKeyMappings;
    private KeyMapping controllerDebugOverlayKey;
    private ScheduledExecutorService poller;
    private final AtomicBoolean updateQueued = new AtomicBoolean();
    private final AtomicLong updateSequence = new AtomicLong();
    private volatile long updateQueuedAt;
    private long lastPollError;
    private long lastInputMillis;
    private int inputTicks = 1;
    private final GyroInput gyroInput = new GyroInput();
    private final float[] gyroVelocity = new float[3];
    private Controller gyroController;

    public static ControllerHandler getHandler() {
        return LegacyControlsOptions.selectedControllerHandler.get();
    }

    public static ControllerManager getInstance() {
        return instance;
    }

    public Component getControllerDisplayName(int jid) {
        String name = controllerNames.get(jid);
        if (activeControllerSlot == jid && connectedController != null) name = connectedController.getName();
        if (name == null) return Component.literal(String.valueOf(jid + 1));
        MutableComponent display = Component.literal(jid + 1 + " - " + name);
        if (activeControllerSlot != jid && !getHandler().isValidController(jid)) display.append(" (").append(CONTROLLER_DISCONNECTED).append(")");
        return display;
    }

    public static void updatePlayerCamera(BindingState.Axis stick, Controller controller) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!minecraft.mouseHandler.isMouseGrabbed() || !minecraft.isWindowActive() || minecraft.gui.screen() != null || !stick.pressed || minecraft.player == null) return;
        double f = Math.pow(LegacyControlsOptions.controllerSensitivity.get() * 0.6 + 0.2, 3) * 7.5f * getInstance().getInputScale() * (minecraft.player.isScoping() ? 0.125 : 1.0);
        minecraft.player.turn(getCameraCurve(stick.getSmoothX()) * f, getCameraCurve(stick.getSmoothY()) * f * (LegacyControlsOptions.invertYController.get() ? -1 : 1));
    }

    public static float getCameraCurve(float f) {
        if (LegacyControlsOptions.linearCameraMovement.get()) return f;
        return f * f * Math.signum(f);
    }

    private void updateGyroCamera() {
        if (connectedController == null) return;
        if (gyroController != connectedController) {
            gyroController = connectedController;
            gyroInput.reset();
        }
        boolean elytraControls = LegacyControlsOptions.gyroElytraControls.get();
        boolean aimControls = LegacyControlsOptions.gyroAimControls.get();
        boolean enabled = (elytraControls || aimControls) && minecraft.isWindowActive();
        connectedController.setGyroEnabled(enabled);
        if (!enabled || !connectedController.readGyro(gyroVelocity)) {
            gyroInput.stop();
            return;
        }
        boolean steering = minecraft.player != null && (elytraControls && minecraft.player.isFallFlying() || aimControls && isAiming(minecraft.player)) && minecraft.gui.screen() == null
                && minecraft.mouseHandler.isMouseGrabbed() && !minecraft.isPaused() && minecraft.getCameraEntity() == minecraft.player;
        if (!steering && minecraft.gui.screen() == null) {
            gyroInput.stop();
            return;
        }
        gyroInput.update(gyroVelocity[0], gyroVelocity[1], gyroVelocity[2], System.nanoTime(), steering);
        if (!steering) return;
        double sensitivity = LegacyControlsOptions.gyroSensitivity.get() / 100.0 / 0.15;
        double yaw = gyroInput.yawDelta * sensitivity;
        double pitch = gyroInput.pitchDelta * sensitivity * (LegacyControlsOptions.invertGyroY.get() ? -1 : 1);
        if (yaw == 0 && pitch == 0) return;
        minecraft.player.turn(yaw, pitch);
        setControllerTheLastInput(true);
        minecraft.getFramerateLimitTracker().onInputReceived();
    }

    private static boolean isAiming(Player player) {
        if (player.isUsingItem()) {
            ItemUseAnimation animation = player.getUseItem().getUseAnimation();
            if (animation == ItemUseAnimation.BOW || animation == ItemUseAnimation.CROSSBOW || animation == ItemUseAnimation.TRIDENT || animation == ItemUseAnimation.SPEAR || animation == ItemUseAnimation.SPYGLASS) return true;
        }
        return CrossbowItem.isCharged(player.getMainHandItem()) || CrossbowItem.isCharged(player.getOffhandItem());
    }

    public void setup(Minecraft minecraft) {
        this.minecraft = minecraft;
        this.orderedKeyMappings = minecraft.options.keyMappings.clone();
    }

    public void afterConfigLoad() {
        updateCursorInputMode();
        restartPoller();
    }

    public synchronized void restartPoller() {
        if (minecraft == null) return;
        if (poller != null) poller.shutdownNow();
        resetControllerUpdates();
        poller = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread thread = new Thread(r, "Legacy4J Controller Poller");
            thread.setDaemon(true);
            return thread;
        });
        poller.scheduleWithFixedDelay(this::queueControllerUpdate, 0, getPollIntervalMs(), TimeUnit.MILLISECONDS);
    }

    private long getPollIntervalMs() {
        return Mth.clamp(LegacyControlsOptions.controllerPollingRate.get(), 1, 16);
    }

    private void queueControllerUpdate() {
        if (!minecraft.isRunning()) return;
        long now = Util.getMillis();
        if (!updateQueued.compareAndSet(false, true)) {
            if (now - updateQueuedAt < MAX_QUEUED_UPDATE_TIME) return;
            updateQueued.set(false);
            if (!updateQueued.compareAndSet(false, true)) return;
        }
        updateQueuedAt = now;
        long sequence = updateSequence.incrementAndGet();
        try {
            minecraft.execute(() -> {
                try {
                    updateController();
                } catch (RuntimeException e) {
                    warnControllerPoll(e);
                } finally {
                    if (updateSequence.get() == sequence) updateQueued.set(false);
                }
            });
        } catch (RuntimeException e) {
            if (updateSequence.get() == sequence) updateQueued.set(false);
            warnControllerPoll(e);
        }
    }

    private void resetControllerUpdates() {
        updateSequence.incrementAndGet();
        updateQueued.set(false);
    }

    private void updateController() {
        updateInputTiming();
        getHandler().init();
        if (!minecraft.isRunning() || !getHandler().update()) return;
        Setup.EVENT.invoker.accept(ControllerManager.this);
        if (!getHandler().isValidController(LegacyControlsOptions.selectedController.get())) {
            if (connectedController != null) {
                connectedController.disconnect(ControllerManager.this);
                safeDisconnect();
            }
            return;
        }
        if (connectedController == null && (connectedController = getHandler().getController(LegacyControlsOptions.selectedController.get())) != null) {
            activeControllerSlot = LegacyControlsOptions.selectedController.get();
            controllerNames.put(activeControllerSlot, connectedController.getName());
            connectedController.connect(ControllerManager.this);
        }
        if (connectedController != null) {
            getHandler().setup(ControllerManager.this);
            updateGyroCamera();
        }
    }

    private void warnControllerPoll(RuntimeException e) {
        long now = Util.getMillis();
        if (now - lastPollError < 5000L) return;
        lastPollError = now;
        Legacy4J.LOGGER.warn("Controller update failed", e);
    }

    private void updateInputTiming() {
        long now = Util.getMillis();
        inputTicks = lastInputMillis == 0L ? 1 : Mth.clamp((int) (now - lastInputMillis), 1, MAX_INPUT_TICKS);
        lastInputMillis = now;
    }

    public int getInputTicks() {
        return inputTicks;
    }

    public float getInputScale() {
        return inputTicks;
    }

    public void setPointerPos(double x, double y) {
        setRawPointerPos(x * getGuiScaleX(), y * getGuiScaleY());
    }

    public void setRawPointerPos(double x, double y) {
        setRawPointerPos(x, y, isControllerTheLastInput() && LegacyControlsOptions.controllerVirtualCursor.get());
    }

    public void setRawPointerPos(double x, double y, boolean onlyVirtual) {
        Window window = minecraft.getWindow();
        if (minecraft.gui.screen() instanceof LegacyMenuAccess<?> a && LegacyControlsOptions.limitCursor.get()) {
            ScreenRectangle rect = a.getMenuRectangleLimit();
            double scaleX = getGuiScaleX();
            double scaleY = getGuiScaleY();
            minecraft.mouseHandler.xpos = Mth.clamp(x, rect.left() * scaleX,rect.right() * scaleX);
            minecraft.mouseHandler.ypos = Mth.clamp(y, rect.top() * scaleY, rect.bottom() * scaleY);
        } else {
            minecraft.mouseHandler.xpos = Mth.clamp(x, 0, window.getScreenWidth());
            minecraft.mouseHandler.ypos = Mth.clamp(y, 0, window.getScreenHeight());
        }
        if (!onlyVirtual) {
            SDLMouse.SDL_WarpMouseInWindow(window.handle(), (float) x, (float) y);
        }
    }

    public void safeDisconnect() {
        if (connectedController == null) return;
        setControllerTheLastInput(false);
        if (isCursorDisabled && !getCursorMode().isNever()) enableCursor();
        updateBindings(Controller.EMPTY);
        connectedController = null;
        activeControllerSlot = -1;
        Screen screen = minecraft.gui.screen();
        if (!isCursorDisabled && screen != null) minecraft.execute(() -> UIAccessor.of(screen).reloadUI());
    }

    public void connectTo(int jid) {
        resetControllerUpdates();
        if (connectedController != null) connectedController.disconnect(this);
        if (getHandler().isValidController(jid)) {
            Controller controller = getHandler().getController(jid);
            if (controller != null) {
                connectedController = controller;
                activeControllerSlot = jid;
                controllerNames.put(jid, controller.getName());
                controller.connect(this);
			    if (controller.hasLED()) {
                    controller.setLED(
                            LegacyControlsOptions.controllerLedRed.get().byteValue(),
                            LegacyControlsOptions.controllerLedGreen.get().byteValue(),
                            LegacyControlsOptions.controllerLedBlue.get().byteValue()
                    );
                }
            } else safeDisconnect();
        } else safeDisconnect();
    }

    public void updateHandler(ControllerHandler handler) {
        if (connectedController != null && connectedController.getHandler() != handler) {
            connectTo(LegacyControlsOptions.selectedController.get());
        }
    }

    public synchronized void updateBindings() {
        updateBindings(minecraft.isWindowActive() ? connectedController : Controller.EMPTY);
    }

    public synchronized void updateBindings(Controller controller) {
        Arrays.sort(orderedKeyMappings, Comparator.comparingInt(mapping -> LegacyKeyMapping.of(mapping).getBinding() == null ? 2 : LegacyKeyMapping.of(mapping).getBinding().isSpecial() ? 0 : 1));

        ControllerUpdate.PRE_EVENT.invoker.accept(controller);

        for (ControllerBinding<?> binding : ControllerBinding.map.values()) {
            BindingState state = binding.state();
            state.update(controller);
            BindingUpdate.EVENT.invoker.accept(state);
            if (LegacyTipManager.getActualTip() != null) LegacyTipManager.getActualTip().bindingStateTick(state);

            if (state.pressed) {
                setControllerTheLastInput(true);
                minecraft.getFramerateLimitTracker().onInputReceived();
            }

            if (getCursorMode().isAuto() && state.pressed && !isCursorDisabled) tryDisableCursor();

			if (controller.hasLED())
                controller.setLED(
                        LegacyControlsOptions.controllerLedRed.get().byteValue(),
                        LegacyControlsOptions.controllerLedGreen.get().byteValue(),
                        LegacyControlsOptions.controllerLedBlue.get().byteValue()
                );

            if (state.is(ControllerBinding.START) && state.justPressed)
                if (minecraft.gui.screen() == null) minecraft.pauseGame(false);
                else if (minecraft.gui.screen() instanceof AbstractContainerScreen<?> || minecraft.gui.screen() instanceof PauseScreen)
                    minecraft.gui.screen().onClose();

            s:
            if (minecraft.gui.screen() != null) {
                if (state.pressed && state.canClick()) {
                    minecraft.setLastInputType(InputType.KEYBOARD_ARROW);
                    minecraft.gui.screen().afterKeyboardAction();
                }
                ControllerListener.of(minecraft.gui.screen()).bindingStateTick(state);
                if (minecraft.gui.screen() == null) break s;

                if (!isCursorDisabled) {
                    double sensitivity = LegacyControlsOptions.interfaceSensitivity.get() * 2;
                    double affectY = Mth.clamp((sensitivity - 0.4) * 1.67, 0, 1);

                    if (state.is(ControllerBinding.LEFT_STICK) && state instanceof BindingState.Axis stick && state.pressed) {
                        double moveX;
                        double moveY;
                        double moveSensitivity = LegacyControlsOptions.interfaceSensitivity.get() * 0.5 * getInputScale();

                        if (LegacyControlsOptions.legacyCursor.get()) {
                            double deadzone = stick.getDeadZone();
                            double deadzoneY = Math.max(deadzone, Mth.lerp(affectY, 1, 0.35));
                            double absX = Math.abs(stick.x);
                            double absY = Math.abs(stick.y);
                            double deltaLength = Mth.length(stick.x, stick.y) * sensitivity;

                            double angle = Math.atan2(stick.y, stick.x);
                            float snapAngle = deltaLength > FAST_MOVE_SPEED ?
                                    Math.round(angle / ANGLE16) * ANGLE16 :
                                    Math.round(angle / ANGLE8) * ANGLE8;
                            double snapX = Math.cos(snapAngle) * absX;
                            double snapY = Math.sin(snapAngle) * absY;
                            double speed = Mth.lerp(Math.max(Math.abs(snapX) + Math.abs(snapY) - 1, 0) * 1.41, 1, DIAGONAL_SPEED);

                            double speedY = Mth.lerp(affectY * absY, 0.5, 1);

                            double x = snapX * speed * moveSensitivity;
                            double y = snapY * speed * moveSensitivity;
                            moveX = Math.min(absX, 1) > deadzone ? (absX < MINIMUM_SPEED ? MINIMUM_SPEED * Math.signum(x) : x) : 0;
                            moveY = Math.min(absY, 1) > deadzoneY ? (absY < MINIMUM_SPEED ? MINIMUM_SPEED * Math.signum(y) : y * speedY) : 0;
                        } else {
                            moveX = stick.x * moveSensitivity;
                            moveY = stick.y * moveSensitivity;
                        }
                        setRawPointerPos(minecraft.mouseHandler.xpos() + moveX * getGuiScaleX(),
                                minecraft.mouseHandler.ypos() + moveY * getGuiScaleY());
                    }

                    if (minecraft.gui.screen() instanceof LegacyMenuAccess<?> menu) {
                        if (state.is(ControllerBinding.LEFT_STICK) && state.released)
                            centerPointerOnHovered(menu);
                    }

                    if (state.is(ControllerBinding.LEFT_TRIGGER) && state.justPressed && minecraft.gui.screen() instanceof LegacyMenuAccess<?> m && m.getMenu().getCarried().getCount() > 1) {
                        if (minecraft.gui.screen().isDragging()) {
                            minecraft.gui.screen().mouseReleased(getMouseEvent(InputConstants.MOUSE_BUTTON_LEFT));
                            minecraft.gui.screen().setDragging(false);
                        } else {
                            minecraft.gui.screen().mouseClicked(getMouseEvent(InputConstants.MOUSE_BUTTON_LEFT), false);
                            minecraft.gui.screen().mouseDragged(getMouseEvent(InputConstants.MOUSE_BUTTON_LEFT), 0, 0);
                            minecraft.gui.screen().setDragging(true);
                        }
                    }
                    if (minecraft.gui.screen().isDragging() && (state.is(ControllerBinding.LEFT_STICK) || state.is(ControllerBinding.DPAD_DOWN) || state.is(ControllerBinding.DPAD_LEFT) || state.is(ControllerBinding.DPAD_RIGHT) || state.is(ControllerBinding.DPAD_UP)) && state.pressed)
                        minecraft.gui.screen().mouseDragged(getMouseEvent(InputConstants.MOUSE_BUTTON_LEFT), 0, 0);

                    if (state.is(ControllerBinding.UP_BUTTON) && state.justPressed && minecraft.gui.screen() instanceof LegacyMenuAccess<?> a && a.isMouseDragging()) {
                        minecraft.gameMode.handleContainerInput(a.getMenu().containerId, a.getHoveredSlot().index, 0, ContainerInput.QUICK_MOVE, minecraft.player);
                        minecraft.gui.screen().mouseDragged(getMouseEvent(InputConstants.MOUSE_BUTTON_LEFT), 0, 0);
                        LegacySoundUtil.playSimpleUISound(SoundEvents.UI_BUTTON_CLICK.value(), 1.0f);
                    }
                    int mouseClick = ControllerListener.of(minecraft.gui.screen()).getBindingMouseClick(state);
                    if (mouseClick >= 0 &&
                            (!state.is(ControllerBinding.LEFT_TRIGGER) || (minecraft.gui.screen() instanceof LegacyMenuAccess<?> a && a.isOutsideClick(mouseClick)))) {
                        isControllerSimulatingInput = true;
                        if (state.pressed && state.onceClick(true))
                            ((MouseHandlerAccessor) minecraft.mouseHandler).pressMouse(minecraft.getWindow().handle(), new MouseButtonInfo(mouseClick, 0), 1);
                        else if (state.released)
                            ((MouseHandlerAccessor) minecraft.mouseHandler).pressMouse(minecraft.getWindow().handle(), new MouseButtonInfo(mouseClick, 0), 0);
                        isControllerSimulatingInput = false;
                    }
                }

                ControllerBinding<?> cursorBinding = LegacyKeyMapping.of(Legacy4JClient.keyToggleCursor).getBinding();
                if (cursorBinding != null && state.is(cursorBinding) && state.canClick()) toggleCursor();
                ControllerListener.of(minecraft.gui.screen()).simulateKeyAction(this, state);
                if (state.is(ControllerBinding.RIGHT_STICK) && state instanceof BindingState.Axis stick && Math.abs(stick.y) > Math.abs(stick.x) && state.pressed && state.canClick())
                    minecraft.gui.screen().mouseScrolled(getPointerX(), getPointerY()/*? if >1.20.1 {*/, 0/*?}*/, Math.signum(-stick.y));

                Predicate<Predicate<BindingState.Axis>> isStickAnd = s ->
                        state.is(ControllerBinding.LEFT_STICK) && state instanceof BindingState.Axis stick && s.test(stick) &&
                        ((isCursorDisabled || LegacyControlsOptions.interfaceSensitivity.get() == 0) && (state.pressed && state.canClick() || state.released) || LegacyControlsOptions.interfaceSensitivity.get() > 0 && LegacyControlsOptions.legacyCursor.get() && !isCursorDisabled && !stick.isBlocked() && stick.getSmoothMagnitude() >= 0.15f && stick.getSmoothMagnitude() < 0.3f && state.crossedTime(state.getDefaultDelay() / 2) && isHoveringWidget());
                if (isStickAnd.test(s -> s.y < 0 && -s.y > Math.abs(s.x)))
                    simulateKeyAction(InputConstants.KEY_UP, InputConstants.KEYCODE_UP, state, !state.released, false);
                else if (isStickAnd.test(s -> s.y > 0 && s.y > Math.abs(s.x)))
                    simulateKeyAction(InputConstants.KEY_DOWN, InputConstants.KEYCODE_DOWN, state, !state.released, false);
                else if (isStickAnd.test(s -> s.x > 0 && s.x > Math.abs(s.y)))
                    simulateKeyAction(InputConstants.KEY_RIGHT, InputConstants.KEYCODE_RIGHT, state, !state.released, false);
                else if (isStickAnd.test(s -> s.x < 0 && -s.x > Math.abs(s.y)))
                    simulateKeyAction(InputConstants.KEY_LEFT, InputConstants.KEYCODE_LEFT, state, !state.released, false);

                if (state.is(ControllerBinding.DPAD_UP))
                    simulateKeyAction(InputConstants.KEY_UP, InputConstants.KEYCODE_UP, state);
                else if (state.is(ControllerBinding.DPAD_DOWN))
                    simulateKeyAction(InputConstants.KEY_DOWN, InputConstants.KEYCODE_DOWN, state);
                else if (state.is(ControllerBinding.DPAD_RIGHT))
                    simulateKeyAction(InputConstants.KEY_RIGHT, InputConstants.KEYCODE_RIGHT, state);
                else if (state.is(ControllerBinding.DPAD_LEFT))
                    simulateKeyAction(InputConstants.KEY_LEFT, InputConstants.KEYCODE_LEFT, state);

            }
        }

        for (KeyMapping keyMapping : orderedKeyMappings) {
            if (LegacyKeyMapping.of(keyMapping).getBinding() == null) break;
            BindingState state = LegacyKeyMapping.of(keyMapping).getBinding().state();
            Screen screen;
            if (minecraft.gui.screen() == null || (screen = minecraft.gui.screen()) instanceof PauseScreen/*? if >1.20.1 {*/ && !((PauseScreen) screen).showsPauseMenu()/*?}*/) {
                if (state.is(ControllerBinding.START) && state.pressed) {
                    keyMapping.setDown(false);
                } else {
                    if (handleDebugKeyMapping(keyMapping, state)) continue;
                    boolean breakingCreativeBlock = keyMapping == minecraft.options.keyAttack && minecraft.player != null && minecraft.player.getAbilities().instabuild
                            && minecraft.hitResult != null && minecraft.hitResult.getType() == HitResult.Type.BLOCK;
                    if (state.canClick() && (!breakingCreativeBlock || state.justPressed)) keyMapping.clickCount++;
                    if (state.pressed && state.canDownKeyMapping(keyMapping)) keyMapping.setDown(true);
                    else if (state.canReleaseKeyMapping(keyMapping)) keyMapping.setDown(false);
                    if (state.pressed) {
                        if (state.canBlock(keyMapping)) state.block();
                        else if (keyMapping == minecraft.options.keyAttack)
                            state.onceClick(-state.getDefaultDelay() * (minecraft.player.getAbilities().invulnerable ? 3 : 5));
                    }
                }
            }
        }

        ControllerBinding<?> binding = LegacyKeyMapping.of(minecraft.options.keyScreenshot).getBinding();
        if (binding != null && binding.state().justPressed) {
            Screenshot.grab(this.minecraft.gameDirectory, this.minecraft.gameRenderer.mainRenderTarget(), component -> this.minecraft.execute(() -> minecraft.gui.hud.getChat().addClientSystemMessage(component)));
        }

        if (minecraft.gui.screen() != null) ControllerListener.of(minecraft.gui.screen()).controllerTick(controller);
        if (LegacyTipManager.getActualTip() != null) LegacyTipManager.getActualTip().controllerTick(controller);

        ControllerUpdate.POST_EVENT.invoker.accept(controller);
    }

    private boolean handleDebugKeyMapping(KeyMapping keyMapping, BindingState state) {
        if (!isDebugKeyMapping(keyMapping)) return false;
        if (keyMapping == minecraft.options.keyDebugOverlay) {
            if (state.justPressed && !state.isBlocked()) {
                minecraft.debugEntries.toggleDebugOverlay();
                controllerDebugOverlayKey = null;
                state.block();
            }
            return true;
        }
        if (keyMapping == minecraft.options.keyDebugCrash) return true;
        if (state.justPressed && !state.isBlocked()) {
            boolean wasOverlayVisible = minecraft.debugEntries.isOverlayVisible();
            boolean shouldCloseOverlay = wasOverlayVisible && keyMapping == controllerDebugOverlayKey;
            KeyEvent event = createKeyEvent(keyMapping);
            if (((KeyboardHandlerAccessor) minecraft.keyboardHandler).invokeHandleDebugKeys(event)) {
                state.block();
                if (shouldCloseOverlay) {
                    minecraft.debugEntries.setOverlayVisible(false);
                    controllerDebugOverlayKey = null;
                } else if (!wasOverlayVisible && minecraft.debugEntries.isOverlayVisible()) {
                    controllerDebugOverlayKey = keyMapping;
                }
            }
        }
        return true;
    }

    private boolean isDebugKeyMapping(KeyMapping keyMapping) {
        if (keyMapping == minecraft.options.keyDebugOverlay) return true;
        for (KeyMapping debugKey : minecraft.options.debugKeys)
            if (keyMapping == debugKey) return true;
        return false;
    }

    private KeyEvent createKeyEvent(KeyMapping keyMapping) {
        InputConstants.Key key = LegacyKeyMapping.of(keyMapping).getKey();
        return new KeyEvent(key.getValue(), 0, 0);
    }

    public boolean isHoveringWidget() {
        return (minecraft.gui.screen() instanceof LegacyMenuAccess<?> menu && menu.findHoveredSlot() != null) || minecraft.gui.screen().getChildAt(getPointerX(), getPointerY()).isPresent();
    }

    public void centerPointerOnHovered(LegacyMenuAccess<?> menu) {
        if (!menu.movePointerToSlot(menu.findHoveredSlot()))
            minecraft.gui.screen().getChildAt(getPointerX(), getPointerY()).ifPresent(listener -> ComponentPath.path(listener, minecraft.gui.screen()).applyFocus(true));
    }

    public void simulateKeyAction(Predicate<BindingState> canSimulate, int key, int keyCode, BindingState state) {
        simulateKeyAction(canSimulate, key, keyCode, state, false);
    }
    

    public void simulateKeyAction(Predicate<BindingState> canSimulate, int key, int keyCode, BindingState state, boolean onlyScreen) {
        boolean clicked = state.pressed && state.canClick();
        if (canSimulate.test(state) && (!ControllerListener.of(minecraft.gui.screen()).onceClickBindings(state) || state.released || state.onceClick(true))) {
            simulateKeyAction(key, keyCode, state, clicked, onlyScreen);
        }
    }

    public void simulateKeyAction(int key, int keyCode, BindingState state) {
        simulateKeyAction(key, keyCode, state, false);
    }

    public void simulateKeyAction(int key, int keyCode, BindingState state, boolean onlyScreen) {
        simulateKeyAction(key, keyCode, state, state.pressed && state.canClick(), onlyScreen);
    }

    public void simulateKeyAction(int key, int keyCode, BindingState state, boolean canPress, boolean onlyScreen) {
        if (canPress) simulateKeyAction(key, keyCode, true, onlyScreen);
        else if (state.released) simulateKeyAction(key, keyCode, false, onlyScreen);
    }

    public void simulateKeyAction(int key, int keyCode, boolean press, boolean onlyScreen) {
        isControllerSimulatingInput = true;
        if (onlyScreen) simulateScreenKeyAction(key, keyCode, press);
        else
            ((KeyboardHandlerAccessor) minecraft.keyboardHandler).invokeKeyPress(minecraft.getWindow().handle(), press ? 1 : 0, new KeyEvent(key, keyCode, 0));
        isControllerSimulatingInput = false;
    }

    public void simulateScreenKeyAction(int key, int keyCode, boolean press) {
        if (press) minecraft.gui.screen().keyPressed(new KeyEvent(key, keyCode, 0));
        else minecraft.gui.screen().keyReleased(new KeyEvent(key, keyCode, 0));
    }

    public double getGuiScaleX() {
        return (double) minecraft.getWindow().getScreenWidth() / minecraft.getWindow().getGuiScaledWidth();
    }

    public double getGuiScaleY() {
        return (double) minecraft.getWindow().getScreenHeight() / minecraft.getWindow().getGuiScaledHeight();
    }

    public double getPointerX() {
        return minecraft.mouseHandler.xpos() / getGuiScaleX();
    }

    public double getPointerY() {
        return minecraft.mouseHandler.ypos() / getGuiScaleY();
    }

    protected MouseButtonEvent getMouseEvent(int button) {
        return new MouseButtonEvent(getPointerX(), getPointerY(), new MouseButtonInfo(button, 0));
    }

    public ScreenRectangle getPointerRectangle() {
        return new ScreenRectangle(Math.round(getVisualPointerX() - 4), Math.round(getVisualPointerY() - 4), 8, 8);
    }

    public float getVisualPointerX() {
        return (float) Math.round(minecraft.mouseHandler.xpos()) * minecraft.getWindow().getGuiScaledWidth() / minecraft.getWindow().getScreenWidth();
    }

    public float getVisualPointerY() {
        return (float) Math.round(minecraft.mouseHandler.ypos()) * minecraft.getWindow().getGuiScaledHeight() / minecraft.getWindow().getScreenHeight();
    }

    public <T extends BindingState> T getButtonState(ControllerBinding<T> button) {
        return button.state();
    }

    public boolean allowCursorAtFirstInventorySlot() {
        return (isControllerTheLastInput() && LegacyControlsOptions.controllerCursorAtFirstInventorySlot.get()) || (!isControllerTheLastInput() && LegacyOptions.cursorAtFirstInventorySlot.get());
    }

    public void tryDisableCursor() {
        if (getCursorMode().isAlways() || minecraft.gui.screen() == null || minecraft.gui.screen() instanceof ControllerListener e && !e.disableCursorOnInit())
            return;
        disableCursor();
    }

    public void disableCursor() {
        setCursorInputMode(true);
        isCursorDisabled = true;
    }

    public void resetCursor() {
        if (!resetCursor || isCursorDisabled) return;
        if (allowCursorAtFirstInventorySlot() && minecraft.gui.screen() instanceof LegacyMenuAccess<?> a) {
            for (Slot slot : a.getMenu().slots) {
                if (slot.getContainerSlot() == 0 && (minecraft.player == null || slot.container == minecraft.player.getInventory())) {
                    a.movePointerToSlot(slot);
                    break;
                }
            }
        }
        resetCursor = false;
    }

    public void enableCursorAndScheduleReset() {
        enableCursor();
        resetCursor = true;
    }

    public void enableCursor() {
        isCursorDisabled = false;
        updateCursorInputMode();
    }

    public void toggleCursor() {
        setCursorMode(LegacyControlsOptions.CursorMode.values()[Stocker.cyclic(0, getCursorMode().ordinal() + 1, LegacyControlsOptions.CursorMode.values().length)]);
        updateCursorMode();
    }

    public void updateCursorMode() {
        switch (getCursorMode()) {
            case ALWAYS -> enableCursor();
            case NEVER -> {
                tryDisableCursor();
                if (minecraft.gui.screen() != null) UIAccessor.of(minecraft.gui.screen()).reloadUI();
            }
        }
    }

    public LegacyControlsOptions.CursorMode getCursorMode() {
        return LegacyControlsOptions.cursorMode.get();
    }

    public void setCursorMode(LegacyControlsOptions.CursorMode cursorMode) {
        LegacyControlsOptions.cursorMode.set(cursorMode);
        LegacyControlsOptions.cursorMode.save();
    }

    public boolean isControllerTheLastInput() {
        return isControllerTheLastInput;
    }

    public void setControllerTheLastInput(boolean controllerTheLastInput) {
        if (isControllerTheLastInput != controllerTheLastInput) {
            isControllerTheLastInput = controllerTheLastInput;
            updateCursorInputMode();
        }
    }

    public void setCursorInputMode(boolean hidden) {
        if (hidden) {
            SDLMouse.SDL_HideCursor();
        } else {
            SDLMouse.SDL_ShowCursor();
        }
    }

    public void updateCursorInputMode() {
        if (!minecraft.mouseHandler.isMouseGrabbed()) setCursorInputMode(!ReplayCompat.isRendering() && !LegacyOptions.hasSystemCursor());
    }

    public static Vec2 rumbleIntensityFromTarget(Vec3 pos, Vec2 rot, Vec3 targetPos, double maxDistance, float separationFactor) {
        double distance = pos.distanceTo(targetPos);

        if (distance >= maxDistance || distance < 0.0001)
            return Vec2.ZERO;

        Vec3 sub = targetPos.subtract(pos);

        double baseIntensity = 1.0 - (distance / maxDistance);

        double yawRad = Math.toRadians(rot.y);
        double pitchRad = Math.toRadians(rot.x);

        double rightX = Math.cos(yawRad);
        double rightZ = Math.sin(yawRad);

        double dirX = sub.x() / distance;
        double dirZ = sub.z() / distance;

        double sideAlignment = (dirX * rightX) + (dirZ * rightZ);

        double pitchFactor = Math.abs(Math.cos(pitchRad));
        baseIntensity *= (0.5 + 0.5 * pitchFactor);

        float left = (float) (baseIntensity * (1.0 + separationFactor * sideAlignment));
        float right = (float) (baseIntensity * (1.0 - separationFactor * sideAlignment));

        return new Vec2(Math.clamp(left, 0.0f, 1.0f), Math.clamp(right, 0.0f, 1.0f));
    }

    interface Setup extends Consumer<ControllerManager> {
        FactoryEvent<Setup> EVENT = new FactoryEvent<>(e -> m -> e.invokeAll(l -> l.accept(m)));
    }

    interface BindingUpdate extends Consumer<BindingState> {
        FactoryEvent<BindingUpdate> EVENT = new FactoryEvent<>(e -> m -> e.invokeAll(l -> l.accept(m)));
    }

    interface ControllerUpdate extends Consumer<Controller> {
        FactoryEvent<ControllerUpdate> PRE_EVENT = new FactoryEvent<>(e -> m -> e.invokeAll(l -> l.accept(m)));
        FactoryEvent<ControllerUpdate> POST_EVENT = new FactoryEvent<>(e -> m -> e.invokeAll(l -> l.accept(m)));
    }
}
