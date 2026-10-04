package creepereater.legacy.client;

import creepereater.legacy.Legacy4J;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;

public final class LegacyOptions {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("legacy4j.properties");
    public static float gamma = 0.5f;

    static {
        load();
    }

    private LegacyOptions() {
    }

    private static void load() {
        if (!Files.exists(FILE)) return;
        Properties properties = new Properties();
        try (Reader reader = Files.newBufferedReader(FILE)) {
            properties.load(reader);
            gamma = Math.max(0.0f, Math.min(1.0f, Float.parseFloat(properties.getProperty("gamma", "0.5"))));
        } catch (IOException | NumberFormatException exception) {
            Legacy4J.LOGGER.warn("Failed to load {}", FILE, exception);
        }
    }

    public static void save() {
        Properties properties = new Properties();
        properties.setProperty("gamma", Float.toString(gamma));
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
