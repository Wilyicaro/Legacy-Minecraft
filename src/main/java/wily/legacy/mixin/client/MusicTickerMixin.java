package wily.legacy.mixin.client;

import net.minecraft.client.audio.MusicTicker;
import net.minecraft.util.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wily.legacy.client.LegacyMusicFader;
import wily.legacy.client.LegacyOptions;

@Mixin(MusicTicker.class)
public abstract class MusicTickerMixin {
    @Inject(method = "update", at = @At("HEAD"), cancellable = true)
    private void legacy$tickFader(CallbackInfo ci) {
        LegacyMusicFader.tick();
        if (!LegacyMusicFader.shouldTickMusic()) ci.cancel();
    }

    @Redirect(method = "update", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/ResourceLocation;equals(Ljava/lang/Object;)Z"))
    private boolean legacy$keepCurrentMusic(ResourceLocation location, Object other) {
        return true;
    }

    @Redirect(method = "update", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/audio/MusicTicker$MusicType;getMinDelay()I", ordinal = 1))
    private int legacy$nextSongMinDelay(MusicTicker.MusicType type) {
        return legacy$nextSongDelay(type.getMinDelay());
    }

    @Redirect(method = "update", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/audio/MusicTicker$MusicType;getMaxDelay()I", ordinal = 0))
    private int legacy$nextSongMaxDelay(MusicTicker.MusicType type) {
        return legacy$nextSongDelay(type.getMaxDelay());
    }

    @Unique
    private static int legacy$nextSongDelay(int delay) {
        if (LegacyOptions.musicFrequency == 2) return 100;
        return Math.min(delay, LegacyOptions.musicFrequency == 1 ? 12000 : 24000);
    }
}
