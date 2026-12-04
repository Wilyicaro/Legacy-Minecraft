package wily.legacy.network;

import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import net.minecraftforge.fml.relauncher.Side;
import wily.legacy.entity.LegacyOffhand;

public class OffhandLimitsMessage implements IMessage {
    private boolean enabled;

    public OffhandLimitsMessage() {
    }

    public OffhandLimitsMessage(boolean enabled) {
        this.enabled = enabled;
    }

    public static void init() {
        LegacyNetwork.CHANNEL.registerMessage(Handler.class, OffhandLimitsMessage.class, 2, Side.CLIENT);
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        enabled = buf.readBoolean();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeBoolean(enabled);
    }

    public static class Handler implements IMessageHandler<OffhandLimitsMessage, IMessage> {
        @Override
        public IMessage onMessage(OffhandLimitsMessage message, MessageContext ctx) {
            LegacyOffhand.setClientEnabled(message.enabled);
            return null;
        }
    }
}
