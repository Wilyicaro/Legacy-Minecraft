package wily.legacy.mixin.base.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
//? if >=26.2 {
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
//?}
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import wily.legacy.client.LegacyRenderPipelines;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.commands.RenderPass;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.client.renderer.state.level.SkyRenderState;
import net.minecraft.world.level.MoonPhase;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wily.legacy.Legacy4JClient;
import wily.legacy.client.LegacyCloudAtmosphere;
import wily.legacy.client.LegacyHaloRing;
import wily.legacy.client.LegacyOptions;

@Mixin(SkyRenderer.class)
public class SkyRendererMixin {
    @Unique
    private final boolean legacySkyShape = LegacyOptions.legacySkyShape.get();

    @ModifyArg(method = "<init>", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/ByteBufferBuilder;exactlySized(I)Lcom/mojang/blaze3d/vertex/ByteBufferBuilder;"))
    private int changeSkyBufferVertexCount(int vertices) {
        return legacySkyShape ? 576 * DefaultVertexFormat.POSITION.getVertexSize() : vertices;
    }

    @Inject(method = {"renderDarkDisc", "renderSkyDisc"}, at = @At("HEAD"))
    private void addShareParams(CallbackInfo ci, @Share("autoStorageIndexBuffer") LocalRef<RenderSystem.AutoStorageIndexBuffer> autoStorageIndexBuffer, @Share("gpuBuffer") LocalRef<GpuBuffer> gpuBuffer) {
        if (legacySkyShape) {
            //~ if >=26.2 'VertexFormat.Mode.QUADS' -> 'PrimitiveTopology.QUADS'
            autoStorageIndexBuffer.set(RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS));
            gpuBuffer.set(autoStorageIndexBuffer.get().getBuffer(864));
        }
    }

    //~ if >=26.2 'draw(II)' -> 'draw(IIII)'
    @WrapOperation(method = {"renderDarkDisc", "renderSkyDisc"}, at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/api/commands/RenderPass;draw(IIII)V", remap = false))
    private void changeSkyRenderVertexCount(RenderPass instance, int i, int i2,
                                            //? if >=26.2 {
                                            int i3, int i4,
                                            //?}
                                            Operation<Void> original, @Local RenderPass renderPass, @Share("autoStorageIndexBuffer") LocalRef<RenderSystem.AutoStorageIndexBuffer> autoStorageIndexBuffer, @Share("gpuBuffer") LocalRef<GpuBuffer> gpuBuffer) {
        if (legacySkyShape) {
            instance.setIndexBuffer(gpuBuffer.get(), autoStorageIndexBuffer.get().type());
            //? if <26.2 {
            /*instance.drawIndexed(0, 0, 864, 1);
            *///?} else {
            instance.drawIndexed(864, 1, 0, 0, 0);
            //?}
        } else original.call(instance, i, i2
                                                   //? >=26.2 {
                                                   , i3, i4
                                                   //?}
                                                           );
    }

    //~ !renaming_26_3
    //~ if >=26.3 '"Lcom/mojang/blaze3d/systems/RenderPass;setPipeline(Lcom/mojang/blaze3d/pipeline/RenderPipeline;)V"' -> '"Lcom/mojang/blaze3d/systems/RenderSystem;getCompiledPipeline(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;)Lcom/mojang/renderpearl/api/pipeline/CompiledRenderPipeline;"'
    @ModifyArg(method = {"renderDarkDisc", "renderSkyDisc"}, at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderSystem;getCompiledPipeline(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;)Lcom/mojang/renderpearl/api/pipeline/CompiledRenderPipeline;", remap = false))
    private RenderPipeline changeSkyRenderPipeline(RenderPipeline renderPipeline) {
        return legacySkyShape ? LegacyRenderPipelines.LEGACY_SKY : renderPipeline;
    }
    //~ renaming_26_3

    @Inject(method = "extractRenderState", at = @At("RETURN"))
    private void useLegacySunriseColor(ClientLevel level, float partialTick, Camera camera, SkyRenderState state, CallbackInfo ci) {
        if (LegacyCloudAtmosphere.shouldUseConsoleAtmosphere(level)) {
            state.sunriseAndSunsetColor = LegacyCloudAtmosphere.getSunriseAndSunsetColor(level, partialTick);
        }
    }

    @Inject(method = "renderSunMoonAndStars", at = @At("RETURN"))
    private void renderHaloRing(RenderPass pass, PoseStack poseStack, float sunAngle, float moonAngle, float starAngle, MoonPhase moonPhase, float rainLevel, float starBrightness, CallbackInfo ci) {
        LegacyHaloRing.render(poseStack);
    }

    @Inject(method = "buildSkyDisc", at = @At("HEAD"), cancellable = true)
    private void buildSkyDisc(VertexConsumer vertexConsumer, float f, CallbackInfo ci) {
        if (legacySkyShape) {
            Legacy4JClient.buildLegacySkyDisc(vertexConsumer, f);
            ci.cancel();
        }
    }
}
