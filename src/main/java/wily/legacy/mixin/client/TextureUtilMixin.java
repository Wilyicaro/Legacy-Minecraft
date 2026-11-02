package wily.legacy.mixin.client;

import net.minecraft.client.renderer.texture.TextureUtil;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import wily.legacy.client.LegacyOptions;

@Mixin(TextureUtil.class)
public abstract class TextureUtilMixin {
    @Inject(method = "blendColors", at = @At("HEAD"), cancellable = true)
    private static void legacy$nearestMipmapScaling(int col0, int col1, int col2, int col3, boolean alpha, CallbackInfoReturnable<Integer> cir) {
        if (LegacyOptions.nearestMipmapScaling) cir.setReturnValue(col3);
    }
}
