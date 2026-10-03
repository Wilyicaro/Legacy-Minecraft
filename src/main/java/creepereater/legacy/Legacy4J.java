package creepereater.legacy;

import net.ornithemc.osl.entrypoints.api.ModInitializer;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class Legacy4J implements ModInitializer {
    public static final Logger LOGGER = LogManager.getLogger("Legacy4J");

    @Override
    public void init() {
        LOGGER.info("Initializing Legacy4J");
    }
}
