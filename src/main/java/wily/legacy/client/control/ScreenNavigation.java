package wily.legacy.client.control;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.inventory.Slot;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.BufferUtils;
import org.lwjgl.LWJGLException;
import org.lwjgl.input.Cursor;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.Display;
import wily.legacy.Legacy4J;
import wily.legacy.client.LegacyClientEvents;
import wily.legacy.client.LegacyOptions;
import wily.legacy.client.LegacyTips;
import wily.legacy.client.gui.LegacySlotDisplay;
import wily.legacy.mixin.client.GuiContainerAccessor;
import wily.legacy.mixin.client.GuiScreenAccessor;
import wily.legacy.client.LegacySounds;

final class ScreenNavigation {
    private static final double MINIMUM_SPEED = 0.04;
    private static final double FAST_MOVE_SPEED = 0.09;
    private static final double DIAGONAL_SPEED = 0.4;
    private static final double ANGLE8 = Math.toRadians(45);
    private static final double ANGLE16 = Math.toRadians(22.5);
    private final Minecraft minecraft;
    private GuiScreen screen;
    private Object focused;
    private boolean cursorDisabled;
    private boolean cursorHidden;
    private Cursor blankCursor;
    private boolean blankCursorFailed;
    private int lastMouseX = Integer.MIN_VALUE;
    private int lastMouseY = Integer.MIN_VALUE;
    private double pointerX;
    private double pointerY;
    private boolean pointerVirtual;
    private int[] heldClick;
    private int[] virtualMouse;
    private boolean followFocus;
    private boolean justOpened;
    private boolean distributing;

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

    void setFocused(Object target) {
        focused = target;
    }

    void update(GuiScreen current) {
        if (current != screen) {
            releaseClick();
            screen = current;
            focused = null;
            justOpened = true;
            distributing = false;
        }
        virtualMouse = null;
        followFocus = false;
        if (screen == null || !Display.isActive()) {
            setCursorHidden(false);
            lastMouseX = Integer.MIN_VALUE;
            return;
        }
        if (lastMouseX != Integer.MIN_VALUE && (Mouse.getX() != lastMouseX || Mouse.getY() != lastMouseY)) {
            cursorDisabled = false;
            pointerVirtual = false;
            ControllerManager.getInstance().setControllerTheLastInput(false);
        }
        KeyboardOverlay keyboard = ControllerManager.getInstance().getKeyboard();
        boolean controllerInput = ControllerManager.getInstance().isControllerTheLastInput();
        if (keyboard.isOpen(screen) || justOpened && controllerInput && keyboard.autoOpen(screen)) {
            if (keyboard.isOpen(screen) && !justOpened) keyboard.handleController();
            justOpened = false;
            setCursorHidden(controllerInput);
            virtualMouse = new int[]{-1, -1};
            lastMouseX = Mouse.getX();
            lastMouseY = Mouse.getY();
            return;
        }
        ControllerScreen controllerScreen = screen instanceof ControllerScreen ? (ControllerScreen) screen : null;
        boolean keyNavigation = controllerScreen != null && controllerScreen.usesKeyNavigation();
        List<int[]> pointerTargets = keyNavigation ? null : getPointerTargets(controllerScreen);
        if (pointerTargets != null) {
            updatePointerScreen(controllerScreen, pointerTargets);
            justOpened = false;
            lastMouseX = Mouse.getX();
            lastMouseY = Mouse.getY();
            return;
        }
        justOpened = false;
        List<Object> targets = keyNavigation || screen instanceof GuiContainer ? Collections.emptyList() : getTargets();
        boolean navigable = keyNavigation || !targets.isEmpty();
        if (!navigable) cursorDisabled = false;
        else if (anyJustPressed()) cursorDisabled = true;
        if (cursorDisabled && !keyNavigation && !targets.contains(focused)) focused = targets.isEmpty() ? null : targets.get(0);

        if (ControllerBinding.RIGHT_BUTTON.state().justPressed && key(Keyboard.KEY_ESCAPE)) return;
        if (ControllerBinding.LEFT_BUTTON.state().justPressed && key(Keyboard.KEY_X)) return;
        if (ControllerBinding.UP_BUTTON.state().justPressed && (keyboard.autoOpen(screen) || key(Keyboard.KEY_O))) return;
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
        setCursorHidden(cursorDisabled || pointerVirtual);
        if (cursorDisabled) virtualMouse = keyNavigation ? new int[]{-1, -1} : focused == null ? null : center(bounds(focused));
        else if (pointerVirtual) virtualMouse = new int[]{(int) pointerX, (int) pointerY};
        followFocus = cursorDisabled && !keyNavigation && focused != null;
        lastMouseX = Mouse.getX();
        lastMouseY = Mouse.getY();
    }

