package wily.legacy.entity;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemArrow;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.GameRules;
import net.minecraft.world.World;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

public final class LegacyOffhand {
    public static final String RULE = "legacyOffhandLimits";

    private LegacyOffhand() {
    }

    public static boolean isEnabled(EntityPlayer player) {
        if (player == null) return false;
        World world = player.world;
        if (world != null && !world.isRemote) return isEnabled(world.getGameRules());
        MinecraftServer server = FMLCommonHandler.instance().getMinecraftServerInstance();
        return server != null && server.getWorld(0) != null && isEnabled(server.getWorld(0).getGameRules());
    }

    private static boolean isEnabled(GameRules rules) {
        return !rules.hasRule(RULE) || rules.getBoolean(RULE);
    }

    public static boolean canGoInOffhand(ItemStack stack, EntityPlayer player) {
        if (stack.isEmpty()) return true;
        Item item = stack.getItem();
        return item instanceof ItemArrow || item == Items.FIREWORKS || item == Items.FILLED_MAP || item == Items.TOTEM_OF_UNDYING || item.isShield(stack, player);
    }

    public static boolean isBlocked(ItemStack stack, EntityPlayer player) {
        return !canGoInOffhand(stack, player) && isEnabled(player);
    }

    @SubscribeEvent
    public static void onWorldLoad(WorldEvent.Load event) {
        World world = event.getWorld();
        if (world.isRemote || world.provider.getDimension() != 0) return;
        GameRules rules = world.getGameRules();
        if (!rules.hasRule(RULE)) rules.addGameRule(RULE, "true", GameRules.ValueType.BOOLEAN_VALUE);
    }
}
