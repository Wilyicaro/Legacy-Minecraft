package wily.legacy.client.ui;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.IResource;
import net.minecraft.util.ResourceLocation;
import wily.legacy.Legacy4J;
import wily.legacy.client.LegacyRenderUtil;

public final class UISprites {
    private static final ResourceLocation INDEX = new ResourceLocation("legacy", "ui_definitions/how_to_play/sprites.json");
    private static Map<String, Sprite> sprites;

    private UISprites() {
    }

    public static void reload() {
        sprites = null;
    }

    public static Sprite get(String key) {
        if (sprites == null) load();
        Sprite sprite = sprites.get(key);
        if (sprite != null) return sprite;
        String bare = key.startsWith("minecraft:") ? key.substring(10) : key;
        sprite = sprites.get(bare);
        if (sprite == null) sprite = sprites.get("minecraft:" + bare);
        if (sprite != null) return sprite;
        ResourceLocation location = new ResourceLocation(key);
        if (location.getPath().endsWith(".png")) return new Sprite(location);
        if (location.getNamespace().equals("minecraft")) return new Sprite(new ResourceLocation("legacy", "textures/gui/how_to_play/minecraft/" + location.getPath() + ".png"));
        return new Sprite(new ResourceLocation(location.getNamespace(), "textures/gui/" + location.getPath() + ".png"));
    }

    private static void load() {
        sprites = new HashMap<>();
        try (IResource resource = Minecraft.getMinecraft().getResourceManager().getResource(INDEX); Reader reader = new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8)) {
            JsonObject root = new JsonParser().parse(reader).getAsJsonObject();
            for (Map.Entry<String, JsonElement> entry : root.entrySet()) {
                JsonObject object = entry.getValue().getAsJsonObject();
                Sprite sprite = new Sprite(new ResourceLocation(object.get("texture").getAsString()));
                if (object.has("region")) {
                    JsonArray region = object.getAsJsonArray("region");
                    sprite.u0 = region.get(0).getAsFloat();
                    sprite.v0 = region.get(1).getAsFloat();
                    sprite.u1 = region.get(2).getAsFloat();
                    sprite.v1 = region.get(3).getAsFloat();
                }
                if (object.has("nineSlice")) {
                    JsonObject nineSlice = object.getAsJsonObject("nineSlice");
                    JsonArray border = nineSlice.getAsJsonArray("border");
                    sprite.nineSlice = new int[]{nineSlice.get("width").getAsInt(), nineSlice.get("height").getAsInt(), border.get(0).getAsInt(), border.get(1).getAsInt(), border.get(2).getAsInt(), border.get(3).getAsInt()};
                }
                sprites.put(entry.getKey(), sprite);
            }
        } catch (Exception exception) {
            Legacy4J.LOGGER.warn("Failed to load How To Play sprites", exception);
        }
    }

    public static final class Sprite {
        public final ResourceLocation texture;
        float u0 = 0;
        float v0 = 0;
        float u1 = 1;
        float v1 = 1;
        int[] nineSlice;

        public Sprite(ResourceLocation texture) {
            this.texture = texture;
        }

        public void draw(float x, float y, float width, float height) {
            if (width <= 0 || height <= 0) return;
            if (nineSlice != null) {
                GlStateManager.pushMatrix();
                GlStateManager.translate(x, y, 0.0f);
                LegacyRenderUtil.blitNineSlice(texture, 0, 0, Math.round(width), Math.round(height), nineSlice[0], nineSlice[1], nineSlice[2], nineSlice[3], nineSlice[4], nineSlice[5], 1.0f);
                GlStateManager.popMatrix();
                return;
            }
            LegacyRenderUtil.blit(texture, x, y, width, height, u0, v0, u1, v1);
        }

        public void drawRegion(float x, float y, float width, float height, float u, float v, float uWidth, float vHeight) {
            if (width <= 0 || height <= 0) return;
            float du = u1 - u0;
            float dv = v1 - v0;
            LegacyRenderUtil.blit(texture, x, y, width, height, u0 + du * u, v0 + dv * v, u0 + du * (u + uWidth), v0 + dv * (v + vHeight));
        }
    }
}