    private List<int[]> getPointerTargets(ControllerScreen controllerScreen) {
        if (controllerScreen != null && controllerScreen.pointerTargets() != null) return controllerScreen.pointerTargets();
        if (!(screen instanceof GuiContainer)) return null;
        GuiContainer container = (GuiContainer) screen;
        List<int[]> targets = new ArrayList<>();
        for (Slot slot : container.inventorySlots.inventorySlots) {
            LegacySlotDisplay display = LegacySlotDisplay.of(slot);
            if (!slot.isEnabled() || display != null && !display.visible) continue;
            float[] bounds = LegacySlotDisplay.bounds(slot);
            targets.add(new int[]{container.getGuiLeft() + Math.round(bounds[0]), container.getGuiTop() + Math.round(bounds[1]), Math.round(bounds[2]), Math.round(bounds[2])});
        }
        for (Object target : getTargets()) targets.add(bounds(target));
        return targets;
    }

    private void updatePointerScreen(ControllerScreen controllerScreen, List<int[]> targets) {
        cursorDisabled = false;
        if (justOpened && ControllerManager.getInstance().isControllerTheLastInput()) moveToInitialTarget(targets);
        else if (anyPressed()) activatePointer();
        if (ControllerBinding.RIGHT_BUTTON.state().justPressed && key(Keyboard.KEY_ESCAPE)) return;
        if (ControllerBinding.LEFT_BUMPER.state().canClick() && key(Keyboard.KEY_LBRACKET)) return;
        if (ControllerBinding.RIGHT_BUMPER.state().canClick() && key(Keyboard.KEY_RBRACKET)) return;
        if (ControllerBinding.RIGHT_TRIGGER.state().justPressed) LegacyClientEvents.showWhatsThis(screen);
        for (Direction direction : Direction.values()) {
            if (direction.dpad.state().canClick()) stepPointer(direction, targets);
        }
        movePointer();
        if (ControllerBinding.LEFT_STICK.state().released) snapPointer(targets);
        if (controllerScreen != null) {
            if (ControllerBinding.RIGHT_STICK_UP.state().canClick()) controllerScreen.scrollList(-1);
            else if (ControllerBinding.RIGHT_STICK_DOWN.state().canClick()) controllerScreen.scrollList(1);
        }
        if (ControllerBinding.DOWN_BUTTON.state().justPressed && pointerClick(0, false)) return;
        if (ControllerBinding.LEFT_BUTTON.state().justPressed && pointerClick(1, false)) return;
        if (ControllerBinding.UP_BUTTON.state().justPressed && pointerClick(0, true)) return;
        if (ControllerBinding.LEFT_TRIGGER.state().justPressed) toggleDistribute();
        if (distributing) {
            int[] position = getMousePosition();
            ((GuiScreenAccessor) screen).legacy$mouseClickMove(position[0], position[1], 0, 0L);
        }
        setCursorHidden(pointerVirtual);
        virtualMouse = pointerVirtual ? new int[]{(int) pointerX, (int) pointerY} : null;
    }

    float[] getPointer(GuiScreen current) {
        return current == screen && pointerVirtual && !cursorDisabled && !ControllerManager.getInstance().getKeyboard().isOpen(current) ? new float[]{(float) pointerX, (float) pointerY} : null;
    }

