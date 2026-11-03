package wily.legacy.client;

import java.io.File;
import java.io.IOException;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.WorldServer;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.chunk.storage.AnvilSaveConverter;
import net.minecraft.world.storage.ISaveFormat;
import net.minecraft.world.storage.WorldInfo;
import org.apache.commons.io.FileUtils;
import wily.legacy.Legacy4J;

public final class LegacySaveCache {
    private static ISaveFormat saveFormat;
    private static volatile String folder;
    private static String preparedFolder;
    private static volatile boolean saveOnExit;
    private static volatile boolean retakeWorldIcon;

    private LegacySaveCache() {
    }

    public static File getDirectory() {
        return new File(Minecraft.getMinecraft().gameDir, "current-world");
    }

    private static File getSavesDirectory() {
        return new File(Minecraft.getMinecraft().gameDir, "saves");
    }

    public static ISaveFormat getSaveFormat() {
        if (saveFormat == null) saveFormat = new AnvilSaveConverter(getDirectory(), Minecraft.getMinecraft().getDataFixer());
        return saveFormat;
    }

    public static boolean isActive() {
        return folder != null && Minecraft.getMinecraft().getIntegratedServer() != null;
    }

    public static File getWorldFile(String name, String file) {
        return new File(new File(name.equals(folder) ? getDirectory() : getSavesDirectory(), name), file);
    }

    public static File prepareExistingWorld(String name) {
        preparedFolder = copyToCache(name) ? name : null;
        return new File(preparedFolder != null ? getDirectory() : getSavesDirectory(), name);
    }

    public static void beginLaunch(String name, @Nullable WorldSettings settings) {
        folder = null;
        saveOnExit = false;
        retakeWorldIcon = false;
        boolean prepared = name.equals(preparedFolder);
        preparedFolder = null;
        if (settings != null) {
            if (!canCache(settings.getHardcoreEnabled())) return;
            FileUtils.deleteQuietly(new File(getDirectory(), name));
        } else if (!prepared && !copyToCache(name)) return;
        folder = name;
    }

    public static ISaveFormat getLaunchSaveFormat(ISaveFormat original) {
        return folder != null ? getSaveFormat() : original;
    }

    public static void retakeWorldIcon() {
        if (isActive()) retakeWorldIcon = true;
    }

    public static boolean isRetakingWorldIcon() {
        return retakeWorldIcon;
    }

    public static void onWorldIconTaken() {
        retakeWorldIcon = false;
    }

    public static void requestSaveOnExit() {
        saveOnExit = true;
    }

    public static void save(MinecraftServer server) {
        if (folder == null) return;
        for (WorldServer world : server.worlds) {
            if (world != null) world.flush();
        }
        copyToSaves(folder);
    }

    public static void onServerStopped() {
        String name = folder;
        if (name == null) return;
        boolean saved = !saveOnExit || copyToSaves(name);
        if (LegacyOptions.alwaysClearSaveCache && saved) FileUtils.deleteQuietly(new File(getDirectory(), name));
        saveOnExit = false;
        retakeWorldIcon = false;
        folder = null;
    }

    private static boolean canCache(boolean hardcore) {
        return LegacyOptions.saveCache && !hardcore && !Minecraft.getMinecraft().isDemo();
    }

    private static boolean copyToCache(String name) {
        WorldInfo info = Minecraft.getMinecraft().getSaveLoader().getWorldInfo(name);
        if (info == null || !canCache(info.isHardcoreModeEnabled())) return false;
        File cache = new File(getDirectory(), name);
        FileUtils.deleteQuietly(cache);
        try {
            FileUtils.copyDirectory(new File(getSavesDirectory(), name), cache, file -> !file.getName().equals("session.lock"));
            return true;
        } catch (IOException exception) {
            Legacy4J.LOGGER.error("Failed to copy {} into the save cache", name, exception);
            FileUtils.deleteQuietly(cache);
            return false;
        }
    }

    private static boolean copyToSaves(String name) {
        File cache = new File(getDirectory(), name);
        File save = new File(getSavesDirectory(), name);
        try {
            FileUtils.copyDirectory(cache, save, file -> {
                if (file.getName().equals("session.lock")) return false;
                if (file.isDirectory()) return true;
                File target = new File(save, cache.toPath().relativize(file.toPath()).toString());
                return !target.exists() || FileUtils.isFileNewer(file, target);
            });
            return true;
        } catch (IOException exception) {
            Legacy4J.LOGGER.error("Failed to save {} from the save cache", name, exception);
            return false;
        }
    }
}
