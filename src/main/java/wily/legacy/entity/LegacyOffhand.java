package wily.legacy.entity;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemArrow;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.GameRules;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.network.FMLNetworkEvent;
import wily.legacy.network.LegacyNetwork;
import wily.legacy.network.OffhandLimitsMessage;

public final class LegacyOffhand {
    public static final String RULE = "legacyOffhandLimits";
    private static volatile boolean clientEnabled;
    private static Boolean sentEnabled;
    private static boolean rejected;

    private LegacyOffhand() {
    }

    public static boolean isEnabled(EntityPlayer player) {
        if (player == null) return false;
        World world = player.world;
        if (world != null && !world.isRemote) return isEnabled(world.getGameRules());
        return clientEnabled;
    }

    private static boolean isEnabled(GameRules rules) {
        return !rules.hasRule(RULE) || rules.getBoolean(RULE);
    }

    public static void setClientEnabled(boolean enabled) {
        clientEnabled = enabled;
    }

    public static boolean canGoInOffhand(ItemStack stack, EntityPlayer player) {
        if (stack.isEmpty()) return true;
        Item item = stack.getItem();
        return item instanceof ItemArrow || item == Items.FIREWORKS || item == Items.FILLED_MAP || item == Items.TOTEM_OF_UNDYING || item.isShield(stack, player);
    }

    public static boolean isBlocked(ItemStack stack, EntityPlayer player) {
        return !canGoInOffhand(stack, player) && isEnabled(player);
    }

    public static boolean rejectsSlot(ItemStack stack, EntityPlayer player) {
        if (!isBlocked(stack, player)) return false;
        if (player instanceof EntityPlayerMP) rejected = true;
        return true;
    }

    public static boolean consumeRejection() {
        boolean result = rejected;
        rejected = false;
        return result;
    }

    private static Boolean getServerEnabled() {
        MinecraftServer server = FMLCommonHandler.instance().getMinecraftServerInstance();
        WorldServer world = server == null ? null : server.getWorld(0);
        return world == null ? null : isEnabled(world.getGameRules());
    }

    @SubscribeEvent
    public static void onWorldLoad(WorldEvent.Load event) {
        World world = event.getWorld();
        if (world.isRemote || world.provider.getDimension() != 0) return;
        GameRules rules = world.getGameRules();
        if (!rules.hasRule(RULE)) rules.addGameRule(RULE, "true", GameRules.ValueType.BOOLEAN_VALUE);
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.player instanceof EntityPlayerMP)) return;
        Boolean enabled = getServerEnabled();
        if (enabled != null) LegacyNetwork.CHANNEL.sendTo(new OffhandLimitsMessage(enabled), (EntityPlayerMP) event.player);
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Boolean enabled = getServerEnabled();
        if (enabled == null || enabled.equals(sentEnabled)) return;
        sentEnabled = enabled;
        LegacyNetwork.CHANNEL.sendToAll(new OffhandLimitsMessage(enabled));
    }

    @SubscribeEvent
    public static void onDisconnect(FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
        clientEnabled = false;
    }
}
