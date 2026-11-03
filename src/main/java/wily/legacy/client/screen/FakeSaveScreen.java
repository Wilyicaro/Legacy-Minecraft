package wily.legacy.client.screen;

import javax.annotation.Nullable;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import wily.legacy.client.LegacyAutosave;
import wily.legacy.client.LegacyLoading;

public class FakeSaveScreen extends GuiScreen {
    private static final SoundEvent BACK = new SoundEvent(new ResourceLocation("legacy", "random.back"));
    private final String header;
    private final GuiScreen next;
    private int progress;
    private int finalizingTicks = -1;

    public FakeSaveScreen(String header, @Nullable GuiScreen next) {
        this.header = header;
        this.next = next;
    }

    @Override
    public void updateScreen() {
        if (finalizingTicks < 0) {
            progress += 2;
            if (progress >= 100) {
                progress = 0;
                finalizingTicks = 80;
            }
        } else if (finalizingTicks > 0) {
            finalizingTicks--;
        } else {
            mc.displayGuiScreen(next);
            mc.getSoundHandler().playSound(PositionedSoundRecord.getMasterRecord(BACK, 1.0f));
            LegacyAutosave.showIndicator();
        }
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) {
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        LegacyLoading.render(width, height, I18n.format(header), I18n.format(finalizingTicks < 0 ? "legacy.menu.savingLevel.preparing_chunks" : "legacy.menu.savingLevel.finalizing"), progress, false);
    }
}
