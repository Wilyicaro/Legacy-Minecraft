package wily.legacy.client;

import net.minecraft.client.resources.I18n;
import net.minecraft.util.IStringSerializable;
import wily.legacy.Legacy4J;
import wily.legacy.client.control.ControllerMappings;
import wily.legacy.mixin.client.GameSettingsAccessor;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.function.IntSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.util.EnumHandSide;
import net.minecraft.util.SoundCategory;

public final class LegacyOptions {
    private static final Path FILE = Minecraft.getMinecraft().gameDir.toPath().resolve("config").resolve("legacy4j.properties");
    public static float gamma = 0.5f;
    public static boolean overrideTerrainFogStart = true;
    public static int terrainFogStart = 4;
    public static boolean overrideTerrainFogEnd = true;
    public static int terrainFogEnd = 16;
    public static boolean unlinkMusicFromMasterVolume = true;
    public static int musicFrequency = 2;
    public static boolean backSound = true;
    public static boolean hoverFocusSound = false;
    public static boolean inventoryHoverFocusSound = false;
    public static boolean legacyResourcesAdded;
    public static boolean saveCache = true;
    public static boolean alwaysClearSaveCache;
    public static boolean autoSaveWhenPaused;
    public static int autoSaveInterval = 1;
    public static boolean autoSaveCountdown;
    public static boolean screenshotToasts = true;
    public static boolean fakeAutosaveScreen = true;
    public static boolean fakeManualSaveScreen = true;
    public static boolean displayHUD = true;
    public static boolean displayHand = true;
    public static boolean displayGameMessages = true;
    public static boolean showAutosaveIndicator = true;
    public static boolean titleScreenVersionText = false;
    public static float hudDistance = 1.0f;
    public static int hudScale = 2;
    public static float hudOpacity = 0.8f;
    public static boolean animatedCharacter = true;
    public static boolean smoothAnimatedCharacter = false;
    public static boolean skipIntro = false;
    public static boolean skipInitialSaveWarning = false;
    public static boolean legacyLoadingAndConnecting = true;
	public static boolean invertedCrosshair = false;
	public static boolean legacyAdvancements = true;
	public static boolean legacyPotionsBar = true;
	public static boolean legacyBossBars = true;
	public static boolean legacyPinkBossBars = true;
	public static boolean legacyFont = true;
	public static boolean legacyTooltips = true;
	public static boolean legacyItemTooltipScaling = true;
	public static boolean classicCrafting = false;
	public static boolean classicTrading = false;
	public static boolean showVanillaRecipeBook = false;
	public static boolean nearestMipmapScaling = true;
	public static boolean mapsWithCoords = true;
	public static boolean legacyFlight = true;
	public static boolean legacyShieldControls = true;
	public static boolean flyingViewRolling = true;
	public static boolean hints = true;
	public static boolean legacyZombieAggressionAnimation = true;
	public static boolean fastLeavesWhenBlocked = true;
	public static boolean fastLeavesCustomModels = true;
	public static boolean legacyTorchModel = true;
	public static boolean displayNameTagBorder = true;
	public static boolean merchantTradingIndicator = true;
	public static boolean controllerSupport = true;
	public static int selectedController = 0;
	public static String controllerIcons = "auto";
	public static boolean lockControlTypeChange = false;
	public static float controllerSensitivity = 0.5f;
	public static float interfaceSensitivity = 0.5f;
	public static boolean invertYController = false;
	public static boolean linearCameraMovement = false;
	public static boolean invertControllerButtons = false;
	public static float leftStickDeadZone = 0.25f;
	public static float rightStickDeadZone = 0.34f;
	public static float leftTriggerDeadZone = 0.2f;
	public static float rightTriggerDeadZone = 0.2f;
	public static boolean controllerToasts = true;
	public static boolean smoothMovement = true;
	public static boolean controllerToggleCrouch = false;
	public static boolean controllerToggleSprint = false;
	public static boolean controllerToggleUse = false;
	public static boolean controllerToggleAttack = false;
	public static boolean unbindConflictingKeys = true;
	public static boolean unbindConflictingButtons = true;
	public static boolean displayControlTooltips = true;
	public static boolean inGameTooltips = true;
    public static boolean loadModdedTabs = true;
    public static boolean loadVanillaTabs= false;
    public static boolean allItemsTab = false;
	public static UIMode uiMode = UIMode.AUTO;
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
        boolean sd = getUIMode().isSD();;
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

