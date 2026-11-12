package wily.legacy.mobcaps;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.entity.boss.EntityDragon;
import net.minecraft.entity.boss.EntityWither;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.entity.item.EntityEnderCrystal;
import net.minecraft.entity.item.EntityItemFrame;
import net.minecraft.entity.item.EntityPainting;
import net.minecraft.entity.monster.EntityEnderman;
import net.minecraft.entity.monster.EntityGhast;
import net.minecraft.entity.monster.EntityGuardian;
import net.minecraft.entity.monster.EntityIronGolem;
import net.minecraft.entity.monster.EntityPigZombie;
import net.minecraft.entity.monster.EntitySlime;
import net.minecraft.entity.monster.EntitySnowman;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.passive.EntityAmbientCreature;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityBat;
import net.minecraft.entity.passive.EntityChicken;
import net.minecraft.entity.passive.EntityMooshroom;
import net.minecraft.entity.passive.EntitySquid;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.passive.EntityWaterMob;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;

public final class ConsoleMobCaps {
    public static final String MAX_BOATS = "legacy.message.mobcap.max_boats";
    public static final String MAX_HANGING = "legacy.message.mobcap.max_hanging_entities";
    public static final String MAX_ARMOR_STANDS = "legacy.message.mobcap.max_armor_stands";
    public static final String MAX_END_CRYSTALS = "legacy.message.mobcap.max_end_crystals";
    private static final String MAX_GENERAL_ANIMALS_SPAWNED = "legacy.message.mobcap.max_general_animals_spawned";
    private static final String MAX_MOOSHROOMS_SPAWNED = "legacy.message.mobcap.max_mooshrooms_spawned";
    private static final String MAX_WOLVES_SPAWNED = "legacy.message.mobcap.max_wolves_spawned";
    private static final String MAX_CHICKENS_SPAWNED = "legacy.message.mobcap.max_chickens_spawned";
    private static final String MAX_FISH_AND_SQUID = "legacy.message.mobcap.max_fish_and_squid";
    private static final String MAX_BATS_SPAWNED = "legacy.message.mobcap.max_bats_spawned";
    private static final String MAX_ENEMIES_SPAWNED = "legacy.message.mobcap.max_enemies_spawned";
    private static final String MAX_VILLAGERS_SPAWNED = "legacy.message.mobcap.max_villagers_spawned";
    private static final String CANT_SPAWN_IN_PEACEFUL = "legacy.message.mobcap.cant_spawn_in_peaceful";
    private static final String MAX_GENERAL_ANIMALS_BRED = "legacy.message.mobcap.max_general_animals_bred";
    private static final String MAX_WOLVES_BRED = "legacy.message.mobcap.max_wolves_bred";
    private static final String MAX_CHICKENS_BRED = "legacy.message.mobcap.max_chickens_bred";
    private static final String MAX_MOOSHROOMS_BRED = "legacy.message.mobcap.max_mooshrooms_bred";

    private ConsoleMobCaps() {
    }

