package wily.legacy.mixin.client;

import net.minecraft.client.audio.MusicTicker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import wily.legacy.client.LegacyOptions;

@Mixin(MusicTicker.class)
public abstract class MusicTickerMixin {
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
