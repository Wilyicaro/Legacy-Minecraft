package wily.legacy.client.screen;

import wily.legacy.client.LegacyOptions;
import wily.legacy.client.LegacyAutosave;
import wily.legacy.client.LegacySaveCache;
import net.minecraft.client.gui.advancements.GuiScreenAdvancements;
import net.minecraft.client.resources.I18n;
import net.minecraft.server.integrated.IntegratedServer;

public class LegacyPauseScreen extends LegacyMenuScreen {
    public LegacyPauseScreen() {
        super(null);
    }

    @Override
    protected void addMenuButtons() {
        addMenuButton("menu.returnToGame", () -> null);
        addMenuButton("legacy.menu.help_and_options", () -> new HelpAndOptionsScreen(this));
        addMenuButton("legacy.menu.leaderboards", () -> new GlobalLeaderboardsScreen(this));
        addMenuButton("gui.advancements", () -> new GuiScreenAdvancements(mc.player.connection.getAdvancementManager()));
        if (mc.isSingleplayer() && !mc.isDemo() && !mc.world.getWorldInfo().isHardcoreModeEnabled()) addMenuButton("legacy.menu.save", () -> LegacyConfirmationScreen.confirm(this, I18n.format("legacy.menu.save"), I18n.format("legacy.menu.save_message"), this::saveGame));
        addMenuButton("legacy.menu.exit_game", () -> new ExitConfirmationScreen(this));
    }

    private void saveGame() {
        IntegratedServer server = mc.getIntegratedServer();
        if (server != null) {
            server.addScheduledTask(() -> LegacyAutosave.save(() -> {
                server.getPlayerList().saveAllPlayerData();
                server.saveAllWorlds(false);
                LegacySaveCache.save(server);
            }));
        }
        mc.displayGuiScreen(LegacyOptions.fakeManualSaveScreen ? new FakeSaveScreen("legacy.menu.savingLevel.preparing_manual", this) : this);
    }
}