    static TrackedMobCap bucketFor(Class<? extends Entity> type) {
        if (EntityChicken.class.isAssignableFrom(type)) return TrackedMobCap.CHICKENS;
        if (EntityWolf.class.isAssignableFrom(type)) return TrackedMobCap.WOLVES;
        if (EntityMooshroom.class.isAssignableFrom(type)) return TrackedMobCap.MOOSHROOMS;
        if (EntitySquid.class.isAssignableFrom(type)) return TrackedMobCap.SQUIDS;
        if (EntitySlime.class.isAssignableFrom(type)) return TrackedMobCap.SLIMES;
        if (EntityGuardian.class.isAssignableFrom(type)) return TrackedMobCap.GUARDIANS;
        if (EntityBat.class.isAssignableFrom(type)) return TrackedMobCap.AMBIENT;
        if (EntityVillager.class.isAssignableFrom(type)) return TrackedMobCap.VILLAGERS;
        if (EntityArmorStand.class.isAssignableFrom(type)) return TrackedMobCap.ARMOR_STANDS;
        if (EntityPainting.class.isAssignableFrom(type) || EntityItemFrame.class.isAssignableFrom(type)) return TrackedMobCap.HANGING;
        if (EntitySnowman.class.isAssignableFrom(type)) return TrackedMobCap.SNOW_GOLEMS;
        if (EntityIronGolem.class.isAssignableFrom(type)) return TrackedMobCap.IRON_GOLEMS;
        if (EntityWither.class.isAssignableFrom(type)) return TrackedMobCap.WITHERS;
        if (EntityEnderCrystal.class.isAssignableFrom(type)) return TrackedMobCap.END_CRYSTALS;
        if (EntityDragon.class.isAssignableFrom(type)) return null;
        if (EntityBoat.class.isAssignableFrom(type)) return TrackedMobCap.BOATS;
        if (IMob.class.isAssignableFrom(type)) return TrackedMobCap.MONSTERS;
        if (EntityAmbientCreature.class.isAssignableFrom(type)) return TrackedMobCap.AMBIENT;
        if (EntityWaterMob.class.isAssignableFrom(type)) return TrackedMobCap.WATER_ANIMALS;
        if (EntityAnimal.class.isAssignableFrom(type) || EntityLiving.class.isAssignableFrom(type)) return TrackedMobCap.GENERAL_ANIMALS;
        return null;
    }

    static TrackedMobCap parentBucketFor(Class<? extends Entity> type) {
        if (EntityMooshroom.class.isAssignableFrom(type) || EntitySnowman.class.isAssignableFrom(type)) return TrackedMobCap.GENERAL_ANIMALS;
        if (EntitySquid.class.isAssignableFrom(type)) return TrackedMobCap.WATER_ANIMALS;
        if (EntityWither.class.isAssignableFrom(type)) return TrackedMobCap.MONSTERS;
        return null;
    }

    public static boolean canNaturalCategorySpawn(World world, EnumCreatureType category) {
        if (!LegacyMobCaps.isEnabled(world)) return true;
        WorldMobCapTracker tracker = LegacyMobCaps.tracker(world);
        switch (category) {
            case MONSTER:
                return hasNaturalRoom(tracker, TrackedMobCap.MONSTERS) || hasNaturalRoom(tracker, TrackedMobCap.SLIMES) || hasNaturalRoom(tracker, TrackedMobCap.GUARDIANS);
            case AMBIENT:
                return hasNaturalRoom(tracker, TrackedMobCap.AMBIENT);
            case WATER_CREATURE:
                return hasNaturalRoom(tracker, TrackedMobCap.WATER_ANIMALS) || hasNaturalRoom(tracker, TrackedMobCap.SQUIDS);
            case CREATURE:
                return hasNaturalRoom(tracker, TrackedMobCap.GENERAL_ANIMALS) || hasNaturalRoom(tracker, TrackedMobCap.CHICKENS) || hasNaturalRoom(tracker, TrackedMobCap.WOLVES) || hasNaturalRoom(tracker, TrackedMobCap.MOOSHROOMS);
            default:
                return true;
        }
    }

    public static boolean canNaturalMobSpawn(World world, Entity entity) {
        if (!LegacyMobCaps.isEnabled(world)) return true;
        int dimension = world.provider.getDimension();
        if (!(entity instanceof IMob) && dimension != 0) return false;
        Class<? extends Entity> type = entity.getClass();
        TrackedMobCap bucket = bucketFor(type);
        if (bucket == null) return true;
        WorldMobCapTracker tracker = LegacyMobCaps.tracker(world);
        if (!hasNaturalRoom(tracker, bucket)) return false;
        if (entity instanceof EntityGhast) return tracker.count(type) < 4;
        if (entity instanceof EntityPigZombie) return tracker.count(type) < 40;
        if (entity instanceof EntityEnderman && dimension == 1) {
            int endermanCap = TrackedMobCap.MONSTERS.naturalLimit();
            if (world.getDifficulty() == EnumDifficulty.NORMAL) endermanCap -= TrackedMobCap.MONSTERS.naturalLimit() / 4;
            else if (world.getDifficulty() == EnumDifficulty.EASY || world.getDifficulty() == EnumDifficulty.PEACEFUL) endermanCap -= TrackedMobCap.MONSTERS.naturalLimit() / 2;
            return tracker.count(type) < endermanCap;
        }
        switch (bucket) {
            case MONSTERS:
            case GENERAL_ANIMALS:
            case AMBIENT:
            case WATER_ANIMALS:
            case SLIMES:
            case GUARDIANS:
                return tracker.count(type) < bucket.naturalLimit() / 2;
            default:
                return true;
        }
    }

