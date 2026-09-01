package wily.legacy.mixin.base.client.drowned;

import net.minecraft.client.model.AnimationUtils;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
//? if >=1.21.2 {
import net.minecraft.client.model.monster.zombie.DrownedModel;
import net.minecraft.client.renderer.entity.state.ZombieRenderState;
//?}
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wily.legacy.client.LegacyOptions;

@Mixin(DrownedModel.class)
public class DrownedModelMixin extends HumanoidModel {
    public DrownedModelMixin(ModelPart modelPart) {
        super(modelPart);
    }

    @Inject(method = "setupSwimAnimation(Lnet/minecraft/client/renderer/entity/state/ZombieRenderState;FF)V", at = @At("HEAD"), cancellable = true)
    public void setupAnim(ZombieRenderState renderState, float animationPos, float swimAmount, CallbackInfo ci) {
        if (LegacyOptions.legacyDrownedAnimation.get()) {
            ci.cancel();
            if (swimAmount <= 0) return;
            //? if >=1.21.2 {
            float attackTime = renderState.swingAnimation;
            //?}
            float a = Mth.sin(attackTime * Mth.PI);
            float t = Mth.sin((1.0F - (1.0F - attackTime) * (1.0F - attackTime)) * Mth.PI);

            this.rightArm.xRot = (float) Math.PI - a * 1.2F + t * 0.4F;
            this.leftArm.xRot = (float) Math.PI - a * 1.2F + t * 0.4F;
            this.rightArm.yRot = (float) (Math.PI / 8);
            this.leftArm.yRot = (float) (Math.PI / 8);

            this.rightArm.zRot = -0.2f;
            this.leftArm.zRot = 0.2f;
            AnimationUtils.bobArms(rightArm, leftArm, /*? if >=1.21.2 {*/renderState.ageInTicks/*?} else {*//*h*//*?}*/);
        }
    }
}
