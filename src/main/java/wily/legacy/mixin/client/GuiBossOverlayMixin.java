package wily.legacy.mixin.client;

import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiBossOverlay;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.BossInfo;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wily.legacy.client.LegacyFont;
import wily.legacy.client.LegacyOptions;
import wily.legacy.client.LegacyRenderUtil;

@Mixin(GuiBossOverlay.class)
public abstract class GuiBossOverlayMixin {
    @Unique
    private static final ResourceLocation[] BACKGROUNDS = bars("background");
    @Unique
    private static final ResourceLocation[] PROGRESSES = bars("progress");
    @Shadow
    @Final
    private static ResourceLocation GUI_BARS_TEXTURES;
    @Shadow
    @Final
    private Minecraft client;

    @Unique
    private static ResourceLocation[] bars(String type) {
        BossInfo.Color[] colors = BossInfo.Color.values();
        ResourceLocation[] textures = new ResourceLocation[colors.length];
        for (int i = 0; i < colors.length; i++) textures[i] = new ResourceLocation("legacy", "textures/gui/boss_bar/" + colors[i].name().toLowerCase(Locale.ROOT) + "_" + type + ".png");
        return textures;
    }

    @Unique
    private static BossInfo.Color legacy$color(BossInfo info) {
        return LegacyOptions.legacyPinkBossBars ? BossInfo.Color.PINK : info.getColor();
    }

    @ModifyConstant(method = "renderBossHealth", constant = @Constant(intValue = 12))
    private int legacy$barsY(int y) {
        return LegacyOptions.legacyBossBars ? Math.round(12 + 16 * LegacyOptions.hudDistance) : y;
    }

    @Redirect(method = "render(IILnet/minecraft/world/BossInfo;)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/BossInfo;getColor()Lnet/minecraft/world/BossInfo$Color;"))
    private BossInfo.Color legacy$pinkBar(BossInfo info) {
        return legacy$color(info);
    }

    @Inject(method = "render(IILnet/minecraft/world/BossInfo;)V", at = @At("HEAD"), cancellable = true)
    private void legacy$renderBar(int x, int y, BossInfo info, CallbackInfo ci) {
        if (!LegacyOptions.legacyBossBars) return;
        ci.cancel();
        int color = legacy$color(info).ordinal();
        int progress = (int) (info.getPercent() * 400);
        GlStateManager.pushMatrix();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.translate((new ScaledResolution(client).getScaledWidth() - 203) / 2.0f, y, 0.0f);
        GlStateManager.scale(0.5f, 0.5f, 1.0f);
        LegacyRenderUtil.blit(BACKGROUNDS[color], 0, 0, 406, 15);
        legacy$renderNotches(info, 0, 406, 406);
        if (progress > 0) {
            GlStateManager.translate(3.0f, 0.0f, 0.0f);
            client.getTextureManager().bindTexture(PROGRESSES[color]);
            Gui.drawModalRectWithCustomSizedTexture(0, 0, 0.0f, 0.0f, progress, 15, 400, 15);
            legacy$renderNotches(info, 5, progress, 400);
        }
        GlStateManager.disableBlend();
        GlStateManager.popMatrix();
    }

    @Unique
    private void legacy$renderNotches(BossInfo info, int v, int width, int barWidth) {
        if (info.getOverlay() == BossInfo.Overlay.PROGRESS) return;
        client.getTextureManager().bindTexture(GUI_BARS_TEXTURES);
        Gui.drawScaledCustomSizeModalRect(0, 0, 0.0f, 80 + (info.getOverlay().ordinal() - 1) * 10 + v, width * 182 / barWidth, 5, width, 15, 256.0f, 256.0f);
    }

    @Redirect(method = "renderBossHealth", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/FontRenderer;drawStringWithShadow(Ljava/lang/String;FFI)I"))
    private int legacy$drawBossName(FontRenderer font, String text, float x, float y, int color) {
        int nameColor = LegacyOptions.legacyPinkBossBars ? 0xAA00AA : color;
        if (!LegacyOptions.legacyBossBars) return font.drawStringWithShadow(text, x, y, nameColor);
        float scale = 2 / 3.0f;
        int width = font.getStringWidth(text);
        GlStateManager.pushMatrix();
        GlStateManager.translate(x + width / 2.0f, y, 0.0f);
        GlStateManager.scale(scale, scale, 1.0f);
        LegacyFont.applyShadowScale(scale, () -> font.drawStringWithShadow(text, -width / 2.0f, 0.0f, nameColor));
        GlStateManager.popMatrix();
        return width;
    }
}
