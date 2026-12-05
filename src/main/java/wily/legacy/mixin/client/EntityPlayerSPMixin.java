package wily.legacy.mixin.client;

import com.mojang.authlib.GameProfile;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.entity.MoverType;
import net.minecraft.init.MobEffects;
import net.minecraft.util.MovementInput;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import wily.legacy.client.LegacyFlight;
import wily.legacy.client.LegacyOptions;
import wily.legacy.client.LegacyShieldControls;
import wily.legacy.client.control.ControllerManager;

@Mixin(EntityPlayerSP.class)
public abstract class EntityPlayerSPMixin extends AbstractClientPlayer {
    @Shadow
    public MovementInput movementInput;

    @Unique
    private int legacy$flightSprintTicks;

    protected EntityPlayerSPMixin(World world, GameProfile profile) {
        super(world, profile);
    }

    @Shadow
    protected abstract boolean isCurrentViewEntity();

    @Inject(method = "onLivingUpdate", at = @At("HEAD"))
    private void legacy$updateFlightSprint(CallbackInfo ci) {
        legacy$flightSprintTicks = isSprinting() ? Math.min(legacy$flightSprintTicks + 1, 10) : 0;
    }

    @Redirect(method = "onLivingUpdate", at = @At(value = "FIELD", target = "Lnet/minecraft/client/entity/EntityPlayerSP;onGround:Z", opcode = Opcodes.GETFIELD, ordinal = 0))
    private boolean legacy$doubleTapSprintFlight(EntityPlayerSP player) {
        return player.onGround || LegacyFlight.isActive(player);
    }

    @Redirect(method = "onLivingUpdate", at = @At(value = "FIELD", target = "Lnet/minecraft/client/entity/EntityPlayerSP;motionY:D", opcode = Opcodes.PUTFIELD))
    private void legacy$keepFlightMotionY(EntityPlayerSP player, double motionY) {
        if (!LegacyFlight.isActive(player)) player.motionY = motionY;
    }

    @Inject(method = "onLivingUpdate", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/entity/AbstractClientPlayer;onLivingUpdate()V"))
    private void legacy$moveFlightVertically(CallbackInfo ci) {
        if (!LegacyFlight.isActive(this) || !isCurrentViewEntity()) return;
        boolean up = movementInput.jump && !(isSprinting() && rotationPitch > 0 && onGround);
        boolean down = movementInput.sneak && !movementInput.jump && !onGround;
        if (up == down) return;
        double speed = capabilities.getFlySpeed() / 0.05f;
        double vertical = up ? getJumpUpwardsMotion() + legacy$getJumpBoost() : -0.57;
        move(MoverType.SELF, 0, vertical * speed, 0);
    }

    @Inject(method = "onLivingUpdate", at = @At(value = "FIELD", target = "Lnet/minecraft/entity/player/PlayerCapabilities;isFlying:Z", opcode = Opcodes.PUTFIELD, ordinal = 1, shift = At.Shift.AFTER))
    private void legacy$releaseCrouchAfterFlightToggle(CallbackInfo ci) {
        ControllerManager.getInstance().releaseSneak();
    }

    @Redirect(method = "onLivingUpdate", at = @At(value = "FIELD", target = "Lnet/minecraft/client/entity/EntityPlayerSP;onGround:Z", opcode = Opcodes.GETFIELD, ordinal = 2))
    private boolean legacy$keepFlyingOnLanding(EntityPlayerSP player) {
        return player.onGround && !LegacyFlight.isActive(player);
    }

    @Inject(method = "onLivingUpdate", at = @At("RETURN"))
    private void legacy$sprintFlight(CallbackInfo ci) {
        if (!LegacyFlight.isActive(this) || !isCurrentViewEntity() || !isSprinting()) return;
        float boost = legacy$flightSprintTicks / 10.0f;
        double distance = movementInput.moveForward * boost * boost * (capabilities.getFlySpeed() / 0.05f);
        Vec3d look = getLookVec();
        move(MoverType.SELF, look.x * distance, look.y * distance, look.z * distance);
    }

    @Redirect(method = "onLivingUpdate", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/entity/EntityPlayerSP;isHandActive()Z", ordinal = 0))
    private boolean legacy$noCrouchShieldSlowdown(EntityPlayerSP player) {
        return player.isHandActive() && !(player.isSneaking() && LegacyShieldControls.isLegacyShield(player.getActiveItemStack()));
    }

    @Inject(method = "isSneaking", at = @At("RETURN"), cancellable = true)
    private void legacy$noFlightCrouch(CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() && (LegacyFlight.isActive(this) || LegacyOptions.legacyFlight && isElytraFlying())) cir.setReturnValue(false);
    }

    @Unique
    private float legacy$getJumpBoost() {
        return isPotionActive(MobEffects.JUMP_BOOST) ? (getActivePotionEffect(MobEffects.JUMP_BOOST).getAmplifier() + 1) * 0.1f : 0.0f;
    }

    @Redirect(method = "onLivingUpdate", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/audio/PositionedSoundRecord;getMasterRecord(Lnet/minecraft/util/SoundEvent;F)Lnet/minecraft/client/audio/PositionedSoundRecord;"))
    private PositionedSoundRecord legacy$portalTriggerSound(SoundEvent sound, float pitch) {
        return PositionedSoundRecord.getRecord(sound, 1.0f, 1.0f);
    }
}
