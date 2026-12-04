package wily.legacy.mixin.client;

import wily.legacy.client.control.ControlTooltips;
import wily.legacy.client.LegacyFont;
import wily.legacy.client.LegacyOptions;
import wily.legacy.client.LegacyRenderUtil;
import wily.legacy.client.screen.ExitConfirmationScreen;
import wily.legacy.client.screen.GlobalLeaderboardsScreen;
import wily.legacy.client.screen.HelpAndOptionsScreen;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraftforge.client.gui.NotificationModUpdateScreen;
import net.minecraftforge.fml.common.FMLCommonHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GuiMainMenu.class)
public abstract class GuiMainMenuMixin extends GuiScreen implements ControlTooltips.Provider {
    @Shadow(remap = false)
    private GuiButton modButton;
    @Shadow(remap = false)
    private NotificationModUpdateScreen modUpdateNotification;
    @Unique
    private int legacy$nextButtonY;

    @Inject(method = "initGui", at = @At("TAIL"))
    private void legacy$initButtons(CallbackInfo ci) {
        buttonList.clear();
        legacy$nextButtonY = LegacyRenderUtil.getMenuTop(height);
        boolean demo = mc.isDemo();
        legacy$addButton(demo ? 11 : 1, "legacy.menu.play_game");
        legacy$addButton(100, "legacy.menu.leaderboards");
        modButton = legacy$addButton(6, "fml.menu.mods");
        legacy$addButton(5, "options.language");
        legacy$addButton(0, "legacy.menu.help_and_options");
        legacy$addButton(4, "menu.quit");
        modUpdateNotification = NotificationModUpdateScreen.init((GuiMainMenu) (Object) this, modButton);
    }

    @Unique
    private GuiButton legacy$addButton(int id, String key) {
        GuiButton button = LegacyRenderUtil.createMenuButton(id, width, legacy$nextButtonY, I18n.format(key));
        buttonList.add(button);
        legacy$nextButtonY += LegacyRenderUtil.getMenuButtonPitch();
        return button;
    }

    @Inject(method = "actionPerformed", at = @At("HEAD"), cancellable = true)
    private void legacy$openHelpAndOptions(GuiButton button, CallbackInfo ci) {
        if (button.id == 0) {
            mc.displayGuiScreen(new HelpAndOptionsScreen(this));
            ci.cancel();
        } else if (button.id == 100) {
            mc.displayGuiScreen(new GlobalLeaderboardsScreen(this));
            ci.cancel();
        } else if (button.id == 4) {
            mc.displayGuiScreen(new ExitConfirmationScreen(this));
            ci.cancel();
        }
    }

    @Inject(method = "renderSkybox", at = @At("HEAD"), cancellable = true)
    private void legacy$renderPanorama(int mouseX, int mouseY, float partialTicks, CallbackInfo ci) {
        LegacyRenderUtil.renderLegacyPanorama(width, height);
        ci.cancel();
    }

    @Redirect(method = "drawScreen", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiMainMenu;drawGradientRect(IIIIII)V"))
    private void legacy$skipVignette(GuiMainMenu screen, int left, int top, int right, int bottom, int startColor, int endColor) {
    }

    @Inject(method = "drawScreen", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/texture/TextureManager;bindTexture(Lnet/minecraft/util/ResourceLocation;)V", ordinal = 0))
    private void legacy$scaleLogo(int mouseX, int mouseY, float partialTicks, CallbackInfo ci) {
        float scale = LegacyRenderUtil.getLogoScale();
        GlStateManager.pushMatrix();
        if (scale != 1.0f) {
            GlStateManager.translate(width / 2.0f, 5.0f, 0.0f);
            GlStateManager.scale(scale, scale, 1.0f);
            GlStateManager.translate(-width / 2.0f, -30.0f, 0.0f);
        }
    }

    @Inject(method = "drawScreen", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiMainMenu;drawModalRectWithCustomSizedTexture(IIFFIIFF)V", shift = At.Shift.AFTER))
    private void legacy$endLogo(int mouseX, int mouseY, float partialTicks, CallbackInfo ci) {
        GlStateManager.popMatrix();
    }

    @Redirect(method = "drawScreen", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GlStateManager;translate(FFF)V"))
    private void legacy$moveSplash(float x, float y, float z) {
        boolean sd = LegacyOptions.getUIMode().isSD();;
        GlStateManager.translate(x + (sd ? -12.0f : 33.0f), y - (sd ? 31.0f : 1.0f), z);
		LegacyFont.disable();
    }

    @Redirect(method = "drawScreen", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GlStateManager;scale(FFF)V"))
    private void legacy$scaleSplash(float x, float y, float z) {
        float scale = LegacyOptions.getUIMode().isSD() ? 0.75f : 1.5f;
        GlStateManager.scale(x * scale, y * scale, z);
    }

	@Inject(method = "drawScreen", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiMainMenu;drawCenteredString(Lnet/minecraft/client/gui/FontRenderer;Ljava/lang/String;III)V", shift = At.Shift.AFTER))
	private void drawScreen(int mouseX, int mouseY, float partialTicks, CallbackInfo ci) {
		LegacyFont.enable();
	}

    @Redirect(method = "drawScreen", at = @At(value = "INVOKE", target = "Lnet/minecraftforge/fml/common/FMLCommonHandler;getBrandings(Z)Ljava/util/List;", remap = false))
    private List<String> legacy$skipVersionText(FMLCommonHandler handler, boolean includeMinecraft) {
        return LegacyOptions.titleScreenVersionText ? handler.getBrandings(includeMinecraft) : Collections.emptyList();
    }

    @Inject(method = "areRealmsNotificationsEnabled", at = @At("HEAD"), cancellable = true)
    private void legacy$disableRealmsNotifications(CallbackInfoReturnable<Boolean> cir) {
        cir.setReturnValue(false);
    }

    @Override
    public void addControlTooltips(List<ControlTooltips.Entry> tooltips) {
        ControlTooltips.addSelect(tooltips, buttonList);
    }
}
