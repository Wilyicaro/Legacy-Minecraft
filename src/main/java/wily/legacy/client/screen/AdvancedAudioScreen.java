package wily.legacy.client.screen;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.util.SoundCategory;
import wily.legacy.client.gui.TickBox;

public class AdvancedAudioScreen extends LegacyOptionsScreen {
    public AdvancedAudioScreen(GuiScreen parent) {
        super(parent);
    }

    @Override
    protected void addOptions() {
        options.add(TickBox.of(mc.gameSettings, GameSettings.Options.SHOW_SUBTITLES));
        for (SoundCategory category : SoundCategory.values()) {
            if (category.ordinal() > 1) options.add(AudioScreen.createVolumeSlider(mc.gameSettings, category, "soundCategory." + category.getName()));
        }
    }
}
