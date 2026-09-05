package wily.legacy.network;

import com.mojang.authlib.GameProfile;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRuleTypeVisitor;
import net.minecraft.world.level.gamerules.GameRules;
import wily.factoryapi.FactoryAPIPlatform;
import wily.factoryapi.base.network.CommonNetwork;
import wily.legacy.Legacy4J;
import wily.legacy.Legacy4JClient;
import wily.legacy.init.LegacyGameRules;
import wily.legacy.entity.LegacyPlayer;
import wily.legacy.entity.LegacyPlayerInfo;
import wily.legacy.entity.PlayerTrustPolicy;
import wily.legacy.world.LegacyWorldSettings;
import wily.legacy.world.PlayerTrustAdmin;

import java.util.*;
import java.util.stream.Collectors;

public record PlayerInfoSync(Sync sync, UUID player) implements CommonNetwork.Payload {
    public static final CommonNetwork.Identifier<PlayerInfoSync> ID = CommonNetwork.Identifier.create(Legacy4J.createModLocation("player_info_sync_c2s"), PlayerInfoSync::new);

    public PlayerInfoSync(CommonNetwork.PlayBuf buf) {
        this(Sync.byId(buf.get().readVarInt()), buf.get().readUUID());
    }

    public PlayerInfoSync(Sync sync, Player player) {
        this(sync, player.getUUID());
    }

    public PlayerInfoSync(Sync sync, GameProfile profile) {
        this(sync, profile.id());
    }

    public static PlayerInfoSync askAll(Player player) {
        return new PlayerInfoSync(Sync.ASK_ALL, player);
    }

    public static PlayerInfoSync classicCrafting(boolean classic, Player player) {
        return new PlayerInfoSync(classic ? Sync.CLASSIC_CRAFTING : Sync.LEGACY_CRAFTING, player);
    }

    public static PlayerInfoSync classicTrading(boolean classic, Player player) {
        return new PlayerInfoSync(classic ? Sync.CLASSIC_TRADING : Sync.LEGACY_TRADING, player);
    }

    public static PlayerInfoSync classicStonecutting(boolean classic, Player player) {
        return new PlayerInfoSync(classic ? Sync.CLASSIC_STONECUTTING : Sync.LEGACY_STONECUTTING, player);
    }

    public static PlayerInfoSync classicLoom(boolean classic, Player player) {
        return new PlayerInfoSync(classic ? Sync.CLASSIC_LOOM : Sync.LEGACY_LOOM, player);
    }

    public static PlayerInfoSync disableExhaustion(boolean disableExhaustion, GameProfile profile) {
        return new PlayerInfoSync(disableExhaustion ? Sync.DISABLE_EXHAUSTION : Sync.ENABLE_EXHAUSTION, profile);
    }

    public static PlayerInfoSync mayFlySurvival(boolean mayFlySurvival, GameProfile profile) {
        return new PlayerInfoSync(mayFlySurvival ? Sync.ENABLE_MAY_FLY_SURVIVAL : Sync.DISABLE_MAY_FLY_SURVIVAL, profile);
    }

    public static PlayerInfoSync invisibility(boolean invisible, GameProfile profile) {
        return new PlayerInfoSync(invisible ? Sync.ENABLE_INVISIBILITY : Sync.DISABLE_INVISIBILITY, profile);
    }

    public static Map<Identifier, Integer> getWritableGameRules(GameRules gameRules) {
        Map<Identifier, Integer> rules = new HashMap<>();
        gameRules.visitGameRuleTypes(new GameRuleTypeVisitor() {
            @Override
            public <T> void visit(GameRule<T> gameRule) {
                rules.put(gameRule.getIdentifier(), gameRule.getCommandResult(gameRules.get(gameRule)));
            }
        });
        return rules;
    }

    @Override
    public void encode(CommonNetwork.PlayBuf buf) {
        buf.get().writeVarInt(sync.id());
        buf.get().writeUUID(player);
    }

