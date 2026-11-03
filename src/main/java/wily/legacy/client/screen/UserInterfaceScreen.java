package wily.legacy.client.screen;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import wily.legacy.client.LegacyOptions;
import wily.legacy.client.gui.LegacySlider;
import wily.legacy.client.gui.TickBox;

public class UserInterfaceScreen extends LegacyOptionsScreen {
    public UserInterfaceScreen(GuiScreen parent) {
        super(parent);
    }

    @Override
    protected void addOptions() {
        options.add(new TickBox(I18n.format("legacy.options.displayHUD"), () -> LegacyOptions.displayHUD, () -> LegacyOptions.displayHUD = !LegacyOptions.displayHUD));
        options.add(new TickBox(I18n.format("legacy.options.displayHand"), () -> LegacyOptions.displayHand, () -> LegacyOptions.displayHand = !LegacyOptions.displayHand));
        options.add(new TickBox(I18n.format("legacy.options.displayControlTooltips"), () -> LegacyOptions.displayControlTooltips, () -> LegacyOptions.displayControlTooltips = !LegacyOptions.displayControlTooltips));
        options.add(new TickBox(I18n.format("legacy.options.inGameTooltips"), () -> LegacyOptions.inGameTooltips, () -> LegacyOptions.inGameTooltips = !LegacyOptions.inGameTooltips));
        options.add(new TickBox(I18n.format("legacy.options.showVanillaRecipeBook"), () -> LegacyOptions.showVanillaRecipeBook, () -> LegacyOptions.showVanillaRecipeBook = !LegacyOptions.showVanillaRecipeBook));
        options.add(new LegacySlider(LegacyOptions.hudOpacity, value -> LegacyOptions.hudOpacity = (float) value, () -> I18n.format("legacy.options.hudOpacity") + ": " + Math.round(LegacyOptions.hudOpacity * 100.0f) + "%"));
        options.add(LegacySlider.ofInt(1, () -> 3, () -> LegacyOptions.hudScale, value -> LegacyOptions.hudScale = value, () -> I18n.format("legacy.options.hudScale") + ": " + LegacyOptions.hudScale));
        options.add(new TickBox(I18n.format("legacy.options.displayGameMessages"), () -> LegacyOptions.displayGameMessages, () -> LegacyOptions.displayGameMessages = !LegacyOptions.displayGameMessages));
        options.add(new TickBox(I18n.format("legacy.options.animatedCharacter"), () -> LegacyOptions.animatedCharacter, () -> LegacyOptions.animatedCharacter = !LegacyOptions.animatedCharacter));
        options.add(new TickBox(I18n.format("legacy.options.classicCrafting"), () -> LegacyOptions.classicCrafting, () -> LegacyOptions.classicCrafting = !LegacyOptions.classicCrafting));
        options.add(new TickBox(I18n.format("legacy.options.classicTrading"), () -> LegacyOptions.classicTrading, () -> LegacyOptions.classicTrading = !LegacyOptions.classicTrading));
    }

    @Override
    protected boolean fitsContent() {
        return true;
    }

    @Override
    protected GuiScreen createAdvancedOptions() {
        return new AdvancedUserInterfaceScreen(this);
    }
}
