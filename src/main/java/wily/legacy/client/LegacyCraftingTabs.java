package wily.legacy.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.resources.IResource;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.client.resources.IResourceManagerReloadListener;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.util.ResourceLocation;
import wily.legacy.Legacy4J;

public final class LegacyCraftingTabs implements IResourceManagerReloadListener {
    private static final ResourceLocation LOCATION = new ResourceLocation("legacy", "crafting_tab_listing.json");
    public final List<Tab> tabs = new ArrayList<>();

    private static Filter parse(JsonElement entry) {
        if (entry.isJsonPrimitive()) {
            ResourceLocation id = new ResourceLocation(entry.getAsString());
            return consumer -> {
                IRecipe recipe = CraftingManager.getRecipe(id);
                if (recipe != null) consumer.accept(recipe);
            };
        }
        JsonObject object = entry.getAsJsonObject();
        String type = object.get("type").getAsString();
        if (!type.equals("item_id")) throw new IllegalArgumentException("Unknown crafting listing type " + type);
        String[] parts = object.get("value").getAsString().split(":");
        ResourceLocation item = new ResourceLocation(parts[0], parts[1]);
        int meta = parts.length > 2 ? Integer.parseInt(parts[2]) : -1;
        return consumer -> {
            for (IRecipe recipe : CraftingManager.REGISTRY) {
                ItemStack output = recipe.getRecipeOutput();
                if (!output.isEmpty() && item.equals(output.getItem().getRegistryName()) && (meta < 0 || output.getMetadata() == meta)) consumer.accept(recipe);
            }
        };
    }

    @Override
    public void onResourceManagerReload(IResourceManager resourceManager) {
        tabs.clear();
        try (IResource resource = resourceManager.getResource(LOCATION); Reader reader = new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8)) {
            for (JsonElement element : new JsonParser().parse(reader).getAsJsonArray()) {
                JsonObject tab = element.getAsJsonObject();
                List<List<Filter>> groups = new ArrayList<>();
                for (JsonElement entry : tab.getAsJsonArray("listing")) {
                    List<Filter> group = new ArrayList<>();
                    if (entry.isJsonObject() && entry.getAsJsonObject().has("recipes")) {
                        for (JsonElement recipe : entry.getAsJsonObject().getAsJsonArray("recipes")) group.add(parse(recipe));
                    } else {
                        group.add(parse(entry));
                    }
                    groups.add(group);
                }
                String icon = tab.get("icon").getAsString();
                tabs.add(new Tab(tab.get("name").getAsString(), new ResourceLocation("legacy", "textures/gui/icon/" + icon + ".png"), new ResourceLocation("legacy", "textures/gui/icon/" + icon + "_small.png"), Collections.unmodifiableList(groups)));
            }
        } catch (Exception exception) {
            Legacy4J.LOGGER.warn("Failed to load {}", LOCATION, exception);
        }
    }

    public interface Filter {
        void addRecipes(Consumer<IRecipe> consumer);
    }

    public static final class Tab {
        public final String name;
        public final ResourceLocation icon;
        public final ResourceLocation smallIcon;
        public final List<List<Filter>> groups;

        private Tab(String name, ResourceLocation icon, ResourceLocation smallIcon, List<List<Filter>> groups) {
            this.name = name;
            this.icon = icon;
            this.smallIcon = smallIcon;
            this.groups = groups;
        }
    }
}
