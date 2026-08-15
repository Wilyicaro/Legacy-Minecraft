package wily.legacy.mobcaps;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
//? if >=26.2 {
import net.minecraft.world.entity.EntityTypes;
//?}
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.level.Level;

public final class ConsoleMobCaps {
    private static final String MAX_GENERAL_ANIMALS_SPAWNED = "legacy.message.mobcap.max_general_animals_spawned";
    private static final String MAX_MOOSHROOMS_SPAWNED = "legacy.message.mobcap.max_mooshrooms_spawned";
    private static final String MAX_WOLVES_SPAWNED = "legacy.message.mobcap.max_wolves_spawned";
    private static final String MAX_CHICKENS_SPAWNED = "legacy.message.mobcap.max_chickens_spawned";
    private static final String MAX_SQUID_SPAWNED = "legacy.message.mobcap.max_squid_spawned";
    private static final String MAX_BATS_SPAWNED = "legacy.message.mobcap.max_bats_spawned";
    private static final String MAX_ENEMIES_SPAWNED = "legacy.message.mobcap.max_enemies_spawned";
    private static final String MAX_VILLAGERS_SPAWNED = "legacy.message.mobcap.max_villagers_spawned";
    private static final String MAX_HANGING = "legacy.message.mobcap.max_hanging_entities";
    private static final String MAX_ARMOR_STANDS = "legacy.message.mobcap.max_armor_stands";
    private static final String CANT_SPAWN_IN_PEACEFUL = "legacy.message.mobcap.cant_spawn_in_peaceful";
    private static final String MAX_GENERAL_ANIMALS_BRED = "legacy.message.mobcap.max_general_animals_bred";
    private static final String MAX_WOLVES_BRED = "legacy.message.mobcap.max_wolves_bred";
    private static final String MAX_CHICKENS_BRED = "legacy.message.mobcap.max_chickens_bred";
    private static final String MAX_MOOSHROOMS_BRED = "legacy.message.mobcap.max_mooshrooms_bred";
    private static final String MAX_BOATS = "legacy.message.mobcap.max_boats";

    private ConsoleMobCaps() {
    }

    static TrackedMobCap bucketForType(EntityType<?> type) {
        if (type == /*? if <26.2 {*//*EntityType*//*?} else {*/EntityTypes/*?}*/.CHICKEN) {
            return TrackedMobCap.CHICKENS;
        }
        if (type == /*? if <26.2 {*//*EntityType*//*?} else {*/EntityTypes/*?}*/.WOLF) {
            return TrackedMobCap.WOLVES;
        }
        if (type == /*? if <26.2 {*//*EntityType*//*?} else {*/EntityTypes/*?}*/.MOOSHROOM) {
            return TrackedMobCap.MOOSHROOMS;
        }
        if (isAquaticCapType(type)) {
            return TrackedMobCap.SQUIDS;
        }
        if (type == /*? if <26.2 {*//*EntityType*//*?} else {*/EntityTypes/*?}*/.BAT) {
            return TrackedMobCap.AMBIENT;
        }
        if (type == /*? if <26.2 {*//*EntityType*//*?} else {*/EntityTypes/*?}*/.VILLAGER) {
            return TrackedMobCap.VILLAGERS;
        }
        if (type == /*? if <26.2 {*//*EntityType*//*?} else {*/EntityTypes/*?}*/.PHANTOM) {
            return TrackedMobCap.PHANTOMS;
        }
        if (type == /*? if <26.2 {*//*EntityType*//*?} else {*/EntityTypes/*?}*/.ARMOR_STAND) {
            return TrackedMobCap.ARMOR_STANDS;
        }
        if (type == /*? if <26.2 {*//*EntityType*//*?} else {*/EntityTypes/*?}*/.PAINTING || type == /*? if <26.2 {*//*EntityType*//*?} else {*/EntityTypes/*?}*/.ITEM_FRAME || type == /*? if <26.2 {*//*EntityType*//*?} else {*/EntityTypes/*?}*/.GLOW_ITEM_FRAME) {
            return TrackedMobCap.HANGING;
        }
        if (type == /*? if <26.2 {*//*EntityType*//*?} else {*/EntityTypes/*?}*/.SNOW_GOLEM) {
            return TrackedMobCap.SNOW_GOLEMS;
        }
        if (type == /*? if <26.2 {*//*EntityType*//*?} else {*/EntityTypes/*?}*/.IRON_GOLEM) {
            return TrackedMobCap.IRON_GOLEMS;
        }
        if (type == /*? if <26.2 {*//*EntityType*//*?} else {*/EntityTypes/*?}*/.WITHER || type == /*? if <26.2 {*//*EntityType*//*?} else {*/EntityTypes/*?}*/.ENDER_DRAGON) {
            return TrackedMobCap.BOSSES;
        }

        Class<? extends Entity> baseClass = type.getBaseClass();
        if (AbstractBoat.class.isAssignableFrom(baseClass)) {
            return TrackedMobCap.BOATS;
        }
        if (isHostile(type)) {
            return TrackedMobCap.MONSTERS;
        }

        TrackedMobCap categoryBucket = genericBucketForCategory(type.getCategory());
        if (categoryBucket != null) {
            return categoryBucket;
        }
        if (Mob.class.isAssignableFrom(baseClass)) {
            return TrackedMobCap.GENERAL_ANIMALS;
        }
        return null;
    }

