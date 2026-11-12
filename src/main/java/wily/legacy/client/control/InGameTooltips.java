package wily.legacy.client.control;

import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.block.BlockAnvil;
import net.minecraft.block.BlockBed;
import net.minecraft.block.BlockBush;
import net.minecraft.block.BlockButton;
import net.minecraft.block.BlockCake;
import net.minecraft.block.BlockCauldron;
import net.minecraft.block.BlockChest;
import net.minecraft.block.BlockCommandBlock;
import net.minecraft.block.BlockDaylightDetector;
import net.minecraft.block.BlockDoor;
import net.minecraft.block.BlockDropper;
import net.minecraft.block.BlockEndPortalFrame;
import net.minecraft.block.BlockEnderChest;
import net.minecraft.block.BlockFenceGate;
import net.minecraft.block.BlockFlowerPot;
import net.minecraft.block.BlockHopper;
import net.minecraft.block.BlockJukebox;
import net.minecraft.block.BlockLever;
import net.minecraft.block.BlockLiquid;
import net.minecraft.block.BlockNote;
import net.minecraft.block.BlockRailBase;
import net.minecraft.block.BlockRedstoneDiode;
import net.minecraft.block.BlockShulkerBox;
import net.minecraft.block.BlockStructure;
import net.minecraft.block.BlockTallGrass;
import net.minecraft.block.BlockTrapDoor;
import net.minecraft.block.BlockWorkbench;
import net.minecraft.block.IGrowable;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.entity.item.EntityItemFrame;
import net.minecraft.entity.item.EntityMinecartCommandBlock;
import net.minecraft.entity.item.EntityMinecartContainer;
import net.minecraft.entity.item.EntityMinecartEmpty;
import net.minecraft.entity.item.EntityMinecartFurnace;
import net.minecraft.entity.monster.EntityCreeper;
import net.minecraft.entity.monster.EntityZombieVillager;
import net.minecraft.entity.passive.AbstractChestHorse;
import net.minecraft.entity.passive.AbstractHorse;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.passive.EntityMooshroom;
import net.minecraft.entity.passive.EntityOcelot;
import net.minecraft.entity.passive.EntityParrot;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.passive.EntitySheep;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.init.PotionTypes;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.EnumAction;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.Item;
import net.minecraft.item.ItemAppleGold;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemArmorStand;
import net.minecraft.item.ItemArrow;
import net.minecraft.item.ItemBanner;
import net.minecraft.item.ItemBed;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemBlockSpecial;
import net.minecraft.item.ItemBoat;
import net.minecraft.item.ItemBow;
import net.minecraft.item.ItemChorusFruit;
import net.minecraft.item.ItemDoor;
import net.minecraft.item.ItemEgg;
import net.minecraft.item.ItemElytra;
import net.minecraft.item.ItemEndCrystal;
import net.minecraft.item.ItemEnderEye;
import net.minecraft.item.ItemEnderPearl;
import net.minecraft.item.ItemExpBottle;
import net.minecraft.item.ItemFireball;
import net.minecraft.item.ItemFirework;
import net.minecraft.item.ItemFishingRod;
import net.minecraft.item.ItemFlintAndSteel;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemHangingEntity;
import net.minecraft.item.ItemHoe;
import net.minecraft.item.ItemLilyPad;
import net.minecraft.item.ItemLingeringPotion;
import net.minecraft.item.ItemMinecart;
import net.minecraft.item.ItemMonsterPlacer;
import net.minecraft.item.ItemRecord;
import net.minecraft.item.ItemRedstone;
import net.minecraft.item.ItemSign;
import net.minecraft.item.ItemSkull;
import net.minecraft.item.ItemSnowball;
import net.minecraft.item.ItemSpade;
import net.minecraft.item.ItemSplashPotion;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraft.item.ItemWritableBook;
import net.minecraft.item.ItemWrittenBook;
import net.minecraft.potion.PotionUtils;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityBanner;
import net.minecraft.tileentity.TileEntityFlowerPot;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.IInteractionObject;
import net.minecraft.world.World;
import net.minecraftforge.common.IPlantable;
import org.lwjgl.input.Keyboard;
import wily.legacy.client.Legacy4JClient;
import wily.legacy.client.LegacyShieldControls;

