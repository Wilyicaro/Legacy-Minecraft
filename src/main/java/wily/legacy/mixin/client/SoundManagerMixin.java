package wily.legacy.mixin.client;

import net.minecraft.client.audio.SoundManager;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.util.SoundCategory;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import wily.legacy.client.LegacyOptions;

@Mixin(SoundManager.class)
public abstract class SoundManagerMixin {
    @Shadow
    @Final
    private GameSettings options;
    @Unique
    private float legacy$appliedMasterVolume = -1.0f;

    @Shadow
    public abstract void setVolume(SoundCategory category, float volume);

    @Unique
    private float legacy$getMasterVolume() {
        return LegacyOptions.unlinkMusicFromMasterVolume ? 1.0f : options.getSoundLevel(SoundCategory.MASTER);
    }

    @Inject(method = "getVolume", at = @At("HEAD"), cancellable = true)
    private void legacy$unlinkMusicVolume(SoundCategory category, CallbackInfoReturnable<Float> cir) {
        if (legacy$appliedMasterVolume != legacy$getMasterVolume()) setVolume(SoundCategory.MASTER, options.getSoundLevel(SoundCategory.MASTER));
        if (!LegacyOptions.unlinkMusicFromMasterVolume || category == null) return;
        float master = options.getSoundLevel(SoundCategory.MASTER);
        cir.setReturnValue(category == SoundCategory.MUSIC ? options.getSoundLevel(category) : category == SoundCategory.MASTER ? master : options.getSoundLevel(category) * master);
    }

    @ModifyArg(method = "setVolume", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/audio/SoundManager$SoundSystemStarterThread;setMasterVolume(F)V", remap = false))
    private float legacy$masterVolume(float volume) {
        return legacy$appliedMasterVolume = legacy$getMasterVolume();
    }

    @Inject(method = "setVolume", at = @At("TAIL"))
    private void legacy$refreshCategories(SoundCategory category, float volume, CallbackInfo ci) {
        if (category != SoundCategory.MASTER) return;
        for (SoundCategory other : SoundCategory.values()) {
            if (other != SoundCategory.MASTER) setVolume(other, options.getSoundLevel(other));
        }
    }
}