    @Override
    public void apply(Context context) {
        if (context.player() instanceof ServerPlayer sp) {
            ServerPlayer affectPlayer;
            boolean shouldSyncPlayerInfo = false;
            if (sp.getUUID().equals(player)) {
                switch (sync) {
                    case ASK_ALL ->
                            CommonNetwork.sendToPlayer(sp, All.fromPlayerList(FactoryAPIPlatform.getEntityServer(sp)));
                    case CLASSIC_CRAFTING, LEGACY_CRAFTING ->
                            ((LegacyPlayer) sp).setCrafting(sync == Sync.CLASSIC_CRAFTING);
                    case CLASSIC_TRADING, LEGACY_TRADING ->
                            ((LegacyPlayer) sp).setTrading(sync == Sync.CLASSIC_TRADING);
                    case CLASSIC_STONECUTTING, LEGACY_STONECUTTING ->
                            ((LegacyPlayer) sp).setStonecutting(sync == Sync.CLASSIC_STONECUTTING);
                    case CLASSIC_LOOM, LEGACY_LOOM -> ((LegacyPlayer) sp).setLoom(sync == Sync.CLASSIC_LOOM);
                }
                affectPlayer = sp;
            } else affectPlayer = FactoryAPIPlatform.getEntityServer(sp).getPlayerList().getPlayer(player);
            if (affectPlayer == null) return;
            switch (sync) {
                case DISABLE_EXHAUSTION, ENABLE_EXHAUSTION -> {
                    if (canChangePlayerState(sp, affectPlayer, PlayerTrustPolicy.canDisableExhaustion(LegacyPlayerInfo.of(affectPlayer)))) {
                        boolean disableExhaustion = sync == Sync.DISABLE_EXHAUSTION;
                        LegacyPlayerInfo info = (LegacyPlayerInfo) affectPlayer;
                        if (info.isExhaustionDisabled() != disableExhaustion) {
                            info.setDisableExhaustion(disableExhaustion);
                            affectPlayer.sendSystemMessage(Component.translatable(disableExhaustion ? "legacy.menu.host_options.player.disableExhaustion.enabled" : "legacy.menu.host_options.player.disableExhaustion.disabled"), false);
                            shouldSyncPlayerInfo = true;
                        }
                    }
                }
                case ENABLE_MAY_FLY_SURVIVAL, DISABLE_MAY_FLY_SURVIVAL -> {
                    if (canChangePlayerState(sp, affectPlayer, PlayerTrustPolicy.canFly(LegacyPlayerInfo.of(affectPlayer)))) {
                        boolean mayFlySurvival = sync == Sync.ENABLE_MAY_FLY_SURVIVAL;
                        LegacyPlayerInfo info = (LegacyPlayerInfo) affectPlayer;
                        if (info.mayFlySurvival() != mayFlySurvival) {
                            LegacyPlayerInfo.setAndUpdateMayFlySurvival(affectPlayer, mayFlySurvival, true);
                            affectPlayer.sendSystemMessage(Component.translatable(mayFlySurvival ? "legacy.menu.host_options.player.mayFly.enabled" : "legacy.menu.host_options.player.mayFly.disabled"), false);
                            shouldSyncPlayerInfo = true;
                        }
                    }
                }
                case ENABLE_INVISIBILITY, DISABLE_INVISIBILITY -> {
                    if (canChangePlayerState(sp, affectPlayer, PlayerTrustPolicy.canBecomeInvisible(LegacyPlayerInfo.of(affectPlayer)))) {
                        boolean visible = sync == Sync.DISABLE_INVISIBILITY;
                        LegacyPlayerInfo info = (LegacyPlayerInfo) affectPlayer;
                        if (info.isVisible() != visible) {
                            info.setVisibility(visible);
                            affectPlayer.sendSystemMessage(Component.translatable(visible ? "legacy.menu.host_options.player.invisible.disabled" : "legacy.menu.host_options.player.invisible.enabled"), false);
                            affectPlayer.sendSystemMessage(Component.translatable(visible ? "legacy.menu.host_options.player.invulnerable.disabled" : "legacy.menu.host_options.player.invulnerable.enabled"), false);
                            shouldSyncPlayerInfo = true;
                        }
                    }
                }
            }
            if (shouldSyncPlayerInfo) syncPlayerInfo(affectPlayer);
        }
    }

    @Override
    public CommonNetwork.Identifier<? extends CommonNetwork.Payload> identifier() {
        return ID;
    }

    public enum Sync {
        ASK_ALL(0),
        CLASSIC_CRAFTING(1),
        LEGACY_CRAFTING(2),
        DISABLE_EXHAUSTION(3),
        ENABLE_EXHAUSTION(4),
        ENABLE_MAY_FLY_SURVIVAL(5),
        DISABLE_MAY_FLY_SURVIVAL(6),
        CLASSIC_TRADING(7),
        LEGACY_TRADING(8),
        CLASSIC_STONECUTTING(9),
        LEGACY_STONECUTTING(10),
        CLASSIC_LOOM(11),
        LEGACY_LOOM(12),
        ENABLE_INVISIBILITY(13),
        DISABLE_INVISIBILITY(14);

