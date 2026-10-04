package wily.legacy.client;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;

public final class LegacyWater {
    public static final float WATER_TRANSPARENCY = 0.64705884f;
    private static int program = -1;
    private static int fadeDistanceUniform;
    private static int fogModeUniform;

    private LegacyWater() {
    }

    public static void init() {
        if (program != -1) return;
        program = LegacyShaders.createProgram("water");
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
        GL20.glUniform1f(fadeDistanceUniform, LegacyOptions.getTerrainFogStartDistance());
        GL20.glUniform1i(fogModeUniform, GL11.glGetInteger(GL11.GL_FOG_MODE));
    }

    public static void end() {
        if (isAvailable()) GL20.glUseProgram(0);
    }
}
