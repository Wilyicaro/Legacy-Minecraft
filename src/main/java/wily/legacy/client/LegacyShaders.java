package wily.legacy.client;

import wily.legacy.Legacy4J;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.IResource;
import net.minecraft.util.ResourceLocation;
import org.apache.commons.io.IOUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GLContext;

public final class LegacyShaders {
    private LegacyShaders() {
    }

    public static int createProgram(String name) {
        if (!GLContext.getCapabilities().OpenGL20) return 0;
        try {
            int vertex = compile(GL20.GL_VERTEX_SHADER, name + ".vsh");
            int fragment = compile(GL20.GL_FRAGMENT_SHADER, name + ".fsh");
            int id = GL20.glCreateProgram();
            GL20.glAttachShader(id, vertex);
            GL20.glAttachShader(id, fragment);
            GL20.glLinkProgram(id);
            if (GL20.glGetProgrami(id, GL20.GL_LINK_STATUS) != GL11.GL_FALSE) return id;
            Legacy4J.LOGGER.warn("Failed to link shader {}: {}", name, GL20.glGetProgramInfoLog(id, 1024));
        } catch (IOException exception) {
            Legacy4J.LOGGER.warn("Failed to load shader {}", name, exception);
        }
        return 0;
    }

    private static int compile(int type, String file) throws IOException {
        String source;
        try (IResource resource = Minecraft.getMinecraft().getResourceManager().getResource(new ResourceLocation(Legacy4J.MOD_ID, "shaders/" + file))) {
            source = IOUtils.toString(resource.getInputStream(), StandardCharsets.UTF_8);
        }
        int id = GL20.glCreateShader(type);
        GL20.glShaderSource(id, source);
        GL20.glCompileShader(id);
        if (GL20.glGetShaderi(id, GL20.GL_COMPILE_STATUS) == GL11.GL_FALSE) Legacy4J.LOGGER.warn("Failed to compile shader {}: {}", file, GL20.glGetShaderInfoLog(id, 1024));
        return id;
    }
}
