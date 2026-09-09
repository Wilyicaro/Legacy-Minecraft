package wily.legacy.client;

import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.UniformType;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.oit.OitPipelineSet;
import net.minecraft.resources.Identifier;
import wily.factoryapi.mixin.base.RenderPipelinesAccessor;
import wily.legacy.Legacy4J;

import java.util.Optional;

public class LegacyRenderPipelines {
    public static final RenderPipeline LEGACY_SKY = RenderPipelinesAccessor.register(RenderPipeline.builder(RenderPipelines.MATRICES_FOG_SNIPPET).withLocation(Legacy4J.createModLocation("pipeline/sky")).withVertexShader("core/sky").withFragmentShader("core/sky")
            .withVertexBinding(0, DefaultVertexFormat.POSITION)
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
            .withColorTargetState(ColorTargetState.DEFAULT)
            .build());
    public static final RenderPipeline LEGACY_HURT_FLASH = RenderPipelinesAccessor.register(
            RenderPipeline.builder(RenderPipelines.ENTITY_SNIPPET)
                    .withLocation(Legacy4J.createModLocation("pipeline/hurt_flash"))
                    .withShaderDefine("ALPHA_CUTOUT", 0.1F)
                    .withShaderDefine("NO_OVERLAY")
                    .withShaderDefine("PER_FACE_LIGHTING")
                    .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
                    .withDepthStencilState(new DepthStencilState(CompareOp.EQUAL, false))
                    .withCull(false)
                    .build()
    );
    public static final CloudPipeline LEGACY_CLOUDS = cloudPipeline("clouds", "legacy:core/legacy_clouds", true);
    public static final CloudPipeline LEGACY_CLOUDS_INSIDE = cloudPipeline("clouds_inside", "legacy:core/legacy_clouds", false);
    public static final CloudPipeline LEGACY_WARM_CLOUDS = cloudPipeline("warm_clouds", "legacy:core/legacy_clouds_warm", true);
    public static final CloudPipeline LEGACY_WARM_CLOUDS_INSIDE = cloudPipeline("warm_clouds_inside", "legacy:core/legacy_clouds_warm", false);
    public static final CloudPipeline LEGACY_PACK_CLOUDS = cloudPipeline("pack_clouds", "core/rendertype_clouds", true);
    public static final CloudPipeline LEGACY_PACK_CLOUDS_INSIDE = cloudPipeline("pack_clouds_inside", "core/rendertype_clouds", false);
    public static final RenderPipeline.Snippet LEGACY_OIT_CLOUDS_SNIPPET =
            RenderPipeline.builder()
                    .withVertexShader(Legacy4J.createModLocation("core/legacy_rendertype_clouds"))
                    .withFragmentShader(Legacy4J.createModLocation("core/legacy_clouds"))
                    .withPrimitiveTopology(PrimitiveTopology.QUADS)
                    .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
                    .withBindGroupLayout(BindGroupLayouts.FOG)
                    .withBindGroupLayout(BindGroupLayouts.CLOUD_INFO)
                    .buildSnippet();
    public static final OitPipelineSet LEGACY_OIT_CLOUDS =
            RenderPipelines.register(
                    OitPipelineSet.builder("legacy_clouds", RenderPipeline.builder(LEGACY_OIT_CLOUDS_SNIPPET))
                            .withDepthBoundsModifier(depthBounds -> depthBounds
                                    .withDepthStencilState(DepthStencilState.DEFAULT)
                            ).build()
            );
    public static final OitPipelineSet LEGACY_OIT_CLOUDS_INSIDE =
            RenderPipelines.register(
                    OitPipelineSet.builder("legacy_clouds", RenderPipeline.builder(LEGACY_OIT_CLOUDS_SNIPPET).withCull(false))
                            .withDepthBoundsModifier(depthBounds -> depthBounds
                                    .withDepthStencilState(DepthStencilState.DEFAULT)
                            ).build()
            );
    public static final RenderPipeline.Snippet LEGACY_OIT_WARM_CLOUDS_SNIPPET =
            RenderPipeline.builder()
                    .withVertexShader(Legacy4J.createModLocation("core/legacy_rendertype_clouds"))
                    .withFragmentShader(Legacy4J.createModLocation("core/legacy_clouds_warm"))
                    .withPrimitiveTopology(PrimitiveTopology.QUADS)
                    .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
                    .withBindGroupLayout(BindGroupLayouts.FOG)
                    .withBindGroupLayout(BindGroupLayouts.CLOUD_INFO)
                    .buildSnippet();
    public static final OitPipelineSet LEGACY_OIT_WARM_CLOUDS =
            RenderPipelines.register(
                    OitPipelineSet.builder("legacy_warm_clouds", RenderPipeline.builder(LEGACY_OIT_WARM_CLOUDS_SNIPPET))
                            .withDepthBoundsModifier(depthBounds -> depthBounds
                                    .withDepthStencilState(DepthStencilState.DEFAULT)
                            ).build()
            );
    public static final OitPipelineSet LEGACY_OIT_WARM_CLOUDS_INSIDE =
            RenderPipelines.register(
                    OitPipelineSet.builder("legacy_warm_clouds", RenderPipeline.builder(LEGACY_OIT_WARM_CLOUDS_SNIPPET).withCull(false))
                            .withDepthBoundsModifier(depthBounds -> depthBounds
                                    .withDepthStencilState(DepthStencilState.DEFAULT)
                            ).build()
            );
    public static final OitPipelineSet LEGACY_PACK_OIT_CLOUDS =
            RenderPipelines.register(
                    OitPipelineSet.builder("pack_clouds", RenderPipeline.builder(LEGACY_OIT_CLOUDS_SNIPPET))
                            .withDepthBoundsModifier(depthBounds -> depthBounds
                                    .withDepthStencilState(DepthStencilState.DEFAULT)
                            ).build()
            );
    public static final OitPipelineSet LEGACY_PACK_OIT_CLOUDS_INSIDE =
            RenderPipelines.register(
                    OitPipelineSet.builder("pack_clouds", RenderPipeline.builder(LEGACY_OIT_CLOUDS_SNIPPET).withCull(false))
                            .withDepthBoundsModifier(depthBounds -> depthBounds
                                    .withDepthStencilState(DepthStencilState.DEFAULT)
                            ).build()
            );
    public static final RenderPipeline GAMMA = RenderPipelinesAccessor.register(
            RenderPipeline.builder(RenderPipelines.POST_PROCESSING_SNIPPET)
                    .withLocation(Legacy4J.createModLocation("pipeline/gamma"))
                    .withBindGroupLayout(BindGroupLayout.builder().withUniform("InSampler", UniformType.COMBINED_IMAGE_SAMPLER).withUniform("GammaInfo", UniformType.UNIFORM_BUFFER).build())
                    .withVertexShader("core/screenquad")
                    .withFragmentShader(Legacy4J.createModLocation("core/gamma"))
                    .withColorTargetState(ColorTargetState.DEFAULT)
                    .build()
    );


