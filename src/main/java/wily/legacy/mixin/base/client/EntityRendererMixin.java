package wily.legacy.mixin.base.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import wily.legacy.client.LegacyNameTag;
import wily.legacy.client.LegacyOptions;

@Mixin(EntityRenderer.class)
public class EntityRendererMixin {
    @WrapOperation(method = "submitNameDisplay(Lnet/minecraft/client/renderer/entity/state/EntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;I)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/SubmitNodeCollector;submitNameTag(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/world/phys/Vec3;ILnet/minecraft/network/chat/Component;ZILnet/minecraft/client/renderer/state/level/CameraRenderState;)V"))
    private void submitNameTag(SubmitNodeCollector collector, PoseStack poseStack, Vec3 attachment, int offset, Component name, boolean seeThrough, int lightCoords, CameraRenderState camera, Operation<Void> original, @Local(argsOnly = true) EntityRenderState state) {
        if (!LegacyOptions.displayNameTagBorder.get()) {
            original.call(collector, poseStack, attachment, offset, name, seeThrough, lightCoords, camera);
            return;
        }

        LegacyNameTag previous = LegacyNameTag.CURRENT.get();
        LegacyNameTag.CURRENT.set(LegacyNameTag.forEntity(state));
        try {
            original.call(collector, poseStack, attachment, offset, name, seeThrough, lightCoords, camera);
        } finally {
            if (previous == null) LegacyNameTag.CURRENT.remove();
            else LegacyNameTag.CURRENT.set(previous);
        }
    }
}
