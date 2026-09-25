package wily.legacy.client;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Util;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.block.entity.BlockEntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.phys.Vec3;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;

public final class LegacyRenderDistance {
    private static final int BLOCK_ENTITY_CAP = 62;
    private static final Map<EntityType<?>, Integer> ENTITY_CAPS = Util.make(new IdentityHashMap<EntityType<?>, Integer>(), caps -> {
        put(caps, 23, EntityTypes.SILVERFISH, EntityTypes.ENDERMITE);
        put(caps, 25, EntityTypes.TROPICAL_FISH);
        put(caps, 27, EntityTypes.RABBIT);
        put(caps, 30, EntityTypes.COD, EntityTypes.SALMON);
        put(caps, 32, EntityTypes.CHICKEN);
        put(caps, 33, EntityTypes.CAT);
        put(caps, 40, EntityTypes.CAVE_SPIDER, EntityTypes.BAT);
        put(caps, 41, EntityTypes.PARROT, EntityTypes.WOLF);
        put(caps, 42, EntityTypes.OCELOT);
        put(caps, 49, EntityTypes.PHANTOM);
        put(caps, 51, EntityTypes.SQUID, EntityTypes.PUFFERFISH, EntityTypes.DOLPHIN);
        put(caps, 55, EntityTypes.GUARDIAN, EntityTypes.MINECART, EntityTypes.CHEST_MINECART, EntityTypes.FURNACE_MINECART, EntityTypes.HOPPER_MINECART, EntityTypes.TNT_MINECART, EntityTypes.SPAWNER_MINECART, EntityTypes.COMMAND_BLOCK_MINECART);
        put(caps, 57, EntityTypes.PIG);
        put(caps, 59, EntityTypes.TURTLE);
        put(caps, 61, EntityTypes.CREEPER);
        put(caps, 64, EntityTypes.BLAZE, EntityTypes.SHULKER, EntityTypes.VILLAGER, EntityTypes.WANDERING_TRADER);
        put(caps, 66, EntityTypes.ZOMBIE, EntityTypes.SHEEP);
        put(caps, 67, EntityTypes.ZOMBIE_VILLAGER, EntityTypes.HUSK, EntityTypes.DROWNED, EntityTypes.WITCH, EntityTypes.ZOMBIFIED_PIGLIN, EntityTypes.EVOKER, EntityTypes.VINDICATOR, EntityTypes.PILLAGER);
        put(caps, 68, EntityTypes.SKELETON, EntityTypes.STRAY, EntityTypes.COW);
        put(caps, 69, EntityTypes.SNOW_GOLEM);
        put(caps, 79, EntityTypes.WITHER_SKELETON, EntityTypes.SPIDER, EntityTypes.IRON_GOLEM);
        put(caps, 80, EntityTypes.GHAST, EntityTypes.ENDERMAN, EntityTypes.RAVAGER, EntityTypes.ELDER_GUARDIAN, EntityTypes.POLAR_BEAR, EntityTypes.PANDA, EntityTypes.HORSE, EntityTypes.DONKEY, EntityTypes.MULE, EntityTypes.SKELETON_HORSE, EntityTypes.ZOMBIE_HORSE, EntityTypes.LLAMA, EntityTypes.TRADER_LLAMA, EntityTypes.WITHER);
        put(caps, 159, EntityTypes.ITEM_FRAME, EntityTypes.GLOW_ITEM_FRAME, EntityTypes.PAINTING);
    });
    private static final Set<BlockEntityType<?>> BLOCK_ENTITIES = Set.of(BlockEntityTypes.CHEST, BlockEntityTypes.TRAPPED_CHEST, BlockEntityTypes.ENDER_CHEST, BlockEntityTypes.BANNER, BlockEntityTypes.SIGN, BlockEntityTypes.HANGING_SIGN);

    private LegacyRenderDistance() {
    }

    public static void initDefault() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft == null || minecraft.options == null || minecraft.options.entityDistanceScaling().get() >= 0.5) return;
        minecraft.options.entityDistanceScaling().set(1.0);
        LegacyOptions.legacyEntityDistance.set(true);
        minecraft.options.save();
        LegacyOptions.CLIENT_STORAGE.save();
    }

    public static boolean shouldRender(Entity entity, double x, double y, double z) {
        if (!usingLegacyEntityDistance()) return true;
        int cap = cap(entity);
        return cap == 0 || entity.distanceToSqr(x, y, z) <= (double) cap * cap;
    }

    public static boolean shouldRender(BlockEntity blockEntity, Vec3 cameraPos) {
        if (!usingLegacyEntityDistance()) return true;
        if (cameraPos == null) return true;
        return !BLOCK_ENTITIES.contains(blockEntity.getType()) || Vec3.atCenterOf(blockEntity.getBlockPos()).distanceToSqr(cameraPos) <= (double) BLOCK_ENTITY_CAP * BLOCK_ENTITY_CAP;
    }

    public static boolean usingLegacyEntityDistance() {
        return LegacyOptions.legacyEntityDistance.get();
    }

    private static int cap(Entity entity) {
        Integer cap = ENTITY_CAPS.get(entity.getType());
        if (cap == null) return 0;
        if (entity instanceof LivingEntity living && living.isBaby() && !isFish(entity.getType())) return cap / 2;
        return cap;
    }

    @SafeVarargs
    private static <T> void put(Map<T, Integer> caps, int cap, T... types) {
        for (T type : types) caps.put(type, cap);
    }

    private static boolean isFish(EntityType<?> type) {
        return type == EntityTypes.COD || type == EntityTypes.SALMON || type == EntityTypes.PUFFERFISH || type == EntityTypes.TROPICAL_FISH;
    }
}
