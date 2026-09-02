package wily.legacy.mixin.base.client;

import com.llamalad7.mixinextras.expression.Definition;
import com.llamalad7.mixinextras.expression.Expression;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wily.legacy.Legacy4JClient;
import wily.legacy.client.FirstPersonDropAnimation;
import wily.legacy.client.LegacyOptions;

@Mixin(FirstPersonHandsAndItemsRenderer.class)
public abstract class ItemInHandRendererMixin {
    @Shadow
    @Final
    private Minecraft minecraft;

    @Shadow
    protected abstract void applyItemArmTransform(PoseStack arg, HumanoidArm arg2, float f);

    @Shadow
    protected abstract void applyItemArmAttackTransform(PoseStack arg, HumanoidArm arg2, float g);

    @Shadow
    protected abstract void renderPlayerArm(PoseStack arg, SubmitNodeCollector arg2, int i, float f, float g, HumanoidArm arg3, PlayerRenderState arg4);

    @Inject(method = "renderPlayerArm", at = @At(value = "HEAD"), cancellable = true)
    private void renderPlayerArm(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int i, float f, float g, HumanoidArm humanoidArm, PlayerRenderState playerState, CallbackInfo ci) {
        if (minecraft.player == null || minecraft.player.isRemoved()) ci.cancel();
    }

    @Inject(method = "renderMapHand", at = @At(value = "HEAD"), cancellable = true)
    private void renderMapHand(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int i, HumanoidArm humanoidArm, PlayerRenderState playerState, CallbackInfo ci) {
        if (minecraft.player == null || minecraft.player.isRemoved()) ci.cancel();
    }

    @Definition(id = "playerState", local = @Local(type = PlayerRenderState.class, name = "playerState", argsOnly = true))
    @Definition(id = "avatarRenderState", field = "Lnet/minecraft/client/renderer/state/level/PlayerRenderState;avatarRenderState:Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;")
    @Definition(id = "lightCoords", field = "Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;lightCoords:I")
    @Expression("playerState.avatarRenderState.lightCoords")
    @WrapOperation(method = "submitHandsWithItems", at = @At("MIXINEXTRAS:EXPRESSION"))
    public int renderItemLight(AvatarRenderState instance, Operation<Integer> original) {
        int i = original.call(instance);
        int light = getLight(instance.getMainHandItemStack(), instance.getUseItemStackForArm(instance.mainArm.getOpposite()));
        if (LegacyOptions.itemLightingInHand.get() && light > 0)
            return LightCoordsUtil.pack(light, LightCoordsUtil.sky(i));
        return i;
    }

    @Unique
    private int getLight(ItemStack mainHand, ItemStack offHand) {
        return Math.max(mainHand.getItem() instanceof BlockItem item ? item.getBlock().defaultBlockState().getLightEmission() : 0, offHand.getItem() instanceof BlockItem item ? item.getBlock().defaultBlockState().getLightEmission() : 0);
    }

