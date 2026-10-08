package wily.legacy.mixin.client;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiScreenWorking;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wily.legacy.client.LegacyLoading;
import wily.legacy.client.LegacyOptions;

@Mixin(GuiScreenWorking.class)
public abstract class GuiScreenWorkingMixin extends GuiScreen {
    @Shadow
    private String title;
    @Shadow
    private String stage;
    @Shadow
    private int progress;
    @Shadow
    private boolean doneWorking;

    @Inject(method = "drawScreen", at = @At("HEAD"), cancellable = true)
    private void legacy$renderLoading(int mouseX, int mouseY, float partialTicks, CallbackInfo ci) {
        if (doneWorking || !LegacyOptions.legacyLoadingAndConnecting) return;
        LegacyLoading.renderWorking(width, height, title, stage, progress);
        ci.cancel();
    }
}
