package wily.legacy.client.control;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.BufferUtils;
import org.lwjgl.LWJGLException;
import org.lwjgl.input.Cursor;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.Display;
import wily.legacy.Legacy4J;
import wily.legacy.client.LegacyOptions;
import wily.legacy.client.LegacyTips;
import wily.legacy.mixin.client.GuiScreenAccessor;

final class ScreenNavigation {
    private static final double MINIMUM_SPEED = 0.04;
    private static final double FAST_MOVE_SPEED = 0.09;
    private static final double DIAGONAL_SPEED = 0.4;
    private static final double ANGLE8 = Math.toRadians(45);
    private static final double ANGLE16 = Math.toRadians(22.5);
    private final Minecraft minecraft;
    private GuiScreen screen;
    private GuiButton focused;
    private boolean cursorDisabled;
    private boolean cursorHidden;
    private Cursor blankCursor;
    private boolean blankCursorFailed;
    private int lastMouseX = Integer.MIN_VALUE;
    private int lastMouseY = Integer.MIN_VALUE;
    private double pointerX;
    private double pointerY;
    private int[] heldClick;
    private int[] virtualMouse;

    ScreenNavigation(Minecraft minecraft) {
        this.minecraft = minecraft;
    }

    private enum Direction {
        UP(0, -1, Keyboard.KEY_UP, ControllerBinding.DPAD_UP, ControllerBinding.LEFT_STICK_UP),
        DOWN(0, 1, Keyboard.KEY_DOWN, ControllerBinding.DPAD_DOWN, ControllerBinding.LEFT_STICK_DOWN),
        LEFT(-1, 0, Keyboard.KEY_LEFT, ControllerBinding.DPAD_LEFT, ControllerBinding.LEFT_STICK_LEFT),
        RIGHT(1, 0, Keyboard.KEY_RIGHT, ControllerBinding.DPAD_RIGHT, ControllerBinding.LEFT_STICK_RIGHT);

        final int dx;
        final int dy;
        final int key;
        final ControllerBinding dpad;
        final ControllerBinding stick;

        Direction(int dx, int dy, int key, ControllerBinding dpad, ControllerBinding stick) {
            this.dx = dx;
            this.dy = dy;
            this.key = key;
            this.dpad = dpad;
            this.stick = stick;
        }
    }

    void update(GuiScreen current) {
        if (current != screen) {
            releaseClick();
            screen = current;
            focused = null;
        }
        virtualMouse = null;
        if (screen == null || !Display.isActive()) {
            setCursorHidden(false);
            lastMouseX = Integer.MIN_VALUE;
            return;
        }
        if (lastMouseX != Integer.MIN_VALUE && (Mouse.getX() != lastMouseX || Mouse.getY() != lastMouseY)) {
            cursorDisabled = false;
            ControllerManager.getInstance().setControllerTheLastInput(false);
        }
        ControllerScreen controllerScreen = screen instanceof ControllerScreen ? (ControllerScreen) screen : null;
        boolean keyNavigation = controllerScreen != null && controllerScreen.usesKeyNavigation();
        List<GuiButton> targets = keyNavigation || screen instanceof GuiContainer ? Collections.<GuiButton>emptyList() : getTargets();
        boolean navigable = keyNavigation || !targets.isEmpty();
        if (!navigable) cursorDisabled = false;
        else if (anyJustPressed()) cursorDisabled = true;
        if (cursorDisabled && !keyNavigation && !targets.contains(focused)) focused = targets.isEmpty() ? null : targets.get(0);

        if (ControllerBinding.RIGHT_BUTTON.state().justPressed && key(Keyboard.KEY_ESCAPE)) return;
        if (ControllerBinding.LEFT_BUTTON.state().justPressed && key(Keyboard.KEY_X)) return;
        if (ControllerBinding.UP_BUTTON.state().justPressed && key(Keyboard.KEY_O)) return;
        if (ControllerBinding.LEFT_BUMPER.state().canClick() && key(Keyboard.KEY_LBRACKET)) return;
        if (ControllerBinding.RIGHT_BUMPER.state().canClick() && key(Keyboard.KEY_RBRACKET)) return;

        Direction stickDirection = getStickDirection();
        for (Direction direction : Direction.values()) {
            boolean stickClick = direction == stickDirection && (cursorDisabled || keyNavigation) && direction.stick.state().canClick();
            if ((direction.dpad.state().canClick() || stickClick) && navigate(direction, keyNavigation, controllerScreen, keyNavigation ? targets : getTargets())) return;
        }
        if (controllerScreen != null) {
            if (ControllerBinding.RIGHT_STICK_UP.state().canClick()) controllerScreen.scrollList(-1);
            else if (ControllerBinding.RIGHT_STICK_DOWN.state().canClick()) controllerScreen.scrollList(1);
        }
        if (cursorDisabled && !keyNavigation && !getTargets().contains(focused)) {
            targets = getTargets();
            focused = targets.isEmpty() ? null : targets.get(0);
        }
        if (handleConfirm(keyNavigation)) return;
        if (!cursorDisabled) movePointer();
        setCursorHidden(cursorDisabled);
        if (cursorDisabled) virtualMouse = keyNavigation ? new int[]{-1, -1} : focused == null ? null : new int[]{focused.x + focused.width / 2, focused.y + focused.height / 2};
        lastMouseX = Mouse.getX();
        lastMouseY = Mouse.getY();
    }