    @ModifyExpressionValue(method = "renderOneHandedMap", at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;isInvisible:Z", opcode = Opcodes.GETFIELD))
    private boolean allowFirstPersonHostInvisibleMapHand(boolean invisible) {
        return invisible && !Legacy4JClient.isHostInvisible(minecraft.player);
    }

    @ModifyExpressionValue(method = "renderTwoHandedMap", at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;isInvisible:Z", opcode = Opcodes.GETFIELD))
    private boolean allowFirstPersonHostInvisibleMapHands(boolean invisible) {
        return invisible && !Legacy4JClient.isHostInvisible(minecraft.player);
    }

    @ModifyExpressionValue(method = "submitArmWithItem", at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;isInvisible:Z", opcode = Opcodes.GETFIELD))
    private boolean allowFirstPersonHostInvisibleArm(boolean invisible) {
        return invisible && !Legacy4JClient.isHostInvisible(minecraft.player);
    }

    @Inject(method = "submitArmWithItem", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V", shift = At.Shift.AFTER))
    private void renderItemInHand(PlayerRenderState playerState, FirstPersonHandsAndItemsRenderState state, float f, float g, InteractionHand interactionHand, float h, ItemStack itemStack, float i, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int j, CallbackInfo ci) {
        int screenWidth = minecraft.getWindow().getScreenWidth();
        int screenHeight = minecraft.getWindow().getScreenHeight();
        HumanoidArm humanoidArm = interactionHand == InteractionHand.MAIN_HAND ? playerState.avatarRenderState.mainArm : playerState.avatarRenderState.mainArm.getOpposite();
        float d = (screenWidth - screenHeight * 16f / 9f) / screenWidth;
        if (d != 0) poseStack.translate((humanoidArm == HumanoidArm.RIGHT ? 1 : -1) * d / 4, 0, d / 4);
    }

    @Inject(method = "submitArmWithItem", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V", shift = At.Shift.AFTER), cancellable = true)
    private void renderArmWithItem(PlayerRenderState playerState, FirstPersonHandsAndItemsRenderState state, float f, float g, InteractionHand interactionHand, float h, ItemStack itemStack, float i, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int j, CallbackInfo ci) {
        HumanoidArm humanoidArm = interactionHand == InteractionHand.MAIN_HAND ? playerState.avatarRenderState.mainArm : playerState.avatarRenderState.mainArm.getOpposite();
        int k = humanoidArm == HumanoidArm.RIGHT ? 1 : -1;
        if (interactionHand == InteractionHand.MAIN_HAND && FirstPersonDropAnimation.isActive(f) && !playerState.avatarRenderState.isUsingItem) {
            renderDropAnimation(playerState, state, itemStack, interactionHand, humanoidArm, h, i, f, poseStack, submitNodeCollector, j);
            ci.cancel();
            poseStack.popPose();
            return;
        }
        AvatarRenderState avatarRenderState = playerState.avatarRenderState;
        boolean isMainHand = interactionHand == InteractionHand.MAIN_HAND;
        int useDuration = isMainHand ? state.mainHandUseDuration : state.offHandUseDuration;
        int chargeDuration = isMainHand ? state.mainHandChargeDuration : state.offHandChargeDuration;

        boolean charged = CrossbowItem.isCharged(itemStack);
        if (avatarRenderState.getUseItemStackForArm(humanoidArm).is(Items.CROSSBOW)) {
            if (avatarRenderState.isUsingItem && avatarRenderState.ticksUsingItem > 0 && playerState.avatarRenderState.useItemHand == interactionHand) {
                if (!avatarRenderState.isInvisible || Legacy4JClient.isHostInvisible(playerState)) {
                    poseStack.pushPose();
                    float c = Mth.clamp((float) useDuration - (state.useItemRemainingTicks - f + 1.0F), 0.0F, chargeDuration);
                    poseStack.mulPose(Axis.YN.rotationDegrees(k * 20.0F));
                    poseStack.translate(k * Mth.lerp(c / chargeDuration, 0.2F, 0.85F), 0, 0.54);
                    this.renderPlayerArm(poseStack, submitNodeCollector, j, -1.0f, 0.5f, humanoidArm.getOpposite(), playerState);
                    poseStack.popPose();
                }
                applyItemTransforms(poseStack, h, humanoidArm, i, k);
                float l = (float) useDuration - ((float) state.useItemRemainingTicks - f + 1.0F);
                float m = l / (float) chargeDuration;
                if (m > 1.0F) {
                    m = 1.0F;
                }

                if (m > 0.1F) {
                    float n = Mth.sin((l - 0.1F) * 1.3F);
                    float o = m - 0.1F;
                    float p = n * o;
                    poseStack.translate(p * 0.0F, p * 0.004F, p * 0.0F);
                }

                poseStack.translate(k * 0.2, -0.1F, m * 0.04F - 0.2);
                poseStack.scale(1.0F, 1.0F, 1.0F + m * 0.2F);
                poseStack.mulPose(Axis.ZP.rotationDegrees((float) k * 25.0F));
                poseStack.mulPose(Axis.YP.rotationDegrees((float) k * 25.0F));
            } else {
                applyItemTransforms(poseStack, h, humanoidArm, i, k);
                if (charged && h < 0.001F && interactionHand == InteractionHand.MAIN_HAND) {
                    poseStack.translate((float) k * -0.641864F, 0.0F, 0.0F);
                    poseStack.mulPose(Axis.YP.rotationDegrees((float) k * 10.0F));
                }
            }
            (isMainHand ? state.mainHandRenderState : state.offHandRenderState).submit(poseStack, submitNodeCollector, j, OverlayTexture.NO_OVERLAY, 0);
            ci.cancel();
            poseStack.popPose();
        }
    }

    @Unique
    private void renderDropAnimation(PlayerRenderState playerState, FirstPersonHandsAndItemsRenderState state, ItemStack itemStack, InteractionHand hand, HumanoidArm arm, float swingProgress, float equipProgress, float partialTick, PoseStack poseStack, SubmitNodeCollector collector, int light) {
        boolean isMainHand = hand == InteractionHand.MAIN_HAND;
        float progress = FirstPersonDropAnimation.progress(partialTick);
        float offset = Mth.sin(progress * (float) Math.PI);
        if (itemStack.isEmpty()) {
            poseStack.translate(0.0F, -0.5F * offset, 0.0F);
            if (!playerState.avatarRenderState.isInvisible || Legacy4JClient.isHostInvisible(playerState)) renderPlayerArm(poseStack, collector, light, equipProgress, swingProgress, arm, playerState);
            return;
        }
        applyItemArmTransform(poseStack, arm, equipProgress);
        poseStack.translate(0.0F, -0.5F * offset, 0.0F);
        (isMainHand ? state.mainHandRenderState : state.offHandRenderState).submit(poseStack, collector, light, OverlayTexture.NO_OVERLAY, 0);
    }

    @Unique
    private void applyItemTransforms(PoseStack poseStack, float h, HumanoidArm humanoidArm, float i, int k) {
        float lx = -0.4F * Mth.sin(Mth.sqrt(h) * (float) Math.PI);
        float mx = 0.2F * Mth.sin(Mth.sqrt(h) * (float) (Math.PI * 2));
        float n = -0.2F * Mth.sin(h * (float) Math.PI);
        poseStack.translate((float) k * lx, mx, n);
        this.applyItemArmTransform(poseStack, humanoidArm, i);
        this.applyItemArmAttackTransform(poseStack, humanoidArm, h);
    }
}




