package wily.legacy.client.screen;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScreenChatOptions;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.settings.GameSettings.Options;
import wily.legacy.client.LegacyOptions;
import wily.legacy.client.gui.LegacyPanelButton;
import wily.legacy.client.gui.TickBox;

public class AdvancedUserInterfaceScreen extends LegacyOptionsScreen {
    public AdvancedUserInterfaceScreen(GuiScreen parent) {
        super(parent);
    }

    @Override
    protected void addOptions() {
        options.add(new TickBox(I18n.format("legacy.options.titleScreenVersionText"), () -> LegacyOptions.titleScreenVersionText, () -> LegacyOptions.titleScreenVersionText = !LegacyOptions.titleScreenVersionText));
        options.add(new TickBox(I18n.format("legacy.options.skipIntro"), () -> LegacyOptions.skipIntro, () -> LegacyOptions.skipIntro = !LegacyOptions.skipIntro));
        options.add(new TickBox(I18n.format("legacy.options.skipInitialSaveWarning"), () -> LegacyOptions.skipInitialSaveWarning, () -> LegacyOptions.skipInitialSaveWarning = !LegacyOptions.skipInitialSaveWarning));
        options.add(new TickBox(I18n.format("legacy.options.legacyLoadingAndConnecting"), () -> LegacyOptions.legacyLoadingAndConnecting, () -> LegacyOptions.legacyLoadingAndConnecting = !LegacyOptions.legacyLoadingAndConnecting));
        options.add(new TickBox(I18n.format("legacy.options.fakeAutosaveScreen"), () -> LegacyOptions.fakeAutosaveScreen, () -> LegacyOptions.fakeAutosaveScreen = !LegacyOptions.fakeAutosaveScreen));
        options.add(new TickBox(I18n.format("legacy.options.fakeManualSaveScreen"), () -> LegacyOptions.fakeManualSaveScreen, () -> LegacyOptions.fakeManualSaveScreen = !LegacyOptions.fakeManualSaveScreen));
		options.add(new TickBox(I18n.format("legacy.options.legacyPotionsBar"), () -> LegacyOptions.legacyPotionsBar, () -> LegacyOptions.legacyPotionsBar = !LegacyOptions.legacyPotionsBar));
		options.add(new TickBox(I18n.format("legacy.options.legacyBossBars"), () -> LegacyOptions.legacyBossBars, () -> LegacyOptions.legacyBossBars = !LegacyOptions.legacyBossBars));
		options.add(new TickBox(I18n.format("legacy.options.legacyPinkBossBars"), () -> LegacyOptions.legacyPinkBossBars, () -> LegacyOptions.legacyPinkBossBars = !LegacyOptions.legacyPinkBossBars));
		options.add(new TickBox(I18n.format("legacy.options.legacyFont"), () -> LegacyOptions.legacyFont, () -> LegacyOptions.legacyFont = !LegacyOptions.legacyFont));
        options.add(TickBox.of(mc.gameSettings, Options.FORCE_UNICODE_FONT));
		options.add(new TickBox(I18n.format("legacy.options.legacyTooltips"), () -> LegacyOptions.legacyTooltips, () -> LegacyOptions.legacyTooltips = !LegacyOptions.legacyTooltips));
		options.add(new TickBox(I18n.format("legacy.options.legacyItemTooltipScaling"), () -> LegacyOptions.legacyItemTooltipScaling, () -> LegacyOptions.legacyItemTooltipScaling = !LegacyOptions.legacyItemTooltipScaling));
        options.add(new TickBox(I18n.format("legacy.options.smoothAnimatedCharacter"), () -> LegacyOptions.smoothAnimatedCharacter, () -> LegacyOptions.smoothAnimatedCharacter = !LegacyOptions.smoothAnimatedCharacter));
        options.add(new TickBox(I18n.format("legacy.options.autoSaveCountdown"), () -> LegacyOptions.autoSaveCountdown, () -> LegacyOptions.autoSaveCountdown = !LegacyOptions.autoSaveCountdown));
        options.add(new TickBox(I18n.format("legacy.options.displayControlTooltips"), () -> LegacyOptions.displayControlTooltips, () -> LegacyOptions.displayControlTooltips = !LegacyOptions.displayControlTooltips));
        options.add(new TickBox(I18n.format("legacy.options.showVanillaRecipeBook"), () -> LegacyOptions.showVanillaRecipeBook, () -> LegacyOptions.showVanillaRecipeBook = !LegacyOptions.showVanillaRecipeBook));
        options.add(new TickBox(I18n.format("legacy.options.classicTrading"), () -> LegacyOptions.classicTrading, () -> LegacyOptions.classicTrading = !LegacyOptions.classicTrading));
        options.add(new LegacyPanelButton(I18n.format("options.chat.title"), () -> mc.displayGuiScreen(new ScreenChatOptions(this, mc.gameSettings))));
    }
}
