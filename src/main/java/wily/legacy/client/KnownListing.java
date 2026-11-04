package wily.legacy.client;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.client.Minecraft;
import wily.legacy.Legacy4J;

public final class KnownListing {
    private final Path path;
    private final Set<String> entries = new TreeSet<>();

    public KnownListing(String type) {
        path = Minecraft.getMinecraft().gameDir.toPath().resolve("known_" + type + ".json");
        if (!Files.exists(path)) return;
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            for (JsonElement element : new JsonParser().parse(reader).getAsJsonArray()) entries.add(element.getAsString());
        } catch (Exception exception) {
            Legacy4J.LOGGER.error("Failed to read {}, known {} will be reset", path.getFileName(), type, exception);
        }
    }

    public boolean contains(String id) {
        return entries.contains(id);
    }

    public void add(String id) {
        if (entries.add(id)) save();
    }

    public void clear() {
        entries.clear();
        save();
    }

    private void save() {
        JsonArray array = new JsonArray();
        entries.forEach(array::add);
        try (Writer writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
            new GsonBuilder().setPrettyPrinting().create().toJson(array, writer);
        } catch (Exception exception) {
            Legacy4J.LOGGER.error("Failed to write {}", path.getFileName(), exception);
        }
    }
}
