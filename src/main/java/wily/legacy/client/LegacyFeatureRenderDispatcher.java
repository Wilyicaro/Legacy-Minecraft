package wily.legacy.client;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import net.minecraft.client.renderer.rendertype.RenderType;

import java.util.function.BiFunction;
import java.util.function.Function;

public interface LegacyFeatureRenderDispatcher {
    static LegacyFeatureRenderDispatcher of(FeatureRenderDispatcher dispatcher) {
        return (LegacyFeatureRenderDispatcher) dispatcher;
    }

    BiFunction<SubmitNodeCollector, RenderType, RenderType> getMap();
    void setMap(BiFunction<SubmitNodeCollector, RenderType, RenderType> biFunction);
}
