package wily.legacy.mixin.client;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.RenderItem;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import wily.legacy.client.LegacyClientEvents;
import wily.legacy.client.LegacyFont;
import wily.legacy.client.LegacyRenderUtil;

@Mixin(RenderItem.class)
public abstract class RenderItemMixin {
    @ModifyArg(method = "renderQuads", at = @At(value = "INVOKE", target = "Lnet/minecraftforge/client/model/pipeline/LightUtil;renderQuadColor(Lnet/minecraft/client/renderer/BufferBuilder;Lnet/minecraft/client/renderer/block/model/BakedQuad;I)V", remap = false), index = 2)
    private int legacy$fadeItem(int color) {
        float alpha = LegacyClientEvents.hudAlpha;
        return alpha >= 1.0f ? color : color & 0xFFFFFF | Math.round((color >>> 24) * alpha) << 24;
    }

    @ModifyArg(method = "renderEffect", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/RenderItem;renderModel(Lnet/minecraft/client/renderer/block/model/IBakedModel;I)V"), index = 1)
    private int legacy$fadeGlint(int color) {
        float alpha = LegacyClientEvents.hudAlpha;
        return alpha >= 1.0f ? color : color & 0xFF000000 | (int) ((color >> 16 & 255) * alpha) << 16 | (int) ((color >> 8 & 255) * alpha) << 8 | (int) ((color & 255) * alpha);
    }

    @ModifyVariable(method = "draw", at = @At("HEAD"), argsOnly = true, ordinal = 7)
    private int legacy$fadeOverlay(int alpha) {
        return Math.round(alpha * LegacyClientEvents.hudAlpha);
    }

	@WrapMethod(method = "renderItemOverlayIntoGUI")
	private void renderItemOverlayIntoGUI(FontRenderer fr, ItemStack stack, int xPosition, int yPosition, String text, Operation<Void> original) {
		LegacyFont.disable();
		original.call(fr, stack, xPosition, yPosition, text);
		LegacyRenderUtil.renderPotionLevel(xPosition, yPosition, stack);
		LegacyFont.enable();
	}
}