    private static OitPipelineSet oitCloudPipeline(String name, String fragmentShader, boolean cull) {
        OitPipelineSet build = RenderPipelines.register(OitPipelineSet.builder(
                name, RenderPipeline.builder(LEGACY_OIT_CLOUDS_SNIPPET)).withDepthBoundsModifier(depthBounds -> depthBounds.withDepthStencilState(DepthStencilState.DEFAULT)).build());
        return build;
    }
    private static CloudPipeline cloudPipeline(String name, String fragmentShader, boolean cull) {
        RenderPipeline.Snippet snippet = RenderPipeline.builder(RenderPipelines.CLOUDS_SNIPPET)
                .withVertexShader(Legacy4J.createModLocation("core/legacy_rendertype_clouds"))
                .withFragmentShader(Identifier.parse(fragmentShader))
                .withCull(cull)
                .buildSnippet();
        RenderPipeline depth = RenderPipelinesAccessor.register(RenderPipeline.builder(snippet)
                .withLocation(Legacy4J.createModLocation("pipeline/" + name + "_depth"))
                // TODO 26.3 GpuFormat.RGBA8_UNORM?
                .withColorTargetState(new ColorTargetState(Optional.empty(), GpuFormat.RGBA8_UNORM, ColorTargetState.WRITE_NONE))
                .withDepthStencilState(DepthStencilState.DEFAULT)
                .build());
        RenderPipeline color = RenderPipelinesAccessor.register(RenderPipeline.builder(snippet)
                .withLocation(Legacy4J.createModLocation("pipeline/" + name))
                .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
                // TODO 26.3
                .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
                .build());
        return new CloudPipeline(depth, color);
    }

    public record CloudPipeline(RenderPipeline depth, RenderPipeline color) {
    }
}