    static TrackedMobCap bucketForEntity(Entity entity) {
        if (entity instanceof AbstractBoat) {
            return TrackedMobCap.BOATS;
        }
        if (entity instanceof HangingEntity) {
            return TrackedMobCap.HANGING;
        }
        if (entity instanceof ArmorStand) {
            return TrackedMobCap.ARMOR_STANDS;
        }
        return bucketForType(entity.getType());
    }

    public static boolean canNaturalCategorySpawn(ServerLevel level, MobCategory category) {
        if (!LegacyMobCaps.isEnabled(level)) {
            return true;
        }

        WorldMobCapTracker tracker = LegacyMobCaps.tracker(level);
        TrackedMobCap bucket = genericBucketForCategory(category);
        if (bucket == null) {
            return true;
        }

        return switch (bucket) {
            case MONSTERS -> tracker.count(TrackedMobCap.MONSTERS) < TrackedMobCap.MONSTERS.naturalLimit();
            case AMBIENT -> tracker.count(TrackedMobCap.AMBIENT) < TrackedMobCap.AMBIENT.naturalLimit();
            case SQUIDS -> tracker.count(TrackedMobCap.SQUIDS) < TrackedMobCap.SQUIDS.naturalLimit();
            case GENERAL_ANIMALS -> tracker.count(TrackedMobCap.GENERAL_ANIMALS) < TrackedMobCap.GENERAL_ANIMALS.naturalLimit();
            default -> true;
        };
    }