    public static String spawnEggFailure(World world, Class<? extends Entity> type) {
        if (type == null) return null;
        if (IMob.class.isAssignableFrom(type) && world.getDifficulty() == EnumDifficulty.PEACEFUL) return CANT_SPAWN_IN_PEACEFUL;
        if (!LegacyMobCaps.isEnabled(world)) return null;
        TrackedMobCap bucket = bucketFor(type);
        if (bucket == null || LegacyMobCaps.tracker(world).count(bucket) < bucket.manualLimit()) return null;
        switch (bucket) {
            case CHICKENS:
                return MAX_CHICKENS_SPAWNED;
            case WOLVES:
                return MAX_WOLVES_SPAWNED;
            case MOOSHROOMS:
                return MAX_MOOSHROOMS_SPAWNED;
            case WATER_ANIMALS:
            case SQUIDS:
                return MAX_FISH_AND_SQUID;
            case AMBIENT:
                return MAX_BATS_SPAWNED;
            case VILLAGERS:
                return MAX_VILLAGERS_SPAWNED;
            case MONSTERS:
            case SLIMES:
            case GUARDIANS:
                return MAX_ENEMIES_SPAWNED;
            case GENERAL_ANIMALS:
                return MAX_GENERAL_ANIMALS_SPAWNED;
            default:
                return null;
        }
    }

    public static String breedingFailure(World world, Class<? extends Entity> type) {
        if (!LegacyMobCaps.isEnabled(world)) return null;
        TrackedMobCap bucket = bucketFor(type);
        if (bucket == null || LegacyMobCaps.tracker(world).count(bucket) < bucket.breedingLimit()) return null;
        switch (bucket) {
            case CHICKENS:
                return MAX_CHICKENS_BRED;
            case WOLVES:
                return MAX_WOLVES_BRED;
            case MOOSHROOMS:
                return MAX_MOOSHROOMS_BRED;
            case GENERAL_ANIMALS:
                return MAX_GENERAL_ANIMALS_BRED;
            default:
                return null;
        }
    }

    public static boolean canPlace(World world, Class<? extends Entity> type) {
        if (!LegacyMobCaps.isEnabled(world)) return true;
        TrackedMobCap bucket = bucketFor(type);
        return bucket == null || LegacyMobCaps.tracker(world).count(bucket) < bucket.manualLimit();
    }

    public static boolean canHatchChicken(World world) {
        return !LegacyMobCaps.isEnabled(world) || LegacyMobCaps.tracker(world).count(TrackedMobCap.CHICKENS) < TrackedMobCap.CHICKENS.breedingLimit();
    }

    public static void sendFailure(EntityPlayer player, String translationKey) {
        player.sendMessage(new TextComponentTranslation(translationKey));
        if (!(player instanceof EntityPlayerMP)) return;
        EntityPlayerMP serverPlayer = (EntityPlayerMP) player;
        serverPlayer.sendContainerToPlayer(serverPlayer.inventoryContainer);
        if (serverPlayer.openContainer != serverPlayer.inventoryContainer) serverPlayer.sendContainerToPlayer(serverPlayer.openContainer);
    }

    private static boolean hasNaturalRoom(WorldMobCapTracker tracker, TrackedMobCap bucket) {
        return tracker.count(bucket) < bucket.naturalLimit();
    }
}
