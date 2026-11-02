package wily.legacy.mixin.client;

import net.minecraft.entity.EntityLivingBase;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wily.legacy.client.LegacyFlight;

@Mixin(EntityLivingBase.class)
public abstract class EntityLivingBaseMixin {
    @Redirect(method = "travel", at = @At(value = "FIELD", target = "Lnet/minecraft/entity/EntityLivingBase;onGround:Z", opcode = Opcodes.GETFIELD))
    private boolean legacy$flightIgnoresGround(EntityLivingBase entity) {
        return entity.onGround && !LegacyFlight.isActive(entity);
    }

    @ModifyArg(method = "travel", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/EntityLivingBase;move(Lnet/minecraft/entity/MoverType;DDD)V", ordinal = 0), index = 2)
    private double legacy$elytraClimb(double y) {
        return LegacyFlight.isElytraBoosting((EntityLivingBase) (Object) this) ? 0.57 : y;
    }

    @Inject(method = "travel", at = @At("TAIL"))
    private void legacy$flightDrag(float strafe, float vertical, float forward, CallbackInfo ci) {
        EntityLivingBase entity = (EntityLivingBase) (Object) this;
        if (!LegacyFlight.isActive(entity)) return;
        entity.motionX *= 0.6;
        entity.motionZ *= 0.6;
    }
}
