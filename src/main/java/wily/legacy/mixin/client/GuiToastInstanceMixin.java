package wily.legacy.mixin.client;

import net.minecraft.client.gui.toasts.IToast;
import net.minecraft.client.renderer.GlStateManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import wily.legacy.client.LegacyToasts;

@Mixin(targets = "net.minecraft.client.gui.toasts.GuiToast$ToastInstance")
public abstract class GuiToastInstanceMixin implements LegacyToasts.Instance {
    @Shadow
    @Final
    private IToast toast;

    @Redirect(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GlStateManager;translate(FFF)V"))
    private void legacy$centerToast(float x, float y, float z, int screenWidth, int slot) {
        float visibility = (screenWidth - x) / 160.0f;
        int height = LegacyToasts.getHeight(toast);
        GlStateManager.translate((screenWidth - LegacyToasts.getWidth(toast)) / 2.0f, LegacyToasts.getY(height, slot, visibility), z);
    }

    @Override
    public IToast legacy$getToast() {
        return toast;
    }
}
