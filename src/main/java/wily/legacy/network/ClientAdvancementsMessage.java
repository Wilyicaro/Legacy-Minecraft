package wily.legacy.network;

import io.netty.buffer.ByteBuf;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.HashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementList;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.network.FMLNetworkEvent;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import net.minecraftforge.fml.relauncher.Side;

public class ClientAdvancementsMessage implements IMessage {
    private static volatile AdvancementList advancements;
    private Map<ResourceLocation, Advancement.Builder> builders = new HashMap<>();

    public ClientAdvancementsMessage() {
    }

    private ClientAdvancementsMessage(Map<ResourceLocation, Advancement.Builder> builders) {
        this.builders = builders;
    }

    public static void init() {
        LegacyNetwork.CHANNEL.registerMessage(Handler.class, ClientAdvancementsMessage.class, 1, Side.CLIENT);
        MinecraftForge.EVENT_BUS.register(ClientAdvancementsMessage.class);
    }

    @Nullable
    public static AdvancementList getAdvancements() {
        return advancements;
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.player instanceof EntityPlayerMP)) return;
        EntityPlayerMP player = (EntityPlayerMP) event.player;
        Map<ResourceLocation, Advancement.Builder> builders = new HashMap<>();
        for (Advancement advancement : player.server.getAdvancementManager().getAdvancements()) {
            if (advancement.getDisplay() == null) continue;
            for (Advancement node = advancement; node != null && !builders.containsKey(node.getId()); node = node.getParent()) builders.put(node.getId(), node.copy());
        }
        LegacyNetwork.CHANNEL.sendTo(new ClientAdvancementsMessage(builders), player);
    }

    @SubscribeEvent
    public static void onDisconnect(FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
        advancements = null;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        PacketBuffer buffer = new PacketBuffer(buf);
        int size = buffer.readVarInt();
        try {
            for (int i = 0; i < size; i++) builders.put(buffer.readResourceLocation(), Advancement.Builder.readFrom(buffer));
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    @Override
    public void toBytes(ByteBuf buf) {
        PacketBuffer buffer = new PacketBuffer(buf);
        buffer.writeVarInt(builders.size());
        for (Map.Entry<ResourceLocation, Advancement.Builder> entry : builders.entrySet()) {
            buffer.writeResourceLocation(entry.getKey());
            entry.getValue().writeTo(buffer);
        }
    }

    public static class Handler implements IMessageHandler<ClientAdvancementsMessage, IMessage> {
        @Override
        public IMessage onMessage(ClientAdvancementsMessage message, MessageContext ctx) {
            AdvancementList list = new AdvancementList();
            list.loadAdvancements(message.builders);
            advancements = list;
            return null;
        }
    }
}
