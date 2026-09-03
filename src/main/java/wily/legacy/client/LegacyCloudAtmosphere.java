package wily.legacy.client;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.dimension.DimensionType;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.joml.Vector4fc;
import wily.factoryapi.FactoryAPI;
//? if fabric || (>=1.21 && neoforge) {
import wily.legacy.client.screen.compat.IrisCompat;
//?}

public final class LegacyCloudAtmosphere {
    private static final float TWO_PI = 6.2831855f;
    private static final Identifier VANILLA_CLOUD_SHADER = Identifier.withDefaultNamespace("shaders/core/rendertype_clouds.fsh");

    private static final class CloudGeometry {
        private static final float LEGACY_HEIGHT = 128.0f;
        private static final int DRAW_DISTANCE_EXTENSION_CHUNKS = 16;

        private CloudGeometry() {
        }
    }

    private static final class SunriseColors {
        private static final float SPAN = 0.4f;
        private static final int DARK = 0xFFB23333;
        private static final int BRIGHT = 0xFFFFE533;

        private SunriseColors() {
        }
    }

    private static final class FogTuning {
        private static final float SUNRISE_TINT_STRENGTH = 0.96f;

        private FogTuning() {
        }
    }

    private static final class CloudTintTuning {
        private static final float NORMAL_WARM_VIEW_THRESHOLD = 0.2f;
        private static final float LEGACY_HEIGHT_WARM_VIEW_THRESHOLD = 0.16f;

        private CloudTintTuning() {
        }
    }

    private LegacyCloudAtmosphere() {
    }

    public static boolean areLceCloudsEnabled() {
        return LegacyOptions.lceClouds.get() && !isShaderPackInUse();
    }

    public static boolean areLegacyCloudHeightAndTextureEnabled() {
        return areLceCloudsEnabled() && LegacyOptions.legacyCloudHeightAndTexture.get();
    }

    public static int getCloudDrawDistanceBlocks() {
        return getCloudDrawDistanceBlocks(Minecraft.getInstance().options.getEffectiveRenderDistance());
    }

    public static int getCloudDrawDistanceBlocks(int renderDistanceChunks) {
        return getCloudDrawDistanceChunks(renderDistanceChunks) * 16;
    }

    public static int getCloudDrawDistanceChunks() {
        return getCloudDrawDistanceChunks(Minecraft.getInstance().options.getEffectiveRenderDistance());
    }

    public static int getCloudDrawDistanceChunks(int renderDistanceChunks) {
        return Math.max(0, renderDistanceChunks) + CloudGeometry.DRAW_DISTANCE_EXTENSION_CHUNKS;
    }

    public static float getCloudFogEndBlocks() {
        return getCloudDrawDistanceBlocks();
    }

    public static boolean shouldUseConsoleAtmosphere(ClientLevel level) {
        return areLceCloudsEnabled() && level.dimensionType().skybox() == DimensionType.Skybox.OVERWORLD;
    }

    public static boolean shouldUseConsoleAtmosphereColors(ClientLevel level, float partialTick) {
        return shouldUseConsoleAtmosphere(level) && !isWeatherActive(level, partialTick);
    }


    public static boolean shouldUseWarmCloudTransparency(ClientLevel level, float partialTick) {
        if (!shouldUseConsoleAtmosphere(level)) {
            return false;
        }

        Camera camera = Minecraft.getInstance().gameRenderer.mainCamera();
        if (camera == null || isNightVisionActive(camera)) {
            return false;
        }

        float sampledPartialTick = partialTick - Mth.floor(partialTick);
        if (ARGB.colorFromVector4f(getSunriseColor(getTimeOfDay(level, sampledPartialTick))) == 0) {
            return false;
        }

        float warmViewThreshold = areLegacyCloudHeightAndTextureEnabled()
            ? CloudTintTuning.LEGACY_HEIGHT_WARM_VIEW_THRESHOLD
            : CloudTintTuning.NORMAL_WARM_VIEW_THRESHOLD;
        return getSunriseCloudViewBlend(level, camera, sampledPartialTick) > warmViewThreshold;
    }