public final class InGameTooltips {
    private InGameTooltips() {
    }

    public static void addControlTooltips(List<ControlTooltips.Entry> tooltips) {
        Minecraft minecraft = Minecraft.getMinecraft();
        EntityPlayerSP player = minecraft.player;
        if (player == null) return;
        if (player.isInsideOfMaterial(Material.WATER)) add(tooltips, minecraft.gameSettings.keyBindJump.getKeyCode(), "legacy.action.swim_up");
        if (!(player.getRidingEntity() instanceof AbstractHorse) || ((AbstractHorse) player.getRidingEntity()).isTame()) add(tooltips, minecraft.gameSettings.keyBindInventory.getKeyCode(), minecraft.gameSettings.keyBindInventory.getKeyDescription());
        add(tooltips, Legacy4JClient.keyCrafting.getKeyCode(), Legacy4JClient.keyCrafting.getKeyDescription());
        if (player.isSpectator()) return;
        add(tooltips, minecraft.gameSettings.keyBindUseItem.getKeyCode(), use(minecraft, player));
        add(tooltips, minecraft.gameSettings.keyBindAttack.getKeyCode(), attack(minecraft, player));
        if (player.isRiding()) add(tooltips, minecraft.gameSettings.keyBindSneak.getKeyCode(), player.getRidingEntity() instanceof EntityLivingBase ? "legacy.action.dismount" : "legacy.action.exit");
        add(tooltips, minecraft.gameSettings.keyBindPickBlock.getKeyCode(), pick(minecraft, player));
    }

    private static void add(List<ControlTooltips.Entry> tooltips, int key, String action) {
        if (key != Keyboard.KEY_NONE) ControlTooltips.add(tooltips, key, action);
    }

    private static String attack(Minecraft minecraft, EntityPlayerSP player) {
        RayTraceResult hit = minecraft.objectMouseOver;
        if (hit == null) return null;
        if (hit.typeOfHit == RayTraceResult.Type.ENTITY) return "legacy.action.hit";
        if (hit.typeOfHit != RayTraceResult.Type.BLOCK) return null;
        World world = minecraft.world;
        IBlockState state = world.getBlockState(hit.getBlockPos());
        boolean creative = minecraft.playerController.isInCreativeMode();
        ItemStack stack = player.getHeldItemMainhand();
        if (state.getBlock() instanceof BlockNote && !creative) return "legacy.action.play";
        if (creative) return stack.getItem() instanceof ItemSword ? null : "legacy.action.mine";
        if (state.getBlockHardness(world, hit.getBlockPos()) < 0) return null;
        if (minecraft.playerController.getCurrentGameType().hasLimitedInteractions() && !player.isAllowEdit() && (stack.isEmpty() || !stack.canDestroy(state.getBlock()))) return null;
        return "legacy.action.mine";
    }

    private static String pick(Minecraft minecraft, EntityPlayerSP player) {
        RayTraceResult hit = minecraft.objectMouseOver;
        if (hit == null || hit.typeOfHit == RayTraceResult.Type.MISS) return null;
        ItemStack result;
        if (hit.typeOfHit == RayTraceResult.Type.ENTITY) {
            result = hit.entityHit.getPickedResult(hit);
        } else {
            IBlockState state = minecraft.world.getBlockState(hit.getBlockPos());
            if (state.getMaterial() == Material.AIR) return null;
            result = state.getBlock().getPickBlock(state, hit, minecraft.world, hit.getBlockPos(), player);
        }
        if (result == null || result.isEmpty() || !player.capabilities.isCreativeMode && player.inventory.getSlotFor(result) < 0) return null;
        return hit.typeOfHit == RayTraceResult.Type.ENTITY ? "legacy.action.pick_entity" : minecraft.gameSettings.keyBindPickBlock.getKeyDescription();
    }

