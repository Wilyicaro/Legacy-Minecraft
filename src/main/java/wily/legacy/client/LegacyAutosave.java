package wily.legacy.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.resources.I18n;
import net.minecraft.server.MinecraftServer;
import wily.legacy.client.screen.FakeSaveScreen;

public final class LegacyAutosave {
    private static volatile int countdown;
    private static volatile long countdownUntil;
    private static volatile boolean saving;
    private static volatile long savingUntil;

    private LegacyAutosave() {
    }

    public static void tick(MinecraftServer server, int tickCounter) {
        int interval = LegacyOptions.autoSaveInterval * 6000;
        if (interval <= 0 || Minecraft.getMinecraft().isDemo()) return;
        int remaining = interval - tickCounter % interval;
        if (remaining == interval) {
            if (LegacyOptions.fakeAutosaveScreen) Minecraft.getMinecraft().addScheduledTask(() -> {
                Minecraft minecraft = Minecraft.getMinecraft();
                if (minecraft.currentScreen == null && minecraft.world != null) minecraft.displayGuiScreen(new FakeSaveScreen("legacy.menu.savingLevel.preparing", null));
            });
            save(() -> {
                server.getPlayerList().saveAllPlayerData();
                server.saveAllWorlds(true);
                LegacySaveCache.save(server);
            });
        } else if (LegacyOptions.autoSaveCountdown && remaining <= 100 && remaining % 20 == 0) {
            countdown = remaining / 20;
            countdownUntil = Minecraft.getSystemTime() + 1100;
        }
    }

    public static void save(Runnable save) {
        saving = true;
        savingUntil = Minecraft.getSystemTime() + 2000;
        try {
            save.run();
        } finally {
            saving = false;
        }
    }

    public static void showIndicator() {
        savingUntil = Minecraft.getSystemTime() + 2000;
    }

    public static void renderIndicator(int width) {
        if (!LegacyOptions.showAutosaveIndicator || Minecraft.getMinecraft().currentScreen instanceof FakeSaveScreen) return;
        if (saving || Minecraft.getSystemTime() < savingUntil) LegacyRenderUtil.drawAutoSavingIcon(width - 66, 44);
    }

    public static boolean saveWhenPaused() {
        return LegacyOptions.autoSaveWhenPaused && (LegacyOptions.autoSaveInterval > 0 || !LegacySaveCache.isActive()) && !Minecraft.getMinecraft().isDemo();
    }

    public static void renderCountdown(int width) {
        if (Minecraft.getSystemTime() > countdownUntil) return;
        FontRenderer font = Minecraft.getMinecraft().fontRenderer;
        String text = I18n.format("legacy.menu.autoSave_countdown", countdown);
        font.drawStringWithShadow(text, (width - font.getStringWidth(text)) / 2.0f, 10, 0xFFFFFF);
    }
}
