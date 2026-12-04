package wily.legacy.client;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.resources.ResourcePackRepository;
import net.minecraft.util.ResourceLocation;
import wily.legacy.Legacy4J;

public final class LegacyAlbums {
    public static final String MINECRAFT = "minecraft";
    private static final ResourceLocation DEFAULT_ICON = new ResourceLocation("legacy", "textures/gui/icon/default_pack.png");
    private static final ResourceLocation DEFAULT_BACKGROUND = new ResourceLocation("legacy", "textures/gui/icon/default_pack_background.png");
    private static final String WORLD_FILE = "legacy4j_album.txt";

    private LegacyAlbums() {
    }

    public static final class Album {
        public final String id;
        public final String name;
        public final String description;
        public final ResourceLocation background;
        private final ResourcePackRepository.Entry entry;

        private Album(String id, String name, String description, ResourceLocation background, ResourcePackRepository.Entry entry) {
            this.id = id;
            this.name = name;
            this.description = description;
            this.background = background;
            this.entry = entry;
        }

        public void bindIcon() {
            Minecraft minecraft = Minecraft.getMinecraft();
            if (entry != null) entry.bindTexturePackIcon(minecraft.getTextureManager());
            else minecraft.getTextureManager().bindTexture(DEFAULT_ICON);
        }
    }

    public static List<Album> getAlbums() {
        ResourcePackRepository repository = Minecraft.getMinecraft().getResourcePackRepository();
        repository.updateRepositoryEntriesAll();
        List<Album> albums = new ArrayList<>();
        albums.add(new Album(MINECRAFT, "Minecraft", I18n.format("legacy.menu.albums.resource.minecraft.description"), DEFAULT_BACKGROUND, null));
        for (ResourcePackRepository.Entry entry : repository.getRepositoryEntriesAll()) if (!LegacyBuiltInPacks.isBuiltIn(entry)) albums.add(new Album(entry.getResourcePackName(), entry.getResourcePackName().replaceFirst("\\.zip$", ""), entry.getTexturePackDescription(), null, entry));
        return albums;
    }

    public static String getCurrentId() {
        List<ResourcePackRepository.Entry> entries = new ArrayList<>(Minecraft.getMinecraft().getResourcePackRepository().getRepositoryEntries());
        entries.removeIf(LegacyBuiltInPacks::isBuiltIn);
        return entries.isEmpty() ? MINECRAFT : entries.size() == 1 ? entries.get(0).getResourcePackName() : null;
    }

    public static void apply(String id) {
        if (id == null || id.equals(getCurrentId())) return;
        Minecraft minecraft = Minecraft.getMinecraft();
        ResourcePackRepository repository = minecraft.getResourcePackRepository();
        repository.updateRepositoryEntriesAll();
        List<ResourcePackRepository.Entry> entries = new ArrayList<>();
        for (ResourcePackRepository.Entry entry : repository.getRepositoryEntries()) {
            if (LegacyBuiltInPacks.isBuiltIn(entry)) entries.add(entry);
        }
        int builtIn = entries.size();
        for (ResourcePackRepository.Entry entry : repository.getRepositoryEntriesAll()) {
            if (!LegacyBuiltInPacks.isBuiltIn(entry) && entry.getResourcePackName().equals(id)) entries.add(entry);
        }
        if (entries.size() == builtIn && !id.equals(MINECRAFT)) return;
        repository.setRepositories(entries);
        minecraft.gameSettings.resourcePacks.clear();
        minecraft.gameSettings.incompatibleResourcePacks.clear();
        for (ResourcePackRepository.Entry entry : entries) {
            minecraft.gameSettings.resourcePacks.add(entry.getResourcePackName());
            if (entry.getPackFormat() != 3) minecraft.gameSettings.incompatibleResourcePacks.add(entry.getResourcePackName());
        }
        minecraft.gameSettings.saveOptions();
        minecraft.refreshResources();
    }

    public static void saveForWorld(String folder, String id) {
        File file = LegacySaveCache.getWorldFile(folder, WORLD_FILE);
        try {
            Files.write(file.toPath(), Collections.singletonList(id), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            Legacy4J.LOGGER.warn("Failed to save the resource album of world {}", folder, exception);
        }
    }

    public static String getForWorld(String folder) {
        File file = Minecraft.getMinecraft().getSaveLoader().getFile(folder, WORLD_FILE);
        if (!file.isFile()) return null;
        try {
            List<String> lines = Files.readAllLines(file.toPath(), StandardCharsets.UTF_8);
            return lines.isEmpty() ? null : lines.get(0).trim();
        } catch (IOException exception) {
            Legacy4J.LOGGER.warn("Failed to read the resource album of world {}", folder, exception);
            return null;
        }
    }
}
