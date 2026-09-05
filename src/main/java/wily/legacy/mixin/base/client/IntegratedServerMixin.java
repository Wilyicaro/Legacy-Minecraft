package wily.legacy.mixin.base.client;

import com.mojang.datafixers.DataFixer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.Services;
import net.minecraft.server.WorldStem;
import net.minecraft.server.level.progress.LevelLoadListener;
//? if >=26.2 {
import net.minecraft.server.notifications.NotificationManager;
import net.minecraft.world.level.gamerules.GameRules;
//?}
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.world.level.storage.LevelStorageSource;
import org.objectweb.asm.Opcodes;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wily.factoryapi.FactoryAPIClient;
import wily.legacy.client.LegacyOptions;
import wily.legacy.client.LegacySaveCache;

import java.net.Proxy;
import java.util.Optional;
import java.util.function.BooleanSupplier;

@Mixin(IntegratedServer.class)
public abstract class IntegratedServerMixin extends MinecraftServer {
    @Shadow
    @Final
    private static Logger LOGGER;
    @Shadow
    @Final
    private Minecraft minecraft;
    @Shadow
    private boolean paused;

    //? if <26.2 {
    /*public IntegratedServerMixin(Thread thread, LevelStorageSource.LevelStorageAccess levelStorageAccess, PackRepository packRepository, WorldStem worldStem, Proxy proxy, DataFixer dataFixer, Services services, LevelLoadListener levelLoadListener) {
        super(thread, levelStorageAccess, packRepository, worldStem, Optional.empty(), proxy, dataFixer, services, levelLoadListener, false);
    *///?} else {
    public IntegratedServerMixin(Thread serverThread, LevelStorageSource.LevelStorageAccess storageSource, PackRepository packRepository, WorldStem worldStem, Optional<GameRules> gameRules, Proxy proxy, DataFixer fixerUpper, Services services, LevelLoadListener levelLoadListener, boolean propagatesCrashes, NotificationManager notificationManager) {
        super(serverThread, storageSource, packRepository, worldStem, gameRules, proxy, fixerUpper, services, levelLoadListener, propagatesCrashes, notificationManager);
    //?}
    }


    public IntegratedServer self() {
        return (IntegratedServer) (Object) this;
    }

    @Inject(method = "tickServer", at = @At("HEAD"))
    public void tickServer(BooleanSupplier booleanSupplier, CallbackInfo ci) {
        if (LegacySaveCache.manualSave) {
            LegacySaveCache.manualSave = false;
            LegacySaveCache.requestSaveCopy();
            FactoryAPIClient.getProfiler().push("manualSave");
            LOGGER.info("Saving manually...");
            this.saveEverything(false, true, true);
            FactoryAPIClient.getProfiler().pop();
        }
    }

    @Redirect(method = "tickServer", at = @At(value = "FIELD", target = "Lnet/minecraft/client/server/IntegratedServer;paused:Z", opcode = Opcodes.GETFIELD, ordinal = 1))
    public boolean tickServer(IntegratedServer instance) {
        return paused && LegacyOptions.autoSaveWhenPaused.get() && (LegacyOptions.autoSaveInterval.get() > 0 || !LegacySaveCache.isCurrentWorldSource(storageSource)) && !minecraft.isDemo();
    }
}
