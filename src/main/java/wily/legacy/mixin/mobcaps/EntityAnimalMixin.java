package wily.legacy.mixin.mobcaps;

import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.passive.AbstractHorse;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import wily.legacy.mobcaps.ConsoleMobCaps;
import wily.legacy.mobcaps.LegacyMobCaps;

@Mixin(EntityAnimal.class)
public abstract class EntityAnimalMixin extends EntityAgeable {
    @Unique
    private static final int LEGACY_MAX_WANDER_DISTANCE = 20;
    @Unique
    private static final int LEGACY_DESPAWN_CHECK_INTERVAL = 20;
    @Unique
    private BlockPos legacy$protectedPos;
    @Unique
    private boolean legacy$despawnable;

    protected EntityAnimalMixin(World world) {
        super(world);
    }

    @Shadow
    public abstract boolean isBreedingItem(ItemStack stack);

    @Inject(method = "processInteract", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/passive/EntityAnimal;consumeItemFromStack(Lnet/minecraft/entity/player/EntityPlayer;Lnet/minecraft/item/ItemStack;)V", ordinal = 0), cancellable = true)
    private void legacy$capBreeding(EntityPlayer player, EnumHand hand, CallbackInfoReturnable<Boolean> cir) {
        if (world.isRemote) return;
        String failure = ConsoleMobCaps.breedingFailure(world, getClass());
        if (failure == null) return;
        ConsoleMobCaps.sendFailure(player, failure);
        cir.setReturnValue(true);
    }

    @Inject(method = "setInLove", at = @At("HEAD"), cancellable = true)
    private void legacy$capLoveMode(EntityPlayer player, CallbackInfo ci) {
        if (world.isRemote) return;
        String failure = ConsoleMobCaps.breedingFailure(world, getClass());
        if (failure == null) return;
        if (player != null) ConsoleMobCaps.sendFailure(player, failure);
        ci.cancel();
    }

    @Inject(method = "processInteract", at = @At("RETURN"))
    private void legacy$protectOnInteract(EntityPlayer player, EnumHand hand, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ()) legacy$setDespawnProtected();
    }

    @Inject(method = "onLivingUpdate", at = @At("TAIL"))
    private void legacy$updateDespawnProtection(CallbackInfo ci) {
        if (world.isRemote) return;
        if (legacy$protectedPos != null && (ticksExisted + getEntityId()) % LEGACY_DESPAWN_CHECK_INTERVAL != 0) return;
        if (!LegacyMobCaps.isEnabled(world)) return;
        if (legacy$protectedPos == null || isNoDespawnRequired() || getLeashed() || isRiding() || isBeingRidden() || legacy$isOwned()) {
            legacy$setDespawnProtected();
            return;
        }
        EntityPlayer player = world.getClosestPlayerToEntity(this, 10.0D);
        if (player != null && (isBreedingItem(player.getHeldItemMainhand()) || isBreedingItem(player.getHeldItemOffhand()))) legacy$setDespawnProtected();
        if (legacy$despawnable) return;
        BlockPos pos = getPosition();
        if (Math.abs(pos.getX() - legacy$protectedPos.getX()) > LEGACY_MAX_WANDER_DISTANCE || Math.abs(pos.getZ() - legacy$protectedPos.getZ()) > LEGACY_MAX_WANDER_DISTANCE) legacy$despawnable = true;
    }

    @Inject(method = "canDespawn", at = @At("HEAD"), cancellable = true)
    private void legacy$despawnWanderers(CallbackInfoReturnable<Boolean> cir) {
        if (!world.isRemote && legacy$despawnable && !legacy$isOwned() && LegacyMobCaps.isEnabled(world)) cir.setReturnValue(true);
    }

    @Unique
    private void legacy$setDespawnProtected() {
        if (world.isRemote) return;
        legacy$protectedPos = getPosition();
        legacy$despawnable = false;
    }

    @Unique
    private boolean legacy$isOwned() {
        Object self = this;
        if (self instanceof EntityTameable) return ((EntityTameable) self).getOwnerId() != null;
        return self instanceof AbstractHorse && ((AbstractHorse) self).getOwnerUniqueId() != null;
    }
}
