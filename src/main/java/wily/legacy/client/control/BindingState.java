package wily.legacy.client.control;

import java.util.function.Supplier;

public class BindingState {
    public final ControllerBinding binding;
    public boolean justPressed;
    public boolean pressed;
    public boolean released;
    public int timePressed = -1;
    protected int previousTimePressed = -1;
    public int blockAmount;

    public BindingState(ControllerBinding binding) {
        this.binding = binding;
    }

    public void update(boolean pressed) {
        previousTimePressed = timePressed;
        boolean wasPressed = this.pressed;
        if (released = !pressed && wasPressed) timePressed = -1;
        if (pressed) timePressed = wasPressed ? timePressed + ControllerManager.getInstance().getInputTicks() : 0;
        justPressed = pressed && !wasPressed;
        this.pressed = pressed;
        if (justPressed) blockAmount--;
    }

    public int getDefaultDelay() {
        return 100;
    }

    public boolean canClick() {
        return canClick(getDefaultDelay());
    }

    public boolean canClick(int delay) {
        return !isBlocked() && (crossedTime(0) || timePressed >= 3 * delay && previousTimePressed / delay < timePressed / delay);
    }

    public boolean onceClick(int timeDelay) {
        boolean clicked = crossedTime(0) && !isBlocked();
        if (clicked) timePressed = timeDelay;
        return clicked;
    }

    public boolean crossedTime(int time) {
        return previousTimePressed < time && timePressed >= time;
    }

    public void block() {
        blockAmount = 1;
    }

    public boolean isBlocked() {
        return blockAmount > 0;
    }

    public static class Axis extends BindingState {
        private final Supplier<Float> deadZone;
        public float x;
        public float y;

        public Axis(ControllerBinding binding, Supplier<Float> deadZone) {
            super(binding);
            this.deadZone = deadZone;
        }

        public void update(float x, float y) {
            this.x = x;
            this.y = y;
            update(getMagnitude() >= getDeadZone());
        }

        public float getDeadZone() {
            return deadZone.get();
        }

        public float getMagnitude() {
            return Math.max(Math.abs(x), Math.abs(y));
        }

        public float getSmoothX() {
            return smooth(x);
        }

        public float getSmoothY() {
            return smooth(y);
        }

        private float smooth(float value) {
            float zone = getDeadZone();
            return (value > zone ? value - zone : value < -zone ? value + zone : 0) / (1 - zone);
        }
    }
}
