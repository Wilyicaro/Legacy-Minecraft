package wily.legacy.mixin.client;

import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.EnumHandSide;
import net.minecraft.util.math.MathHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ModelBiped.class)
public abstract class ModelBipedMixin extends ModelBase {
    @Shadow
    public ModelRenderer bipedRightArm;
    @Shadow
    public ModelRenderer bipedLeftArm;

    @Inject(method = "setRotationAngles", at = @At("TAIL"))
    private void legacy$elytraPunch(float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scaleFactor, Entity entity, CallbackInfo ci) {
        if (!(entity instanceof EntityLivingBase)) return;
        EntityLivingBase living = (EntityLivingBase) entity;
        boolean sneaking = entity instanceof EntityPlayerSP ? ((EntityPlayerSP) entity).movementInput.sneak : entity.isSneaking();
        if (!sneaking || !living.isElytraFlying() || !living.getHeldItemMainhand().isEmpty() || swingProgress > 0.0f) return;
        boolean right = living.getPrimaryHand() == EnumHandSide.RIGHT;
        (right ? bipedRightArm : bipedLeftArm).rotateAngleX = (float) Math.PI + (right ? 1.0f : -1.0f) * MathHelper.sin(ageInTicks * 0.067f) * 0.05f;
    }
}
