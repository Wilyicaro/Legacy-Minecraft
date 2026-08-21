package wily.legacy.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.crafting.Ingredient;
import wily.factoryapi.base.FactoryIngredient;
import wily.factoryapi.base.network.CommonNetwork;
import wily.legacy.Legacy4J;
import wily.legacy.client.RecipeInfo;
import wily.legacy.inventory.RecipeMenu;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

public record ServerMenuCraftPayload(Optional<Identifier> craftId, List<Optional<Ingredient>> customIngredients,
                                     int button, boolean max) implements CommonNetwork.Payload {
    public static final CommonNetwork.Identifier<ServerMenuCraftPayload> ID = CommonNetwork.Identifier.create(Legacy4J.createModLocation("server_menu_craft"), ServerMenuCraftPayload::new);
    private static final StreamCodec<RegistryFriendlyByteBuf, Ingredient> INGREDIENT_STREAM_CODEC = new StreamCodec<>() {
        @Override
        public Ingredient decode(RegistryFriendlyByteBuf input) {
            return FactoryIngredient.decode(CommonNetwork.PlayBuf.of(input)).toIngredient();
        }

        @Override
        public void encode(RegistryFriendlyByteBuf output, Ingredient value) {
            FactoryIngredient.encode(CommonNetwork.PlayBuf.of(output), FactoryIngredient.of(value));
        }
    };
    private static final StreamCodec<RegistryFriendlyByteBuf, List<Optional<Ingredient>>> CUSTOM_INGREDIENTS_STREAM_CODEC = ByteBufCodecs.<RegistryFriendlyByteBuf, Optional<Ingredient>>list().apply(ByteBufCodecs.optional(INGREDIENT_STREAM_CODEC));

    public ServerMenuCraftPayload(CommonNetwork.PlayBuf buf) {
        this(buf.get().readOptional(FriendlyByteBuf::readIdentifier), CUSTOM_INGREDIENTS_STREAM_CODEC.decode(buf.get()), buf.get().readVarInt(), buf.get().readBoolean());
    }

    public ServerMenuCraftPayload(List<Optional<Ingredient>> ingredients, int button, boolean max) {
        this(Optional.empty(), ingredients, button, max);
    }

    public ServerMenuCraftPayload(RecipeInfo<?> rcp, int button, boolean max) {
        this(Optional.of(rcp.getId()), rcp.isOverride() ? rcp.getOptionalIngredients() : Collections.emptyList(), button, max);
    }

    public ServerMenuCraftPayload(RecipeInfo<?> rcp, boolean max) {
        this(rcp, -1, max);
    }

    @Override
    public void encode(CommonNetwork.PlayBuf buf) {
        buf.get().writeOptional(craftId, FriendlyByteBuf::writeIdentifier);
        CUSTOM_INGREDIENTS_STREAM_CODEC.encode(buf.get(), customIngredients);
        buf.get().writeVarInt(button);
        buf.get().writeBoolean(max);
    }

    @Override
    public void apply(Context context) {
        if (context.player() instanceof ServerPlayer sp && sp.containerMenu instanceof RecipeMenu m)
            context.executor().execute(() -> m.tryCraft(sp, this));
    }

    @Override
    public CommonNetwork.Identifier<? extends CommonNetwork.Payload> identifier() {
        return ID;
    }
}
