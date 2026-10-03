package creepereater.legacy.mixin.client;

import creepereater.legacy.client.LegacyRenderUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.render.Window;
import net.minecraft.util.math.MathHelper;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Window.class)
public abstract class WindowMixin {
    @Shadow
    @Final
    @Mutable
    private double scaledWidth;
    @Shadow
    @Final
    @Mutable
    private double scaledHeight;
    @Shadow
    private int width;
    @Shadow
    private int height;
    @Shadow
    private int scale;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void legacy$autoGuiScale(Minecraft minecraft, CallbackInfo ci) {
        if (minecraft.options.guiScale != 0) return;
        scale = LegacyRenderUtil.getAutoGuiScale();
        scaledWidth = (double) minecraft.width / scale;
        scaledHeight = (double) minecraft.height / scale;
        width = MathHelper.ceil(scaledWidth);
        height = MathHelper.ceil(scaledHeight);
    }
}
