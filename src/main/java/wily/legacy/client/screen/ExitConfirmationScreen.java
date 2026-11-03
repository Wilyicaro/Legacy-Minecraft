package wily.legacy.client.screen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import wily.legacy.client.LegacySaveCache;

public class ExitConfirmationScreen extends LegacyConfirmationScreen {
    public ExitConfirmationScreen(GuiScreen parent) {
        super(parent, I18n.format("menu.quit"), I18n.format(Minecraft.getMinecraft().world == null ? "legacy.menu.gameExitMessage" : "legacy.menu.server_exit_message"), LegacySaveCache.isActive() ? 119 : 97, LegacySaveCache.isActive() ? 87 : 68);
        addButton(I18n.format("gui.cancel"), this::close);
        if (LegacySaveCache.isActive()) {
            addButton(I18n.format("legacy.menu.exit_and_save"), () -> exit(mc, true));
            addButton(I18n.format("legacy.menu.exit_without_save"), () -> mc.displayGuiScreen(LegacyConfirmationScreen.confirm(this, I18n.format("legacy.menu.exit_without_save_title"), I18n.format("legacy.menu.exit_without_save_message"), () -> exit(mc, false))));
        } else {
            addButton(I18n.format("menu.quit"), () -> exit(mc, false));
        }
    }

    public static void exit(Minecraft minecraft, boolean save) {
        if (minecraft.world == null) {
            minecraft.shutdown();
            return;
        }
        if (save) LegacySaveCache.requestSaveOnExit();
        minecraft.world.sendQuittingDisconnectingPacket();
        minecraft.loadWorld(null);
        minecraft.displayGuiScreen(new GuiMainMenu());
    }
}
