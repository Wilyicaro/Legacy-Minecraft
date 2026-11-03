package wily.legacy.mixin.client;

import net.minecraft.server.integrated.IntegratedServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wily.legacy.client.LegacySaveCache;

@Mixin(IntegratedServer.class)
public abstract class IntegratedServerMixin {
    @Inject(method = "stopServer", at = @At("RETURN"))
    private void legacy$saveCacheOnExit(CallbackInfo ci) {
        LegacySaveCache.onServerStopped();
    }
}
