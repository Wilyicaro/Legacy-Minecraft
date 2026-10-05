package wily.legacy.mixin.client;

import net.minecraft.client.renderer.GlStateManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wily.legacy.client.LegacyClientEvents;

@Mixin(GlStateManager.class)
public abstract class GlStateManagerMixin {
    @ModifyVariable(method = "color(FFFF)V", at = @At("HEAD"), argsOnly = true, ordinal = 3)
    private static float legacy$hudAlpha(float alpha) {
        return alpha * LegacyClientEvents.hudAlpha;
    }

    @Inject(method = "disableBlend", at = @At("HEAD"), cancellable = true)
    private static void legacy$keepHudBlend(CallbackInfo ci) {
        if (LegacyClientEvents.hudAlpha < 1.0f) ci.cancel();
    }
}
