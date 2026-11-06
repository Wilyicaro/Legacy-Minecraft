package wily.legacy.entity;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.GameRules;

public final class LegacyTrust {
    public static final String TRUST_PLAYERS_RULE = "legacyTrustPlayers";
    private static final String TAG = "LegacyTrust";

    public enum Permission {
        BUILD_AND_MINE("CanBuildAndMine", "canBuildAndMine"),
        DOORS_AND_SWITCHES("CanUseDoorsAndSwitches", "canUseDoorsAndSwitches"),
        CONTAINERS("CanOpenContainers", "canOpenContainers"),
        ATTACK_PLAYERS("CanAttackPlayers", "canAttackPlayers"),
        ATTACK_ANIMALS("CanAttackAnimals", "canAttackAnimals");

        private final String key;
        public final String option;

        Permission(String key, String option) {
            this.key = key;
            this.option = option;
        }
    }

    private LegacyTrust() {
    }

    public static boolean isTrustEnabled(MinecraftServer server) {
        GameRules rules = server.getWorld(0).getGameRules();
        return !rules.hasRule(TRUST_PLAYERS_RULE) || rules.getBoolean(TRUST_PLAYERS_RULE);
    }

    public static void setTrustEnabled(MinecraftServer server, boolean enabled) {
        server.getWorld(0).getGameRules().setOrCreateGameRule(TRUST_PLAYERS_RULE, Boolean.toString(enabled));
    }

    public static boolean isFullAuthority(EntityPlayerMP player) {
        MinecraftServer server = player.server;
        if (server.isDedicatedServer()) return server.getPlayerList().canSendCommands(player.getGameProfile());
        return player.getName().equals(server.getServerOwner());
    }

    public static boolean has(EntityPlayer player, Permission permission) {
        if (!(player instanceof EntityPlayerMP)) return true;
        EntityPlayerMP serverPlayer = (EntityPlayerMP) player;
        return isTrustEnabled(serverPlayer.server) || isFullAuthority(serverPlayer) || get(serverPlayer, permission);
    }

    public static boolean get(EntityPlayer player, Permission permission) {
        return getData(player).getBoolean(permission.key);
    }

    public static void set(EntityPlayer player, Permission permission, boolean value) {
        NBTTagCompound data = getData(player);
        data.setBoolean(permission.key, value);
        setData(player, data);
    }

    public static boolean isExhaustionDisabled(EntityPlayer player) {
        return getData(player).getBoolean("DisableExhaustion");
    }

    public static void setExhaustionDisabled(EntityPlayer player, boolean disabled) {
        NBTTagCompound data = getData(player);
        data.setBoolean("DisableExhaustion", disabled);
        setData(player, data);
    }

    public static boolean isHostInvisible(EntityPlayer player) {
        return getData(player).getBoolean("HostInvisible");
    }

    public static void setHostInvisible(EntityPlayer player, boolean invisible) {
        NBTTagCompound data = getData(player);
        data.setBoolean("HostInvisible", invisible);
        setData(player, data);
    }

    public static boolean mayFly(EntityPlayer player) {
        return getData(player).getBoolean("MayFlySurvival");
    }

    public static void setMayFly(EntityPlayerMP player, boolean mayFly) {
        NBTTagCompound data = getData(player);
        data.setBoolean("MayFlySurvival", mayFly);
        setData(player, data);
        if (!player.interactionManager.getGameType().isSurvivalOrAdventure()) return;
        player.capabilities.allowFlying = mayFly;
        if (!mayFly) player.capabilities.isFlying = false;
        player.sendPlayerAbilities();
    }

    private static NBTTagCompound getData(EntityPlayer player) {
        return player.getEntityData().getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG).getCompoundTag(TAG);
    }

    private static void setData(EntityPlayer player, NBTTagCompound data) {
        NBTTagCompound persisted = player.getEntityData().getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);
        persisted.setTag(TAG, data);
        player.getEntityData().setTag(EntityPlayer.PERSISTED_NBT_TAG, persisted);
    }
}
