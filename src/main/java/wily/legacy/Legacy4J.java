package wily.legacy;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import wily.legacy.client.Legacy4JClient;
import wily.legacy.entity.LegacyOffhand;
import wily.legacy.entity.LegacyStarterMap;
import wily.legacy.entity.LegacyTrustEvents;
import wily.legacy.entity.PlayerIdentifiers;
import wily.legacy.mobcaps.LegacyMobCaps;
import wily.legacy.network.ClientAdvancementsMessage;
import wily.legacy.network.OffhandLimitsMessage;

@Mod(modid = Legacy4J.MOD_ID, name = "Legacy4J", version = "0.1.0", dependencies = "required-after:mixinbooter", acceptableRemoteVersions = "*")
public class Legacy4J {
    public static final String MOD_ID = "legacy";
    public static final Logger LOGGER = LogManager.getLogger("Legacy4J");

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        LOGGER.info("Initializing Legacy4J");
        MinecraftForge.EVENT_BUS.register(new LegacyTrustEvents());
        MinecraftForge.EVENT_BUS.register(LegacyMobCaps.class);
        MinecraftForge.EVENT_BUS.register(LegacyOffhand.class);
        MinecraftForge.EVENT_BUS.register(LegacyStarterMap.class);
        PlayerIdentifiers.init();
        ClientAdvancementsMessage.init();
        OffhandLimitsMessage.init();
        if (event.getSide().isClient()) Legacy4JClient.preInit();
    }

	@Mod.EventHandler
	public void init(FMLInitializationEvent event) {
		if (event.getSide().isClient()) Legacy4JClient.init();
	}
}
