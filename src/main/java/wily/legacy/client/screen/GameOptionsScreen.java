package wily.legacy.client.screen;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.settings.GameSettings.Options;
import net.minecraft.world.EnumDifficulty;
import wily.legacy.client.LegacyOptions;
import wily.legacy.client.gui.LegacyPanelButton;
import wily.legacy.client.gui.LegacySlider;
import wily.legacy.client.gui.TickBox;

public class GameOptionsScreen extends LegacyOptionsScreen {
    public GameOptionsScreen(GuiScreen parent) {
        super(parent);
    }

    @Override
    protected void addOptions() {
        GameSettings settings = mc.gameSettings;
        options.add(TickBox.of(settings, Options.AUTO_JUMP));
        options.add(TickBox.of(settings, Options.VIEW_BOBBING));
        options.add(new TickBox(I18n.format("legacy.options.flyingViewRolling"), () -> LegacyOptions.flyingViewRolling, () -> LegacyOptions.flyingViewRolling = !LegacyOptions.flyingViewRolling));
        options.add(new TickBox(I18n.format("legacy.options.hints"), () -> LegacyOptions.hints, () -> LegacyOptions.hints = !LegacyOptions.hints));
        options.add(new LegacyPanelButton(I18n.format("options.language"), () -> mc.displayGuiScreen(new LegacyLanguageScreen(this))));
        options.add(LegacySlider.ofInt(0, () -> 24, () -> LegacyOptions.autoSaveInterval, value -> LegacyOptions.autoSaveInterval = value, () -> LegacyOptions.autoSaveInterval == 0 ? I18n.format("legacy.options.autoSaveInterval") + ": " + I18n.format("options.off") : I18n.format("legacy.options.mins_value", I18n.format("legacy.options.autoSaveInterval"), LegacyOptions.autoSaveInterval * 5)));
        options.add(new LegacySlider(settings.mouseSensitivity, value -> {
            settings.setOptionFloatValue(Options.SENSITIVITY, (float) value);
            LegacyOptions.controllerSensitivity = settings.mouseSensitivity;
            return settings.mouseSensitivity;
        }, () -> settings.getKeyBinding(Options.SENSITIVITY)));
        options.add(LegacySlider.ofInt(0, () -> 3, () -> getDifficulty().getId(), value -> {
            settings.difficulty = EnumDifficulty.byId(value);
            if (mc.world != null) mc.world.getWorldInfo().setDifficulty(settings.difficulty);
        }, () -> I18n.format("options.difficulty") + ": " + I18n.format(getDifficulty().getTranslationKey()))
            .enabledWhen(() -> mc.world == null || mc.isSingleplayer() && !mc.world.getWorldInfo().isHardcoreModeEnabled() && !mc.world.getWorldInfo().isDifficultyLocked()));
    }

    private EnumDifficulty getDifficulty() {
        return mc.world != null ? mc.world.getDifficulty() : mc.gameSettings.difficulty;
    }

    @Override
    protected boolean fitsContent() {
        return true;
    }

    @Override
    protected GuiScreen createAdvancedOptions() {
        return new AdvancedGameOptionsScreen(this);
    }
}
