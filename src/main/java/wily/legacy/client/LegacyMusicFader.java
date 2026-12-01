package wily.legacy.client;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.SoundManager;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.util.SoundCategory;
import wily.legacy.mixin.client.MusicTickerAccessor;
import wily.legacy.mixin.client.SoundHandlerAccessor;

public class LegacyMusicFader {
    private static final int FADE_TICKS = 70;
    private static final int NEXT_SONG_DELAY = 1200;
    private static final Map<ISound, Integer> FADING = new HashMap<>();
    private static ISound queuedRecord;
    private static ISound currentRecord;
    private static boolean resumeMusic;
    private static int ticks;

    public static boolean isMusic(ISound sound) {
        SoundCategory category = sound.getCategory();
        return category == SoundCategory.MUSIC || category == SoundCategory.RECORDS;
    }

    public static float getVolume(ISound sound) {
        Integer end = FADING.get(sound);
        return end == null ? 1.0f : Math.max(0.0f, (end - ticks) / (float) FADE_TICKS);
    }

    public static boolean shouldTickMusic() {
        return currentRecord == null && !resumeMusic;
    }

    public static void fadeOut(ISound sound) {
        if (sound == null) return;
        if (sound == queuedRecord) queuedRecord = null;
        else if (legacySoundManager().legacy$isActive(sound)) FADING.putIfAbsent(sound, ticks + FADE_TICKS);
    }

    public static void playRecord(ISound record) {
        MusicTickerAccessor musicTicker = musicTicker();
        fadeOut(musicTicker.legacy$getCurrentMusic());
        musicTicker.legacy$setCurrentMusic(null);
        currentRecord = record;
        if (FADING.isEmpty()) Minecraft.getMinecraft().getSoundHandler().playSound(record);
        else queuedRecord = record;
    }

    public static void stopRecord(ISound record) {
        fadeOut(record);
        if (record == currentRecord) waitAfterRecord();
    }

    public static void changeWorld(WorldClient oldWorld, WorldClient newWorld) {
        MusicTickerAccessor musicTicker = musicTicker();
        ISound music = musicTicker.legacy$getCurrentMusic();
        if (oldWorld != null) {
            boolean wasPlaying = music != null || currentRecord != null;
            for (ISound sound : legacySoundManager().legacy$getMusic()) fadeOut(sound);
            queuedRecord = null;
            currentRecord = null;
            if (newWorld == null) musicTicker.legacy$setTimeUntilNextMusic(NEXT_SONG_DELAY);
            else if (wasPlaying) {
                musicTicker.legacy$setCurrentMusic(null);
                resumeMusic = true;
            }
        } else if (newWorld != null && newWorld.provider.getDimension() != 0 && music != null) {
            fadeOut(music);
            musicTicker.legacy$setCurrentMusic(null);
            musicTicker.legacy$setTimeUntilNextMusic(NEXT_SONG_DELAY);
        }
    }

    public static void stopAllExceptMusic() {
        legacySoundManager().legacy$stopAllExceptMusic();
    }

    public static void tick() {
        ticks++;
        if (FADING.isEmpty() && queuedRecord == null && currentRecord == null && !resumeMusic) return;
        SoundManager soundManager = soundManager();
        Set<SoundCategory> categories = EnumSet.noneOf(SoundCategory.class);
        for (Iterator<Map.Entry<ISound, Integer>> iterator = FADING.entrySet().iterator(); iterator.hasNext(); ) {
            Map.Entry<ISound, Integer> entry = iterator.next();
            if (ticks >= entry.getValue()) {
                soundManager.stopSound(entry.getKey());
                iterator.remove();
            } else {
                categories.add(entry.getKey().getCategory());
            }
        }
        for (SoundCategory category : categories) soundManager.setVolume(category, 1.0f);
        if (currentRecord != null && currentRecord != queuedRecord && !legacySoundManager().legacy$isActive(currentRecord)) waitAfterRecord();
        if (!FADING.isEmpty()) return;
        if (queuedRecord != null) {
            Minecraft.getMinecraft().getSoundHandler().playSound(queuedRecord);
            queuedRecord = null;
        }
        if (resumeMusic) {
            resumeMusic = false;
            musicTicker().legacy$setTimeUntilNextMusic(0);
        }
    }

    private static void waitAfterRecord() {
        currentRecord = null;
        musicTicker().legacy$setTimeUntilNextMusic(NEXT_SONG_DELAY);
    }

    private static SoundManager soundManager() {
        return ((SoundHandlerAccessor) Minecraft.getMinecraft().getSoundHandler()).legacy$getSoundManager();
    }

    private static LegacySoundManager legacySoundManager() {
        return (LegacySoundManager) soundManager();
    }

    private static MusicTickerAccessor musicTicker() {
        return (MusicTickerAccessor) Minecraft.getMinecraft().getMusicTicker();
    }
}
