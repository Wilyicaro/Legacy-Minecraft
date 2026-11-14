package wily.legacy.client.control;

public interface ControllerScreen {
    default boolean usesKeyNavigation() {
        return false;
    }

    default boolean scrollList(int direction) {
        return false;
    }
}