    private boolean anyJustPressed() {
        for (ControllerBinding binding : ControllerBinding.ALL) {
            if (binding.state().justPressed) return true;
        }
        return false;
    }

    private Direction getStickDirection() {
        BindingState.Axis stick = ControllerBinding.LEFT_STICK.axis();
        if (!stick.pressed) return null;
        if (Math.abs(stick.y) > Math.abs(stick.x)) return stick.y < 0 ? Direction.UP : Direction.DOWN;
        return stick.x < 0 ? Direction.LEFT : Direction.RIGHT;
    }

    private boolean navigate(Direction direction, boolean keyNavigation, ControllerScreen controllerScreen, List<GuiButton> targets) {
        if (keyNavigation || targets.isEmpty()) return key(direction.key);
        if (focused == null) {
            focused = targets.get(0);
            return false;
        }
        if (direction.dx != 0 && focused instanceof ControllerAdjustable && ((ControllerAdjustable) focused).adjust(direction.dx)) return false;
        GuiButton next = find(focused, direction, targets);
        if (next == null && direction.dy != 0 && controllerScreen != null && controllerScreen.scrollList(direction.dy)) next = find(focused, direction, getTargets());
        if (next != null) {
            focused = next;
            return false;
        }
        return key(direction.key);
    }

    private GuiButton find(GuiButton from, Direction direction, List<GuiButton> targets) {
        double fromX = from.x + from.width / 2.0;
        double fromY = from.y + from.height / 2.0;
        GuiButton best = null;
        double bestScore = Double.MAX_VALUE;
        for (GuiButton target : targets) {
            if (target == from) continue;
            double primary = direction.dx != 0 ? (target.x + target.width / 2.0 - fromX) * direction.dx : (target.y + target.height / 2.0 - fromY) * direction.dy;
            if (primary <= 0) continue;
            double perpendicular = direction.dx != 0 ? gap(target.y, target.y + target.height, from.y, from.y + from.height) : gap(target.x, target.x + target.width, from.x, from.x + from.width);
            double score = primary + perpendicular * 2;
            if (score < bestScore) {
                bestScore = score;
                best = target;
            }
        }
        return best;
    }

    private static double gap(int min, int max, int otherMin, int otherMax) {
        if (max <= otherMin) return otherMin - max;
        if (otherMax <= min) return min - otherMax;
        return 0;
    }

    private List<GuiButton> getTargets() {
        List<GuiButton> targets = new ArrayList<>();
        for (GuiButton button : ((GuiScreenAccessor) screen).legacy$getButtonList()) {
            if (button.visible && button.enabled && button.width > 0 && button.height > 0) targets.add(button);
        }
        return targets;
    }

    private boolean handleConfirm(boolean keyNavigation) {
        BindingState confirm = ControllerBinding.DOWN_BUTTON.state();
        if (confirm.justPressed) {
            if (keyNavigation || cursorDisabled && focused == null) return key(Keyboard.KEY_RETURN);
            int[] position = cursorDisabled ? new int[]{focused.x + focused.width / 2, focused.y + focused.height / 2} : getMousePosition();
            try {
                ((GuiScreenAccessor) screen).legacy$mouseClicked(position[0], position[1], 0);
            } catch (IOException exception) {
                Legacy4J.LOGGER.warn("Failed to simulate a click", exception);
            }
            heldClick = position;
            return minecraft.currentScreen != screen;
        }
        if (confirm.released) releaseClick();
        return false;
    }

