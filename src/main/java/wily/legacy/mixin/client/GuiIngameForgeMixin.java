package wily.legacy.mixin.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraftforge.client.GuiIngameForge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wily.legacy.client.LegacyOptions;
import wily.legacy.client.LegacyRenderUtil;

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

    @Redirect(method = "renderExperience", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/FontRenderer;drawString(Ljava/lang/String;III)I", remap = true))
    private int legacy$drawExperienceLevel(FontRenderer font, String text, int x, int y, int color) {
        if (color == 0) return 0;
        ScaledResolution resolution = new ScaledResolution(Minecraft.getMinecraft());
        int hudScale = LegacyOptions.hudScale;
        boolean hd = LegacyOptions.getUIMode().isHDOrLower();
        GlStateManager.pushMatrix();
        GlStateManager.translate(resolution.getScaledWidth() / 2.0f, resolution.getScaledHeight() - 36.0f, 0.0f);
        if (!hd && hudScale != 1) GlStateManager.scale(7 / 8.0f, 7 / 8.0f, 1.0f);
        float outline = hd && hudScale == 3 || !hd && hudScale == 2 || hudScale == 1 ? 0.51f : 2 / 3.0f;
        LegacyRenderUtil.drawOutlinedString(font, text, -font.getStringWidth(text) / 2, -2, 0xFF80FF20, 0xFF000000, outline);
        GlStateManager.popMatrix();
        return 0;
    }
}
