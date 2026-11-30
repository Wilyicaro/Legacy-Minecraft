package wily.legacy.mixin.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.ResourceLocation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wily.legacy.client.LegacyOptions;
import wily.legacy.client.LegacyRenderUtil;

@Mixin(targets = "net.minecraft.client.gui.inventory.GuiBeacon$Button")
public abstract class GuiBeaconButtonMixin extends GuiButton {
    @Unique
    private static final ResourceLocation BUTTON = new ResourceLocation("legacy", "textures/gui/container/beacon/button.png");
    @Unique
    private static final ResourceLocation BUTTON_DISABLED = new ResourceLocation("legacy", "textures/gui/container/beacon/button_disabled.png");
    @Unique
    private static final ResourceLocation BUTTON_HIGHLIGHTED = new ResourceLocation("legacy", "textures/gui/container/beacon/button_highlighted.png");
    @Unique
    private static final ResourceLocation BUTTON_SELECTED = new ResourceLocation("legacy", "textures/gui/container/beacon/button_selected.png");
    @Unique
    private static final ResourceLocation CONFIRM = new ResourceLocation("legacy", "textures/gui/container/beacon_check.png");
    @Shadow
    @Final
    private ResourceLocation iconTexture;
    @Shadow
    @Final
    private int iconX;
    @Shadow
    @Final
    private int iconY;
    @Shadow
    private boolean selected;

    public GuiBeaconButtonMixin(int id, int x, int y, String text) {
        super(id, x, y, text);
    }

    @Inject(method = "drawButton", at = @At("HEAD"), cancellable = true)
    private void legacy$drawButton(Minecraft mc, int mouseX, int mouseY, float partialTicks, CallbackInfo ci) {
        ci.cancel();
        if (!visible) return;
        hovered = mouseX >= x && mouseY >= y && mouseX < x + width && mouseY < y + height;
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(770, 771);
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        ResourceLocation background = !enabled ? BUTTON_DISABLED : selected ? BUTTON_SELECTED : hovered ? BUTTON_HIGHLIGHTED : BUTTON;
        LegacyRenderUtil.blitNineSlice(background, x, y, width, height, 22, 22, 1, 1, 1, 1, 1.0f);
        if (id == -1) {
            LegacyRenderUtil.blit(CONFIRM, x + (width - 14) / 2.0f, y + (height - 14) / 2.0f, 14.0f, 14.0f, 0.0f, 0.0f, 1.0f, 1.0f);
            return;
        }
        float scale = LegacyOptions.getUIMode().isSD() ? 0.5f : 1.0f;
        mc.getTextureManager().bindTexture(iconTexture);
        GlStateManager.pushMatrix();
        GlStateManager.translate(x + (width - 18 * scale) / 2.0f, y + (height - 18 * scale) / 2.0f, 0.0f);
        GlStateManager.scale(scale, scale, 1.0f);
        drawTexturedModalRect(0, 0, iconX, iconY, 18, 18);
        GlStateManager.popMatrix();
    }
}
