package wily.legacy.mixin.base;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
//? if >=26.2 {
import net.minecraft.world.entity.EntityTypes;
//?}
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import wily.factoryapi.FactoryAPI;
import wily.factoryapi.base.config.FactoryConfig;
import wily.factoryapi.util.FactoryItemUtil;
import wily.legacy.Legacy4J;
import wily.legacy.Legacy4JClient;
import wily.legacy.config.LegacyCommonOptions;
import wily.legacy.entity.LegacyPlayerInfo;
import wily.legacy.entity.LegacyShieldPlayer;
import wily.legacy.entity.PlayerTrustPolicy;
import wily.legacy.entity.PlayerYBobbing;
import wily.legacy.init.LegacyGameRules;
import wily.legacy.init.LegacyRegistries;
import wily.legacy.util.LegacyItemUtil;

@Mixin(Player.class)
public abstract class PlayerMixin extends LivingEntity implements LegacyShieldPlayer {
    @Unique
    private boolean legacy$autoShielding;
    @Unique
    private int legacy$shieldPauseUntilTick;
    @Unique
    private boolean legacy$skeletonJockeyKill;

    protected PlayerMixin(EntityType<? extends LivingEntity> entityType, Level level) {
        super(entityType, level);
    }

    @Shadow
    public abstract Abilities getAbilities();

    @Override
    public boolean isIgnoringBlockTriggers() {
        return (Object) this instanceof ServerPlayer player && !PlayerTrustPolicy.of(player).canUseDoorsAndSwitches() || super.isIgnoringBlockTriggers();
    }

    @Inject(method = "causeFoodExhaustion", at = @At("HEAD"), cancellable = true)
    private void causeFoodExhaustion(float amount, CallbackInfo ci) {
        if ((Object) this instanceof ServerPlayer player && (LegacyPlayerInfo.of(player).isExhaustionDisabled() || !PlayerTrustPolicy.of(player).canBuildAndMine())) ci.cancel();
    }

