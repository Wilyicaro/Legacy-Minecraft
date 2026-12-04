package wily.legacy.client;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.ResourcePackRepository;
import net.minecraft.client.settings.GameSettings;
import wily.legacy.Legacy4J;
import wily.legacy.mixin.client.ResourcePackRepositoryEntryAccessor;

public final class LegacyBuiltInPacks {
    private static final String LEGACY_RESOURCES_NAME = "Legacy Resources";
    private static ResourcePackRepository.Entry legacyResources;
    private static boolean addedByDefault;
    private static boolean changed;

    private LegacyBuiltInPacks() {
    }

    public static ResourcePackRepository.Entry getLegacyResources(ResourcePackRepository repository) {
        if (legacyResources == null) {
            legacyResources = ResourcePackRepositoryEntryAccessor.legacy$create(repository, new LegacyBuiltInPack("legacy_resources", LEGACY_RESOURCES_NAME));
            try {
                legacyResources.updateResourcePack();
            } catch (IOException exception) {
                Legacy4J.LOGGER.warn("Failed to load the Legacy Resources pack", exception);
            }
        }
        return legacyResources;
    }

    public static boolean isBuiltIn(ResourcePackRepository.Entry entry) {
        return entry.getResourcePack() instanceof LegacyBuiltInPack;
    }

    public static void addDefaults(GameSettings settings) {
        if (isDefaultAdded()) return;
        if (!settings.resourcePacks.contains(LEGACY_RESOURCES_NAME)) settings.resourcePacks.add(0, LEGACY_RESOURCES_NAME);
        addedByDefault = true;
    }

    private static boolean isDefaultAdded() {
        Properties properties = new Properties();
        try (Reader reader = Files.newBufferedReader(Minecraft.getMinecraft().gameDir.toPath().resolve("config").resolve("legacy4j.properties"))) {
            properties.load(reader);
        } catch (IOException exception) {
            return false;
        }
        return Boolean.parseBoolean(properties.getProperty("legacyResourcesAdded"));
    }

    public static void onOptionsSaved() {
        if (!addedByDefault) return;
        addedByDefault = false;
        LegacyOptions.legacyResourcesAdded = true;
        LegacyOptions.save();
    }

    public static boolean isLegacyResourcesEnabled() {
        ResourcePackRepository repository = Minecraft.getMinecraft().getResourcePackRepository();
        return repository.getRepositoryEntries().contains(getLegacyResources(repository));
    }

    public static void setLegacyResourcesEnabled(boolean enabled) {
        Minecraft minecraft = Minecraft.getMinecraft();
        ResourcePackRepository repository = minecraft.getResourcePackRepository();
        ResourcePackRepository.Entry entry = getLegacyResources(repository);
        List<ResourcePackRepository.Entry> entries = new ArrayList<>(repository.getRepositoryEntries());
        entries.remove(entry);
        minecraft.gameSettings.resourcePacks.remove(entry.getResourcePackName());
        if (enabled) {
            entries.add(0, entry);
            minecraft.gameSettings.resourcePacks.add(0, entry.getResourcePackName());
        }
        repository.setRepositories(entries);
        changed = true;
    }

    public static void applyChanges() {
        if (!changed) return;
        changed = false;
        Minecraft.getMinecraft().scheduleResourcesRefresh();
    }
}