    private static String use(Minecraft minecraft, EntityPlayerSP player) {
        if (player.isRowingBoat()) return null;
        RayTraceResult hit = minecraft.objectMouseOver;
        World world = minecraft.world;
        for (EnumHand hand : EnumHand.values()) {
            ItemStack stack = player.getHeldItem(hand);
            String action;
            if (hit != null && hit.typeOfHit == RayTraceResult.Type.ENTITY && (action = entityAction(player, hit.entityHit, stack)) != null) return action;
            if (hit != null && hit.typeOfHit == RayTraceResult.Type.BLOCK) {
                BlockPos pos = hit.getBlockPos();
                IBlockState state = world.getBlockState(pos);
                boolean suppressed = player.isSneaking() && (!player.getHeldItemMainhand().isEmpty() || !player.getHeldItemOffhand().isEmpty());
                if (!suppressed && state.getBlock() instanceof BlockBed) return world.provider.canRespawnHere() && !world.isDaytime() ? "legacy.action.sleep" : null;
                if (!suppressed && (action = blockAction(player, world, pos, state.getActualState(world, pos), stack)) != null) return action;
                if (!stack.isEmpty() && !player.getCooldownTracker().hasCooldown(stack.getItem()) && (action = itemOnBlockAction(player, world, pos, state, hit.sideHit, stack)) != null) return action;
            }
            if (!stack.isEmpty() && !player.getCooldownTracker().hasCooldown(stack.getItem()) && (action = itemAction(player, world, stack)) != null) return action;
        }
        return null;
    }

