package wily.legacy.client.screen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScreenChatOptions;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.resources.IReloadableResourceManager;
import net.minecraft.client.settings.GameSettings.Options;
import wily.legacy.client.Legacy4JClient;
import wily.legacy.client.LegacyCreativeTabs;
import wily.legacy.client.LegacyOptions;
import wily.legacy.client.gui.LegacyPanelButton;
import wily.legacy.client.gui.LegacySlider;
import wily.legacy.client.gui.TickBox;

public class AdvancedUserInterfaceScreen extends LegacyOptionsScreen {
    private static final String[] CONTROLLER_ICONS = {"auto", "ps3", "ps4", "ps5", "psvita", "stadia", "steam", "switch", "wii_u", "wii_u_edition", "x360", "xone"};

    public AdvancedUserInterfaceScreen(GuiScreen parent) {
        super(parent);
    }

    private static int indexOf(String icons) {
        for (int i = 0; i < CONTROLLER_ICONS.length; i++) {
            if (CONTROLLER_ICONS[i].equals(icons)) return i;
        }
        return 0;
    }

    @Override
    protected void addOptions() {
        LegacyOptions.UIMode[] modes = LegacyOptions.UIMode.values();
        options.add(LegacySlider.ofInt(0, () -> modes.length - 1, () -> LegacyOptions.uiMode.ordinal(), value -> LegacyOptions.uiMode = modes[value], () -> I18n.format("legacy.options.uiMode") + ": " + LegacyOptions.uiMode.getDisplayName()));
        options.add(new TickBox(I18n.format("legacy.options.titleScreenVersionText"), () -> LegacyOptions.titleScreenVersionText, () -> LegacyOptions.titleScreenVersionText = !LegacyOptions.titleScreenVersionText));
        options.add(new TickBox(I18n.format("legacy.options.loadModdedTabs"), () -> LegacyOptions.loadModdedTabs, () -> LegacyOptions.loadModdedTabs = !LegacyOptions.loadModdedTabs));
        options.add(new TickBox(I18n.format("legacy.options.loadVanillaTabs"), () -> LegacyOptions.loadVanillaTabs, () -> LegacyOptions.loadVanillaTabs = !LegacyOptions.loadVanillaTabs));
        options.add(new TickBox(I18n.format("legacy.options.allItemsTab"), () -> LegacyOptions.allItemsTab, () -> LegacyOptions.allItemsTab = !LegacyOptions.allItemsTab));
        options.add(new TickBox(I18n.format("legacy.options.skipIntro"), () -> LegacyOptions.skipIntro, () -> LegacyOptions.skipIntro = !LegacyOptions.skipIntro));
        options.add(new TickBox(I18n.format("legacy.options.skipInitialSaveWarning"), () -> LegacyOptions.skipInitialSaveWarning, () -> LegacyOptions.skipInitialSaveWarning = !LegacyOptions.skipInitialSaveWarning));
        options.add(new TickBox(I18n.format("legacy.options.legacyLoadingAndConnecting"), () -> LegacyOptions.legacyLoadingAndConnecting, () -> LegacyOptions.legacyLoadingAndConnecting = !LegacyOptions.legacyLoadingAndConnecting));
        options.add(new TickBox(I18n.format("legacy.options.fakeAutosaveScreen"), () -> LegacyOptions.fakeAutosaveScreen, () -> LegacyOptions.fakeAutosaveScreen = !LegacyOptions.fakeAutosaveScreen));
        options.add(new TickBox(I18n.format("legacy.options.fakeManualSaveScreen"), () -> LegacyOptions.fakeManualSaveScreen, () -> LegacyOptions.fakeManualSaveScreen = !LegacyOptions.fakeManualSaveScreen));
		options.add(new TickBox(I18n.format("legacy.options.invertedCrosshair"), () -> LegacyOptions.invertedCrosshair, () -> LegacyOptions.invertedCrosshair = !LegacyOptions.invertedCrosshair));
		options.add(new TickBox(I18n.format("legacy.options.legacyAdvancements"), () -> LegacyOptions.legacyAdvancements, () -> LegacyOptions.legacyAdvancements = !LegacyOptions.legacyAdvancements));
		options.add(new TickBox(I18n.format("legacy.options.legacyPotionsBar"), () -> LegacyOptions.legacyPotionsBar, () -> LegacyOptions.legacyPotionsBar = !LegacyOptions.legacyPotionsBar));
		options.add(new TickBox(I18n.format("legacy.options.legacyBossBars"), () -> LegacyOptions.legacyBossBars, () -> LegacyOptions.legacyBossBars = !LegacyOptions.legacyBossBars));
		options.add(new TickBox(I18n.format("legacy.options.legacyPinkBossBars"), () -> LegacyOptions.legacyPinkBossBars, () -> LegacyOptions.legacyPinkBossBars = !LegacyOptions.legacyPinkBossBars));
		options.add(new TickBox(I18n.format("legacy.options.legacyFont"), () -> LegacyOptions.legacyFont, () -> LegacyOptions.legacyFont = !LegacyOptions.legacyFont));
        options.add(TickBox.of(mc.gameSettings, Options.FORCE_UNICODE_FONT));
		options.add(new TickBox(I18n.format("legacy.options.legacyTooltips"), () -> LegacyOptions.legacyTooltips, () -> LegacyOptions.legacyTooltips = !LegacyOptions.legacyTooltips));
		options.add(new TickBox(I18n.format("legacy.options.legacyItemTooltipScaling"), () -> LegacyOptions.legacyItemTooltipScaling, () -> LegacyOptions.legacyItemTooltipScaling = !LegacyOptions.legacyItemTooltipScaling));
        options.add(new TickBox(I18n.format("legacy.options.smoothAnimatedCharacter"), () -> LegacyOptions.smoothAnimatedCharacter, () -> LegacyOptions.smoothAnimatedCharacter = !LegacyOptions.smoothAnimatedCharacter));
        options.add(new TickBox(I18n.format("legacy.options.screenshotToasts"), () -> LegacyOptions.screenshotToasts, () -> LegacyOptions.screenshotToasts = !LegacyOptions.screenshotToasts));
        options.add(new TickBox(I18n.format("legacy.options.autoSaveCountdown"), () -> LegacyOptions.autoSaveCountdown, () -> LegacyOptions.autoSaveCountdown = !LegacyOptions.autoSaveCountdown));
        options.add(new TickBox(I18n.format("legacy.options.displayControlTooltips"), () -> LegacyOptions.displayControlTooltips, () -> LegacyOptions.displayControlTooltips = !LegacyOptions.displayControlTooltips));
        options.add(new TickBox(I18n.format("legacy.options.lockControlTypeChange"), () -> LegacyOptions.lockControlTypeChange, () -> LegacyOptions.lockControlTypeChange = !LegacyOptions.lockControlTypeChange));
        options.add(new LegacySlider(indexOf(LegacyOptions.controllerIcons) / (CONTROLLER_ICONS.length - 1.0), value -> {
            LegacyOptions.controllerIcons = CONTROLLER_ICONS[(int) Math.round(value * (CONTROLLER_ICONS.length - 1))];
            return indexOf(LegacyOptions.controllerIcons) / (CONTROLLER_ICONS.length - 1.0);
        }, () -> I18n.format("legacy.options.controllerIcons") + ": " + I18n.format("legacy.options.controllerIcons." + LegacyOptions.controllerIcons)));
        options.add(new TickBox(I18n.format("legacy.options.showVanillaRecipeBook"), () -> LegacyOptions.showVanillaRecipeBook, () -> LegacyOptions.showVanillaRecipeBook = !LegacyOptions.showVanillaRecipeBook));
        options.add(new TickBox(I18n.format("legacy.options.classicTrading"), () -> LegacyOptions.classicTrading, () -> LegacyOptions.classicTrading = !LegacyOptions.classicTrading));
        options.add(new LegacyPanelButton(I18n.format("options.chat.title"), () -> mc.displayGuiScreen(new ScreenChatOptions(this, mc.gameSettings))));
    }

    @Override
    public void onGuiClosed()
    {
        // Reload creative tabs
        Minecraft mc = Minecraft.getMinecraft();
        Legacy4JClient.creativeTabs.onResourceManagerReload(mc.getResourceManager());
    }
}