    public static boolean shouldUsePackCloudShader() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.getResourceManager().getResourceStack(VANILLA_CLOUD_SHADER).size() > 1;
    }


    private static Vector3fc getSkyColor(ClientLevel level, Camera camera, float partialTick) {
        float brightness = getDayBrightness(getTimeOfDay(level, partialTick));
        Vector3fc skyColor = getVisualColor(camera, EnvironmentAttributes.SKY_COLOR, partialTick);
        float[] rgb = new float[]{
            skyColor.x() * brightness,
            skyColor.y() * brightness,
            skyColor.z() * brightness
        };

        applyWeatherGreyscale(rgb, level.getRainLevel(partialTick), 0.6f);
        applyWeatherGreyscale(rgb, level.getThunderLevel(partialTick), 0.2f);

        return ARGB.vector3fFromRGB24(ARGB.colorFromFloat(1.0f, rgb[0], rgb[1], rgb[2]));
    }


    public static Vector3fc getAtmosphericFogColor(ClientLevel level, Camera camera, int renderDistanceChunks, float partialTick) {
        if (!shouldUseConsoleAtmosphere(level)) {
            return getVisualColor(camera, EnvironmentAttributes.FOG_COLOR, partialTick);
        }

        boolean clearWeather = shouldUseConsoleAtmosphereColors(level, partialTick);
        float[] rgb = clearWeather
            ? getDimensionFogRgb(level, camera, partialTick)
            : getVisualRgb(camera, EnvironmentAttributes.FOG_COLOR, partialTick);

        if (!isNightVisionActive(camera) && renderDistanceChunks >= 4) {
            Vector4fc sunriseColor = getSunriseColor(getTimeOfDay(level, partialTick));
            if (ARGB.colorFromVector4f(sunriseColor) != 0) {
                float sunriseBlend = getSunriseFogBlend(level, camera, partialTick, sunriseColor);
                if (sunriseBlend > 0.0f) {
                    rgb[0] = Mth.lerp(sunriseBlend, rgb[0], sunriseColor.x());
                    rgb[1] = Mth.lerp(sunriseBlend, rgb[1], sunriseColor.y());
                    rgb[2] = Mth.lerp(sunriseBlend, rgb[2], sunriseColor.z());
                }
            }
        }

        Vector3fc skyColor = clearWeather ? getSkyColor(level, camera, partialTick) : getVisualColor(camera, EnvironmentAttributes.SKY_COLOR, partialTick);
        float skyBlend = getFogToSkyBlendFactor(renderDistanceChunks);
        rgb[0] += (skyColor.x() - rgb[0]) * skyBlend;
        rgb[1] += (skyColor.y() - rgb[1]) * skyBlend;
        rgb[2] += (skyColor.z() - rgb[2]) * skyBlend;

        return ARGB.vector3fFromRGB24(ARGB.colorFromFloat(1.0f, rgb[0], rgb[1], rgb[2]));
    }


    public static Vector4fc getSunriseColor(float timeOfDay) {
        float cosine = Mth.cos(timeOfDay * TWO_PI);
        if (cosine < -SunriseColors.SPAN || cosine > SunriseColors.SPAN) {
            return ARGB.vector4fFromARGB32(0);
        }

        float gradient = cosine / SunriseColors.SPAN * 0.5f + 0.5f;
        float alpha = Mth.square(1.0f - (1.0f - Mth.sin(gradient * Mth.PI)) * 0.99f);
        float red = Mth.lerp(gradient, ARGB.redFloat(SunriseColors.DARK), ARGB.redFloat(SunriseColors.BRIGHT));
        float green = Mth.lerp(gradient, ARGB.greenFloat(SunriseColors.DARK), ARGB.greenFloat(SunriseColors.BRIGHT));
        float blue = Mth.lerp(gradient, ARGB.blueFloat(SunriseColors.DARK), ARGB.blueFloat(SunriseColors.BRIGHT));
        return ARGB.vector4fFromARGB32(ARGB.colorFromFloat(alpha, red, green, blue));
    }

    public static Vector4fc getSunriseAndSunsetColor(ClientLevel level, float partialTick) {
        return getSunriseColor(getTimeOfDay(level, partialTick));
    }

    private static float[] getDimensionFogRgb(ClientLevel level, Camera camera, float partialTick) {
        float brightness = getDayBrightness(getTimeOfDay(level, partialTick));
        float redGreenBrightness = brightness * 0.94f + 0.06f;
        float blueBrightness = brightness * 0.91f + 0.09f;
        Vector3fc fogColor = getVisualColor(camera, EnvironmentAttributes.FOG_COLOR, partialTick);
        return new float[]{
            fogColor.x() * redGreenBrightness,
            fogColor.y() * redGreenBrightness,
            fogColor.z() * blueBrightness
        };
    }

    private static Vector3fc getVisualColor(Camera camera, EnvironmentAttribute<Vector3fc> attribute, float partialTick) {
        return camera.attributeProbe().getValue(attribute, partialTick);
    }


    private static float[] getVisualRgb(Camera camera, EnvironmentAttribute<Vector3fc> attribute, float partialTick) {
        Vector3fc color = getVisualColor(camera, attribute, partialTick);
        return new float[]{color.x(), color.y(), color.z()};
    }


    private static boolean isWeatherActive(ClientLevel level, float partialTick) {
        return level.getRainLevel(partialTick) > 0.0f || level.getThunderLevel(partialTick) > 0.0f;
    }

    private static boolean isShaderPackInUse() {
        if (!FactoryAPI.isModLoaded("iris")) {
            return false;
        }
        //? if fabric || (>=1.21 && neoforge) {
        return IrisCompat.isShaderPackInUse();
        //?} else {
        /*return false;
        *///?}
    }


    private static float getTimeOfDay(ClientLevel level, float partialTick) {
        double day = Mth.frac((level.getOverworldClockTime() + partialTick) / 24000.0d - 0.25d);
        double smoothedDay = 0.5d - Math.cos(day * Math.PI) / 2.0d;
        return (float) (day * 2.0d + smoothedDay) / 3.0f;
    }


    private static float getSunAngle(Camera camera, float partialTick) {
        return camera.attributeProbe().getValue(EnvironmentAttributes.SUN_ANGLE, partialTick) * Mth.DEG_TO_RAD;
    }


    private static float getDayBrightness(float timeOfDay) {
        return Mth.clamp(Mth.cos(timeOfDay * TWO_PI) * 2.0f + 0.5f, 0.0f, 1.0f);
    }


    private static float getFogToSkyBlendFactor(int renderDistanceChunks) {
        float normalizedDistance = 0.25f + 0.75f * Mth.clamp(renderDistanceChunks, 4, 32) / 32.0f;
        return 1.0f - (float) Math.pow(normalizedDistance, 0.25d);
    }


    private static float getCloudHeight(ClientLevel level) {
        return areLegacyCloudHeightAndTextureEnabled()
            ? CloudGeometry.LEGACY_HEIGHT
            : level.environmentAttributes().getDimensionValue(EnvironmentAttributes.CLOUD_HEIGHT);
    }


    private static float getSunriseFogBlend(ClientLevel level, Camera camera, float partialTick, Vector4fc sunriseColor) {
        float horizontalFacing = getSunriseHorizontalFacing(level, camera, partialTick);
        if (horizontalFacing <= 0.0f) {
            return 0.0f;
        }

        Vector3fc look = camera.forwardVector();
        float horizonWeight = Mth.clamp((float) (1.0d - Math.abs(look.y()) * 1.0d), 0.0f, 1.0f);
        float timeWeight = Mth.sqrt(ARGB.alphaFloat(ARGB.colorFromVector4f(sunriseColor)));
        return Mth.clamp(timeWeight * FogTuning.SUNRISE_TINT_STRENGTH * Mth.sqrt(horizontalFacing) * Mth.sqrt(horizonWeight), 0.0f, 1.0f);
    }


    private static float getSunriseCloudViewBlend(ClientLevel level, Camera camera, float partialTick) {
        float horizontalFacing = getSunriseHorizontalFacing(level, camera, partialTick);
        if (horizontalFacing <= 0.0f) {
            return 0.0f;
        }

        Vector3fc look = camera.forwardVector();
        float horizonWeight = Mth.clamp((float) (1.0d - Math.abs(look.y()) * 1.05d), 0.0f, 1.0f);
        float softenedFacing = Mth.sqrt(horizontalFacing);
        float directionalWeight = softenedFacing * (0.65f + 0.35f * softenedFacing);
        return Mth.clamp(directionalWeight * Mth.sqrt(horizonWeight), 0.0f, 1.0f);
    }


    private static boolean isNightVisionActive(Camera camera) {
        return camera.entity() instanceof LivingEntity entity
            && entity.hasEffect(MobEffects.NIGHT_VISION)
            && !entity.hasEffect(MobEffects.DARKNESS);
    }


    private static float getSunriseHorizontalFacing(ClientLevel level, Camera camera, float partialTick) {
        Vector3fc look = camera.forwardVector();
        double horizontalLength = Math.sqrt(look.x() * look.x() + look.z() * look.z());
        if (horizontalLength < 1.0e-4d) {
            return 0.0f;
        }

        float sunriseDirection = Mth.sin(getSunAngle(camera, partialTick)) > 0.0f ? -1.0f : 1.0f;
        return Mth.clamp((float) ((look.x() / horizontalLength) * sunriseDirection), 0.0f, 1.0f);
    }


    private static void applyWeatherGreyscale(float[] rgb, float weatherStrength, float greyscaleStrength) {
        if (weatherStrength <= 0.0f) {
            return;
        }

        float greyscale = (rgb[0] * 0.30f + rgb[1] * 0.59f + rgb[2] * 0.11f) * greyscaleStrength;
        float balance = 1.0f - weatherStrength * 0.75f;
        rgb[0] = rgb[0] * balance + greyscale * (1.0f - balance);
        rgb[1] = rgb[1] * balance + greyscale * (1.0f - balance);
        rgb[2] = rgb[2] * balance + greyscale * (1.0f - balance);
    }

}
