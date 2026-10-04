package wily.legacy.mixin.client;

import wily.legacy.client.LegacyRenderUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.util.math.MathHelper;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ScaledResolution.class)
public abstract class ScaledResolutionMixin {
    @Shadow
    @Final
    @Mutable
    private double scaledWidthD;
    @Shadow
    @Final
    @Mutable
    private double scaledHeightD;
    @Shadow
    private int scaledWidth;
    @Shadow
    private int scaledHeight;
    @Shadow
    private int scaleFactor;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void legacy$autoGuiScale(Minecraft minecraft, CallbackInfo ci) {
        if (minecraft.gameSettings.guiScale != 0) return;
        scaleFactor = LegacyRenderUtil.getAutoGuiScale();
        scaledWidthD = (double) minecraft.displayWidth / scaleFactor;
        scaledHeightD = (double) minecraft.displayHeight / scaleFactor;
        scaledWidth = MathHelper.ceil(scaledWidthD);
        scaledHeight = MathHelper.ceil(scaledHeightD);
    }
}
