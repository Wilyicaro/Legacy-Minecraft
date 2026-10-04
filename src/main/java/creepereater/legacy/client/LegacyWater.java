package creepereater.legacy.client;

import net.minecraft.client.Minecraft;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;

public final class LegacyWater {
    public static final float WATER_TRANSPARENCY = 0.64705884f;
    private static final String VERTEX = "#version 120\nvarying vec4 vertexColor;\nvarying vec2 texCoord0;\nvarying vec2 texCoord2;\nvarying float vertexDistance;\nvoid main() {\n    vec4 pos = gl_ModelViewMatrix * gl_Vertex;\n    gl_Position = gl_ProjectionMatrix * pos;\n    vertexDistance = length(pos.xyz);\n    vertexColor = gl_Color;\n    texCoord0 = (gl_TextureMatrix[0] * gl_MultiTexCoord0).xy;\n    texCoord2 = (gl_TextureMatrix[1] * gl_MultiTexCoord1).xy;\n}\n";
    private static final String FRAGMENT = "#version 120\nuniform sampler2D Sampler0;\nuniform sampler2D Sampler2;\nuniform float fadeDistance;\nuniform int fogMode;\nvarying vec4 vertexColor;\nvarying vec2 texCoord0;\nvarying vec2 texCoord2;\nvarying float vertexDistance;\nvoid main() {\n    vec4 color = texture2D(Sampler0, texCoord0);\n    if (vertexColor.a > 0.64 && vertexColor.a < 0.66) {\n        color.rgb *= vertexColor.rgb;\n        color.a = color.a + (1.0 - color.a) * clamp(vertexDistance / max(fadeDistance, 1.0), 0.0, 1.0);\n    } else {\n        color *= vertexColor;\n    }\n    color.rgb *= texture2D(Sampler2, texCoord2).rgb;\n    float fog = fogMode == 9729 ? (gl_Fog.end - vertexDistance) * gl_Fog.scale : fogMode == 2049 ? exp(-pow(gl_Fog.density * vertexDistance, 2.0)) : exp(-gl_Fog.density * vertexDistance);\n    color.rgb = mix(gl_Fog.color.rgb, color.rgb, clamp(fog, 0.0, 1.0));\n    gl_FragColor = color;\n}\n";
    private static int program = -1;
    private static int fadeDistanceUniform;
    private static int fogModeUniform;

    private LegacyWater() {
    }

    public static void init() {
        if (program != -1) return;
        program = LegacyGamma.createProgram(VERTEX, FRAGMENT);
        if (program == 0) return;
        fadeDistanceUniform = GL20.glGetUniformLocation(program, "fadeDistance");
        fogModeUniform = GL20.glGetUniformLocation(program, "fogMode");
        GL20.glUseProgram(program);
        GL20.glUniform1i(GL20.glGetUniformLocation(program, "Sampler0"), 0);
        GL20.glUniform1i(GL20.glGetUniformLocation(program, "Sampler2"), 1);
        GL20.glUseProgram(0);
    }

    public static boolean isAvailable() {
        return program > 0;
    }

    public static void begin() {
        if (!isAvailable()) return;
        GL20.glUseProgram(program);
        GL20.glUniform1f(fadeDistanceUniform, Minecraft.getInstance().options.viewDistance * 16 * 0.75f);
        GL20.glUniform1i(fogModeUniform, GL11.glGetInteger(GL11.GL_FOG_MODE));
    }

    public static void end() {
        if (isAvailable()) GL20.glUseProgram(0);
    }
}