    public static boolean canNaturalMobSpawn(ServerLevel level, MobCategory category, EntityType<?> type) {
        if (!LegacyMobCaps.isEnabled(level)) {
            return true;
        }

        WorldMobCapTracker tracker = LegacyMobCaps.tracker(level);
        TrackedMobCap bucket = bucketForType(type);

        if (category.isFriendly() && !Level.OVERWORLD.equals(level.dimension())) {
            return false;
        }
        if (bucket == TrackedMobCap.MONSTERS && tracker.count(TrackedMobCap.MONSTERS) >= TrackedMobCap.MONSTERS.naturalLimit()) {
            return false;
        }
        if (bucket == TrackedMobCap.AMBIENT && tracker.count(TrackedMobCap.AMBIENT) >= TrackedMobCap.AMBIENT.naturalLimit()) {
            return false;
        }
        if (bucket == TrackedMobCap.SQUIDS && tracker.count(TrackedMobCap.SQUIDS) >= TrackedMobCap.SQUIDS.naturalLimit()) {
            return false;
        }
        if (bucket == TrackedMobCap.GENERAL_ANIMALS && tracker.count(TrackedMobCap.GENERAL_ANIMALS) >= TrackedMobCap.GENERAL_ANIMALS.naturalLimit()) {
            return false;
        }
        if (type == /*? if <26.2 {*//*EntityType*//*?} else {*/EntityTypes/*?}*/.CHICKEN) {
            return tracker.count(TrackedMobCap.CHICKENS) < TrackedMobCap.CHICKENS.naturalLimit();
        }
        if (type == /*? if <26.2 {*//*EntityType*//*?} else {*/EntityTypes/*?}*/.WOLF) {
            return tracker.count(TrackedMobCap.WOLVES) < TrackedMobCap.WOLVES.naturalLimit();
        }
        if (type == /*? if <26.2 {*//*EntityType*//*?} else {*/EntityTypes/*?}*/.MOOSHROOM) {
            return tracker.count(TrackedMobCap.MOOSHROOMS) < TrackedMobCap.MOOSHROOMS.naturalLimit();
        }
        if (isAquaticCapType(type)) {
            return tracker.count(TrackedMobCap.SQUIDS) < TrackedMobCap.SQUIDS.naturalLimit();
        }
        if (type == /*? if <26.2 {*//*EntityType*//*?} else {*/EntityTypes/*?}*/.GHAST) {
            return tracker.count(type) < 4;
        }
        if (bucket == TrackedMobCap.PHANTOMS) {
            return tracker.count(bucket) < bucket.naturalLimit();
        }
        if (type == /*? if <26.2 {*//*EntityType*//*?} else {*/EntityTypes/*?}*/.ENDERMAN && Level.END.equals(level.dimension())) {
            int endermanCap = TrackedMobCap.MONSTERS.naturalLimit();
            if (level.getDifficulty() == Difficulty.NORMAL) {
                endermanCap -= TrackedMobCap.MONSTERS.naturalLimit() / 4;
            } else if (level.getDifficulty() == Difficulty.EASY || level.getDifficulty() == Difficulty.PEACEFUL) {
                endermanCap -= TrackedMobCap.MONSTERS.naturalLimit() / 2;
            }
            return tracker.count(type) < endermanCap;
        }
        if (bucket == TrackedMobCap.MONSTERS) {
            return tracker.count(type) < (TrackedMobCap.MONSTERS.naturalLimit() / 2);
        }
        if (bucket == TrackedMobCap.GENERAL_ANIMALS) {
            return tracker.count(type) < (TrackedMobCap.GENERAL_ANIMALS.naturalLimit() / 2);
        }
        return true;
    }