        private final int id;

        Sync(int id) {
            this.id = id;
        }

        public int id() {
            return id;
        }

        public static Sync byId(int id) {
            return switch (id) {
                case 0 -> ASK_ALL;
                case 1 -> CLASSIC_CRAFTING;
                case 2 -> LEGACY_CRAFTING;
                case 3 -> DISABLE_EXHAUSTION;
                case 4 -> ENABLE_EXHAUSTION;
                case 5 -> ENABLE_MAY_FLY_SURVIVAL;
                case 6 -> DISABLE_MAY_FLY_SURVIVAL;
                case 7 -> CLASSIC_TRADING;
                case 8 -> LEGACY_TRADING;
                case 9 -> CLASSIC_STONECUTTING;
                case 10 -> LEGACY_STONECUTTING;
                case 11 -> CLASSIC_LOOM;
                case 12 -> LEGACY_LOOM;
                case 13 -> ENABLE_INVISIBILITY;
                case 14 -> DISABLE_INVISIBILITY;
                default -> throw new IllegalArgumentException("Unknown player info sync id: " + id);
            };
        }
    }

    private static void syncPlayerInfo(ServerPlayer player) {
        MinecraftServer server = FactoryAPIPlatform.getEntityServer(player);
        if (server == null) return;
        CommonNetwork.sendToPlayers(server.getPlayerList().getPlayers(), All.fromPlayer(player));
    }

