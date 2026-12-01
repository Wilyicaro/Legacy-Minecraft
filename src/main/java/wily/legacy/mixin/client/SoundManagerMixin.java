package wily.legacy.mixin.client;

import com.google.common.collect.Multimap;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.ITickableSound;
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
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import wily.legacy.client.LegacyMusicFader;
import wily.legacy.client.LegacyOptions;
import wily.legacy.client.LegacySoundManager;

@Mixin(SoundManager.class)
public abstract class SoundManagerMixin implements LegacySoundManager {
    @Shadow
    @Final
    private GameSettings options;
    @Shadow
    private boolean loaded;
    @Shadow
    @Final
    private Map<String, ISound> playingSounds;
    @Shadow
    @Final
    private Map<ISound, String> invPlayingSounds;
    @Shadow
    @Final
    private Multimap<SoundCategory, String> categorySounds;
    @Shadow
    @Final
    private List<ITickableSound> tickableSounds;
    @Shadow
    @Final
    private Map<ISound, Integer> delayedSounds;
    @Shadow
    @Final
    private Map<String, Integer> playingSoundsStopTime;
    @Shadow
    @Final
    private List<String> pausedChannels;
    @Unique
    private float legacy$appliedMasterVolume = -1.0f;

    @Shadow
    public abstract void setVolume(SoundCategory category, float volume);

    @Shadow
    public abstract void stopSound(ISound sound);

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

    @Inject(method = "getClampedVolume", at = @At("RETURN"), cancellable = true)
    private void legacy$fadeVolume(ISound sound, CallbackInfoReturnable<Float> cir) {
        float fade = LegacyMusicFader.getVolume(sound);
        if (fade < 1.0f) cir.setReturnValue(cir.getReturnValue() * fade);
    }

    @Redirect(method = "pauseAllSounds", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/audio/SoundManager;isSoundPlaying(Lnet/minecraft/client/audio/ISound;)Z"))
    private boolean legacy$keepMusicPlaying(SoundManager manager, ISound sound) {
        return !LegacyMusicFader.isMusic(sound) && manager.isSoundPlaying(sound);
    }

    @Override
    public void legacy$stopAllExceptMusic() {
        if (!loaded) return;
        for (Iterator<Map.Entry<String, ISound>> iterator = playingSounds.entrySet().iterator(); iterator.hasNext(); ) {
            Map.Entry<String, ISound> entry = iterator.next();
            ISound sound = entry.getValue();
            if (LegacyMusicFader.isMusic(sound)) continue;
            String channel = entry.getKey();
            stopSound(sound);
            iterator.remove();
            playingSoundsStopTime.remove(channel);
            pausedChannels.remove(channel);
        }
        categorySounds.values().retainAll(playingSounds.keySet());
        delayedSounds.keySet().removeIf(sound -> !LegacyMusicFader.isMusic(sound));
        tickableSounds.removeIf(sound -> !LegacyMusicFader.isMusic(sound));
    }

    @Override
    public List<ISound> legacy$getMusic() {
        List<ISound> music = new ArrayList<>();
        for (ISound sound : playingSounds.values()) {
            if (LegacyMusicFader.isMusic(sound)) music.add(sound);
        }
        return music;
    }

    @Override
    public boolean legacy$isActive(ISound sound) {
        return invPlayingSounds.containsKey(sound) || delayedSounds.containsKey(sound);
    }
}
