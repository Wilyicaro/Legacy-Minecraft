package creepereater.legacy.mixin.client;

import creepereater.legacy.client.LegacyRenderUtil;
import creepereater.legacy.client.screen.HelpAndOptionsScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.menu.TitleScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.render.TextRenderer;
import net.minecraft.client.render.platform.GlStateManager;
import net.minecraft.client.resource.language.I18n;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(TitleScreen.class)
public abstract class TitleScreenMixin extends Screen {
    @Unique
    private int legacy$nextButtonY;

    @Inject(method = "init", at = @At("TAIL"))
    private void legacy$initButtons(CallbackInfo ci) {
        buttons.clear();
        legacy$nextButtonY = LegacyRenderUtil.getMenuTop(height);
        boolean demo = minecraft.isDemo();
        legacy$addButton(demo ? 11 : 1, "legacy.menu.play_game");
        if (!demo) legacy$addButton(2, "menu.multiplayer");
        legacy$addButton(5, "options.language");
        legacy$addButton(0, "menu.options");
        legacy$addButton(4, "menu.quit");
    }

    @Unique
    private void legacy$addButton(int id, String key) {
        buttons.add(LegacyRenderUtil.createMenuButton(id, width, legacy$nextButtonY, I18n.translate(key)));
        legacy$nextButtonY += LegacyRenderUtil.getMenuButtonPitch();
    }

    @Inject(method = "buttonClicked", at = @At("HEAD"), cancellable = true)
    private void legacy$openHelpAndOptions(ButtonWidget button, CallbackInfo ci) {
        if (button.id == 0) {
            minecraft.openScreen(new HelpAndOptionsScreen(this));
            ci.cancel();
        }
    }

    @Inject(method = "drawBackground", at = @At("HEAD"), cancellable = true)
    private void legacy$renderPanorama(int mouseX, int mouseY, float delta, CallbackInfo ci) {
        LegacyRenderUtil.renderLegacyPanorama(width, height);
        ci.cancel();
    }

    @Redirect(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screen/menu/TitleScreen;fillGradient(IIIIII)V"))
    private void legacy$skipVignette(TitleScreen screen, int x1, int y1, int x2, int y2, int startColor, int endColor) {
    }

    @Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/texture/TextureManager;bind(Lnet/minecraft/resource/Identifier;)V", ordinal = 0))
    private void legacy$scaleLogo(int mouseX, int mouseY, float delta, CallbackInfo ci) {
        float scale = LegacyRenderUtil.getLogoScale();
        GlStateManager.pushMatrix();
        if (scale != 1.0f) {
            GlStateManager.translatef(width / 2.0f, 5.0f, 0.0f);
            GlStateManager.scalef(scale, scale, 1.0f);
            GlStateManager.translatef(-width / 2.0f, -30.0f, 0.0f);
        }
    }

    @Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screen/menu/TitleScreen;drawTexture(IIFFIIFF)V", shift = At.Shift.AFTER))
    private void legacy$endLogo(int mouseX, int mouseY, float delta, CallbackInfo ci) {
        GlStateManager.popMatrix();
    }

    @Redirect(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/platform/GlStateManager;translatef(FFF)V"))
    private void legacy$moveSplash(float x, float y, float z) {
        boolean sd = LegacyRenderUtil.isSD();
        GlStateManager.translatef(x + (sd ? -12.0f : 33.0f), y - (sd ? 31.0f : 1.0f), z);
    }

    @Redirect(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/platform/GlStateManager;scalef(FFF)V"))
    private void legacy$scaleSplash(float x, float y, float z) {
        float scale = LegacyRenderUtil.isSD() ? 0.75f : 1.5f;
        GlStateManager.scalef(x * scale, y * scale, z);
    }

    @Redirect(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screen/menu/TitleScreen;drawString(Lnet/minecraft/client/render/TextRenderer;Ljava/lang/String;III)V", ordinal = 0))
    private void legacy$skipVersionText(TitleScreen screen, TextRenderer textRenderer, String text, int x, int y, int color) {
    }

    @Inject(method = "areRealmsNotificationsEnabled", at = @At("HEAD"), cancellable = true)
    private void legacy$disableRealmsNotifications(CallbackInfoReturnable<Boolean> cir) {
        cir.setReturnValue(false);
    }
}
