package wily.legacy.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.IResource;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.client.resources.IResourceManagerReloadListener;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentData;
import net.minecraft.entity.EntityList;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemEnchantedBook;
import net.minecraft.item.ItemMonsterPlacer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.JsonToNBT;
import net.minecraft.potion.PotionType;
import net.minecraft.potion.PotionUtils;
import net.minecraft.util.NonNullList;
import net.minecraft.util.ResourceLocation;
import wily.legacy.Legacy4J;

public final class LegacyCreativeTabs implements IResourceManagerReloadListener {
    private static final ResourceLocation LOCATION = new ResourceLocation("legacy", "creative_tabs.json");
    public final List<Tab> tabs = new ArrayList<>();

    private static ItemStack parse(JsonElement entry) {
        try {
            if (entry.isJsonPrimitive()) return parseItem(entry.getAsString());
            JsonObject object = entry.getAsJsonObject();
            ItemStack stack = parseItem(object.get("item").getAsString());
            if (stack.isEmpty()) return ItemStack.EMPTY;
            if (object.has("potion")) {
                ResourceLocation potion = new ResourceLocation(object.get("potion").getAsString());
                if (!PotionType.REGISTRY.containsKey(potion)) return ItemStack.EMPTY;
                PotionUtils.addPotionToItemStack(stack, PotionType.REGISTRY.getObject(potion));
            }
            if (object.has("enchantment")) {
                Enchantment enchantment = Enchantment.getEnchantmentByLocation(object.get("enchantment").getAsString());
                if (enchantment == null) return ItemStack.EMPTY;
                ItemEnchantedBook.addEnchantment(stack, new EnchantmentData(enchantment, object.get("level").getAsInt()));
            }
            if (object.has("entity")) {
                ResourceLocation entity = new ResourceLocation(object.get("entity").getAsString());
                if (!EntityList.ENTITY_EGGS.containsKey(entity)) return ItemStack.EMPTY;
                ItemMonsterPlacer.applyEntityIdToItemStack(stack, entity);
            }
            if (object.has("nbt")) stack.setTagCompound(JsonToNBT.getTagFromJson(object.get("nbt").getAsString()));
            return stack;
        } catch (Exception exception) {
            return ItemStack.EMPTY;
        }
    }

    private static ItemStack parseItem(String id) {
        String[] parts = id.split(":");
        Item item = Item.REGISTRY.getObject(new ResourceLocation(parts[0], parts[1]));
        return item == null ? ItemStack.EMPTY : new ItemStack(item, 1, parts.length > 2 ? Integer.parseInt(parts[2]) : 0);
    }

	@Override
	public void onResourceManagerReload(IResourceManager resourceManager) {
		tabs.clear();
		List<String> skipped = new ArrayList<>();
		try (IResource resource = Minecraft.getMinecraft().getResourceManager().getResource(LOCATION); Reader reader = new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8)) {
			for (JsonElement element : new JsonParser().parse(reader).getAsJsonArray()) {
				JsonObject tab = element.getAsJsonObject();
				List<ItemStack> items = new ArrayList<>();
				for (JsonElement entry : tab.getAsJsonArray("items")) {
					ItemStack stack = parse(entry);
					if (stack.isEmpty()) skipped.add(entry.toString());
					else items.add(stack);
				}
				String icon = tab.get("icon").getAsString();
				tabs.add(new Tab(tab.get("name").getAsString(), new ResourceLocation("legacy", "textures/gui/icon/" + icon + ".png"), new ResourceLocation("legacy", "textures/gui/icon/" + icon + "_small.png"), Collections.unmodifiableList(items)));
			}
		} catch (Exception exception) {
			Legacy4J.LOGGER.warn("Failed to load {}", LOCATION, exception);
		}
		if (!skipped.isEmpty()) Legacy4J.LOGGER.warn("Skipped {} unknown creative tab entries: {}", skipped.size(), skipped);

