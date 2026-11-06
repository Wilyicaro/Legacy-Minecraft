package wily.legacy.entity;

import net.minecraft.block.Block;
import net.minecraft.block.BlockAnvil;
import net.minecraft.block.BlockBeacon;
import net.minecraft.block.BlockBrewingStand;
import net.minecraft.block.BlockButton;
import net.minecraft.block.BlockChest;
import net.minecraft.block.BlockDaylightDetector;
import net.minecraft.block.BlockDispenser;
import net.minecraft.block.BlockDoor;
import net.minecraft.block.BlockEnchantmentTable;
import net.minecraft.block.BlockEnderChest;
import net.minecraft.block.BlockFenceGate;
import net.minecraft.block.BlockFurnace;
import net.minecraft.block.BlockHopper;
import net.minecraft.block.BlockLever;
import net.minecraft.block.BlockRedstoneComparator;
import net.minecraft.block.BlockShulkerBox;
import net.minecraft.block.BlockTrapDoor;
import net.minecraft.block.BlockWorkbench;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityHanging;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.entity.item.EntityEnderCrystal;
import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.entity.item.EntityMinecartContainer;
import net.minecraft.entity.monster.EntityGolem;
import net.minecraft.entity.monster.EntityIronGolem;
import net.minecraft.entity.monster.EntitySnowman;
import net.minecraft.entity.passive.AbstractHorse;
import net.minecraft.entity.passive.EntityAmbientCreature;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.passive.EntityWaterMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.Item;
import net.minecraft.item.ItemArmorStand;
import net.minecraft.item.ItemAxe;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemBoat;
import net.minecraft.item.ItemBucket;
import net.minecraft.item.ItemEgg;
import net.minecraft.item.ItemEndCrystal;
import net.minecraft.item.ItemEnderEye;
import net.minecraft.item.ItemEnderPearl;
import net.minecraft.item.ItemExpBottle;
import net.minecraft.item.ItemFireball;
import net.minecraft.item.ItemFlintAndSteel;
import net.minecraft.item.ItemHangingEntity;
import net.minecraft.item.ItemHoe;
import net.minecraft.item.ItemLead;
import net.minecraft.item.ItemMinecart;
import net.minecraft.item.ItemMonsterPlacer;
import net.minecraft.item.ItemNameTag;
import net.minecraft.item.ItemShears;
import net.minecraft.item.ItemSpade;
import net.minecraft.item.ItemStack;
import net.minecraft.network.play.server.SPacketBlockChange;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.FillBucketEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.fml.common.eventhandler.Event;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

public class LegacyTrustEvents {
    private static boolean isContainer(Block block) {
        return block instanceof BlockChest || block instanceof BlockEnderChest || block instanceof BlockShulkerBox || block instanceof BlockHopper || block instanceof BlockDispenser || block instanceof BlockWorkbench || block instanceof BlockFurnace || block instanceof BlockBrewingStand || block instanceof BlockEnchantmentTable || block instanceof BlockAnvil || block instanceof BlockBeacon;
    }

    private static boolean isDoorOrSwitch(Block block) {
        return block instanceof BlockDoor || block instanceof BlockTrapDoor || block instanceof BlockFenceGate || block instanceof BlockButton || block instanceof BlockLever || block instanceof BlockRedstoneComparator || block instanceof BlockDaylightDetector;
    }

    private static boolean requiresBuildAndMine(ItemStack stack) {
        Item item = stack.getItem();
        return item instanceof ItemBlock || item instanceof ItemMonsterPlacer || item instanceof ItemAxe || item instanceof ItemHoe || item instanceof ItemSpade || item instanceof ItemBoat || item instanceof ItemFlintAndSteel || item instanceof ItemFireball || item instanceof ItemArmorStand || item instanceof ItemHangingEntity || item instanceof ItemMinecart || item instanceof ItemEndCrystal || item instanceof ItemBucket || item instanceof ItemShears || item instanceof ItemLead || item instanceof ItemNameTag || item instanceof ItemEgg || item instanceof ItemExpBottle || item instanceof ItemEnderEye || item instanceof ItemEnderPearl || item == Items.DYE && EnumDyeColor.byDyeDamage(stack.getMetadata()) == EnumDyeColor.WHITE;
    }

    private static boolean isAnimal(Entity entity) {
        return entity instanceof EntityAnimal || entity instanceof EntityAmbientCreature || entity instanceof EntityWaterMob || entity instanceof EntityGolem || entity instanceof EntityVillager;
    }

    private static boolean isBuildEntity(Entity entity) {
        return entity instanceof EntityHanging || entity instanceof EntityArmorStand || entity instanceof EntityEnderCrystal || entity instanceof EntityBoat || entity instanceof EntityMinecart;
    }

