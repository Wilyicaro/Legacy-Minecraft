package wily.legacy.mixin.client;

import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.advancements.FrameType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.toasts.AdvancementToast;
import net.minecraft.client.gui.toasts.GuiToast;
import net.minecraft.client.gui.toasts.IToast;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.math.MathHelper;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import wily.legacy.client.LegacyRenderUtil;
import wily.legacy.client.LegacyToasts;
import wily.legacy.client.ui.UIText;

@Mixin(AdvancementToast.class)
public abstract class AdvancementToastMixin implements LegacyToasts.Sized, LegacyToasts.AdvancementHolder {
    @Shadow
    @Final
    private Advancement advancement;
    @Shadow
    private boolean hasPlayedSound;

    @Inject(method = "draw", at = @At("HEAD"), cancellable = true)
    private void legacy$draw(GuiToast toastGui, long delta, CallbackInfoReturnable<IToast.Visibility> cir) {
        DisplayInfo info = advancement.getDisplay();
        if (info == null) {
            cir.setReturnValue(IToast.Visibility.HIDE);
            return;
        }
        Minecraft minecraft = toastGui.getMinecraft();
        FontRenderer font = minecraft.fontRenderer;
        int width = legacy$getWidth();
        int height = legacy$getHeight();
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        LegacyRenderUtil.renderPointerPanel(0, 0, width, height);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        if (delta < 1500L) {
            String frame = legacy$getFrameName(info);
            int color = info.getFrame() == FrameType.CHALLENGE ? 0xFF88FF : 0xFFFF00;
            font.drawStringWithShadow(frame, (width - font.getStringWidth(frame)) / 2, height - 18, color | legacy$getAlpha(1500L - delta, 255) | 0x4000000);
        } else {
            UIText holdToView = LegacyToasts.holdToView();
            holdToView.draw((width - holdToView.width()) / 2, height - 18, 0xFFFFFF | legacy$getAlpha(delta - 1500L, 252) | 0x4000000, true);
        }
        String title = info.getTitle().getFormattedText();
        GlStateManager.pushMatrix();
        GlStateManager.translate((width - font.getStringWidth(title) * 1.5f) / 2, 10.0f, 0.0f);
        GlStateManager.scale(1.5f, 1.5f, 1.0f);
        font.drawStringWithShadow(title, 0, 0, 0xFFFFFF);
        GlStateManager.popMatrix();
        if (!hasPlayedSound && delta > 0L) {
            hasPlayedSound = true;
            if (info.getFrame() == FrameType.CHALLENGE) minecraft.getSoundHandler().playSound(PositionedSoundRecord.getRecord(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.0f));
        }
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        if (minecraft.player != null) {
            minecraft.getTextureManager().bindTexture(minecraft.player.getLocationSkin());
            Gui.drawScaledCustomSizeModalRect(7, (height - 32) / 2, 8.0f, 8.0f, 8, 8, 32, 32, 64.0f, 64.0f);
            Gui.drawScaledCustomSizeModalRect(7, (height - 32) / 2, 40.0f, 8.0f, 8, 8, 32, 32, 64.0f, 64.0f);
        }
        LegacyRenderUtil.renderPanel(width - 38, (height - 28) / 2, 28, 28, false);
        RenderHelper.enableGUIStandardItemLighting();
        minecraft.getRenderItem().renderItemAndEffectIntoGUI(null, info.getIcon(), width - 32, (height - 16) / 2);
        RenderHelper.disableStandardItemLighting();
        cir.setReturnValue(delta >= 5000L ? IToast.Visibility.HIDE : IToast.Visibility.SHOW);
    }

    @Unique
    private static String legacy$getFrameName(DisplayInfo info) {
        return I18n.format("advancements.toast." + info.getFrame().getName());
    }

    @Unique
    private static int legacy$getAlpha(long time, int max) {
        return MathHelper.floor(MathHelper.clamp(time / 300.0f, 0.0f, 1.0f) * max) << 24;
    }

    @Override
    public int legacy$getWidth() {
        DisplayInfo info = advancement.getDisplay();
        if (info == null) return 82;
        FontRenderer font = Minecraft.getMinecraft().fontRenderer;
        return 82 + Math.max(LegacyToasts.holdToView().width(), Math.max(font.getStringWidth(info.getTitle().getFormattedText()) * 3 / 2, font.getStringWidth(legacy$getFrameName(info))));
    }

    @Override
    public int legacy$getHeight() {
        return 46;
    }

    @Override
    public Advancement legacy$getAdvancement() {
        return advancement;
    }
}