    public static String spawnEggFailure(ServerLevel level, EntityType<?> type) {
        if (isHostile(type) && level.getDifficulty() == Difficulty.PEACEFUL) {
            return CANT_SPAWN_IN_PEACEFUL;
        }
        if (!LegacyMobCaps.isEnabled(level)) {
            return null;
        }

        WorldMobCapTracker tracker = LegacyMobCaps.tracker(level);
        TrackedMobCap bucket = bucketForType(type);

        if (bucket == TrackedMobCap.CHICKENS && tracker.count(TrackedMobCap.CHICKENS) >= TrackedMobCap.CHICKENS.manualLimit()) {
            return MAX_CHICKENS_SPAWNED;
        }
        if (bucket == TrackedMobCap.WOLVES && tracker.count(TrackedMobCap.WOLVES) >= TrackedMobCap.WOLVES.manualLimit()) {
            return MAX_WOLVES_SPAWNED;
        }
        if (bucket == TrackedMobCap.MOOSHROOMS && tracker.count(TrackedMobCap.MOOSHROOMS) >= TrackedMobCap.MOOSHROOMS.manualLimit()) {
            return MAX_MOOSHROOMS_SPAWNED;
        }
        if (bucket == TrackedMobCap.SQUIDS && tracker.count(TrackedMobCap.SQUIDS) >= TrackedMobCap.SQUIDS.manualLimit()) {
            return MAX_SQUID_SPAWNED;
        }
        if (bucket == TrackedMobCap.AMBIENT && tracker.count(TrackedMobCap.AMBIENT) >= TrackedMobCap.AMBIENT.manualLimit()) {
            return MAX_BATS_SPAWNED;
        }
        if (bucket == TrackedMobCap.VILLAGERS && tracker.count(TrackedMobCap.VILLAGERS) >= TrackedMobCap.VILLAGERS.manualLimit()) {
            return MAX_VILLAGERS_SPAWNED;
        }
        if (bucket == TrackedMobCap.PHANTOMS && tracker.count(bucket) >= bucket.manualLimit()) {
            return MAX_ENEMIES_SPAWNED;
        }
        if (bucket == TrackedMobCap.MONSTERS && tracker.count(TrackedMobCap.MONSTERS) >= TrackedMobCap.MONSTERS.manualLimit()) {
            return MAX_ENEMIES_SPAWNED;
        }
        if (bucket == TrackedMobCap.GENERAL_ANIMALS && tracker.count(TrackedMobCap.GENERAL_ANIMALS) >= TrackedMobCap.GENERAL_ANIMALS.manualLimit()) {
            return MAX_GENERAL_ANIMALS_SPAWNED;
        }
        return null;
    }

    public static String breedingFailure(ServerLevel level, EntityType<?> type) {
        if (!LegacyMobCaps.isEnabled(level)) {
            return null;
        }

        WorldMobCapTracker tracker = LegacyMobCaps.tracker(level);
        TrackedMobCap bucket = bucketForType(type);

        if (bucket == TrackedMobCap.CHICKENS && tracker.count(TrackedMobCap.CHICKENS) >= TrackedMobCap.CHICKENS.breedingLimit()) {
            return MAX_CHICKENS_BRED;
        }
        if (bucket == TrackedMobCap.WOLVES && tracker.count(TrackedMobCap.WOLVES) >= TrackedMobCap.WOLVES.breedingLimit()) {
            return MAX_WOLVES_BRED;
        }
        if (bucket == TrackedMobCap.MOOSHROOMS && tracker.count(TrackedMobCap.MOOSHROOMS) >= TrackedMobCap.MOOSHROOMS.breedingLimit()) {
            return MAX_MOOSHROOMS_BRED;
        }
        if (bucket == TrackedMobCap.GENERAL_ANIMALS && tracker.count(TrackedMobCap.GENERAL_ANIMALS) >= TrackedMobCap.GENERAL_ANIMALS.breedingLimit()) {
            return MAX_GENERAL_ANIMALS_BRED;
        }
        return null;
    }

    public static boolean canVillagerBreed(ServerLevel level) {
        return !LegacyMobCaps.isEnabled(level) || LegacyMobCaps.tracker(level).count(TrackedMobCap.VILLAGERS) < TrackedMobCap.VILLAGERS.breedingLimit();
    }

    public static boolean canPlaceBoat(ServerLevel level) {
        return !LegacyMobCaps.isEnabled(level) || LegacyMobCaps.tracker(level).count(TrackedMobCap.BOATS) < TrackedMobCap.BOATS.manualLimit();
    }

    public static boolean canPlaceHanging(ServerLevel level) {
        return !LegacyMobCaps.isEnabled(level) || LegacyMobCaps.tracker(level).count(TrackedMobCap.HANGING) < TrackedMobCap.HANGING.manualLimit();
    }

    public static boolean canPlaceArmorStand(ServerLevel level) {
        return !LegacyMobCaps.isEnabled(level) || LegacyMobCaps.tracker(level).count(TrackedMobCap.ARMOR_STANDS) < TrackedMobCap.ARMOR_STANDS.manualLimit();
    }

