package wily.legacy.mixin.client;

import wily.legacy.client.LegacyRenderUtil;
import net.minecraft.client.gui.GuiButton;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(GuiButton.class)
public abstract class GuiButtonMixin {
    @Redirect(method = "drawButton", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiButton;drawTexturedModalRect(IIIIII)V", ordinal = 0))
    private void legacy$renderButton(GuiButton button, int x, int y, int u, int v, int halfWidth, int height) {
        LegacyRenderUtil.renderButton(x, y, button.width, height, v == 86, v == 46 ? 0.8f : 1.0f);
    }

    @Redirect(method = "drawButton", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiButton;drawTexturedModalRect(IIIIII)V", ordinal = 1))
    private void legacy$skipRightHalf(GuiButton button, int x, int y, int u, int v, int halfWidth, int height) {
    }

    @ModifyArg(method = "drawButton", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiButton;drawCenteredString(Lnet/minecraft/client/gui/FontRenderer;Ljava/lang/String;III)V"), index = 4)
    private int legacy$textColor(int color) {
        return color == 0xE0E0E0 ? 0xFFFFFF : color == 0xFFFFA0 ? 0xFFFF00 : color;
    }
}
