package wily.legacy.mixin.mobcaps;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.world.World;
import net.minecraft.world.WorldEntitySpawner;
import net.minecraft.world.WorldServer;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.fml.common.eventhandler.Event;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import wily.legacy.mobcaps.ConsoleMobCaps;
import wily.legacy.mobcaps.LegacyMobCaps;

@Mixin(WorldEntitySpawner.class)
public abstract class WorldEntitySpawnerMixin {
    @Redirect(method = "findChunksForSpawning", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/WorldServer;countEntities(Lnet/minecraft/entity/EnumCreatureType;Z)I", remap = false))
    private int legacy$capCategory(WorldServer world, EnumCreatureType type, boolean forSpawnCount) {
        int count = world.countEntities(type, forSpawnCount);
        if (!LegacyMobCaps.isEnabled(world)) return count;
        if (!ConsoleMobCaps.canNaturalCategorySpawn(world, type)) return Integer.MAX_VALUE;
        return type == EnumCreatureType.CREATURE && world.provider.getDimension() == 0 ? 0 : count;
    }

    @Redirect(method = "findChunksForSpawning", at = @At(value = "INVOKE", target = "Lnet/minecraftforge/event/ForgeEventFactory;canEntitySpawn(Lnet/minecraft/entity/EntityLiving;Lnet/minecraft/world/World;FFFZ)Lnet/minecraftforge/fml/common/eventhandler/Event$Result;", remap = false))
    private Event.Result legacy$capMob(EntityLiving entity, World world, float x, float y, float z, boolean isSpawner) {
        if (!ConsoleMobCaps.canNaturalMobSpawn(world, entity)) return Event.Result.DENY;
        return ForgeEventFactory.canEntitySpawn(entity, world, x, y, z, isSpawner);
    }
}
