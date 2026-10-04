package wily.legacy.mixin.client;

import net.minecraft.client.renderer.GlStateManager;
import net.minecraftforge.client.GuiIngameForge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wily.legacy.client.LegacyOptions;

@Mixin(value = GuiIngameForge.class, remap = false)
public abstract class GuiIngameForgeMixin {
    @Inject(method = "renderToolHighlight", at = @At("HEAD"))
    private void legacy$beginToolHighlight(CallbackInfo ci) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(0.0f, LegacyOptions.getHUDOffset(), 0.0f);
    }

    @Inject(method = "renderRecordOverlay", at = @At("HEAD"))
    private void legacy$beginRecordOverlay(CallbackInfo ci) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(0.0f, LegacyOptions.getHUDOffset(), 0.0f);
    }

    @Inject(method = {"renderToolHighlight", "renderRecordOverlay"}, at = @At("RETURN"))
    private void legacy$endHud(CallbackInfo ci) {
        GlStateManager.popMatrix();
    }
}