    private static String entityAction(EntityPlayer player, Entity entity, ItemStack stack) {
        Item item = stack.getItem();
        if (entity instanceof EntityLiving) {
            EntityLiving living = (EntityLiving) entity;
            if (living.getLeashed() && living.getLeashHolder() == player) return "legacy.action.unleash";
            if (item == Items.LEAD && living.canBeLeashedTo(player)) return "legacy.action.leash";
        }
        if (entity instanceof EntityItemFrame) {
            if (!((EntityItemFrame) entity).getDisplayedItem().isEmpty()) return "legacy.action.rotate";
            return stack.isEmpty() ? null : "legacy.action.place";
        }
        if (entity instanceof EntityVillager) {
            EntityVillager villager = (EntityVillager) entity;
            if (item != Items.NAME_TAG && item != Items.SPAWN_EGG && villager.isEntityAlive() && !villager.isTrading() && !villager.isChild() && !player.isSneaking()) return "legacy.action.trade";
        }
        if (entity instanceof EntityCreeper && item == Items.FLINT_AND_STEEL && !((EntityCreeper) entity).hasIgnited()) return "legacy.action.ignite";
        if (entity instanceof EntityZombieVillager && item == Items.GOLDEN_APPLE && stack.getMetadata() == 0 && !((EntityZombieVillager) entity).isConverting()) return "legacy.action.cure";
        if (entity instanceof EntityBoat) return !player.isSneaking() && entity.getPassengers().size() < 2 ? "legacy.action.sail" : null;
        if (entity instanceof EntityMinecartEmpty) return !player.isSneaking() && !entity.isBeingRidden() ? "legacy.action.ride" : null;
        if (entity instanceof EntityMinecartContainer) return "legacy.action.open";
        if (entity instanceof EntityMinecartFurnace) return item == Items.COAL ? "legacy.action.fuel" : null;
        if (entity instanceof EntityMinecartCommandBlock) return player.canUseCommandBlock() ? "legacy.action.edit" : null;
        if (entity instanceof AbstractHorse) {
            String action = horseAction(player, (AbstractHorse) entity, stack);
            if (action != null) return action;
        }
        if (entity instanceof EntityWolf) {
            EntityWolf wolf = (EntityWolf) entity;
            if (!wolf.isTamed()) return item == Items.BONE && !wolf.isAngry() ? "legacy.action.tame" : null;
            if (item instanceof ItemFood && ((ItemFood) item).isWolfsFavoriteMeat() && wolf.getHealth() < 20.0f) return "legacy.action.feed";
            if (item == Items.DYE && EnumDyeColor.byDyeDamage(stack.getMetadata()) != wolf.getCollarColor()) return "legacy.action.dye_collar";
        }
        if (entity instanceof EntityOcelot && !((EntityOcelot) entity).isTamed() && item == Items.FISH && player.getDistanceSq(entity) < 9.0) return "legacy.action.tame";
        if (entity instanceof EntityParrot && !((EntityParrot) entity).isTamed() && (item == Items.WHEAT_SEEDS || item == Items.MELON_SEEDS || item == Items.PUMPKIN_SEEDS || item == Items.BEETROOT_SEEDS)) return "legacy.action.tame";
        if (entity instanceof EntityTameable) {
            EntityTameable tameable = (EntityTameable) entity;
            if (tameable.isTamed() && tameable.isOwner(player) && !tameable.isBreedingItem(stack) && !(tameable instanceof EntityParrot && ((EntityParrot) tameable).isFlying())) return tameable.isSitting() ? "legacy.action.follow_me" : "legacy.action.sit";
        }
        if (entity instanceof EntityMooshroom && !((EntityMooshroom) entity).isChild()) {
            if (item == Items.BOWL) return "legacy.action.milk";
            if (item == Items.SHEARS) return "legacy.action.shear";
        }
        if (entity instanceof EntityCow && item == Items.BUCKET && !((EntityCow) entity).isChild()) return "legacy.action.milk";
        if (entity instanceof EntitySheep) {
            EntitySheep sheep = (EntitySheep) entity;
            if (item == Items.SHEARS && !sheep.getSheared() && !sheep.isChild()) return "legacy.action.shear";
            if (item == Items.DYE && !sheep.getSheared() && EnumDyeColor.byDyeDamage(stack.getMetadata()) != sheep.getFleeceColor()) return "legacy.action.dye";
        }
        if (entity instanceof EntityPig) {
            EntityPig pig = (EntityPig) entity;
            if (item == Items.SADDLE && !pig.getSaddled() && !pig.isChild()) return "legacy.action.saddle";
            if (!pig.isBreedingItem(stack) && pig.getSaddled() && !pig.isBeingRidden() && !player.isRiding()) return "legacy.action.mount";
        }
        if (entity instanceof EntityAnimal && !(entity instanceof AbstractHorse) && ((EntityAnimal) entity).isBreedingItem(stack)) return ((EntityAnimal) entity).isChild() ? "legacy.action.feed" : "legacy.action.love_mode";
        if (item == Items.NAME_TAG && stack.hasDisplayName() && entity instanceof EntityLivingBase && !(entity instanceof EntityPlayer)) return "legacy.action.name";
        return null;
    }

    private static String horseAction(EntityPlayer player, AbstractHorse horse, ItemStack stack) {
        if (horse.isChild()) return null;
        if (horse.isTame() && player.isSneaking()) return "legacy.action.open";
        if (horse.isBeingRidden()) return null;
        if (!stack.isEmpty()) {
            if (stack.getItem() == Items.SPAWN_EGG || !horse.isTame()) return null;
            if (stack.getItem() == Items.SADDLE && !horse.isHorseSaddled()) return "legacy.action.saddle";
            if (horse instanceof AbstractChestHorse && !((AbstractChestHorse) horse).hasChest() && stack.getItem() == Item.getItemFromBlock(Blocks.CHEST)) return "legacy.action.attach_chest";
        }
        return "legacy.action.mount";
    }

