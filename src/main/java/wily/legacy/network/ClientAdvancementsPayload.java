package wily.legacy.network;

//? if <=1.20.1 {
/*import net.minecraft.advancements.AdvancementList;
 *///?} else {

import io.netty.buffer.ByteBuf;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementTree;
//?}
import net.minecraft.advancements.Advancement;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import wily.factoryapi.base.network.CommonNetwork;
import wily.legacy.Legacy4J;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

public record ClientAdvancementsPayload(/*? if >1.20.1 {*/List<AdvancementHolder> collection
/*?} else {*//*Map<Identifier,Advancement.Builder> map*//*?}*/) implements CommonNetwork.Payload {
    public static final CommonNetwork.Identifier<ClientAdvancementsPayload> ID = CommonNetwork.Identifier.create(Legacy4J.createModLocation("client_advancements"), ClientAdvancementsPayload::new);
    public static /*? if >1.20.1 {*/ AdvancementTree/*?} else {*/ /*AdvancementList*//*?}*/ advancements = new /*? if >1.20.1 {*/AdvancementTree/*?} else {*//*AdvancementList*//*?}*/();

    public ClientAdvancementsPayload(CommonNetwork.PlayBuf buf) {
        this(ByteBufCodecs.<RegistryFriendlyByteBuf, AdvancementHolder>list().apply(AdvancementHolder.STREAM_CODEC).decode(buf.get()));
    }

    @Override
    public void encode(CommonNetwork.PlayBuf buf) {
        ByteBufCodecs.<RegistryFriendlyByteBuf, AdvancementHolder>list().apply(AdvancementHolder.STREAM_CODEC).encode(buf.get(), collection);
    }

    @Override
    public void apply(Context context) {
        advancements.clear();
        //? if >1.20.1 {
        advancements.addAll(collection);
        //?} else {
        /*advancements.add(map);
         *///?}
    }

    @Override
    public CommonNetwork.Identifier<? extends CommonNetwork.Payload> identifier() {
        return ID;
    }
}
