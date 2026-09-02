package wily.legacy.client;

import net.minecraft.client.renderer.state.level.PlayerRenderState;

import java.util.UUID;

public interface LegacyPlayerRenderState {
    void legacy$playerUUID(UUID uuid);
    UUID legacy$playerUUID();

    void legacy$legacyBlockOverlay(LegacyBlockOverlay blockOverlay);
    LegacyBlockOverlay legacy$legacyBlockOverlay();

    boolean legacy$fireResistance();
    void legacy$fireResistance(boolean b);

    static <T extends PlayerRenderState & LegacyPlayerRenderState> T of(PlayerRenderState playerRenderState) {
        return (T) playerRenderState;
    }

    record LegacyBlockOverlay(int texRenderColor) {}
}