    private static boolean canInteract(EntityPlayer player, Entity target, ItemStack stack) {
        if (requiresBuildAndMine(stack) && !LegacyTrust.has(player, LegacyTrust.Permission.BUILD_AND_MINE)) return false;
        if (target instanceof EntityMinecartContainer) return LegacyTrust.has(player, LegacyTrust.Permission.CONTAINERS);
        if (target instanceof EntityMinecart) return true;
        if (target instanceof AbstractHorse) {
            AbstractHorse horse = (AbstractHorse) target;
            return !horse.isTame() || player.getUniqueID().equals(horse.getOwnerUniqueId()) || LegacyTrust.has(player, LegacyTrust.Permission.CONTAINERS);
        }
        return LegacyTrust.has(player, LegacyTrust.Permission.BUILD_AND_MINE);
    }

    private static boolean requiresAttackPlayers(Entity target) {
        return target instanceof EntityPlayer || target instanceof EntitySnowman || target instanceof EntityIronGolem && ((EntityIronGolem) target).isPlayerCreated();
    }

    private static boolean canAttack(EntityPlayer player, Entity target) {
        if (target == player) return true;
        if (requiresAttackPlayers(target)) return !LegacyPlayerInfo.isHostInvisible(player) && LegacyTrust.has(player, LegacyTrust.Permission.ATTACK_PLAYERS);
        if (isAnimal(target)) return LegacyTrust.has(player, LegacyTrust.Permission.ATTACK_ANIMALS);
        return !isBuildEntity(target) || LegacyTrust.has(player, LegacyTrust.Permission.BUILD_AND_MINE);
    }

    private static void resyncBlock(EntityPlayer player, World world, BlockPos pos) {
        if (!(player instanceof EntityPlayerMP)) return;
        ((EntityPlayerMP) player).connection.sendPacket(new SPacketBlockChange(world, pos));
        for (EnumFacing facing : EnumFacing.values()) ((EntityPlayerMP) player).connection.sendPacket(new SPacketBlockChange(world, pos.offset(facing)));
    }

    @SubscribeEvent
    public void onBreak(BlockEvent.BreakEvent event) {
        if (!LegacyTrust.has(event.getPlayer(), LegacyTrust.Permission.BUILD_AND_MINE)) event.setCanceled(true);
    }

    @SubscribeEvent
    public void onPlace(BlockEvent.PlaceEvent event) {
        if (!LegacyTrust.has(event.getPlayer(), LegacyTrust.Permission.BUILD_AND_MINE)) event.setCanceled(true);
    }

    @SubscribeEvent
    public void onFillBucket(FillBucketEvent event) {
        if (!LegacyTrust.has(event.getEntityPlayer(), LegacyTrust.Permission.BUILD_AND_MINE)) event.setCanceled(true);
    }

    @SubscribeEvent
    public void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (!LegacyTrust.has(event.getEntityPlayer(), LegacyTrust.Permission.BUILD_AND_MINE)) event.setCanceled(true);
    }

    @SubscribeEvent
    public void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        EntityPlayer player = event.getEntityPlayer();
        Block block = event.getWorld().getBlockState(event.getPos()).getBlock();
        LegacyTrust.Permission permission = isContainer(block) ? LegacyTrust.Permission.CONTAINERS : isDoorOrSwitch(block) ? LegacyTrust.Permission.DOORS_AND_SWITCHES : LegacyTrust.Permission.BUILD_AND_MINE;
        boolean useBlock = LegacyTrust.has(player, permission);
        boolean useItem = !requiresBuildAndMine(event.getItemStack()) || LegacyTrust.has(player, LegacyTrust.Permission.BUILD_AND_MINE);
        if (!useBlock) event.setUseBlock(Event.Result.DENY);
        if (!useItem) event.setUseItem(Event.Result.DENY);
        if (!useBlock || !useItem) resyncBlock(player, event.getWorld(), event.getPos());
    }

    @SubscribeEvent
    public void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (requiresBuildAndMine(event.getItemStack()) && !LegacyTrust.has(event.getEntityPlayer(), LegacyTrust.Permission.BUILD_AND_MINE)) event.setCanceled(true);
    }

    @SubscribeEvent
    public void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (!canInteract(event.getEntityPlayer(), event.getTarget(), event.getItemStack())) event.setCanceled(true);
    }

    @SubscribeEvent
    public void onEntityInteractSpecific(PlayerInteractEvent.EntityInteractSpecific event) {
        if (!canInteract(event.getEntityPlayer(), event.getTarget(), event.getItemStack())) event.setCanceled(true);
    }

    @SubscribeEvent
    public void onAttackEntity(AttackEntityEvent event) {
        if (!canAttack(event.getEntityPlayer(), event.getTarget())) event.setCanceled(true);
    }

    @SubscribeEvent
    public void onLivingAttack(LivingAttackEvent event) {
        if (LegacyPlayerInfo.isHostInvisible(event.getEntityLiving()) && !event.getSource().canHarmInCreative()) {
            event.setCanceled(true);
            return;
        }
        Entity attacker = event.getSource().getTrueSource();
        if (attacker instanceof EntityPlayer && !canAttack((EntityPlayer) attacker, event.getEntityLiving())) event.setCanceled(true);
    }
}