    private static boolean canChangePlayerState(ServerPlayer actor, ServerPlayer target, boolean privilegeEnabled) {
        return actor == target && actor.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)
                || privilegeEnabled && PlayerTrustPolicy.canManagePlayerOptions(actor, target);
    }

    public record All(Map<UUID, LegacyPlayerInfo> players, Map<Identifier, Integer> gameRules, GameType defaultGameType,
                      boolean trustPlayers, CommonNetwork.Identifier<All> identifier) implements CommonNetwork.Payload {
        public static final List<Identifier> NON_OP_GAMERULES = new ArrayList<>(List.of(LegacyGameRules.FIRE_SPREADS.getId(), LegacyGameRules.getTntExplodes().getIdentifier(), GameRules.MOB_DROPS.getIdentifier(), GameRules.BLOCK_DROPS.getIdentifier(), GameRules.NATURAL_HEALTH_REGENERATION.getIdentifier(), LegacyGameRules.GLOBAL_MAP_PLAYER_ICON.getId(), LegacyGameRules.LEGACY_SWIMMING.getId(), GameRules.IMMEDIATE_RESPAWN.getIdentifier()));
        public static final CommonNetwork.Identifier<All> ID_C2S = CommonNetwork.Identifier.create(Legacy4J.createModLocation("player_info_sync_all_c2s"), b -> new All(b, All.ID_C2S));
        public static final CommonNetwork.Identifier<All> ID_S2C = CommonNetwork.Identifier.create(Legacy4J.createModLocation("player_info_sync_all_s2c"), b -> new All(b, All.ID_S2C));
        private static final StreamCodec<RegistryFriendlyByteBuf, LegacyPlayerInfo> LEGACY_PLAYER_INFO_STREAM_CODEC = new StreamCodec<>() {
            @Override
            public LegacyPlayerInfo decode(RegistryFriendlyByteBuf input) {
                return LegacyPlayerInfo.decode(CommonNetwork.PlayBuf.of(input));
            }

            @Override
            public void encode(RegistryFriendlyByteBuf output, LegacyPlayerInfo value) {
                LegacyPlayerInfo.encode(CommonNetwork.PlayBuf.of(output), value);
            }
        };
        private static final StreamCodec<RegistryFriendlyByteBuf, Map<UUID, LegacyPlayerInfo>> PLAYERS_STREAM_CODEC = ByteBufCodecs.map(HashMap::new, UUIDUtil.STREAM_CODEC, LEGACY_PLAYER_INFO_STREAM_CODEC);
        private static final StreamCodec<RegistryFriendlyByteBuf, Map<Identifier, Integer>> GAME_RULES_STREAM_CODEC = ByteBufCodecs.map(HashMap::new, Identifier.STREAM_CODEC, ByteBufCodecs.VAR_INT);

        public All(Map<Identifier, Integer> gameRules, CommonNetwork.Identifier<All> identifier) {
            this(Collections.emptyMap(), gameRules, GameType.SURVIVAL, true, identifier);
        }

        public All(CommonNetwork.PlayBuf buf, CommonNetwork.Identifier<All> identifier) {
            this(PLAYERS_STREAM_CODEC.decode(buf.get()), GAME_RULES_STREAM_CODEC.decode(buf.get()), buf.get().readEnum(GameType.class), buf.get().readBoolean(), identifier);
        }

        public static <T> void syncGamerule(GameRule<T> key, T value, MinecraftServer server) {
            if (server != null) {
                All payload = new All(Collections.emptyMap(), Map.of(key.getIdentifier(), key.getCommandResult(value)), server.getDefaultGameType(), LegacyWorldSettings.of(server.getWorldData()).trustPlayers(), All.ID_S2C);
                server.getPlayerList().getPlayers().forEach(sp -> CommonNetwork.sendToPlayer(sp, payload));
            }
        }

        public static All fromPlayerList(MinecraftServer server) {
            return new All(server.getPlayerList().getPlayers().stream().collect(Collectors.toMap(e -> e.getGameProfile().id(), All::getCurrentPlayerInfo)), getWritableGameRules(server.getGameRules()), server.getDefaultGameType(), LegacyWorldSettings.of(server.getWorldData()).trustPlayers(), All.ID_S2C);
        }

        public static All fromPlayer(ServerPlayer player) {
            MinecraftServer server = player.level().getServer();
            return new All(Map.of(player.getUUID(), getCurrentPlayerInfo(player)), Collections.emptyMap(), server.getDefaultGameType(), LegacyWorldSettings.of(server.getWorldData()).trustPlayers(), All.ID_S2C);
        }

        public static All fromTrustPlayers(MinecraftServer server) {
            return new All(Collections.emptyMap(), Collections.emptyMap(), server.getDefaultGameType(), LegacyWorldSettings.of(server.getWorldData()).trustPlayers(), All.ID_S2C);
        }

        private static LegacyPlayerInfo getCurrentPlayerInfo(ServerPlayer player) {
            PlayerTrustAdmin.rememberPlayer(player);
            return LegacyPlayerInfo.of(player);
        }

        @Override
        public void encode(CommonNetwork.PlayBuf buf) {
            PLAYERS_STREAM_CODEC.encode(buf.get(), players);
            GAME_RULES_STREAM_CODEC.encode(buf.get(), gameRules);
            buf.get().writeEnum(defaultGameType);
            buf.get().writeBoolean(trustPlayers);
        }

        @Override
        public void apply(Context context) {
            context.executor().executeWhen(() -> {
                if (context.isClient() && Legacy4JClient.hasModOnServer()) {
                    Legacy4JClient.defaultServerGameType = defaultGameType;
                    Legacy4JClient.trustPlayers = trustPlayers;
                    Legacy4JClient.updateLegacyPlayerInfos(players);
                    return true;
                }
                return false;
            });
            context.executor().execute(() -> {
                MinecraftServer server = context.player() instanceof ServerPlayer sp ? FactoryAPIPlatform.getEntityServer(sp) : null;
                GameRules displayRules = context.player() instanceof ServerPlayer sp ? sp.level().getGameRules() : Legacy4JClient.gameRules;
                boolean[] changed = {false};
                displayRules.visitGameRuleTypes(new GameRuleTypeVisitor() {
                    @Override
                    public void visitBoolean(GameRule<Boolean> gameRule) {
                        Identifier id = gameRule.getIdentifier();
                        if (gameRules.containsKey(id) && canChangeGameRule(context, id)) {
                            changed[0] |= setGameRule(displayRules, gameRule, gameRules.get(id) == 1, server);
                        }
                    }

                    @Override
                    public void visitInteger(GameRule<Integer> gameRule) {
                        Identifier id = gameRule.getIdentifier();
                        if (gameRules.containsKey(id) && canChangeGameRule(context, id)) {
                            changed[0] |= setGameRule(displayRules, gameRule, gameRules.get(id), server);
                        }
                    }
                });
                if (changed[0] && server != null && identifier == ID_C2S) {
                    CommonNetwork.sendToPlayers(server.getPlayerList().getPlayers(), All.fromPlayerList(server));
                }
            });
        }

        private boolean canChangeGameRule(Context context, Identifier id) {
            if (context.player().level().isClientSide()) return true;
            if (identifier != ID_C2S || !(context.player() instanceof ServerPlayer player)) return false;
            return PlayerTrustPolicy.canChangeGameRule(player, id);
        }

        private static <T> boolean setGameRule(GameRules gameRules, GameRule<T> gameRule, T value, MinecraftServer server) {
            if (Objects.equals(gameRules.get(gameRule), value)) return false;
            gameRules.set(gameRule, value, server);
            return true;
        }
    }
}


