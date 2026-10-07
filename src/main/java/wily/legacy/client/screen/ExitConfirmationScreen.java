package wily.legacy.client.screen;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;

public class ExitConfirmationScreen extends LegacyConfirmationScreen {
    public ExitConfirmationScreen(GuiScreen parent) {
        super(parent, I18n.format("menu.quit"), I18n.format("legacy.menu.gameExitMessage"), 97, 68);
        addButton(I18n.format("gui.cancel"), this::close);
        addButton(I18n.format("menu.quit"), () -> mc.shutdown());
    }
}
