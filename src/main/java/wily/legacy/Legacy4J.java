package wily.legacy;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import wily.legacy.client.LegacyClientEvents;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@Mod(modid = Legacy4J.MOD_ID, name = "Legacy4J", version = "0.1.0", clientSideOnly = true)
public class Legacy4J {
    public static final String MOD_ID = "legacy";
    public static final Logger LOGGER = LogManager.getLogger("Legacy4J");

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        LOGGER.info("Initializing Legacy4J");
        MinecraftForge.EVENT_BUS.register(new LegacyClientEvents());
    }
}