    private static String blockAction(EntityPlayer player, World world, BlockPos pos, IBlockState state, ItemStack stack) {
        Block block = state.getBlock();
        Item item = stack.getItem();
        if (block instanceof BlockNote) return "legacy.action.change_pitch";
        if (block instanceof BlockRedstoneDiode || block instanceof BlockButton || block instanceof BlockLever) return "legacy.action.use";
        if (block instanceof BlockDaylightDetector) return "legacy.action.invert";
        if (block instanceof BlockCommandBlock) return player.canUseCommandBlock() ? "legacy.action.edit" : null;
        if (block instanceof BlockStructure) return player.canUseCommandBlock() ? "legacy.action.configure" : null;
        if (block instanceof BlockJukebox) {
            if (state.getValue(BlockJukebox.HAS_RECORD)) return "legacy.action.eject";
            return item instanceof ItemRecord ? "legacy.action.play" : null;
        }
        if (block instanceof BlockDoor && state.getMaterial() != Material.IRON) return state.getValue(BlockDoor.OPEN) ? "legacy.action.close" : "legacy.action.open";
        if (block instanceof BlockTrapDoor && state.getMaterial() != Material.IRON) return state.getValue(BlockTrapDoor.OPEN) ? "legacy.action.close" : "legacy.action.open";
        if (block instanceof BlockFenceGate) return state.getValue(BlockFenceGate.OPEN) ? "legacy.action.close" : "legacy.action.open";
        if (block instanceof BlockCake) return player.canEat(false) ? "legacy.action.eat" : null;
        if (block instanceof BlockFlowerPot) {
            TileEntity tile = world.getTileEntity(pos);
            if (!(tile instanceof TileEntityFlowerPot)) return null;
            if (!((TileEntityFlowerPot) tile).getFlowerItemStack().isEmpty()) return "legacy.action.collect";
            return canBePotted(stack) ? "legacy.action.plant" : null;
        }
        if (block instanceof BlockCauldron) return cauldronAction(state.getValue(BlockCauldron.LEVEL), stack);
        if (block instanceof BlockChest || block instanceof BlockEnderChest || block instanceof BlockShulkerBox || block instanceof BlockHopper || block instanceof BlockDropper) return "legacy.action.open";
        TileEntity tile = world.getTileEntity(pos);
        if (block instanceof BlockWorkbench || block instanceof BlockAnvil || tile instanceof IInventory || tile instanceof IInteractionObject) return "legacy.action.use";
        return null;
    }

    private static boolean canBePotted(ItemStack stack) {
        Block block = Block.getBlockFromItem(stack.getItem());
        return block == Blocks.YELLOW_FLOWER || block == Blocks.RED_FLOWER || block == Blocks.CACTUS || block == Blocks.BROWN_MUSHROOM || block == Blocks.RED_MUSHROOM || block == Blocks.SAPLING || block == Blocks.DEADBUSH || block == Blocks.TALLGRASS && stack.getMetadata() == BlockTallGrass.EnumType.FERN.getMeta();
    }

    private static String cauldronAction(int level, ItemStack stack) {
        Item item = stack.getItem();
        if (item == Items.WATER_BUCKET) return level < 3 ? "legacy.action.fill" : null;
        if (item == Items.BUCKET) return level == 3 ? "legacy.action.collect" : null;
        if (item == Items.GLASS_BOTTLE) return level > 0 ? "legacy.action.collect" : null;
        if (item == Items.POTIONITEM && PotionUtils.getPotionFromItem(stack) == PotionTypes.WATER) return level < 3 ? "legacy.action.fill" : null;
        if (level > 0 && item instanceof ItemArmor && ((ItemArmor) item).getArmorMaterial() == ItemArmor.ArmorMaterial.LEATHER && ((ItemArmor) item).hasColor(stack)) return "legacy.action.clean";
        if (level > 0 && item instanceof ItemBanner && TileEntityBanner.getPatterns(stack) > 0) return "legacy.action.clean";
        return null;
    }

