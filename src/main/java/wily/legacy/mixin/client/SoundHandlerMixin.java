package wily.legacy.mixin.client;

import net.minecraft.client.audio.SoundHandler;
import net.minecraft.client.audio.SoundManager;
import net.minecraft.util.SoundCategory;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wily.legacy.client.LegacyOptions;

@Mixin(SoundHandler.class)
public abstract class SoundHandlerMixin {
    @Shadow
    @Final
    private SoundManager sndManager;

    @Inject(method = "setSoundLevel", at = @At("HEAD"), cancellable = true)
    private void legacy$keepMusicPlaying(SoundCategory category, float volume, CallbackInfo ci) {
        if (LegacyOptions.unlinkMusicFromMasterVolume && category == SoundCategory.MASTER) {
            sndManager.setVolume(category, volume);
            ci.cancel();
        }
    }
}