        if(LegacyOptions.loadModdedTabs)
        {
            List<CreativeTabs> creativeTabs = Arrays.stream(CreativeTabs.CREATIVE_TAB_ARRAY)
                    .collect(Collectors.toList());

            List<CreativeTabs> blacklist = new ArrayList<CreativeTabs>();
            
            // These vanilla tabs have to be blacklisted or they cause weird problems
            blacklist.add(CreativeTabs.SEARCH);
            blacklist.add(CreativeTabs.HOTBAR);
            blacklist.add(CreativeTabs.INVENTORY);

            if(!LegacyOptions.loadVanillaTabs) // If loading vanilla tabs is enabled, we may as well just do it here anyways, right?
            {
                blacklist.add(CreativeTabs.BUILDING_BLOCKS);
                blacklist.add(CreativeTabs.DECORATIONS);
                blacklist.add(CreativeTabs.REDSTONE);
                blacklist.add(CreativeTabs.TRANSPORTATION);
                blacklist.add(CreativeTabs.MISC);
                blacklist.add(CreativeTabs.FOOD);
                blacklist.add(CreativeTabs.TOOLS);
                blacklist.add(CreativeTabs.COMBAT);
                blacklist.add(CreativeTabs.BREWING);
            }
            
            for( CreativeTabs creativeTab : creativeTabs)
            {
                if(!blacklist.contains(creativeTab)) // Skip vanilla tabs
                {
                    NonNullList<ItemStack> tabItems = NonNullList.create();

                    creativeTab.displayAllRelevantItems(tabItems);
                    tabs.add(new Tab(
                        creativeTab.getTranslationKey(),
                        creativeTab.getIcon(),
                        Collections.unmodifiableList(tabItems)
                    ));
                }
            }
        }

        // Load vanilla tabs if modded tabs are disabled
        if(LegacyOptions.loadVanillaTabs && !LegacyOptions.loadModdedTabs)
        {
            List<CreativeTabs> whitelist = new ArrayList<CreativeTabs>();
            
            whitelist.add(CreativeTabs.BUILDING_BLOCKS);
            whitelist.add(CreativeTabs.DECORATIONS);
            whitelist.add(CreativeTabs.REDSTONE);
            whitelist.add(CreativeTabs.TRANSPORTATION);
            whitelist.add(CreativeTabs.MISC);
            whitelist.add(CreativeTabs.FOOD);
            whitelist.add(CreativeTabs.TOOLS);
            whitelist.add(CreativeTabs.COMBAT);
            whitelist.add(CreativeTabs.BREWING);

            for(CreativeTabs creativeTab : whitelist)
            {
                NonNullList<ItemStack> tabItems = NonNullList.create();

                creativeTab.displayAllRelevantItems(tabItems);
                    tabs.add(new Tab(
                        creativeTab.getTranslationKey(),
                        creativeTab.getIcon(),
                        Collections.unmodifiableList(tabItems)
                ));
            }
        }

        if(LegacyOptions.allItemsTab)
        {
            NonNullList<ItemStack> items = NonNullList.create();
            CreativeTabs.SEARCH.displayAllRelevantItems(items);

            tabs.add(new Tab(
                        "legacy.container.tab.all_items",
                        Items.COMPASS.getDefaultInstance(),
                        Collections.unmodifiableList(items)
                    ));
        }
	}

	public static final class Tab {
        public final String name;
        public final ResourceLocation icon;
        public final ResourceLocation smallIcon;
        public final ItemStack itemIcon;
        public final List<ItemStack> items;

        private Tab(String name, ResourceLocation icon, ResourceLocation smallIcon, List<ItemStack> items) {
            this.name = name;
            this.icon = icon;
            this.smallIcon = smallIcon;
            this.itemIcon = null;
            this.items = items;
        }

        private Tab(String name, ItemStack icon, List<ItemStack> items)
        {
            this.name = name;
            this.icon = null;
            this.smallIcon = null;
            this.itemIcon = icon;
            this.items = items;
        }
    }
}