    private static String itemOnBlockAction(EntityPlayer player, World world, BlockPos pos, IBlockState state, EnumFacing side, ItemStack stack) {
        Item item = stack.getItem();
        Block block = state.getBlock();
        if (item instanceof ItemBlock) {
            if (!((ItemBlock) item).canPlaceBlockOnSide(world, pos, side, player, stack)) return null;
            return ((ItemBlock) item).getBlock() instanceof BlockBush ? "legacy.action.plant" : "legacy.action.place";
        }
        if (item instanceof IPlantable) return side == EnumFacing.UP && world.isAirBlock(pos.up()) && block.canSustainPlant(state, world, pos, EnumFacing.UP, (IPlantable) item) ? "legacy.action.plant" : null;
        BlockPos target = block.isReplaceable(world, pos) ? pos : pos.offset(side);
        boolean replaceable = player.canPlayerEdit(target, side, stack) && world.getBlockState(target).getBlock().isReplaceable(world, target);
        if (item instanceof ItemBlockSpecial) return replaceable && world.mayPlace(((ItemBlockSpecial) item).getBlock(), target, false, side, null) ? "legacy.action.place" : null;
        if (item instanceof ItemDoor || item instanceof ItemBed) return side == EnumFacing.UP && replaceable ? "legacy.action.place" : null;
        if (item instanceof ItemSign || item instanceof ItemSkull || item instanceof ItemBanner || item instanceof ItemArmorStand) return side != EnumFacing.DOWN && replaceable ? "legacy.action.place" : null;
        if (item instanceof ItemRedstone) return replaceable && Blocks.REDSTONE_WIRE.canPlaceBlockAt(world, target) ? "legacy.action.place" : null;
        if (item instanceof ItemMonsterPlacer) return "legacy.action.place";
        if (item instanceof ItemMinecart) return BlockRailBase.isRailBlock(state) ? "legacy.action.place" : null;
        if (item instanceof ItemEndCrystal) return (block == Blocks.OBSIDIAN || block == Blocks.BEDROCK) && world.isAirBlock(pos.up()) ? "legacy.action.place" : null;
        if (item instanceof ItemHangingEntity) return side.getAxis().isHorizontal() && player.canPlayerEdit(pos.offset(side), side, stack) ? "legacy.action.hang" : null;
        if (item instanceof ItemHoe && side != EnumFacing.DOWN && world.isAirBlock(pos.up()) && (block == Blocks.GRASS || block == Blocks.GRASS_PATH || block == Blocks.DIRT)) return "legacy.action.till";
        if (item instanceof ItemSpade && side != EnumFacing.DOWN && world.isAirBlock(pos.up()) && block == Blocks.GRASS) return "legacy.action.dig_path";
        if (item instanceof ItemFlintAndSteel || item instanceof ItemFireball) return world.isAirBlock(pos.offset(side)) ? "legacy.action.ignite" : null;
        if (item == Items.DYE && EnumDyeColor.byDyeDamage(stack.getMetadata()) == EnumDyeColor.WHITE && block instanceof IGrowable && ((IGrowable) block).canGrow(world, pos, state, true)) return "legacy.action.grow";
        if (item instanceof ItemFirework) return "legacy.action.launch";
        if (item instanceof ItemEnderEye && block instanceof BlockEndPortalFrame && !state.getValue(BlockEndPortalFrame.EYE)) return "legacy.action.insert";
        return null;
    }