	public static UIMode getUIMode() {
		if (uiMode == UIMode.AUTO) {
			if (LegacyRenderUtil.getStandardHeight() == 1080) return UIMode.FHD;
			return LegacyRenderUtil.getStandardHeight() > 540 ? UIMode.HD : UIMode.SD;
		}
		return uiMode;
	}

    private static float clampUnit(float value) {
        return Math.max(0.0f, Math.min(0.99f, value));
    }

    public static float getLeftStickDeadZone() {
        Minecraft minecraft = Minecraft.getMinecraft();
        return minecraft.currentScreen == null && minecraft.player != null && minecraft.player.getRidingEntity() instanceof EntityBoat ? 0.5f + leftStickDeadZone / 2 : leftStickDeadZone;
    }

    private static void load() {
        if (!Files.exists(FILE)) return;
        Properties properties = new Properties();
        try (Reader reader = Files.newBufferedReader(FILE)) {
            properties.load(reader);
            read(properties);
            ControllerMappings.read(properties);
        } catch (IOException | NumberFormatException exception) {
            Legacy4J.LOGGER.warn("Failed to load {}", FILE, exception);
        }
    }

    private static void read(Properties properties) {
        gamma = Math.max(0.0f, Math.min(1.0f, Float.parseFloat(properties.getProperty("gamma", "0.5"))));
        overrideTerrainFogStart = Boolean.parseBoolean(properties.getProperty("overrideTerrainFogStart", "true"));
        terrainFogStart = Math.max(2, Math.min(32, Integer.parseInt(properties.getProperty("terrainFogStart", "4"))));
        overrideTerrainFogEnd = Boolean.parseBoolean(properties.getProperty("overrideTerrainFogEnd", "true"));
        terrainFogEnd = Math.max(2, Math.min(32, Integer.parseInt(properties.getProperty("terrainFogEnd", "16"))));
        unlinkMusicFromMasterVolume = Boolean.parseBoolean(properties.getProperty("unlinkMusicFromMasterVolume", "true"));
        musicFrequency = Math.max(0, Math.min(2, Integer.parseInt(properties.getProperty("musicFrequency", "2"))));
        backSound = Boolean.parseBoolean(properties.getProperty("backSound", "true"));
        hoverFocusSound = Boolean.parseBoolean(properties.getProperty("hoverFocusSound", "false"));
        inventoryHoverFocusSound = Boolean.parseBoolean(properties.getProperty("inventoryHoverFocusSound", "false"));
        legacyResourcesAdded = Boolean.parseBoolean(properties.getProperty("legacyResourcesAdded", "false"));
        saveCache = Boolean.parseBoolean(properties.getProperty("saveCache", "true"));
        alwaysClearSaveCache = Boolean.parseBoolean(properties.getProperty("alwaysClearSaveCache", "false"));
        autoSaveWhenPaused = Boolean.parseBoolean(properties.getProperty("autoSaveWhenPaused", "false"));
        autoSaveInterval = Math.max(0, Math.min(24, Integer.parseInt(properties.getProperty("autoSaveInterval", "1"))));
        autoSaveCountdown = Boolean.parseBoolean(properties.getProperty("autoSaveCountdown", "false"));
        screenshotToasts = Boolean.parseBoolean(properties.getProperty("screenshotToasts", "true"));
        fakeAutosaveScreen = Boolean.parseBoolean(properties.getProperty("fakeAutosaveScreen", "true"));
        fakeManualSaveScreen = Boolean.parseBoolean(properties.getProperty("fakeManualSaveScreen", "true"));
        displayHUD = Boolean.parseBoolean(properties.getProperty("displayHUD", "true"));
        displayHand = Boolean.parseBoolean(properties.getProperty("displayHand", "true"));
        displayGameMessages = Boolean.parseBoolean(properties.getProperty("displayGameMessages", "true"));
        showAutosaveIndicator = Boolean.parseBoolean(properties.getProperty("showAutosaveIndicator", "true"));
        titleScreenVersionText = Boolean.parseBoolean(properties.getProperty("titleScreenVersionText", "false"));
        hudScale = Math.max(1, Math.min(3, Integer.parseInt(properties.getProperty("hudScale", "2"))));
        hudOpacity = Math.max(0.0f, Math.min(1.0f, Float.parseFloat(properties.getProperty("hudOpacity", "0.8"))));
        hudDistance = Math.max(0.0f, Math.min(1.0f, Float.parseFloat(properties.getProperty("hudDistance", "1.0"))));
        animatedCharacter = Boolean.parseBoolean(properties.getProperty("animatedCharacter", "true"));
        smoothAnimatedCharacter = Boolean.parseBoolean(properties.getProperty("smoothAnimatedCharacter", "false"));
        skipInitialSaveWarning = Boolean.parseBoolean(properties.getProperty("skipInitialSaveWarning", "false"));
        skipIntro = Boolean.parseBoolean(properties.getProperty("skipIntro", "false"));
        legacyLoadingAndConnecting = Boolean.parseBoolean(properties.getProperty("legacyLoadingAndConnecting", "true"));
		invertedCrosshair = Boolean.parseBoolean(properties.getProperty("invertedCrosshair", "false"));
		legacyAdvancements = Boolean.parseBoolean(properties.getProperty("legacyAdvancements", "true"));
		legacyPotionsBar = Boolean.parseBoolean(properties.getProperty("legacyPotionsBar", "true"));
		legacyBossBars = Boolean.parseBoolean(properties.getProperty("legacyBossBars", "true"));
		legacyPinkBossBars = Boolean.parseBoolean(properties.getProperty("legacyPinkBossBars", "true"));
		legacyFont = Boolean.parseBoolean(properties.getProperty("legacyFont", "true"));
		legacyTooltips = Boolean.parseBoolean(properties.getProperty("legacyTooltips", "true"));
		legacyItemTooltipScaling = Boolean.parseBoolean(properties.getProperty("legacyItemTooltipScaling", "true"));
		classicCrafting = Boolean.parseBoolean(properties.getProperty("classicCrafting", "false"));
		classicTrading = Boolean.parseBoolean(properties.getProperty("classicTrading", "false"));
		showVanillaRecipeBook = Boolean.parseBoolean(properties.getProperty("showVanillaRecipeBook", "false"));
		nearestMipmapScaling = Boolean.parseBoolean(properties.getProperty("nearestMipmapScaling", "true"));
		mapsWithCoords = Boolean.parseBoolean(properties.getProperty("mapsWithCoords", "true"));
		legacyFlight = Boolean.parseBoolean(properties.getProperty("legacyFlight", "true"));
		legacyShieldControls = Boolean.parseBoolean(properties.getProperty("legacyShieldControls", "true"));
		flyingViewRolling = Boolean.parseBoolean(properties.getProperty("flyingViewRolling", "true"));
		hints = Boolean.parseBoolean(properties.getProperty("hints", "true"));
		legacyZombieAggressionAnimation = Boolean.parseBoolean(properties.getProperty("legacyZombieAggressionAnimation", "true"));
		fastLeavesWhenBlocked = Boolean.parseBoolean(properties.getProperty("fastLeavesWhenBlocked", "true"));
		fastLeavesCustomModels = Boolean.parseBoolean(properties.getProperty("fastLeavesCustomModels", "true"));
		legacyTorchModel = Boolean.parseBoolean(properties.getProperty("legacyTorchModel", "true"));
		displayNameTagBorder = Boolean.parseBoolean(properties.getProperty("displayNameTagBorder", "true"));
		merchantTradingIndicator = Boolean.parseBoolean(properties.getProperty("merchantTradingIndicator", "true"));
		controllerSupport = Boolean.parseBoolean(properties.getProperty("controllerSupport", "true"));
		selectedController = Math.max(0, Integer.parseInt(properties.getProperty("selectedController", "0")));
		controllerIcons = properties.getProperty("controllerIcons", "auto");
		lockControlTypeChange = Boolean.parseBoolean(properties.getProperty("lockControlTypeChange", "false"));
		uiMode = UIMode.byName(properties.getProperty("uiMode", "auto"));
		controllerSensitivity = clampUnit(Float.parseFloat(properties.getProperty("controllerSensitivity", "0.5")));
		interfaceSensitivity = clampUnit(Float.parseFloat(properties.getProperty("interfaceSensitivity", "0.5")));
		invertYController = Boolean.parseBoolean(properties.getProperty("invertYController", "false"));
		linearCameraMovement = Boolean.parseBoolean(properties.getProperty("linearCameraMovement", "false"));
		invertControllerButtons = Boolean.parseBoolean(properties.getProperty("invertControllerButtons", "false"));
		leftStickDeadZone = clampUnit(Float.parseFloat(properties.getProperty("leftStickDeadZone", "0.25")));
		rightStickDeadZone = clampUnit(Float.parseFloat(properties.getProperty("rightStickDeadZone", "0.34")));
		leftTriggerDeadZone = clampUnit(Float.parseFloat(properties.getProperty("leftTriggerDeadZone", "0.2")));
		rightTriggerDeadZone = clampUnit(Float.parseFloat(properties.getProperty("rightTriggerDeadZone", "0.2")));
		controllerToasts = Boolean.parseBoolean(properties.getProperty("controllerToasts", "true"));
		smoothMovement = Boolean.parseBoolean(properties.getProperty("smoothMovement", "true"));
		controllerToggleCrouch = Boolean.parseBoolean(properties.getProperty("controllerToggleCrouch", "false"));
		controllerToggleSprint = Boolean.parseBoolean(properties.getProperty("controllerToggleSprint", "false"));
		controllerToggleUse = Boolean.parseBoolean(properties.getProperty("controllerToggleUse", "false"));
		controllerToggleAttack = Boolean.parseBoolean(properties.getProperty("controllerToggleAttack", "false"));
		unbindConflictingKeys = Boolean.parseBoolean(properties.getProperty("unbindConflictingKeys", "true"));
		unbindConflictingButtons = Boolean.parseBoolean(properties.getProperty("unbindConflictingButtons", "true"));
		displayControlTooltips = Boolean.parseBoolean(properties.getProperty("displayControlTooltips", "true"));
		inGameTooltips = Boolean.parseBoolean(properties.getProperty("inGameTooltips", "true"));
        loadModdedTabs = Boolean.parseBoolean(properties.getProperty("loadModdedTabs", "true"));
        loadVanillaTabs = Boolean.parseBoolean(properties.getProperty("loadVanillaTabs", "false"));
        allItemsTab = Boolean.parseBoolean(properties.getProperty("allItemsTab", "false"));
        globalLeaderboardsEndpoint = properties.getProperty("globalLeaderboardsEndpoint", globalLeaderboardsEndpoint);
    }