    public static boolean canTriggerSummon(ServerLevel level, EntityType<?> type) {
        if (!LegacyMobCaps.isEnabled(level)) {
            return true;
        }

        WorldMobCapTracker tracker = LegacyMobCaps.tracker(level);
        if (type == /*? if <26.2 {*//*EntityType*//*?} else {*/EntityTypes/*?}*/.SNOW_GOLEM) {
            return tracker.count(TrackedMobCap.SNOW_GOLEMS) < TrackedMobCap.SNOW_GOLEMS.manualLimit();
        }
        if (type == /*? if <26.2 {*//*EntityType*//*?} else {*/EntityTypes/*?}*/.IRON_GOLEM) {
            return tracker.count(TrackedMobCap.IRON_GOLEMS) < TrackedMobCap.IRON_GOLEMS.manualLimit();
        }
        if (type == /*? if <26.2 {*//*EntityType*//*?} else {*/EntityTypes/*?}*/.WITHER) {
            return tracker.count(TrackedMobCap.BOSSES) < TrackedMobCap.BOSSES.manualLimit();
        }
        return true;
    }

    public static boolean canHatchChicken(ServerLevel level) {
        return !LegacyMobCaps.isEnabled(level) || LegacyMobCaps.tracker(level).count(TrackedMobCap.CHICKENS) < TrackedMobCap.CHICKENS.breedingLimit();
    }

    public static void sendFailure(Player player, String translationKey) {
        player.sendSystemMessage(Component.translatable(translationKey));
        syncInventory(player);
    }

    public static void syncInventory(Player player) {
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.inventoryMenu.sendAllDataToRemote();
            if (serverPlayer.containerMenu != serverPlayer.inventoryMenu) {
                serverPlayer.containerMenu.sendAllDataToRemote();
            }
        }
    }

    public static String maxBoatsMessage() {
        return MAX_BOATS;
    }

    public static String maxHangingMessage() {
        return MAX_HANGING;
    }

    public static String maxArmorStandsMessage() {
        return MAX_ARMOR_STANDS;
    }

    public static String peacefulSpawnMessage() {
        return CANT_SPAWN_IN_PEACEFUL;
    }

    private static boolean isHostile(EntityType<?> type) {
        return Enemy.class.isAssignableFrom(type.getBaseClass()) || type.getCategory() == MobCategory.MONSTER;
    }

    private static TrackedMobCap genericBucketForCategory(MobCategory category) {
        return switch (category) {
            case MONSTER -> TrackedMobCap.MONSTERS;
            case AMBIENT -> TrackedMobCap.AMBIENT;
            case WATER_CREATURE, WATER_AMBIENT, UNDERGROUND_WATER_CREATURE, AXOLOTLS -> TrackedMobCap.SQUIDS;
            case CREATURE -> TrackedMobCap.GENERAL_ANIMALS;
            default -> null;
        };
    }

    private static boolean isAquaticCapType(EntityType<?> type) {
        return type == /*? if <26.2 {*//*EntityType*//*?} else {*/EntityTypes/*?}*/.SQUID
            || type == /*? if <26.2 {*//*EntityType*//*?} else {*/EntityTypes/*?}*/.GLOW_SQUID
            || type == /*? if <26.2 {*//*EntityType*//*?} else {*/EntityTypes/*?}*/.COD
            || type == /*? if <26.2 {*//*EntityType*//*?} else {*/EntityTypes/*?}*/.SALMON
            || type == /*? if <26.2 {*//*EntityType*//*?} else {*/EntityTypes/*?}*/.PUFFERFISH
            || type == /*? if <26.2 {*//*EntityType*//*?} else {*/EntityTypes/*?}*/.TROPICAL_FISH
            || type == /*? if <26.2 {*//*EntityType*//*?} else {*/EntityTypes/*?}*/.DOLPHIN
            || type == /*? if <26.2 {*//*EntityType*//*?} else {*/EntityTypes/*?}*/.AXOLOTL
            || type == /*? if <26.2 {*//*EntityType*//*?} else {*/EntityTypes/*?}*/.TADPOLE;
    }

}
