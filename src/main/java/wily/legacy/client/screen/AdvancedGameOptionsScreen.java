package wily.legacy.client.screen;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.settings.GameSettings.Options;
import net.minecraft.util.EnumHandSide;
import wily.legacy.client.KnownListing;
import wily.legacy.client.LegacyOptions;
import wily.legacy.client.LegacyTips;
import wily.legacy.client.gui.LegacyPanelButton;
import wily.legacy.client.gui.LegacySlider;
import wily.legacy.client.gui.TickBox;

public class AdvancedGameOptionsScreen extends LegacyOptionsScreen {
    public AdvancedGameOptionsScreen(GuiScreen parent) {
        super(parent);
    }

    @Override
    protected void addOptions() {
        GameSettings settings = mc.gameSettings;
        options.add(TickBox.of(settings, Options.INVERT_MOUSE));
        options.add(TickBox.of(settings, Options.TOUCHSCREEN));
        options.add(LegacySlider.ofCycle(settings, Options.MAIN_HAND, 2, () -> settings.mainHand == EnumHandSide.RIGHT ? 1 : 0));
        options.add(LegacySlider.ofCycle(settings, Options.NARRATOR, 4, () -> settings.narrator));
        options.add(TickBox.of(settings, Options.REALMS_NOTIFICATIONS));
        options.add(TickBox.of(settings, Options.SNOOPER_ENABLED));
        options.add(new TickBox(I18n.format("legacy.options.autoSaveWhenPaused"), () -> LegacyOptions.autoSaveWhenPaused, () -> LegacyOptions.autoSaveWhenPaused = !LegacyOptions.autoSaveWhenPaused));
        options.add(new TickBox(I18n.format("legacy.options.saveCache"), () -> LegacyOptions.saveCache, () -> LegacyOptions.saveCache = !LegacyOptions.saveCache));
        options.add(new TickBox(I18n.format("legacy.options.alwaysClearSaveCache"), () -> LegacyOptions.alwaysClearSaveCache, () -> LegacyOptions.alwaysClearSaveCache = !LegacyOptions.alwaysClearSaveCache).enabledWhen(() -> LegacyOptions.saveCache));
        options.add(new TickBox(I18n.format("legacy.options.mapsWithCoords"), () -> LegacyOptions.mapsWithCoords, () -> LegacyOptions.mapsWithCoords = !LegacyOptions.mapsWithCoords));
        options.add(new TickBox(I18n.format("legacy.options.legacyFlight"), () -> LegacyOptions.legacyFlight, () -> LegacyOptions.legacyFlight = !LegacyOptions.legacyFlight));
        options.add(new TickBox(I18n.format("legacy.options.legacyShieldControls"), () -> LegacyOptions.legacyShieldControls, () -> LegacyOptions.legacyShieldControls = !LegacyOptions.legacyShieldControls));
        options.add(resetKnownButton("legacy.menu.reset_known_blocks", LegacyTips.getKnownBlocks()));
        options.add(resetKnownButton("legacy.menu.reset_known_entities", LegacyTips.getKnownEntities()));
    }

    private LegacyPanelButton resetKnownButton(String title, KnownListing listing) {
        return new LegacyPanelButton(I18n.format(title), () -> mc.displayGuiScreen(LegacyConfirmationScreen.confirm(this, I18n.format(title), I18n.format(title + "_message").replace("\\n", "\n"), () -> {
            listing.clear();
            mc.displayGuiScreen(this);
        })));
    }
}
