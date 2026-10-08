package wily.legacy.mixin.client;

import net.minecraft.client.gui.GuiDownloadTerrain;
import net.minecraft.client.gui.GuiScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wily.legacy.client.LegacyLoading;
import wily.legacy.client.LegacyOptions;

@Mixin(GuiDownloadTerrain.class)
public abstract class GuiDownloadTerrainMixin extends GuiScreen {
    @Inject(method = "drawScreen", at = @At("HEAD"), cancellable = true)
    private void legacy$renderLoading(int mouseX, int mouseY, float partialTicks, CallbackInfo ci) {
        if (!LegacyOptions.legacyLoadingAndConnecting) return;
        LegacyLoading.renderTerrain(width, height);
        ci.cancel();
    }
}
