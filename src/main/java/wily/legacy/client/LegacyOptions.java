package wily.legacy.client;

import wily.legacy.Legacy4J;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import net.minecraft.client.Minecraft;

public final class LegacyOptions {
    private static final Path FILE = Minecraft.getMinecraft().gameDir.toPath().resolve("config").resolve("legacy4j.properties");
    public static float gamma = 0.5f;
    public static boolean overrideTerrainFogStart = true;
    public static int terrainFogStart = 4;
    public static boolean overrideTerrainFogEnd = true;
    public static int terrainFogEnd = 16;
    public static boolean unlinkMusicFromMasterVolume = true;
    public static boolean displayHUD = true;
    public static boolean displayHand = true;
    public static boolean displayGameMessages = true;
    public static boolean titleScreenVersionText = false;
    public static float hudDistance = 1.0f;
    public static int hudScale = 2;
    public static float hudOpacity = 0.8f;
    public static boolean animatedCharacter = true;
    public static boolean smoothAnimatedCharacter = false;
    public static boolean skipIntro = false;
    public static boolean skipInitialSaveWarning = false;
    public static boolean legacyLoadingAndConnecting = true;
    public static String globalLeaderboardsEndpoint = "https://l4j-global-leaderboards-api.creepereater201.workers.dev";

    static {
        load();
    }

    private LegacyOptions() {
    }

    public static float getHUDDistance() {
        return -hudDistance * 40.0f;
    }

    public static float getHUDScale() {
        boolean sd = LegacyRenderUtil.isSD();
        switch (hudScale) {
            case 2:
                return sd ? 1.0f : 1.5f;
            case 3:
                return sd ? 1.324f : 2.0f;
            default:
                return sd ? 0.8f : 1.0f;
        }
    }

    public static float getHUDOffset() {
        Minecraft minecraft = Minecraft.getMinecraft();
        int contentHeight = minecraft.playerController != null && minecraft.playerController.shouldDrawHUD() ? 49 : 22;
        return getHUDDistance() - contentHeight * (getHUDScale() - 1.0f);
    }

    public static int getTerrainFogStart() {
        return Math.min(terrainFogStart, Minecraft.getMinecraft().gameSettings.renderDistanceChunks);
    }

    public static float getTerrainFogStartDistance() {
        return overrideTerrainFogStart ? getTerrainFogStart() * 16.0f : Minecraft.getMinecraft().gameSettings.renderDistanceChunks * 16 * 0.75f;
    }

    private static void load() {
        if (!Files.exists(FILE)) return;
        Properties properties = new Properties();
        try (Reader reader = Files.newBufferedReader(FILE)) {
            properties.load(reader);
            gamma = Math.max(0.0f, Math.min(1.0f, Float.parseFloat(properties.getProperty("gamma", "0.5"))));
            overrideTerrainFogStart = Boolean.parseBoolean(properties.getProperty("overrideTerrainFogStart", "true"));
            terrainFogStart = Math.max(2, Math.min(32, Integer.parseInt(properties.getProperty("terrainFogStart", "4"))));
            overrideTerrainFogEnd = Boolean.parseBoolean(properties.getProperty("overrideTerrainFogEnd", "true"));
            terrainFogEnd = Math.max(2, Math.min(32, Integer.parseInt(properties.getProperty("terrainFogEnd", "16"))));
            unlinkMusicFromMasterVolume = Boolean.parseBoolean(properties.getProperty("unlinkMusicFromMasterVolume", "true"));
            displayHUD = Boolean.parseBoolean(properties.getProperty("displayHUD", "true"));
            displayHand = Boolean.parseBoolean(properties.getProperty("displayHand", "true"));
            displayGameMessages = Boolean.parseBoolean(properties.getProperty("displayGameMessages", "true"));
            titleScreenVersionText = Boolean.parseBoolean(properties.getProperty("titleScreenVersionText", "false"));
            hudScale = Math.max(1, Math.min(3, Integer.parseInt(properties.getProperty("hudScale", "2"))));
            hudOpacity = Math.max(0.0f, Math.min(1.0f, Float.parseFloat(properties.getProperty("hudOpacity", "0.8"))));
            hudDistance = Math.max(0.0f, Math.min(1.0f, Float.parseFloat(properties.getProperty("hudDistance", "1.0"))));
            animatedCharacter = Boolean.parseBoolean(properties.getProperty("animatedCharacter", "true"));
            smoothAnimatedCharacter = Boolean.parseBoolean(properties.getProperty("smoothAnimatedCharacter", "false"));
            skipInitialSaveWarning = Boolean.parseBoolean(properties.getProperty("skipInitialSaveWarning", "false"));
            skipIntro = Boolean.parseBoolean(properties.getProperty("skipIntro", "false"));
            legacyLoadingAndConnecting = Boolean.parseBoolean(properties.getProperty("legacyLoadingAndConnecting", "true"));
            globalLeaderboardsEndpoint = properties.getProperty("globalLeaderboardsEndpoint", globalLeaderboardsEndpoint);
        } catch (IOException | NumberFormatException exception) {
            Legacy4J.LOGGER.warn("Failed to load {}", FILE, exception);
        }
    }

    public static void save() {
        Properties properties = new Properties();
        properties.setProperty("gamma", Float.toString(gamma));
        properties.setProperty("overrideTerrainFogStart", Boolean.toString(overrideTerrainFogStart));
        properties.setProperty("terrainFogStart", Integer.toString(terrainFogStart));
        properties.setProperty("overrideTerrainFogEnd", Boolean.toString(overrideTerrainFogEnd));
        properties.setProperty("terrainFogEnd", Integer.toString(terrainFogEnd));
        properties.setProperty("unlinkMusicFromMasterVolume", Boolean.toString(unlinkMusicFromMasterVolume));
        properties.setProperty("displayHUD", Boolean.toString(displayHUD));
        properties.setProperty("displayHand", Boolean.toString(displayHand));
        properties.setProperty("displayGameMessages", Boolean.toString(displayGameMessages));
        properties.setProperty("titleScreenVersionText", Boolean.toString(titleScreenVersionText));
        properties.setProperty("hudScale", Integer.toString(hudScale));
        properties.setProperty("hudOpacity", Float.toString(hudOpacity));
        properties.setProperty("hudDistance", Float.toString(hudDistance));
        properties.setProperty("animatedCharacter", Boolean.toString(animatedCharacter));
        properties.setProperty("smoothAnimatedCharacter", Boolean.toString(smoothAnimatedCharacter));
        properties.setProperty("skipInitialSaveWarning", Boolean.toString(skipInitialSaveWarning));
        properties.setProperty("skipIntro", Boolean.toString(skipIntro));
        properties.setProperty("legacyLoadingAndConnecting", Boolean.toString(legacyLoadingAndConnecting));
        properties.setProperty("globalLeaderboardsEndpoint", globalLeaderboardsEndpoint);
        try {
            Files.createDirectories(FILE.getParent());
            try (Writer writer = Files.newBufferedWriter(FILE)) {
                properties.store(writer, null);
            }
        } catch (IOException exception) {
            Legacy4J.LOGGER.warn("Failed to save {}", FILE, exception);
        }
    }
}
