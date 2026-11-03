package wily.legacy.client;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.resources.IResource;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.client.resources.IResourceManagerReloadListener;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.item.ItemMonsterPlacer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import wily.legacy.Legacy4J;

public final class LegacyTips implements IResourceManagerReloadListener {
    private static final ResourceLocation LOCATION = new ResourceLocation("legacy", "tips.json");
    private static Map<String, String> items = Collections.emptyMap();
    private static Map<String, String> entities = Collections.emptyMap();
    private static LegacyTip current;

    public interface HoveredItem {
        ItemStack getHoveredItem();
    }

    @Override
    public void onResourceManagerReload(IResourceManager resourceManager) {
        Map<String, String> loadedItems = new HashMap<>();
        Map<String, String> loadedEntities = new HashMap<>();
        try (IResource resource = resourceManager.getResource(LOCATION); Reader reader = new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8)) {
            JsonObject json = new JsonParser().parse(reader).getAsJsonObject();
            json.getAsJsonObject("items").entrySet().forEach(entry -> loadedItems.put(entry.getKey(), entry.getValue().getAsString()));
            json.getAsJsonObject("entities").entrySet().forEach(entry -> loadedEntities.put(entry.getKey(), entry.getValue().getAsString()));
        } catch (Exception exception) {
            Legacy4J.LOGGER.warn("Failed to load {}", LOCATION, exception);
        }
        items = loadedItems;
        entities = loadedEntities;
    }

    public static String getTipKey(ItemStack stack) {
        if (stack.isEmpty() || stack.getItem().getRegistryName() == null) return null;
        String id = stack.getItem().getRegistryName().toString();
        String key = items.get(id + ":" + stack.getMetadata());
        if (key == null) key = items.get(id);
        return key != null && I18n.hasKey(key) ? key : null;
    }

    public static boolean hasTip(ItemStack stack) {
        return getTipKey(stack) != null;
    }

    public static LegacyTip getTip(ItemStack stack) {
        String key = getTipKey(stack);
        return key == null ? null : new LegacyTip(stack.getDisplayName(), I18n.format(key), stack);
    }

    public static LegacyTip getTip(Entity entity) {
        ResourceLocation id = EntityList.getKey(entity);
        String key = id == null ? null : entities.get(id.toString());
        if (key != null && I18n.hasKey(key)) return new LegacyTip(I18n.format("entity." + EntityList.getTranslationName(id) + ".name"), I18n.format(key), ItemStack.EMPTY);
        ItemStack pick = entity.getPickedResult(null);
        return pick == null || pick.getItem() instanceof ItemMonsterPlacer ? null : getTip(pick);
    }

    public static LegacyTip getCurrent() {
        return current;
    }

    public static boolean show(LegacyTip tip) {
        if (tip == null) return false;
        current = tip;
        return true;
    }

    public static void render(int width) {
        LegacyTip tip = current;
        if (tip == null) return;
        if (tip.isExpired(Minecraft.getMinecraft().currentScreen)) current = null;
        else tip.render(width - tip.getWidth() - 30, 25);
    }
}
