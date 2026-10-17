package wily.legacy.mixin.client;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.gui.FontRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;
import wily.legacy.client.LegacyFont;

@Mixin(FontRenderer.class)
public class FontRendererMixin {
	@ModifyVariable(method = "renderString", at = @At(value = "STORE", ordinal = 1), argsOnly = true)
	private int modifyShadowColor(int color, @Local(argsOnly = true) boolean shadow) {
		return shadow && LegacyFont.isEnabled() ? 0xFF000000 : color;
	}

	@ModifyArgs(method = "drawString(Ljava/lang/String;FFIZ)I", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/FontRenderer;renderString(Ljava/lang/String;FFIZ)I", ordinal = 0))
	private void modifyShadowOffset(Args args, String text, float x, float y, int color, boolean dropShadow) {
		if (!LegacyFont.isEnabled()) return;
		args.set(1, x + LegacyFont.getShadowOffset());
		args.set(2, y + LegacyFont.getShadowOffset());
	}
}
