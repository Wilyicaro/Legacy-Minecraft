package wily.legacy.client;

import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.renderpearl.api.pipeline.UniformType;
import com.mojang.math.Axis;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.AbstractTexture;
//? if >=1.21.11 {
import net.minecraft.resources.Identifier;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.level.dimension.DimensionType;
//?} else {
/*import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.resources.Identifier;
 *///?}
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.joml.Vector4f;
import wily.factoryapi.mixin.base.RenderPipelinesAccessor;
import wily.legacy.Legacy4J;

import java.util.Optional;
import java.util.OptionalDouble;
import java.util.OptionalInt;

public final class LegacyHaloRing {
    private static final int RADIUS = 100;
    private static final int SEGMENTS = 50;
    private static final int VERTEX_COUNT = (SEGMENTS + 1) * 2;
    private static final /*? if >=1.21.11 {*/Identifier/*?} else {*//*ResourceLocation*//*?}*/ TEXTURE = Legacy4J.createModLocation("textures/misc/halo_ring.png");
    private static final RenderPipeline PIPELINE = RenderPipelinesAccessor.register(
            RenderPipeline.builder(RenderPipelines.MATRICES_FOG_SNIPPET)
                    .withLocation(Legacy4J.createModLocation("pipeline/halo_ring"))
                    .withVertexShader("core/position_tex_color")
                    .withFragmentShader("core/position_tex_color")
                    .withBindGroupLayout(BindGroupLayout.builder().withUniform("Sampler0", UniformType.COMBINED_IMAGE_SAMPLER).build())
                    //? if >=26.1 {
                    .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
                    //?} else {
                    /*.withBlend(BlendFunction.TRANSLUCENT)
                     *///?}
                    .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR)
                    .withPrimitiveTopology(PrimitiveTopology.TRIANGLE_STRIP)
                    .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
                    .withCull(false)
                    .build()
    );
    private static GpuBuffer ringBuffer;

    private LegacyHaloRing() {
    }

    public static void render(PoseStack poseStack) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null || /*? if >=1.21.11 {*/level.dimensionType().skybox() != DimensionType.Skybox.OVERWORLD/*?} else {*//*DimensionSpecialEffects.forType(level.dimensionType()).skyType() != DimensionSpecialEffects.SkyType.OVERWORLD*//*?}*/ || !CommonValue.HALO_RING.get()) {
            return;
        }

        Camera camera = minecraft.gameRenderer.mainCamera();
        float partialTick = minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        Vector3fc skyColor = camera.attributeProbe().getValue(EnvironmentAttributes.SKY_COLOR, partialTick);
        float luminance = (skyColor.x() * 2.0f + skyColor.y() * 3.0f + skyColor.z()) / 6.0f;
        float brightness = 0.6f + Mth.clamp(luminance, 0.0f, 1.0f) * 0.4f;

        poseStack.pushPose();
        poseStack.rotate(Axis.XP.rotationDegrees(-90.0f));
        poseStack.rotate(Axis.YP.rotationDegrees(90.0f));
        draw(poseStack.last().pose(), brightness);
        poseStack.popPose();
    }

    private static void draw(Matrix4f pose, float brightness) {
        Matrix4f modelView = new Matrix4f(RenderSystem.getModelViewStack()).mul(pose);
        GpuBufferSlice transforms = RenderSystem.getDynamicUniforms().writeTransform(modelView, new Vector4f(brightness, brightness, brightness, 1.0f), new Vector3f(), new Matrix4f()/*? if <1.21.11 {*//*, 0.0f*//*?}*/);
        RenderTarget target = Minecraft.getInstance().gameRenderer.mainRenderTarget();
        AbstractTexture haloTexture = Minecraft.getInstance().getTextureManager().getTexture(TEXTURE);

        try (RenderPass renderPass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "Legacy halo ring", target.getColorTextureView(), Optional.empty(), target.getDepthTextureView(), OptionalDouble.empty())) {
            renderPass.setPipeline(RenderSystem.getCompiledPipeline(PIPELINE));
            RenderSystem.bindDefaultUniforms(renderPass);
            renderPass.setUniform("DynamicTransforms", transforms);
            //? if >=1.21.11 {
            renderPass.setUniform("Sampler0", haloTexture.getTextureView(), haloTexture.getSampler());
            //?} else {
            /*renderPass.bindSampler("Sampler0", haloTexture.getTextureView());
             *///?}
            renderPass.setVertexBuffer(0, getRingBuffer().slice());
            renderPass.draw(VERTEX_COUNT, 1, 0, 0);
        }
    }

    private static GpuBuffer getRingBuffer() {
        if (ringBuffer == null || ringBuffer.isClosed()) {
            ringBuffer = buildRingBuffer();
        }
        return ringBuffer;
    }

    private static GpuBuffer buildRingBuffer() {
        try (ByteBufferBuilder byteBufferBuilder = ByteBufferBuilder.exactlySized(DefaultVertexFormat.POSITION_TEX_COLOR.getVertexSize() * (SEGMENTS + 1) * 2)) {
        BufferBuilder builder = new BufferBuilder(byteBufferBuilder, PrimitiveTopology.TRIANGLE_STRIP, DefaultVertexFormat.POSITION_TEX_COLOR);
        float u = 0.0f;
        float verticalOffset = RADIUS * 999.0f / 1000.0f;
        float arcRadians = Mth.TWO_PI / SEGMENTS;
        float halfSegments = SEGMENTS / 2.0f;
        float wideSegments = SEGMENTS / 8.0f;
        float wideSegmentsSqr = wideSegments * wideSegments;

        for (int i = 0; i <= SEGMENTS; i++) {
            float diff = Math.abs(i - halfSegments);
            float edge = halfSegments - wideSegments;
            diff = diff < edge ? 0.0f : diff - edge;
            float width = 1.0f + diff * diff / wideSegmentsSqr * 10.0f;
            float x = RADIUS * Mth.cos(i * arcRadians) - verticalOffset;
            float y = RADIUS * Mth.sin(i * arcRadians);
            int alpha = getFogAlpha(i);
            builder.addVertex(x, y, -width).setUv(u, 0.0f).setColor(255, 255, 255, alpha);
            builder.addVertex(x, y, width).setUv(u, 1.0f).setColor(255, 255, 255, alpha);
            u -= 0.25f;
        }

        try (MeshData meshData = builder.buildOrThrow()) {
            return RenderSystem.getDevice().createBuffer(() -> "Legacy halo ring", GpuBuffer.USAGE_VERTEX, meshData.vertexBuffer());
        }
        }
    }

    private static int getFogAlpha(int segment) {
        float edgeFade = Mth.clamp(Math.min(segment, SEGMENTS - segment) / 14.0f, 0.0f, 1.0f);
        float alpha = edgeFade * edgeFade * (3.0f - 2.0f * edgeFade);
        return Mth.floor(alpha * 255.0f);
    }
}
