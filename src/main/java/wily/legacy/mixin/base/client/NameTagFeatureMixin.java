package wily.legacy.mixin.base.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollection;
import net.minecraft.client.renderer.feature.TextFeatureRenderer;
import net.minecraft.client.renderer.feature.phase.SimpleFeatureRenderPhase;
import net.minecraft.client.renderer.feature.phase.TranslucentFeatureRenderPhase;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wily.legacy.client.LegacyNameTag;

@Mixin(SubmitNodeCollection.class)
public class NameTagFeatureMixin {
    @Shadow
    @Final
    public SimpleFeatureRenderPhase nameTags;

    @Shadow
    @Final
    public TranslucentFeatureRenderPhase seeThrough;

    @WrapOperation(method = "submitNameTag", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/SubmitNodeCollection;nameTag(Lorg/joml/Matrix4f;FFLnet/minecraft/util/FormattedCharSequence;IIILnet/minecraft/client/gui/Font$DisplayMode;)Lnet/minecraft/client/renderer/feature/TextFeatureRenderer$Submit;"))
    private TextFeatureRenderer.Submit legacy$nameTagBackground(Matrix4f pose, float x, float y, FormattedCharSequence name, int lightCoords, int color, int backgroundColor, Font.DisplayMode displayMode, Operation<TextFeatureRenderer.Submit> original, @Local(argsOnly = true) boolean seeThrough) {
        LegacyNameTag tag = LegacyNameTag.CURRENT.get();
        if (tag != null && tag.thickness() >= 1.0F && (!seeThrough || displayMode == Font.DisplayMode.SEE_THROUGH)) {
            backgroundColor = tag.color();
        }
        return original.call(pose, x, y, name, lightCoords, color, backgroundColor, displayMode);
    }

    @Inject(method = "submitNameTag", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;popPose()V"))
    private void legacy$nameTagOutline(PoseStack poseStack, Vec3 attachment, int offset, Component name, boolean seeThrough, int lightCoords, CameraRenderState camera, CallbackInfo ci, @Local(name = "x") float x) {
        LegacyNameTag tag = LegacyNameTag.CURRENT.get();
        if (tag == null || tag.thickness() >= 1.0F) return;

        Matrix4f pose = new Matrix4f(poseStack.last().pose()).translate(0.0F, 0.0F, 0.01F);
        tag.submitOutline(nameTags::submit, pose, x, offset, Font.DisplayMode.NORMAL);
        if (seeThrough) tag.submitOutline(this.seeThrough::submit, pose, x, offset, Font.DisplayMode.SEE_THROUGH);
    }
}
