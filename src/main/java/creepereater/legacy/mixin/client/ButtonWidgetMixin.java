package creepereater.legacy.mixin.client;

import creepereater.legacy.client.LegacyRenderUtil;
import net.minecraft.client.gui.widget.ButtonWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ButtonWidget.class)
public abstract class ButtonWidgetMixin {
    @Redirect(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/widget/ButtonWidget;drawTexture(IIIIII)V", ordinal = 0))
    private void legacy$renderButton(ButtonWidget button, int x, int y, int u, int v, int halfWidth, int height) {
        LegacyRenderUtil.renderButton(x, y, button.getWidth(), height, v == 86, v == 46 ? 0.8f : 1.0f);
    }

    @Redirect(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/widget/ButtonWidget;drawTexture(IIIIII)V", ordinal = 1))
    private void legacy$skipRightHalf(ButtonWidget button, int x, int y, int u, int v, int halfWidth, int height) {
    }

    @ModifyArg(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/widget/ButtonWidget;drawCenteredString(Lnet/minecraft/client/render/TextRenderer;Ljava/lang/String;III)V"), index = 4)
    private int legacy$textColor(int color) {
        return color == 0xE0E0E0 ? 0xFFFFFF : color == 0xFFFFA0 ? 0xFFFF00 : color;
    }
}
