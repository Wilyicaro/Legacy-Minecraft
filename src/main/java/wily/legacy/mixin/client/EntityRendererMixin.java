package wily.legacy.mixin.client;

import wily.legacy.client.LegacyGamma;
import wily.legacy.client.LegacyNameTag;
import wily.legacy.client.LegacyOptions;
import wily.legacy.client.LegacySaveCache;
import wily.legacy.client.LegacyTips;
import wily.legacy.client.LegacyWater;
import wily.legacy.client.control.ControllerManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.server.integrated.IntegratedServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderer.class)
public abstract class EntityRendererMixin {
    @Inject(method = "updateCameraAndRender", at = @At("TAIL"))
    private void legacy$renderGamma(float partialTicks, long nanoTime, CallbackInfo ci) {
        LegacyWater.init();
        LegacyGamma.render();
    }

    @Inject(method = "updateCameraAndRender", at = @At(value = "INVOKE", target = "Lnet/minecraftforge/client/ForgeHooksClient;drawScreen(Lnet/minecraft/client/gui/GuiScreen;IIF)V", remap = false))
    private void legacy$slideScreenForTip(float partialTicks, long nanoTime, CallbackInfo ci) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(LegacyTips.getSlideOffset(Minecraft.getMinecraft().currentScreen), 0.0f, 0.0f);
    }

    @ModifyArg(method = "updateCameraAndRender", at = @At(value = "INVOKE", target = "Lnet/minecraftforge/client/ForgeHooksClient;drawScreen(Lnet/minecraft/client/gui/GuiScreen;IIF)V", remap = false), index = 1)
    private int legacy$slideMouseForTip(int mouseX) {
        GuiScreen screen = Minecraft.getMinecraft().currentScreen;
        int[] virtualMouse = ControllerManager.getInstance().getVirtualMouse(screen);
        return virtualMouse != null ? virtualMouse[0] : mouseX - LegacyTips.getSlideShift(screen);
    }

    @ModifyArg(method = "updateCameraAndRender", at = @At(value = "INVOKE", target = "Lnet/minecraftforge/client/ForgeHooksClient;drawScreen(Lnet/minecraft/client/gui/GuiScreen;IIF)V", remap = false), index = 2)
    private int legacy$controllerMouseY(int mouseY) {
        int[] virtualMouse = ControllerManager.getInstance().getVirtualMouse(Minecraft.getMinecraft().currentScreen);
        return virtualMouse != null ? virtualMouse[1] : mouseY;
    }

    @Inject(method = "updateCameraAndRender", at = @At(value = "INVOKE", target = "Lnet/minecraftforge/client/ForgeHooksClient;drawScreen(Lnet/minecraft/client/gui/GuiScreen;IIF)V", shift = At.Shift.AFTER, remap = false))
    private void legacy$endScreenSlide(float partialTicks, long nanoTime, CallbackInfo ci) {
        GlStateManager.popMatrix();
    }

    @Redirect(method = {"updateCameraAndRender", "createWorldIcon"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/server/integrated/IntegratedServer;isWorldIconSet()Z"))
    private boolean legacy$retakeWorldIcon(IntegratedServer server) {
        return server.isWorldIconSet() && !LegacySaveCache.isRetakingWorldIcon();
    }

    @Inject(method = "createWorldIcon", at = @At(value = "INVOKE", target = "Ljavax/imageio/ImageIO;write(Ljava/awt/image/RenderedImage;Ljava/lang/String;Ljava/io/File;)Z", shift = At.Shift.AFTER, remap = false))
    private void legacy$worldIconTaken(CallbackInfo ci) {
        LegacySaveCache.onWorldIconTaken();
    }

    @ModifyArg(method = "setupFog", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GlStateManager;setFogStart(F)V", ordinal = 3))
    private float legacy$terrainFogStart(float start) {
        return LegacyOptions.overrideTerrainFogStart ? LegacyOptions.getTerrainFogStart() * 16.0f : start;
    }

    @ModifyArg(method = "setupFog", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GlStateManager;setFogEnd(F)V", ordinal = 3))
    private float legacy$terrainFogEnd(float end) {
        return LegacyOptions.overrideTerrainFogEnd ? LegacyOptions.terrainFogEnd * 16.0f : end;
    }

    @ModifyArg(method = "setupFog", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GlStateManager;setFogEnd(F)V", ordinal = 2))
    private float legacy$skyFogEnd(float end) {
        return LegacyOptions.overrideTerrainFogEnd ? Math.min(LegacyOptions.terrainFogEnd * 16.0f, end) : end;
    }

    @Redirect(method = "drawNameplate", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/BufferBuilder;color(FFFF)Lnet/minecraft/client/renderer/BufferBuilder;"))
    private static BufferBuilder legacy$nameTagBackground(BufferBuilder buffer, float red, float green, float blue, float alpha, FontRenderer font, String text, float x, float y, float z, int verticalShift, float viewerYaw, float viewerPitch, boolean isThirdPersonFrontal, boolean isSneaking) {
        return LegacyNameTag.colorBackground(buffer, red, green, blue, alpha, x, y, z);
    }

    @Inject(method = "drawNameplate", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/Tessellator;draw()V", shift = At.Shift.AFTER))
    private static void legacy$nameTagBorder(FontRenderer font, String text, float x, float y, float z, int verticalShift, float viewerYaw, float viewerPitch, boolean isThirdPersonFrontal, boolean isSneaking, CallbackInfo ci) {
        LegacyNameTag.renderBorder(font, text, x, y, z, verticalShift);
    }
}
