package wily.legacy.mixin.client;

import java.io.IOException;
import net.minecraft.client.LoadingScreenRenderer;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraftforge.fml.client.FMLClientHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wily.legacy.client.LegacyGamma;
import wily.legacy.client.LegacyLoading;
import wily.legacy.client.LegacyOptions;

@Mixin(LoadingScreenRenderer.class)
public abstract class LoadingScreenRendererMixin {
    @Shadow
    private String message;
    @Shadow
    private String currentlyDisplayedText;

    @Redirect(method = "setLoadingProgress", at = @At(value = "INVOKE", target = "Lnet/minecraftforge/fml/client/FMLClientHandler;handleLoadingScreen(Lnet/minecraft/client/gui/ScaledResolution;)Z", remap = false))
    private boolean legacy$renderLoading(FMLClientHandler handler, ScaledResolution resolution, int progress) throws IOException {
        if (handler.handleLoadingScreen(resolution)) return true;
        if (!LegacyOptions.legacyLoadingAndConnecting) return false;
        LegacyLoading.renderWorldLoading(resolution.getScaledWidth(), resolution.getScaledHeight(), currentlyDisplayedText, message, progress);
        return true;
    }

    @Inject(method = "setLoadingProgress", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;updateDisplay()V"))
    private void legacy$renderGamma(int progress, CallbackInfo ci) {
        LegacyGamma.render();
    }
}
