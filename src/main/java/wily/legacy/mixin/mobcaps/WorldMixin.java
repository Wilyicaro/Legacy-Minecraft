package wily.legacy.mixin.mobcaps;

import net.minecraft.entity.Entity;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wily.legacy.mobcaps.LegacyMobCaps;

@Mixin(World.class)
public abstract class WorldMixin {
    @Inject(method = "onEntityAdded", at = @At("HEAD"))
    private void legacy$trackAdded(Entity entity, CallbackInfo ci) {
        World world = (World) (Object) this;
        if (!world.isRemote) LegacyMobCaps.handleEntityAdded(world, entity);
    }

    @Inject(method = "onEntityRemoved", at = @At("HEAD"))
    private void legacy$trackRemoved(Entity entity, CallbackInfo ci) {
        World world = (World) (Object) this;
        if (!world.isRemote) LegacyMobCaps.handleEntityRemoved(world, entity);
    }
}