    public static void resetSettings() {
        boolean oldNearestMipmapScaling = nearestMipmapScaling;
        read(new Properties());
        save();
        Minecraft minecraft = Minecraft.getMinecraft();
        GameSettings settings = minecraft.gameSettings;
        if (oldNearestMipmapScaling != nearestMipmapScaling) ((GameSettingsAccessor) settings).legacy$setNeedsBlockModelRefresh(true);
        for (KeyBinding key : settings.keyBindings) key.setToDefault();
        KeyBinding.resetKeyBindingArrayAndHash();
        for (SoundCategory category : SoundCategory.values()) settings.setSoundLevel(category, 1.0f);
        reset(settings, GameSettings.Options.SENSITIVITY, 0.5f);
        reset(settings, GameSettings.Options.FOV, 70.0f);
        reset(settings, GameSettings.Options.GAMMA, 0.0f);
        reset(settings, GameSettings.Options.FRAMERATE_LIMIT, 120.0f);
        reset(settings, GameSettings.Options.RENDER_DISTANCE, minecraft.isJava64bit() ? 12.0f : 8.0f);
        reset(settings, GameSettings.Options.MIPMAP_LEVELS, 4.0f);
        reset(settings, GameSettings.Options.AUTO_JUMP, true);
        reset(settings, GameSettings.Options.VIEW_BOBBING, true);
        reset(settings, GameSettings.Options.INVERT_MOUSE, false);
        reset(settings, GameSettings.Options.TOUCHSCREEN, false);
        reset(settings, GameSettings.Options.REALMS_NOTIFICATIONS, true);
        reset(settings, GameSettings.Options.SNOOPER_ENABLED, true);
        reset(settings, GameSettings.Options.SHOW_SUBTITLES, false);
        reset(settings, GameSettings.Options.USE_FULLSCREEN, false);
        reset(settings, GameSettings.Options.ENABLE_VSYNC, true);
        reset(settings, GameSettings.Options.ENTITY_SHADOWS, true);
        reset(settings, GameSettings.Options.USE_VBO, true);
        reset(settings, GameSettings.Options.ANAGLYPH, false);
        reset(settings, GameSettings.Options.FORCE_UNICODE_FONT, false);
        reset(settings, GameSettings.Options.GRAPHICS, () -> settings.fancyGraphics ? 1 : 0, 1);
        reset(settings, GameSettings.Options.MAIN_HAND, () -> settings.mainHand.ordinal(), EnumHandSide.RIGHT.ordinal());
        reset(settings, GameSettings.Options.GUI_SCALE, () -> settings.guiScale, 0);
        reset(settings, GameSettings.Options.PARTICLES, () -> settings.particleSetting, 0);
        reset(settings, GameSettings.Options.RENDER_CLOUDS, () -> settings.clouds, 2);
        reset(settings, GameSettings.Options.AMBIENT_OCCLUSION, () -> settings.ambientOcclusion, 2);
        reset(settings, GameSettings.Options.ATTACK_INDICATOR, () -> settings.attackIndicator, 0);
        reset(settings, GameSettings.Options.NARRATOR, () -> settings.narrator, 0);
        settings.saveOptions();
        settings.onGuiClosed();
    }

