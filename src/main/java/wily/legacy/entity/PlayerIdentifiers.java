package wily.legacy.entity;

import io.netty.buffer.ByteBuf;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.FMLNetworkEvent;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;
import wily.legacy.Legacy4J;

public final class PlayerIdentifiers {
    public static final int[] COLORS = {0xFFFFFF, 0x00FF4C, 0xFF2119, 0x6385FF, 0xFF63D9, 0xFF9C00, 0xFFFB19, 0x63FFE4, 0x1D64E4, 0xD5FF9D, 0x8F2DE2, 0xFDD703, 0xBD2B09, 0x348300, 0xF5B3F6, 0x8E4C22};
    private static final SimpleNetworkWrapper CHANNEL = NetworkRegistry.INSTANCE.newSimpleChannel(Legacy4J.MOD_ID);
    private static final Map<UUID, Integer> SERVER = new HashMap<>();
    private static volatile Map<UUID, Integer> client = Collections.emptyMap();

    private PlayerIdentifiers() {
    }

    public static void init() {
        CHANNEL.registerMessage(SyncHandler.class, SyncMessage.class, 0, Side.CLIENT);
        MinecraftForge.EVENT_BUS.register(PlayerIdentifiers.class);
    }

    public static int getIndex(UUID id) {
        Integer index = client.get(id);
        return index == null ? -1 : index;
    }

    public static int getVisualColor(UUID id) {
        int index = getIndex(id);
        return getVisualColor(index >= 0 ? index : id.hashCode());
    }

    public static int getVisualColor(int index) {
        int slot = index % COLORS.length;
        int color = slot >= 0 ? COLORS[slot] : 0xFFFFFF;
        if (index >= 0 && index < COLORS.length) return color;
        int red = scale(color >> 16 & 255, 0.8f + (index % 15) / 30f);
        int green = scale(color >> 8 & 255, 1.2f - (index % 16) / 32f);
        int blue = scale(color & 255, 0.8f + (index % 17) / 34f);
        return red << 16 | green << 8 | blue;
    }

    private static int scale(int channel, float factor) {
        return Math.max(0, Math.min(255, (int) (channel * factor)));
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.player instanceof EntityPlayerMP)) return;
        EntityPlayerMP player = (EntityPlayerMP) event.player;
        Set<Integer> used = new HashSet<>();
        for (EntityPlayerMP other : player.server.getPlayerList().getPlayers()) {
            Integer index = SERVER.get(other.getUniqueID());
            if (other != player && index != null) used.add(index);
        }
        int index = 0;
        while (used.contains(index)) index++;
        SERVER.put(player.getUniqueID(), index);
        sync(player.server);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        SERVER.remove(event.player.getUniqueID());
    }

    @SubscribeEvent
    public static void onDisconnect(FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
        client = Collections.emptyMap();
    }

    private static void sync(MinecraftServer server) {
        Map<UUID, Integer> indexes = new HashMap<>();
        for (EntityPlayerMP player : server.getPlayerList().getPlayers()) {
            Integer index = SERVER.get(player.getUniqueID());
            if (index != null) indexes.put(player.getUniqueID(), index);
        }
        CHANNEL.sendToAll(new SyncMessage(indexes));
    }

    public static class SyncMessage implements IMessage {
        private Map<UUID, Integer> indexes = new HashMap<>();

        public SyncMessage() {
        }

        private SyncMessage(Map<UUID, Integer> indexes) {
            this.indexes = indexes;
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            int size = ByteBufUtils.readVarInt(buf, 5);
            for (int i = 0; i < size; i++) indexes.put(new UUID(buf.readLong(), buf.readLong()), ByteBufUtils.readVarInt(buf, 5));
        }

        @Override
        public void toBytes(ByteBuf buf) {
            ByteBufUtils.writeVarInt(buf, indexes.size(), 5);
            for (Map.Entry<UUID, Integer> entry : indexes.entrySet()) {
                buf.writeLong(entry.getKey().getMostSignificantBits());
                buf.writeLong(entry.getKey().getLeastSignificantBits());
                ByteBufUtils.writeVarInt(buf, entry.getValue(), 5);
            }
        }
    }

    public static class SyncHandler implements IMessageHandler<SyncMessage, IMessage> {
        @Override
        public IMessage onMessage(SyncMessage message, MessageContext ctx) {
            client = message.indexes;
            return null;
        }
    }
}