    private void releaseClick() {
        if (heldClick == null) return;
        if (screen != null && minecraft.currentScreen == screen) ((GuiScreenAccessor) screen).legacy$mouseReleased(heldClick[0], heldClick[1], 0);
        heldClick = null;
    }

    private int[] getMousePosition() {
        return new int[]{LegacyTips.getMouseX(screen), screen.height - Mouse.getY() * screen.height / minecraft.displayHeight - 1};
    }

    private boolean key(int key) {
        ControllerManager.simulateScreenKey(screen, key);
        return minecraft.currentScreen != screen;
    }

    int[] getVirtualMouse(GuiScreen current) {
        return current == screen ? virtualMouse : null;
    }

    private void movePointer() {
        BindingState.Axis stick = ControllerBinding.LEFT_STICK.axis();
        if (!stick.pressed) {
            pointerX = Mouse.getX();
            pointerY = Mouse.getY();
            return;
        }
        if ((int) pointerX != Mouse.getX() || (int) pointerY != Mouse.getY()) {
            pointerX = Mouse.getX();
            pointerY = Mouse.getY();
        }
        double sensitivity = LegacyOptions.interfaceSensitivity * 2;
        double affectY = MathHelper.clamp((sensitivity - 0.4) * 1.67, 0, 1);
        double moveSensitivity = LegacyOptions.interfaceSensitivity * 0.5 * ControllerManager.getInstance().getInputTicks();
        double deadZone = stick.getDeadZone();
        double deadZoneY = Math.max(deadZone, 1 + affectY * (0.35 - 1));
        double absX = Math.abs(stick.x);
        double absY = Math.abs(stick.y);
        double angle = Math.atan2(stick.y, stick.x);
        double step = Math.sqrt(stick.x * stick.x + stick.y * stick.y) * sensitivity > FAST_MOVE_SPEED ? ANGLE16 : ANGLE8;
        double snapAngle = Math.round(angle / step) * step;
        double snapX = Math.cos(snapAngle) * absX;
        double snapY = Math.sin(snapAngle) * absY;
        double speed = 1 + Math.max(Math.abs(snapX) + Math.abs(snapY) - 1, 0) * 1.41 * (DIAGONAL_SPEED - 1);
        double speedY = 0.5 + affectY * absY * 0.5;
        double x = snapX * speed * moveSensitivity;
        double y = snapY * speed * moveSensitivity;
        double moveX = Math.min(absX, 1) > deadZone ? absX < MINIMUM_SPEED ? MINIMUM_SPEED * Math.signum(x) : x : 0;
        double moveY = Math.min(absY, 1) > deadZoneY ? absY < MINIMUM_SPEED ? MINIMUM_SPEED * Math.signum(y) : y * speedY : 0;
        pointerX = MathHelper.clamp(pointerX + moveX * minecraft.displayWidth / screen.width, 0, minecraft.displayWidth - 1);
        pointerY = MathHelper.clamp(pointerY - moveY * minecraft.displayHeight / screen.height, 0, minecraft.displayHeight - 1);
        Mouse.setCursorPosition((int) pointerX, (int) pointerY);
    }

    private void setCursorHidden(boolean hidden) {
        if (hidden == cursorHidden) return;
        try {
            if (hidden) {
                if (blankCursor == null && !blankCursorFailed) blankCursor = createBlankCursor();
                if (blankCursor == null) return;
                Mouse.setNativeCursor(blankCursor);
            } else {
                Mouse.setNativeCursor(null);
            }
            cursorHidden = hidden;
        } catch (LWJGLException exception) {
            blankCursorFailed = true;
            Legacy4J.LOGGER.warn("Failed to change the mouse cursor", exception);
        }
    }

    private Cursor createBlankCursor() {
        try {
            if ((Cursor.getCapabilities() & Cursor.CURSOR_ONE_BIT_TRANSPARENCY) == 0) {
                blankCursorFailed = true;
                return null;
            }
            return new Cursor(1, 1, 0, 0, 1, BufferUtils.createIntBuffer(1), null);
        } catch (LWJGLException exception) {
            blankCursorFailed = true;
            return null;
        }
    }
}
