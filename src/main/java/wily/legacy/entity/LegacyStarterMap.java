package wily.legacy.entity;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.GameRules;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

public final class LegacyStarterMap {
    public static final String RULE = "legacyStarterMap";
    public static final String SCALE_TAG = "map_scale";

    private LegacyStarterMap() {
    }

    public static ItemStack create() {
        ItemStack map = new ItemStack(Items.MAP);
        NBTTagCompound tag = new NBTTagCompound();
        tag.setByte(SCALE_TAG, (byte) 3);
        map.setTagCompound(tag);
        return map;
    }

    public static byte getScale(ItemStack stack) {
        NBTTagCompound tag = stack.getTagCompound();
        return tag == null ? 0 : tag.getByte(SCALE_TAG);
    }

    public static void giveToNewPlayer(EntityPlayerMP player) {
        WorldServer world = player.server == null ? null : player.server.getWorld(0);
        if (world == null) return;
        GameRules rules = world.getGameRules();
        if (rules.hasRule(RULE) && !rules.getBoolean(RULE)) return;
        for (int slot = 9; slot < 36; slot++) {
            if (player.inventory.add(slot, create())) return;
        }
    }

    @SubscribeEvent
    public static void onWorldLoad(WorldEvent.Load event) {
        World world = event.getWorld();
        if (world.isRemote || world.provider.getDimension() != 0) return;
        GameRules rules = world.getGameRules();
        if (!rules.hasRule(RULE)) rules.addGameRule(RULE, "true", GameRules.ValueType.BOOLEAN_VALUE);
    }
}