    private boolean anyPressed() {
        for (ControllerBinding binding : ControllerBinding.ALL) {
            if (binding.state().pressed) return true;
        }
        return false;
    }

    private void activatePointer() {
        if (pointerVirtual) return;
        int[] position = getRealMousePosition();
        pointerX = position[0] + 0.5;
        pointerY = position[1] + 0.5;
        pointerVirtual = true;
    }

    private void moveToInitialTarget(List<int[]> targets) {
        if (screen instanceof GuiContainer) {
            GuiContainer container = (GuiContainer) screen;
            for (Slot slot : container.inventorySlots.inventorySlots) {
                if (slot.inventory != minecraft.player.inventory || slot.getSlotIndex() != 0) continue;
                float[] bounds = LegacySlotDisplay.bounds(slot);
                movePointerTo(container.getGuiLeft() + bounds[0] + bounds[2] / 2, container.getGuiTop() + bounds[1] + bounds[2] / 2);
                return;
            }
        }
        if (!targets.isEmpty()) movePointerTo(centerX(targets.get(0)), centerY(targets.get(0)));
    }

    private void stepPointer(Direction direction, List<int[]> targets) {
        int[] position = getMousePosition();
        int[] from = targetAt(targets, position);
        int skip = from == null ? -1 : targets.indexOf(from);
        if (from == null) from = new int[]{position[0], position[1], 1, 1};
        int best = pick(from, direction.dx, direction.dy, targets, skip);
        if (best < 0) best = wrap(from, direction.dx, direction.dy, targets, skip, screen.width, screen.height);
        if (best >= 0) movePointerTo(centerX(targets.get(best)), centerY(targets.get(best)));
    }

    static int pick(int[] from, int dx, int dy, List<int[]> targets, int skip) {
        boolean horizontal = dx != 0;
        int sign = dx + dy;
        int fromTrailing = edge(from, horizontal, -sign);
        int fromLeading = edge(from, horizontal, sign);
        int best = -1;
        int bestEdge = 0;
        int bestSide = 0;
        for (int i = 0; i < targets.size(); i++) {
            if (i == skip) continue;
            int[] target = targets.get(i);
            if (!overlaps(target, from, !horizontal)) continue;
            int targetEdge = edge(target, horizontal, -sign);
            boolean ahead = (targetEdge - fromTrailing) * sign > 0 || targetEdge == fromTrailing && (edge(target, horizontal, sign) - fromLeading) * sign > 0;
            if (!ahead) continue;
            int side = horizontal ? target[1] : target[0];
            if (best < 0 || targetEdge * sign < bestEdge * sign || targetEdge == bestEdge && side < bestSide) {
                best = i;
                bestEdge = targetEdge;
                bestSide = side;
            }
        }
        if (best >= 0) return best;
        double fromCross = horizontal ? from[1] + from[3] / 2.0 : from[0] + from[2] / 2.0;
        double bestDistance = Double.MAX_VALUE;
        for (int i = 0; i < targets.size(); i++) {
            if (i == skip) continue;
            int[] target = targets.get(i);
            int along = (edge(target, horizontal, -sign) - fromLeading) * sign;
            if (along <= 0) continue;
            double cross = (horizontal ? target[1] + target[3] / 2.0 : target[0] + target[2] / 2.0) - fromCross;
            double distance = (double) along * along + cross * cross;
            if (distance < bestDistance) {
                bestDistance = distance;
                best = i;
            }
        }
        return best;
    }

    static int wrap(int[] from, int dx, int dy, List<int[]> targets, int current, int width, int height) {
        int[] outside = dx != 0 ? new int[]{dx > 0 ? -from[2] : width, from[1], from[2], from[3]} : new int[]{from[0], dy > 0 ? -from[3] : height, from[2], from[3]};
        int best = pick(outside, dx, dy, targets, -1);
        return best == current ? -1 : best;
    }

