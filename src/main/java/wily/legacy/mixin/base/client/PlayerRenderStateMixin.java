package wily.legacy.mixin.base.client;

import net.minecraft.client.renderer.state.level.PlayerRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wily.legacy.client.LegacyPlayerRenderState;

import java.util.UUID;

@Mixin(PlayerRenderState.class)
public class PlayerRenderStateMixin implements LegacyPlayerRenderState {
    private @Unique UUID playerUUID;
    private @Unique LegacyBlockOverlay legacyBlockOverlay;
    private @Unique boolean fireResistance;

    @Override
    public void legacy$playerUUID(UUID uuid) {
        this.playerUUID = uuid;
    }

    @Override
    public UUID legacy$playerUUID() {
        return playerUUID;
    }

    @Override
    public void legacy$legacyBlockOverlay(LegacyBlockOverlay blockOverlay) {
        this.legacyBlockOverlay = blockOverlay;
    }

    @Override
    public LegacyBlockOverlay legacy$legacyBlockOverlay() {
        return legacyBlockOverlay;
    }

    @Override
    public boolean legacy$fireResistance() {
        return fireResistance;
    }

    @Override
    public void legacy$fireResistance(boolean b) {
        this.fireResistance = b;
    }

    @Inject(method = "reset", at = @At("HEAD"))
    private void reset(CallbackInfo ci) {
        this.playerUUID = null;
        this.legacyBlockOverlay = null;
        this.fireResistance = false;
    }
}
