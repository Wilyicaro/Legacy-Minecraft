package wily.legacy.mixin.mobcaps;

import net.minecraft.entity.EnumCreatureType;
import net.minecraft.world.WorldEntitySpawner;
import net.minecraft.world.WorldServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import wily.legacy.mobcaps.ConsoleMobCaps;
import wily.legacy.mobcaps.LegacyMobCaps;

@Mixin(WorldServer.class)
public abstract class WorldServerMixin {
    @Redirect(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/WorldEntitySpawner;findChunksForSpawning(Lnet/minecraft/world/WorldServer;ZZZ)I"))
    private int legacy$spawnAnimalsWithRoom(WorldEntitySpawner spawner, WorldServer world, boolean hostile, boolean peaceful, boolean animals) {
        boolean legacyAnimals = LegacyMobCaps.isEnabled(world) && world.provider.getDimension() == 0 && ConsoleMobCaps.canNaturalCategorySpawn(world, EnumCreatureType.CREATURE);
        return spawner.findChunksForSpawning(world, hostile, peaceful, animals || legacyAnimals);
    }
}