    private static int edge(int[] bounds, boolean horizontal, int sign) {
        int start = horizontal ? bounds[0] : bounds[1];
        int size = horizontal ? bounds[2] : bounds[3];
        return sign > 0 ? start + size - 1 : start;
    }

    private static boolean overlaps(int[] a, int[] b, boolean horizontal) {
        return Math.max(edge(a, horizontal, -1), edge(b, horizontal, -1)) <= Math.min(edge(a, horizontal, 1), edge(b, horizontal, 1));
    }

    static void blockDiagonalDpad() {
        boolean held = false;
        int fresh = 0;
        for (Direction direction : Direction.values()) {
            BindingState state = direction.dpad.state();
            if (!state.pressed || state.isBlocked()) continue;
            if (state.justPressed) fresh++;
            else held = true;
        }
        if (!held && fresh < 2) return;
        for (Direction direction : Direction.values()) {
            BindingState state = direction.dpad.state();
            if (state.justPressed) state.block();
        }
    }

    private void snapPointer(List<int[]> targets) {
        int[] target = targetAt(targets, getMousePosition());
        if (target != null) movePointerTo(centerX(target), centerY(target));
    }

    private static int[] targetAt(List<int[]> targets, int[] position) {
        for (int[] target : targets) {
            if (position[0] >= target[0] && position[1] >= target[1] && position[0] < target[0] + target[2] && position[1] < target[1] + target[3]) return target;
        }
        return null;
    }

    private static float centerX(int[] target) {
        return target[0] + target[2] / 2.0f;
    }

    private static float centerY(int[] target) {
        return target[1] + target[3] / 2.0f;
    }

    private void movePointerTo(float x, float y) {
        pointerX = x;
        pointerY = y;
        pointerVirtual = true;
    }

    private boolean pointerClick(int button, boolean quickMove) {
        distributing = false;
        int[] position = getMousePosition();
        GuiScreenAccessor accessor = (GuiScreenAccessor) screen;
        ControllerManager.setQuickMoving(quickMove);
        try {
            accessor.legacy$mouseClicked(position[0], position[1], button);
            if (screen instanceof GuiContainer) ((GuiContainerAccessor) screen).legacy$setDoubleClick(false);
            if (minecraft.currentScreen == screen) accessor.legacy$mouseReleased(position[0], position[1], button);
            if (minecraft.currentScreen == screen && button == 0) ControllerManager.getInstance().getKeyboard().openForClickedField(screen, position[0], position[1]);
        } catch (IOException exception) {
            Legacy4J.LOGGER.warn("Failed to simulate a click", exception);
        } finally {
            ControllerManager.setQuickMoving(false);
        }
        return minecraft.currentScreen != screen;
    }

