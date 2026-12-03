package wily.legacy.mixin.client;

import java.util.Deque;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.gui.toasts.GuiToast;
import net.minecraft.client.gui.toasts.IToast;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wily.legacy.client.LegacyToasts;
import wily.legacy.client.ScreenshotToast;

@Mixin(GuiToast.class)
public abstract class GuiToastMixin {
    @Redirect(method = "drawToast", at = @At(value = "INVOKE", target = "Ljava/util/Deque;isEmpty()Z"))
    private boolean legacy$waitForExclusiveToast(Deque<IToast> queue) {
        return queue.isEmpty() || LegacyToasts.shouldWait((GuiToast) (Object) this, queue.peekFirst());
    }

    @Inject(method = "drawToast", at = @At("TAIL"))
    private void legacy$drawScreenshotToast(ScaledResolution resolution, CallbackInfo ci) {
        ScreenshotToast.render(resolution);
    }
}
