package wily.legacy;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.IReloadableResourceManager;
import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import org.lwjgl.input.Keyboard;
import wily.legacy.client.LegacyClientEvents;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import wily.legacy.client.LegacyCraftingTabs;
import wily.legacy.client.LegacyCreativeTabs;

@Mod(modid = Legacy4J.MOD_ID, name = "Legacy4J", version = "0.1.0", clientSideOnly = true)
public class Legacy4J {
    public static final String MOD_ID = "legacy";
    public static final Logger LOGGER = LogManager.getLogger("Legacy4J");
	public static final LegacyCreativeTabs creativeTabs = new LegacyCreativeTabs();
	public static final LegacyCraftingTabs craftingTabs = new LegacyCraftingTabs();
	public static final KeyBinding keyCrafting = new KeyBinding("legacy.key.crafting", KeyConflictContext.IN_GAME, Keyboard.KEY_E, "key.categories.inventory");

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        LOGGER.info("Initializing Legacy4J");
        MinecraftForge.EVENT_BUS.register(new LegacyClientEvents());
        ClientRegistry.registerKeyBinding(keyCrafting);
    }

	@Mod.EventHandler
	public void init(FMLInitializationEvent event) {
		Minecraft mc = Minecraft.getMinecraft();
		if (mc.getResourceManager() instanceof IReloadableResourceManager) {
			IReloadableResourceManager resourceManager = (IReloadableResourceManager) mc.getResourceManager();
			resourceManager.registerReloadListener(creativeTabs);
			resourceManager.registerReloadListener(craftingTabs);
		}
	}
}
