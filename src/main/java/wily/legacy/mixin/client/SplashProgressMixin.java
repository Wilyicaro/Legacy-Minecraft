package wily.legacy.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wily.legacy.client.LegacyIntro;

@Pseudo
@Mixin(targets = "net.minecraftforge.fml.client.SplashProgress$2", remap = false)
public abstract class SplashProgressMixin {
    @Inject(method = "run", at = @At(value = "INVOKE", target = "Ljava/util/concurrent/Semaphore;acquireUninterruptibly()V"), require = 0)
    private void legacy$renderIntro(CallbackInfo ci) {
        LegacyIntro.renderSplash();
    }
}
