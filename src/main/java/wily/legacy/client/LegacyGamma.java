package wily.legacy.client;


import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MappableRingBuffer;
import net.minecraft.util.profiling.Profiler;
import net.minecraft.util.profiling.ProfilerFiller;

import java.util.Optional;
import java.util.OptionalDouble;
import java.util.OptionalInt;

public class LegacyGamma implements AutoCloseable {
    private final MappableRingBuffer ubo;
    private GpuTexture inputTexture;
    private GpuTextureView inputView;

    public LegacyGamma() {
        ubo = new MappableRingBuffer(() -> "gamma SamplerInfo", 130, 4);
    }

    public void render() {
        float value = LegacyOptions.legacyGamma.get().floatValue();
        CommandEncoder commandEncoder = RenderSystem.getDevice().createCommandEncoder();
        try (GpuBufferSlice.MappedView mappedView = this.ubo.currentBuffer().slice().map(false, true)) {
            Std140Builder.intoBuffer(mappedView.data()).putFloat(value * 1.5f + 0.5f);
        }

        RenderTarget target = Minecraft.getInstance().gameRenderer.mainRenderTarget();
        resizeInput(target);
        commandEncoder.copyTextureToTexture(target.getColorTexture(), inputTexture, 0, 0, 0, 0, 0, target.width, target.height);
        commandEncoder.clearDepthTexture(target.getDepthTexture(), 1.0);
        ProfilerFiller profilerFiller = Profiler.get();
        profilerFiller.push("legacyGamma");
        try (RenderPass renderPass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "Display Legacy Gamma", target.getColorTextureView(), Optional.empty(), target.hasDepth() ? target.getDepthTextureView() : null, OptionalDouble.empty())) {
            renderPass.setPipeline(RenderSystem.getCompiledPipeline(LegacyRenderPipelines.GAMMA));
            RenderSystem.bindDefaultUniforms(renderPass);
            renderPass.setUniform("InSampler", inputView, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
            renderPass.setUniform("GammaInfo", this.ubo.currentBuffer());
            renderPass.draw(3, 1, 0, 0);
        }
        this.ubo.rotate();
        profilerFiller.pop();
    }

    private void resizeInput(RenderTarget target) {
        if (inputTexture != null && inputTexture.getWidth(0) == target.width && inputTexture.getHeight(0) == target.height) {
            return;
        }

        closeInput();
        inputTexture = RenderSystem.getDevice().createTexture(
            "legacy gamma input",
            GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING,
            target.getColorTexture().getFormat(),
            target.width,
            target.height,
            1,
            1
        );
        inputView = RenderSystem.getDevice().createTextureView(inputTexture);
    }

    private void closeInput() {
        if (inputView != null) {
            inputView.close();
            inputView = null;
        }
        if (inputTexture != null) {
            inputTexture.close();
            inputTexture = null;
        }
    }

    @Override
    public void close() {
        closeInput();
        ubo.close();
    }
}
