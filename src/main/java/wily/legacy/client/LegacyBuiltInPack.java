package wily.legacy.client;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.JarURLConnection;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import net.minecraft.client.resources.AbstractResourcePack;
import net.minecraft.client.resources.ResourcePackFileNotFoundException;
import wily.legacy.Legacy4J;

public final class LegacyBuiltInPack extends AbstractResourcePack {
    private final String root;
    private final String name;
    private final Set<String> files = new HashSet<>();
    private final Set<String> domains = new HashSet<>();

    public LegacyBuiltInPack(String id, String name) {
        super(locate("resourcepacks/" + id + "/"));
        this.root = "resourcepacks/" + id + "/";
        this.name = name;
        index();
    }

    private static File locate(String root) {
        URL url = LegacyBuiltInPack.class.getResource("/" + root + "pack.mcmeta");
        try {
            if (url != null && "jar".equals(url.getProtocol())) return new File(((JarURLConnection) url.openConnection()).getJarFileURL().toURI());
            if (url != null) return new File(url.toURI()).getParentFile();
        } catch (IOException | URISyntaxException | IllegalArgumentException exception) {
            Legacy4J.LOGGER.warn("Failed to locate the built-in pack {}", root, exception);
        }
        return new File(root);
    }

    private void index() {
        try {
            if (resourcePackFile.isDirectory()) {
                Path base = resourcePackFile.toPath();
                try (Stream<Path> paths = Files.walk(base)) {
                    paths.filter(Files::isRegularFile).forEach(path -> add(base.relativize(path).toString().replace(File.separatorChar, '/')));
                }
            } else if (resourcePackFile.isFile()) {
                try (ZipFile zip = new ZipFile(resourcePackFile)) {
                    Enumeration<? extends ZipEntry> entries = zip.entries();
                    while (entries.hasMoreElements()) {
                        ZipEntry entry = entries.nextElement();
                        if (!entry.isDirectory() && entry.getName().startsWith(root)) add(entry.getName().substring(root.length()));
                    }
                }
            }
        } catch (IOException exception) {
            Legacy4J.LOGGER.warn("Failed to read the built-in pack {}", root, exception);
        }
    }

    private void add(String file) {
        files.add(file);
        String[] parts = file.split("/");
        if (parts.length > 2 && parts[0].equals("assets")) domains.add(parts[1]);
    }

    @Override
    protected InputStream getInputStreamByName(String file) throws IOException {
        InputStream stream = files.contains(file) ? LegacyBuiltInPack.class.getResourceAsStream("/" + root + file) : null;
        if (stream == null) throw new ResourcePackFileNotFoundException(resourcePackFile, file);
        return stream;
    }

    @Override
    protected boolean hasResourceName(String file) {
        return files.contains(file);
    }

    @Override
    public Set<String> getResourceDomains() {
        return domains;
    }

    @Override
    public String getPackName() {
        return name;
    }
}
