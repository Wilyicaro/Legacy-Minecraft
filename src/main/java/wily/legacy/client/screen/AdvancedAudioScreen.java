package wily.legacy.client.screen;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.util.SoundCategory;
import wily.legacy.client.LegacyOptions;
import wily.legacy.client.gui.LegacySlider;
import wily.legacy.client.gui.TickBox;

public class AdvancedAudioScreen extends LegacyOptionsScreen {
    private static final String[] MUSIC_FREQUENCIES = {"default", "frequent", "constant"};

    public AdvancedAudioScreen(GuiScreen parent) {
        super(parent);
    }

    @Override
    protected void addOptions() {
        options.add(new TickBox(I18n.format("legacy.options.backSound"), () -> LegacyOptions.backSound, () -> LegacyOptions.backSound = !LegacyOptions.backSound));
        options.add(new TickBox(I18n.format("legacy.options.hoverFocusSound"), () -> LegacyOptions.hoverFocusSound, () -> LegacyOptions.hoverFocusSound = !LegacyOptions.hoverFocusSound));
        options.add(new TickBox(I18n.format("legacy.options.inventoryHoverFocusSound"), () -> LegacyOptions.inventoryHoverFocusSound, () -> LegacyOptions.inventoryHoverFocusSound = !LegacyOptions.inventoryHoverFocusSound));
        options.add(new TickBox(I18n.format("legacy.options.unlinkMusicFromMasterVolume"), () -> LegacyOptions.unlinkMusicFromMasterVolume, () -> {
            LegacyOptions.unlinkMusicFromMasterVolume = !LegacyOptions.unlinkMusicFromMasterVolume;
            mc.getSoundHandler().setSoundLevel(SoundCategory.MASTER, mc.gameSettings.getSoundLevel(SoundCategory.MASTER));
        }));
        options.add(TickBox.of(mc.gameSettings, GameSettings.Options.SHOW_SUBTITLES));
        options.add(LegacySlider.ofInt(0, () -> 2, () -> LegacyOptions.musicFrequency, value -> LegacyOptions.musicFrequency = value, () -> I18n.format("legacy.options.musicFrequency") + ": " + I18n.format("legacy.options.musicFrequency." + MUSIC_FREQUENCIES[LegacyOptions.musicFrequency])));
        for (SoundCategory category : SoundCategory.values()) {
            if (category.ordinal() > 1) options.add(AudioScreen.createVolumeSlider(mc.gameSettings, category, "soundCategory." + category.getName()));
        }
    }
}
