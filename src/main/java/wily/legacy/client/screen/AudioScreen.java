package wily.legacy.client.screen;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.util.SoundCategory;
import wily.legacy.client.gui.LegacySlider;

public class AudioScreen extends LegacyOptionsScreen {
    public AudioScreen(GuiScreen parent) {
        super(parent);
    }

    public static LegacySlider createVolumeSlider(GameSettings settings, SoundCategory category, String key) {
        return new LegacySlider(settings.getSoundLevel(category), value -> {
            settings.setSoundLevel(category, (float) value);
            return settings.getSoundLevel(category);
        }, () -> {
            int volume = Math.round(settings.getSoundLevel(category) * 100.0f);
            return I18n.format(key) + ": " + (volume == 0 ? I18n.format("options.off") : volume + "%");
        });
    }

    @Override
    protected void addOptions() {
        options.add(createVolumeSlider(mc.gameSettings, SoundCategory.MUSIC, "soundCategory.music"));
        options.add(createVolumeSlider(mc.gameSettings, SoundCategory.MASTER, "legacy.menu.sound"));
    }

    @Override
    protected boolean fitsContent() {
        return true;
    }

    @Override
    protected GuiScreen createAdvancedOptions() {
        return new AdvancedAudioScreen(this);
    }
}