    private static String itemAction(EntityPlayer player, World world, ItemStack stack) {
        Item item = stack.getItem();
        if (item == Items.BUCKET) {
            RayTraceResult hit = rayTrace(player, true);
            if (hit == null || hit.typeOfHit != RayTraceResult.Type.BLOCK) return null;
            IBlockState state = world.getBlockState(hit.getBlockPos());
            return state.getBlock() instanceof BlockLiquid && state.getValue(BlockLiquid.LEVEL) == 0 ? "legacy.action.collect" : null;
        }
        if (item == Items.WATER_BUCKET || item == Items.LAVA_BUCKET) {
            RayTraceResult hit = rayTrace(player, false);
            if (hit == null || hit.typeOfHit != RayTraceResult.Type.BLOCK) return null;
            BlockPos pos = hit.getBlockPos();
            BlockPos target = world.getBlockState(pos).getBlock().isReplaceable(world, pos) && hit.sideHit == EnumFacing.UP ? pos : pos.offset(hit.sideHit);
            IBlockState state = world.getBlockState(target);
            return world.isAirBlock(target) || !state.getMaterial().isSolid() || state.getBlock().isReplaceable(world, target) ? "legacy.action.empty" : null;
        }
        if (item == Items.GLASS_BOTTLE) {
            RayTraceResult hit = rayTrace(player, true);
            return hit != null && hit.typeOfHit == RayTraceResult.Type.BLOCK && world.getBlockState(hit.getBlockPos()).getMaterial() == Material.WATER ? "legacy.action.collect" : null;
        }
        if (item instanceof ItemBoat) {
            RayTraceResult hit = rayTrace(player, true);
            return hit != null && hit.typeOfHit == RayTraceResult.Type.BLOCK ? "legacy.action.place" : null;
        }
        if (item instanceof ItemLilyPad) {
            RayTraceResult hit = rayTrace(player, true);
            if (hit == null || hit.typeOfHit != RayTraceResult.Type.BLOCK) return null;
            IBlockState state = world.getBlockState(hit.getBlockPos());
            return state.getMaterial() == Material.WATER && state.getValue(BlockLiquid.LEVEL) == 0 && world.isAirBlock(hit.getBlockPos().up()) ? "legacy.action.place" : null;
        }
        if (stack.getItemUseAction() == EnumAction.BLOCK) return LegacyShieldControls.isLegacyShield(stack) ? null : "legacy.action.block";
        if (item instanceof ItemArmor || item instanceof ItemElytra) return player.getItemStackFromSlot(EntityLiving.getSlotForItemStack(stack)).isEmpty() ? "legacy.action.equip" : null;
        if (item instanceof ItemFirework) return player.isElytraFlying() ? "legacy.action.launch" : null;
        if (item instanceof ItemEgg || item instanceof ItemSnowball || item instanceof ItemEnderPearl || item instanceof ItemEnderEye || item instanceof ItemSplashPotion || item instanceof ItemLingeringPotion || item instanceof ItemExpBottle) return "legacy.action.throw";
        if (item instanceof ItemBow) {
            if (player.isHandActive() && player.getActiveItemStack() == stack) return "legacy.action.release";
            return player.capabilities.isCreativeMode || hasArrow(player) ? "legacy.action.draw" : null;
        }
        if (item instanceof ItemFishingRod) return player.fishEntity != null ? "legacy.action.reel" : "legacy.action.cast";
        if (item instanceof ItemWritableBook) return "legacy.action.open";
        if (item instanceof ItemWrittenBook) return "legacy.action.read";
        if (stack.getItemUseAction() == EnumAction.DRINK) return "legacy.action.drink";
        if (stack.getItemUseAction() == EnumAction.EAT) return player.canEat(item instanceof ItemAppleGold || item instanceof ItemChorusFruit) ? "legacy.action.eat" : null;
        return null;
    }

    private static boolean hasArrow(EntityPlayer player) {
        if (player.getHeldItemOffhand().getItem() instanceof ItemArrow || player.getHeldItemMainhand().getItem() instanceof ItemArrow) return true;
        for (int i = 0; i < player.inventory.getSizeInventory(); i++) {
            if (player.inventory.getStackInSlot(i).getItem() instanceof ItemArrow) return true;
        }
        return false;
    }

    private static RayTraceResult rayTrace(EntityPlayer player, boolean liquids) {
        Vec3d eyes = player.getPositionEyes(1.0f);
        Vec3d end = eyes.add(player.getLookVec().scale(Minecraft.getMinecraft().playerController.getBlockReachDistance()));
        return player.world.rayTraceBlocks(eyes, end, liquids, !liquids, false);
    }
}
