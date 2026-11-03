package wily.legacy.mixin.client;

import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.server.integrated.IntegratedServer;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.storage.ISaveFormat;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wily.legacy.client.LegacySaveCache;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    @Shadow
    private IntegratedServer integratedServer;

    @Inject(method = "launchIntegratedServer", at = @At("HEAD"))
    private void legacy$beginSaveCache(String folderName, String worldName, @Nullable WorldSettings settings, CallbackInfo ci) {
        LegacySaveCache.beginLaunch(folderName, settings);
    }

    @Redirect(method = "launchIntegratedServer", at = @At(value = "FIELD", target = "Lnet/minecraft/client/Minecraft;saveLoader:Lnet/minecraft/world/storage/ISaveFormat;", opcode = Opcodes.GETFIELD))
    private ISaveFormat legacy$useSaveCache(Minecraft minecraft) {
        return LegacySaveCache.getLaunchSaveFormat(minecraft.getSaveLoader());
    }

    @Inject(method = "launchIntegratedServer", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/integrated/IntegratedServer;startServerThread()V"))
    private void legacy$startFromSaveCache(String folderName, String worldName, @Nullable WorldSettings settings, CallbackInfo ci) {
        if (LegacySaveCache.isActive()) ((MinecraftServerAccessor) integratedServer).legacy$setSaveFormat(LegacySaveCache.getSaveFormat());
    }
}
