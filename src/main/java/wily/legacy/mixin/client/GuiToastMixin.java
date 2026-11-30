package wily.legacy.mixin.client;

import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.gui.toasts.GuiToast;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wily.legacy.client.ScreenshotToast;

@Mixin(GuiToast.class)
public abstract class GuiToastMixin {
    @Inject(method = "drawToast", at = @At("TAIL"))
    private void legacy$drawScreenshotToast(ScaledResolution resolution, CallbackInfo ci) {
        ScreenshotToast.render(resolution);
    }
}
