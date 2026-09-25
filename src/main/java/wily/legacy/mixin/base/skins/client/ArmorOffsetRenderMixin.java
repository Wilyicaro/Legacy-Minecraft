package wily.legacy.mixin.base.skins.client;

import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wily.legacy.skins.client.render.ArmorOffsetRenderContext;

@Mixin(ModelFeatureRenderer.class)
public abstract class ArmorOffsetRenderMixin {
    @SuppressWarnings("InvalidInjectorMethodSignature")
    @Inject(method = "prepareModel", at = @At("HEAD"), require = 0)
    private <S> void consoleskins$pushArmorOffsets(ModelFeatureRenderer.Submit<S> submit, CallbackInfo ci) {
        ArmorOffsetRenderContext.setRenderOffsets(((ArmorOffsetRenderContext.SubmitAccess) (Object) submit).consoleskins$getArmorOffsets());
    }

    @Inject(method = "prepareModel", at = @At("RETURN"), require = 0)
    private <S> void consoleskins$popArmorOffsets(ModelFeatureRenderer.Submit<S> submit, CallbackInfo ci) {
        ArmorOffsetRenderContext.clearRenderOffsets();
    }
}