    private void toggleDistribute() {
        if (!(screen instanceof GuiContainer)) return;
        int[] position = getMousePosition();
        GuiScreenAccessor accessor = (GuiScreenAccessor) screen;
        if (distributing) {
            distributing = false;
            accessor.legacy$mouseReleased(position[0], position[1], 0);
            return;
        }
        if (minecraft.player.inventory.getItemStack().getCount() <= 1) return;
        try {
            accessor.legacy$mouseClicked(position[0], position[1], 0);
        } catch (IOException exception) {
            Legacy4J.LOGGER.warn("Failed to simulate a click", exception);
            return;
        }
        ((GuiContainerAccessor) screen).legacy$setDoubleClick(false);
        accessor.legacy$mouseClickMove(position[0], position[1], 0, 0L);
        distributing = true;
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

    private boolean navigate(Direction direction, boolean keyNavigation, ControllerScreen controllerScreen, List<Object> targets) {
        if (keyNavigation || targets.isEmpty()) return key(direction.key);
        if (focused == null) {
            focused = targets.get(0);
            LegacySounds.playFocus();
            return false;
        }
        if (direction.dx != 0 && focused instanceof ControllerAdjustable && ((ControllerAdjustable) focused).adjust(direction.dx)) return false;
        Object next = find(focused, direction, targets);
        while (next == null && direction.dy != 0 && controllerScreen != null && controllerScreen.scrollList(direction.dy)) next = find(focused, direction, getTargets());
        if (next == null) next = findWrapped(direction, controllerScreen);
        if (next != null) {
            focused = next;
            LegacySounds.playFocus();
            return false;
        }
        return key(direction.key);
    }

    private Object find(Object fromTarget, Direction direction, List<Object> targets) {
        List<int[]> rects = new ArrayList<>();
        for (Object target : targets) rects.add(bounds(target));
        int best = pick(bounds(fromTarget), direction.dx, direction.dy, rects, targets.indexOf(fromTarget));
        return best < 0 ? null : targets.get(best);
    }

    private Object findWrapped(Direction direction, ControllerScreen controllerScreen) {
        int[] from = bounds(focused);
        if (direction.dy != 0 && controllerScreen != null) {
            int scrolled = 0;
            while (scrolled < 1000 && controllerScreen.scrollList(-direction.dy)) scrolled++;
        }
        List<Object> targets = getTargets();
        List<int[]> rects = new ArrayList<>();
        for (Object target : targets) rects.add(bounds(target));
        int best = wrap(from, direction.dx, direction.dy, rects, targets.indexOf(focused), screen.width, screen.height);
        return best < 0 ? null : targets.get(best);
    }

    private static int[] bounds(Object target) {
        if (target instanceof GuiTextField) {
            GuiTextField field = (GuiTextField) target;
            return new int[]{field.x, field.y, field.width, field.height};
        }
        GuiButton button = (GuiButton) target;
        return new int[]{button.x, button.y, button.width, button.height};
    }

    private static int[] center(int[] bounds) {
        return new int[]{bounds[0] + bounds[2] / 2, bounds[1] + bounds[3] / 2};
    }

    private List<Object> getTargets() {
        List<Object> targets = new ArrayList<>();
        for (GuiButton button : ((GuiScreenAccessor) screen).legacy$getButtonList()) {
            if (button.visible && button.enabled && button.width > 0 && button.height > 0) targets.add(button);
        }
        for (GuiTextField field : KeyboardOverlay.getTextFields(screen)) {
            if (field.width > 0 && field.height > 0) targets.add(field);
        }
        return targets;
    }

    private boolean handleConfirm(boolean keyNavigation) {
        BindingState confirm = ControllerBinding.DOWN_BUTTON.state();
        if (confirm.justPressed) {
            if (keyNavigation || cursorDisabled && focused == null) return key(Keyboard.KEY_RETURN);
            int[] position = cursorDisabled ? center(bounds(focused)) : getMousePosition();
            try {
                ((GuiScreenAccessor) screen).legacy$mouseClicked(position[0], position[1], 0);
            } catch (IOException exception) {
                Legacy4J.LOGGER.warn("Failed to simulate a click", exception);
            }
            heldClick = position;
            if (minecraft.currentScreen == screen) ControllerManager.getInstance().getKeyboard().openForClickedField(screen, position[0], position[1]);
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
        return pointerVirtual ? new int[]{(int) pointerX, (int) pointerY} : getRealMousePosition();
    }

    private int[] getRealMousePosition() {
        return new int[]{Mouse.getX() * screen.width / minecraft.displayWidth - LegacyTips.getSlideShift(screen), screen.height - Mouse.getY() * screen.height / minecraft.displayHeight - 1};
    }

    private boolean key(int key) {
        ControllerManager.simulateScreenKey(screen, key);
        return minecraft.currentScreen != screen;
    }

    int[] getVirtualMouse(GuiScreen current) {
        if (current != screen) return null;
        return followFocus ? center(bounds(focused)) : virtualMouse;
    }

    private void movePointer() {
        BindingState.Axis stick = ControllerBinding.LEFT_STICK.axis();
        if (!stick.pressed) return;
        activatePointer();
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
        pointerX = MathHelper.clamp(pointerX + moveX, 0, screen.width - 1);
        pointerY = MathHelper.clamp(pointerY + moveY, 0, screen.height - 1);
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
