package wily.legacy.mixin.client;

import net.minecraft.server.integrated.IntegratedServer;
import net.minecraft.server.management.PlayerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wily.legacy.client.LegacyAutosave;
import wily.legacy.client.LegacyOptions;
import wily.legacy.client.LegacySaveCache;

@Mixin(IntegratedServer.class)
public abstract class IntegratedServerMixin {
    @Redirect(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/management/PlayerList;saveAllPlayerData()V"))
    private void legacy$savePlayersWhenPaused(PlayerList playerList) {
        if (LegacyAutosave.saveWhenPaused()) playerList.saveAllPlayerData();
    }

    @Redirect(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/integrated/IntegratedServer;saveAllWorlds(Z)V"))
    private void legacy$saveWorldsWhenPaused(IntegratedServer server, boolean isSilent) {
        if (!LegacyAutosave.saveWhenPaused()) return;
        LegacyAutosave.save(() -> {
            server.saveAllWorlds(isSilent);
            if (LegacyOptions.autoSaveInterval > 0) LegacySaveCache.save(server);
        });
    }

    @Inject(method = "stopServer", at = @At("RETURN"))
    private void legacy$saveCacheOnExit(CallbackInfo ci) {
        LegacySaveCache.onServerStopped();
    }
}
