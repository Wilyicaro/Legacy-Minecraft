package wily.legacy.mixin.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.ResourceLocation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wily.legacy.client.LegacyRenderUtil;
import wily.legacy.client.control.ControllerManager;

@Mixin(GuiTextField.class)
public abstract class GuiTextFieldMixin {
    private static final ResourceLocation TEXT_FIELD = new ResourceLocation("legacy", "textures/gui/widget/text_field.png");
    private static final ResourceLocation TEXT_FIELD_HIGHLIGHTED = new ResourceLocation("legacy", "textures/gui/widget/text_field_highlighted.png");

    @Shadow
    @Final
    private FontRenderer fontRenderer;
    @Shadow
    private String text;
    @Shadow
    private int lineScrollOffset;
    @Shadow
    private int selectionEnd;

    @Shadow
    public abstract boolean isFocused();

    @Shadow
    public abstract int getWidth();

    @Inject(method = "setSelectionPos", at = @At("TAIL"))
    private void legacy$keepSelectionVisible(int position, CallbackInfo ci) {
        if (fontRenderer == null) return;
        while (lineScrollOffset < selectionEnd && selectionEnd > lineScrollOffset + fontRenderer.trimStringToWidth(text.substring(lineScrollOffset), getWidth()).length()) lineScrollOffset++;
    }

    @ModifyConstant(method = "<init>", constant = @Constant(intValue = 14737632))
    private int legacy$whiteText(int color) {
        return 0xFFFFFF;
    }

    @Redirect(method = "drawTextBox", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiTextField;drawRect(IIIII)V", ordinal = 0))
    private void legacy$drawBackground(int left, int top, int right, int bottom, int color) {
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        LegacyRenderUtil.blitNineSlice(TEXT_FIELD, left + 1, top + 1, right - left - 2, bottom - top - 2, 200, 20, 1, 1, 1, 1, 1.0f);
        int[] mouse = ControllerManager.getInstance().getVirtualMouse(Minecraft.getMinecraft().currentScreen);
        boolean selected = mouse != null && mouse[0] >= left && mouse[1] >= top && mouse[0] < right && mouse[1] < bottom;
        if (isFocused() || selected) LegacyRenderUtil.blitNineSlice(TEXT_FIELD_HIGHLIGHTED, left, top, right - left, bottom - top, 202, 22, 2, 2, 2, 2, 1.0f);
    }

    @Redirect(method = "drawTextBox", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiTextField;drawRect(IIIII)V", ordinal = 1))
    private void legacy$skipFill(int left, int top, int right, int bottom, int color) {
    }
}
