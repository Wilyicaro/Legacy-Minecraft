package wily.legacy.client.screen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;

public class ExitConfirmationScreen extends LegacyConfirmationScreen {
    public ExitConfirmationScreen(GuiScreen parent) {
        super(parent, I18n.format("menu.quit"), I18n.format(Minecraft.getMinecraft().world == null ? "legacy.menu.gameExitMessage" : "legacy.menu.server_exit_message"), 97, 68);
        addButton(I18n.format("gui.cancel"), this::close);
        addButton(I18n.format("menu.quit"), () -> exit(mc));
    }

    public static void exit(Minecraft minecraft) {
        if (minecraft.world == null) {
            minecraft.shutdown();
            return;
        }
        minecraft.world.sendQuittingDisconnectingPacket();
        minecraft.loadWorld(null);
        minecraft.displayGuiScreen(new GuiMainMenu());
    }
}
