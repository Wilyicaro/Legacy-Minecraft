package wily.legacy.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.IReloadableResourceManager;
import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import org.lwjgl.input.Keyboard;

public final class Legacy4JClient {
	public static final LegacyCreativeTabs creativeTabs = new LegacyCreativeTabs();
	public static final LegacyCraftingTabs craftingTabs = new LegacyCraftingTabs();
	public static final LegacyTips tips = new LegacyTips();
	public static final KeyBinding keyCrafting = new KeyBinding("legacy.key.crafting", KeyConflictContext.IN_GAME, Keyboard.KEY_E, "key.categories.inventory");
	public static final KeyBinding keyHostOptions = new KeyBinding("legacy.key.host_options", KeyConflictContext.IN_GAME, Keyboard.KEY_H, "key.categories.misc");
	public static final KeyBinding keyCycleHeldLeft = new KeyBinding("legacy.key.cycleHeldLeft", KeyConflictContext.IN_GAME, Keyboard.KEY_NEXT, "key.categories.inventory");
	public static final KeyBinding keyCycleHeldRight = new KeyBinding("legacy.key.cycleHeldRight", KeyConflictContext.IN_GAME, Keyboard.KEY_PRIOR, "key.categories.inventory");

	private Legacy4JClient() {
	}

	public static void preInit() {
		MinecraftForge.EVENT_BUS.register(new LegacyClientEvents());
		MinecraftForge.EVENT_BUS.register(LegacyPackTextures.class);
		ClientRegistry.registerKeyBinding(keyCrafting);
		ClientRegistry.registerKeyBinding(keyHostOptions);
		ClientRegistry.registerKeyBinding(keyCycleHeldLeft);
		ClientRegistry.registerKeyBinding(keyCycleHeldRight);
	}

	public static void init() {
		Minecraft mc = Minecraft.getMinecraft();
		if (mc.getResourceManager() instanceof IReloadableResourceManager) {
			IReloadableResourceManager resourceManager = (IReloadableResourceManager) mc.getResourceManager();
			resourceManager.registerReloadListener(creativeTabs);
			resourceManager.registerReloadListener(craftingTabs);
			resourceManager.registerReloadListener(tips);
			resourceManager.registerReloadListener(LegacyTorchModel.RELOAD_LISTENER);
		}
	}
}
