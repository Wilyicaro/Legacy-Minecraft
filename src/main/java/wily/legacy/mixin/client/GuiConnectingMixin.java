package wily.legacy.mixin.client;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.multiplayer.GuiConnecting;
import net.minecraft.client.resources.I18n;
import net.minecraft.network.NetworkManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wily.legacy.client.LegacyLoading;
import wily.legacy.client.LegacyOptions;

@Mixin(GuiConnecting.class)
public abstract class GuiConnectingMixin extends GuiScreen {
    @Shadow
    private NetworkManager networkManager;

    @Inject(method = "drawScreen", at = @At("HEAD"), cancellable = true)
    private void legacy$renderLoading(int mouseX, int mouseY, float partialTicks, CallbackInfo ci) {
        if (!LegacyOptions.legacyLoadingAndConnecting) return;
        LegacyLoading.render(width, height, I18n.format(networkManager == null ? "connect.connecting" : "connect.authorizing"), "", -1, false);
        super.drawScreen(mouseX, mouseY, partialTicks);
        ci.cancel();
    }
}