    private static void reset(GameSettings settings, GameSettings.Options option, float value) {
        if (settings.getOptionFloatValue(option) != value) settings.setOptionFloatValue(option, value);
    }

    private static void reset(GameSettings settings, GameSettings.Options option, boolean value) {
        if (settings.getOptionOrdinalValue(option) != value) settings.setOptionValue(option, 1);
    }

    private static void reset(GameSettings settings, GameSettings.Options option, IntSupplier current, int value) {
        for (int i = 0; i < 4 && current.getAsInt() != value; i++) settings.setOptionValue(option, 1);
    }

    public static void save() {
        Properties properties = new Properties();
        properties.setProperty("gamma", Float.toString(gamma));
        properties.setProperty("overrideTerrainFogStart", Boolean.toString(overrideTerrainFogStart));
        properties.setProperty("terrainFogStart", Integer.toString(terrainFogStart));
        properties.setProperty("overrideTerrainFogEnd", Boolean.toString(overrideTerrainFogEnd));
        properties.setProperty("terrainFogEnd", Integer.toString(terrainFogEnd));
        properties.setProperty("unlinkMusicFromMasterVolume", Boolean.toString(unlinkMusicFromMasterVolume));
        properties.setProperty("musicFrequency", Integer.toString(musicFrequency));
        properties.setProperty("backSound", Boolean.toString(backSound));
        properties.setProperty("hoverFocusSound", Boolean.toString(hoverFocusSound));
        properties.setProperty("inventoryHoverFocusSound", Boolean.toString(inventoryHoverFocusSound));
        properties.setProperty("legacyResourcesAdded", Boolean.toString(legacyResourcesAdded));
        properties.setProperty("saveCache", Boolean.toString(saveCache));
        properties.setProperty("alwaysClearSaveCache", Boolean.toString(alwaysClearSaveCache));
        properties.setProperty("autoSaveWhenPaused", Boolean.toString(autoSaveWhenPaused));
        properties.setProperty("autoSaveInterval", Integer.toString(autoSaveInterval));
        properties.setProperty("autoSaveCountdown", Boolean.toString(autoSaveCountdown));
        properties.setProperty("screenshotToasts", Boolean.toString(screenshotToasts));
        properties.setProperty("fakeAutosaveScreen", Boolean.toString(fakeAutosaveScreen));
        properties.setProperty("fakeManualSaveScreen", Boolean.toString(fakeManualSaveScreen));
        properties.setProperty("displayHUD", Boolean.toString(displayHUD));
        properties.setProperty("displayHand", Boolean.toString(displayHand));
        properties.setProperty("displayGameMessages", Boolean.toString(displayGameMessages));
        properties.setProperty("showAutosaveIndicator", Boolean.toString(showAutosaveIndicator));
        properties.setProperty("titleScreenVersionText", Boolean.toString(titleScreenVersionText));
        properties.setProperty("hudScale", Integer.toString(hudScale));
        properties.setProperty("hudOpacity", Float.toString(hudOpacity));
        properties.setProperty("hudDistance", Float.toString(hudDistance));
        properties.setProperty("animatedCharacter", Boolean.toString(animatedCharacter));
        properties.setProperty("smoothAnimatedCharacter", Boolean.toString(smoothAnimatedCharacter));
        properties.setProperty("skipInitialSaveWarning", Boolean.toString(skipInitialSaveWarning));
        properties.setProperty("skipIntro", Boolean.toString(skipIntro));
        properties.setProperty("legacyLoadingAndConnecting", Boolean.toString(legacyLoadingAndConnecting));
		properties.setProperty("invertedCrosshair", Boolean.toString(invertedCrosshair));
		properties.setProperty("legacyAdvancements", Boolean.toString(legacyAdvancements));
		properties.setProperty("legacyPotionsBar", Boolean.toString(legacyPotionsBar));
		properties.setProperty("legacyBossBars", Boolean.toString(legacyBossBars));
		properties.setProperty("legacyPinkBossBars", Boolean.toString(legacyPinkBossBars));
		properties.setProperty("legacyFont", Boolean.toString(legacyFont));
		properties.setProperty("legacyTooltips", Boolean.toString(legacyTooltips));
		properties.setProperty("legacyItemTooltipScaling", Boolean.toString(legacyItemTooltipScaling));
		properties.setProperty("classicCrafting", Boolean.toString(classicCrafting));
		properties.setProperty("classicTrading", Boolean.toString(classicTrading));
		properties.setProperty("showVanillaRecipeBook", Boolean.toString(showVanillaRecipeBook));
		properties.setProperty("nearestMipmapScaling", Boolean.toString(nearestMipmapScaling));
		properties.setProperty("mapsWithCoords", Boolean.toString(mapsWithCoords));
		properties.setProperty("legacyFlight", Boolean.toString(legacyFlight));
		properties.setProperty("legacyShieldControls", Boolean.toString(legacyShieldControls));
		properties.setProperty("flyingViewRolling", Boolean.toString(flyingViewRolling));
		properties.setProperty("hints", Boolean.toString(hints));
		properties.setProperty("legacyZombieAggressionAnimation", Boolean.toString(legacyZombieAggressionAnimation));
		properties.setProperty("fastLeavesWhenBlocked", Boolean.toString(fastLeavesWhenBlocked));
		properties.setProperty("fastLeavesCustomModels", Boolean.toString(fastLeavesCustomModels));
		properties.setProperty("legacyTorchModel", Boolean.toString(legacyTorchModel));
		properties.setProperty("displayNameTagBorder", Boolean.toString(displayNameTagBorder));
		properties.setProperty("merchantTradingIndicator", Boolean.toString(merchantTradingIndicator));
		properties.setProperty("controllerSupport", Boolean.toString(controllerSupport));
		properties.setProperty("selectedController", Integer.toString(selectedController));
		properties.setProperty("controllerIcons", controllerIcons);
		properties.setProperty("lockControlTypeChange", Boolean.toString(lockControlTypeChange));
		properties.setProperty("uiMode", uiMode.getName());
		properties.setProperty("controllerSensitivity", Float.toString(controllerSensitivity));
		properties.setProperty("interfaceSensitivity", Float.toString(interfaceSensitivity));
		properties.setProperty("invertYController", Boolean.toString(invertYController));
		properties.setProperty("linearCameraMovement", Boolean.toString(linearCameraMovement));
		properties.setProperty("invertControllerButtons", Boolean.toString(invertControllerButtons));
		properties.setProperty("leftStickDeadZone", Float.toString(leftStickDeadZone));
		properties.setProperty("rightStickDeadZone", Float.toString(rightStickDeadZone));
		properties.setProperty("leftTriggerDeadZone", Float.toString(leftTriggerDeadZone));
		properties.setProperty("rightTriggerDeadZone", Float.toString(rightTriggerDeadZone));
		properties.setProperty("controllerToasts", Boolean.toString(controllerToasts));
		properties.setProperty("smoothMovement", Boolean.toString(smoothMovement));
		properties.setProperty("controllerToggleCrouch", Boolean.toString(controllerToggleCrouch));
		properties.setProperty("controllerToggleSprint", Boolean.toString(controllerToggleSprint));
		properties.setProperty("controllerToggleUse", Boolean.toString(controllerToggleUse));
		properties.setProperty("controllerToggleAttack", Boolean.toString(controllerToggleAttack));
		properties.setProperty("unbindConflictingKeys", Boolean.toString(unbindConflictingKeys));
		properties.setProperty("unbindConflictingButtons", Boolean.toString(unbindConflictingButtons));
		properties.setProperty("displayControlTooltips", Boolean.toString(displayControlTooltips));
		properties.setProperty("inGameTooltips", Boolean.toString(inGameTooltips));
        properties.setProperty("loadModdedTabs", Boolean.toString(loadModdedTabs));
        properties.setProperty("loadVanillaTabs", Boolean.toString(loadVanillaTabs));
        properties.setProperty("allItemsTab", Boolean.toString(allItemsTab));
        properties.setProperty("globalLeaderboardsEndpoint", globalLeaderboardsEndpoint);
        ControllerMappings.write(properties);
        try {
            Files.createDirectories(FILE.getParent());
            try (Writer writer = Files.newBufferedWriter(FILE)) {
                properties.store(writer, null);
            }
        } catch (IOException exception) {
            Legacy4J.LOGGER.warn("Failed to save {}", FILE, exception);
        }
    }

	public enum UIMode implements IStringSerializable {
		AUTO("auto"),
		FHD("fhd"),
		HD("hd"),
		SD("sd");

		private final String name;
		private final String translateKey;

		UIMode(String name) {
			this.name = name;
			this.translateKey = "legacy.options.uiMode." + name;
		}

		public static UIMode byName(String name) {
			for (UIMode mode : values()) {
				if (mode.name.equals(name)) return mode;
			}
			return AUTO;
		}

		public String getDisplayName() {
			return I18n.format(translateKey);
		}

		public boolean isFHD() {
			return this == FHD;
		}

		public boolean isHD() {
			return this == HD;
		}

		public boolean isSD() {
			return this == SD;
		}

		public boolean isHDOrLower() {
			return isHD() || isSD();
		}

		@Override
		public String getName() {
			return name;
		}
	}
}
