package creepereater.legacy.client;

import creepereater.legacy.Legacy4J;
import java.nio.ByteBuffer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.render.platform.GlStateManager;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GLContext;

public final class LegacyGamma {
    private static final String VERTEX = "#version 120\nvarying vec2 texCoord;\nvoid main() {\n    texCoord = gl_Vertex.xy * 0.5 + 0.5;\n    gl_Position = vec4(gl_Vertex.xy, 0.0, 1.0);\n}\n";
    private static final String FRAGMENT = "#version 120\nuniform sampler2D InSampler;\nuniform float gamma;\nvarying vec2 texCoord;\nvoid main() {\n    vec4 diffuseColor = texture2D(InSampler, texCoord);\n    gl_FragColor = vec4(pow(diffuseColor.rgb, vec3(1.0 / gamma)), 1.0);\n}\n";
    private static int program = -1;
    private static int gammaUniform;
    private static int texture = -1;
    private static int textureWidth;
    private static int textureHeight;

    private LegacyGamma() {
    }

    public static void render() {
        if (program == -1) {
            program = createProgram(VERTEX, FRAGMENT);
            if (program != 0) gammaUniform = GL20.glGetUniformLocation(program, "gamma");
        }
        if (program == 0) return;
        Minecraft minecraft = Minecraft.getInstance();
        int width = minecraft.width;
        int height = minecraft.height;
        if (width <= 0 || height <= 0) return;
        if (texture == -1) texture = GlStateManager.genTextures();
        GlStateManager.bindTexture(texture);
        if (width != textureWidth || height != textureHeight) {
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGB8, width, height, 0, GL11.GL_RGB, GL11.GL_UNSIGNED_BYTE, (ByteBuffer) null);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
            textureWidth = width;
            textureHeight = height;
        }
        GL11.glCopyTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, 0, 0, width, height);
        GlStateManager.disableDepthTest();
        GlStateManager.depthMask(false);
        GlStateManager.disableBlend();
        GlStateManager.disableAlphaTest();
        GlStateManager.enableTexture();
        GL20.glUseProgram(program);
        GL20.glUniform1f(gammaUniform, LegacyOptions.gamma * 1.5f + 0.5f);
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glVertex2f(-1.0f, -1.0f);
        GL11.glVertex2f(1.0f, -1.0f);
        GL11.glVertex2f(1.0f, 1.0f);
        GL11.glVertex2f(-1.0f, 1.0f);
        GL11.glEnd();
        GL20.glUseProgram(0);
        GlStateManager.depthMask(true);
        GlStateManager.enableDepthTest();
        GlStateManager.enableAlphaTest();
    }

    static int createProgram(String vertexSource, String fragmentSource) {
        if (!GLContext.getCapabilities().OpenGL20) return 0;
        int vertex = compile(GL20.GL_VERTEX_SHADER, vertexSource);
        int fragment = compile(GL20.GL_FRAGMENT_SHADER, fragmentSource);
        int id = GL20.glCreateProgram();
        GL20.glAttachShader(id, vertex);
        GL20.glAttachShader(id, fragment);
        GL20.glLinkProgram(id);
        if (GL20.glGetProgrami(id, GL20.GL_LINK_STATUS) == GL11.GL_FALSE) {
            Legacy4J.LOGGER.warn("Failed to link shader: {}", GL20.glGetProgramInfoLog(id, 1024));
            return 0;
        }
        return id;
    }

    private static int compile(int type, String source) {
        int id = GL20.glCreateShader(type);
        GL20.glShaderSource(id, source);
        GL20.glCompileShader(id);
        if (GL20.glGetShaderi(id, GL20.GL_COMPILE_STATUS) == GL11.GL_FALSE) Legacy4J.LOGGER.warn("Failed to compile shader: {}", GL20.glGetShaderInfoLog(id, 1024));
        return id;
    }
}