    @Inject(method = "stabAttack", at = @At("HEAD"), cancellable = true)
    private void stabAttack(EquipmentSlot slot, Entity target, float damage, boolean dealsDamage, boolean dealsKnockback, boolean dismounts, CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof ServerPlayer player && !PlayerTrustPolicy.of(player).canDamage(target)) cir.setReturnValue(false);
    }

    @Inject(method = "getFlyingSpeed", at = @At(value = "RETURN"), cancellable = true)
    protected void getFlyingSpeed(CallbackInfoReturnable<Float> cir) {
        if (!LegacyGameRules.getSidedBooleanGamerule(this, LegacyGameRules.LEGACY_FLIGHT)) return;
        cir.setReturnValue(cir.getReturnValueF() * (getAbilities().flying ? (isSprinting() ? 6 : 2) : 1));
    }

    @Inject(method = "causeFallDamage", at = @At("HEAD"), cancellable = true)
    protected void causeFallDamage(double d, float f, net.minecraft.world.damagesource.DamageSource damageSource, CallbackInfoReturnable<Boolean> cir) {
        if (!getAbilities().instabuild) {
            if (!getAbilities().mayfly || isSpectator()) return;
            cir.setReturnValue(super.causeFallDamage(d, f, damageSource));
            return;
        }
        int damage = calculateFallDamage(d, f);
        if (damage > 0) {
            var sounds = getFallSounds();
            playSound(damage > 4 ? sounds.big() : sounds.small(), 1.0f, 1.0f);
            playBlockFallSound();
        }
        cir.setReturnValue(false);
    }

    @Inject(method = "resetAttackStrengthTicker", at = @At(value = "HEAD"), cancellable = true)
    protected void resetAttackStrengthTicker(CallbackInfo ci) {
        if (FactoryConfig.hasCommonConfigEnabled(LegacyCommonOptions.legacyCombat)) ci.cancel();
    }

    @Inject(method = "tick", at = @At("RETURN"))
    protected void tickShieldControls(CallbackInfo ci) {
        legacy$stopFallFlyingInWater();
        legacy$updateShieldControls();
    }

    @Inject(method = "blockUsingItem", at = @At("RETURN"))
    protected void blockUsingItem(ServerLevel level, LivingEntity attacker,
                                  //? if >=26.2 {
                                  DamageSource source, float damage,
                                  //?}
                                  CallbackInfo ci) {
        ItemStack blockingItem = getItemBlockingWith();
        if (blockingItem == null || !(blockingItem.getItem() instanceof ShieldItem) || !(attacker instanceof Mob)) return;
        attacker.knockback(0.5D, getX() - attacker.getX(), getZ() - attacker.getZ()
                //? if >=26.2 {
                , source, damage
                //?}
        );
    }

    @Inject(method = "killedEntity", at = @At("HEAD"))
    protected void killedEntity(ServerLevel level, LivingEntity entity, DamageSource source, CallbackInfoReturnable<Boolean> cir) {
        legacy$skeletonJockeyKill = entity.getType() == /*? if <26.2 {*//*EntityType*//*?} else {*/EntityTypes/*?}*/.SKELETON && entity.getVehicle() != null && entity.getVehicle().getType() == /*? if <26.2 {*//*EntityType*//*?} else {*/EntityTypes/*?}*/.SPIDER;
    }

    @Inject(method = "killedEntity", at = @At("RETURN"))
    protected void killedSkeletonJockey(ServerLevel level, LivingEntity entity, DamageSource source, CallbackInfoReturnable<Boolean> cir) {
        if (legacy$skeletonJockeyKill && cir.getReturnValueZ()) {
            ((Player) (Object) this).awardStat(Stats.CUSTOM.get(LegacyRegistries.SKELETON_JOCKEY_STAT));
        }
        legacy$skeletonJockeyKill = false;
    }

    @Inject(method = "getCurrentItemAttackStrengthDelay", at = @At(value = "HEAD"), cancellable = true)
    protected void getCurrentItemAttackStrengthDelay(CallbackInfoReturnable<Float> cir) {
        if (FactoryConfig.hasCommonConfigEnabled(LegacyCommonOptions.legacyCombat)) cir.setReturnValue(1.0f);
    }

    @ModifyExpressionValue(method = "attack", at = @At(value = "INVOKE", target = /*? if <1.20.5 {*//*"Lnet/minecraft/world/entity/player/Player;getAttributeValue(Lnet/minecraft/world/entity/ai/attributes/Attribute;)D"*//*?} else {*/"Lnet/minecraft/world/entity/player/Player;getAttributeValue(Lnet/minecraft/core/Holder;)D"/*?}*/, ordinal = 0))
    protected double modifyAttackDamage(double original) {
        return original + LegacyItemUtil.getItemDamageModifier(getMainHandItem());
    }

    @ModifyVariable(method = "attack", at = @At(value = "STORE"), ordinal = 3)
    protected boolean modifyAttackDamage(boolean original) {
        return (!FactoryConfig.hasCommonConfigEnabled(LegacyCommonOptions.legacyCombat) || FactoryItemUtil.getEnchantmentLevel(getMainHandItem(), Enchantments.SWEEPING_EDGE, level().registryAccess()) > 0) && original;
    }

    @ModifyExpressionValue(method = /*? if (forge && >=1.21) || (neoforge && >=1.21.2) {*//*"getDestroySpeed(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;)F"*//*?} else if forge || neoforge {*//*"getDigSpeed"*//*?} else {*/"getDestroySpeed"/*?}*/, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;onGround()Z"))
    protected boolean getDestroySpeed(boolean original) {
        return !FactoryAPI.isClient() || original || Legacy4JClient.hasModOnServer();
    }

    @ModifyExpressionValue(method = "travel", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/material/FluidState;isEmpty()Z"))
    protected boolean travel(boolean original) {
        if (LegacyGameRules.getSidedBooleanGamerule(this, LegacyGameRules.LEGACY_SWIMMING)) {
            if (original) {
                double diff = getY() - getBlockY();
                setDeltaMovement(getDeltaMovement().multiply(1, 0, 1));
                return diff > 0.8;
            }
        } else return original;
        return false;
    }

    @ModifyExpressionValue(method = {"updateSwimming", "isSwimming"}, at = @At(value = "FIELD", target = "Lnet/minecraft/world/entity/player/Abilities;flying:Z", ordinal = 0))
    protected boolean updateSwimming(boolean original) {
        return !LegacyGameRules.getSidedBooleanGamerule(this, LegacyGameRules.LEGACY_SWIMMING) && original;
    }

    @ModifyArg(method = "travel", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos;containing(DDD)Lnet/minecraft/core/BlockPos;"), index = 1)
    protected double travel(double original) {
        return LegacyGameRules.getSidedBooleanGamerule(this, LegacyGameRules.LEGACY_SWIMMING) ? original + 0.1f : original;
    }

    @Unique
    private void legacy$stopFallFlyingInWater() {
        if ((!FactoryAPI.isClient() || Legacy4JClient.hasModOnServer()) && isFallFlying() && isInWater()) {
            stopFallFlying();
        }
    }

    @Unique
    private void legacy$updateShieldControls() {
        InteractionHand hand = legacy$getShieldHand();
        if (level().isClientSide()) return;
        if (LegacyGameRules.getSidedBooleanGamerule(this, LegacyGameRules.LEGACY_SHIELD_CONTROLS) && hand != null && (isPassenger() || isShiftKeyDown())) {
            if (!isShieldPaused() && LegacyShieldPlayer.hasConflictingUse((Player) (Object) this, hand)) {
                legacy$autoShielding = false;
                return;
            }
            if (isShieldPaused()) {
                if (legacy$autoShielding && isUsingItem() && getUseItem().getItem() instanceof ShieldItem) stopUsingItem();
                legacy$autoShielding = false;
                return;
            }
            if (!isUsingItem() || !getUseItem().is(getItemInHand(hand).getItem()) || getUsedItemHand() != hand) {
                if (isUsingItem()) stopUsingItem();
                startUsingItem(hand);
            }
            legacy$autoShielding = true;
        } else {
            if (legacy$autoShielding && isUsingItem() && getUseItem().getItem() instanceof ShieldItem) stopUsingItem();
            legacy$autoShielding = false;
        }
    }

    @Unique
    private InteractionHand legacy$getShieldHand() {
        if (getOffhandItem().getItem() instanceof ShieldItem) return InteractionHand.OFF_HAND;
        return getMainHandItem().getItem() instanceof ShieldItem ? InteractionHand.MAIN_HAND : null;
    }

    @Override
    public void pauseShield(int ticks) {
        legacy$shieldPauseUntilTick = Math.max(legacy$shieldPauseUntilTick, tickCount + ticks);
        if (isUsingItem() && getUseItem().getItem() instanceof ShieldItem) stopUsingItem();
    }

    @Override
    public boolean isShieldPaused() {
        return tickCount < legacy$shieldPauseUntilTick;
    }
}
