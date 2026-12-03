package wily.legacy.network;

import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import wily.legacy.Legacy4J;

public final class LegacyNetwork {
    public static final SimpleNetworkWrapper CHANNEL = NetworkRegistry.INSTANCE.newSimpleChannel(Legacy4J.MOD_ID);

    private LegacyNetwork() {
    }
}
