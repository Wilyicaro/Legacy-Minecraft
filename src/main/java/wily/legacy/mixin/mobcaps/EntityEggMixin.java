package wily.legacy.mixin.mobcaps;

import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.EntityEgg;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import wily.legacy.mobcaps.ConsoleMobCaps;

@Mixin(EntityEgg.class)
public abstract class EntityEggMixin {
    @Redirect(method = "onImpact", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/World;spawnEntity(Lnet/minecraft/entity/Entity;)Z"))
    private boolean legacy$capChickenHatching(World world, Entity entity) {
        return ConsoleMobCaps.canHatchChicken(world) && world.spawnEntity(entity);
    }
}
