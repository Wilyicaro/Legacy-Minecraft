package wily.legacy.client.control;

import java.util.List;

public interface ControllerScreen {
    default boolean usesKeyNavigation() {
        return false;
    }

    default boolean scrollList(int direction) {
        return false;
    }

    default List<int[]> pointerTargets() {
        return null;
    }

    default boolean captureControllerInput() {
        return false;
    }
}
