package wily.legacy.client;

import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.inventory.Slot;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import org.lwjgl.input.Keyboard;
import wily.legacy.client.control.ControllerManager;
import wily.legacy.mixin.client.GuiScreenAccessor;

public final class LegacySounds {
    public static final SoundEvent FOCUS = event("random.focus");
    public static final SoundEvent BACK = event("random.back");
    public static final SoundEvent SCROLL = event("random.scroll");
    public static final SoundEvent CRAFT_FAIL = event("random.craft_fail");
    private static final Random RANDOM = new Random();
    private static GuiButton hoveredButton;
    private static Slot hoveredSlot;

    private LegacySounds() {
    }

    private static SoundEvent event(String name) {
        return new SoundEvent(new ResourceLocation("legacy", name));
    }

    public static void play(SoundEvent sound) {
        play(sound, false);
    }

    public static void play(SoundEvent sound, boolean randomPitch) {
        float pitch = randomPitch ? 1.0f + (RANDOM.nextFloat() - 0.5f) / 10 : 1.0f;
        Minecraft.getMinecraft().getSoundHandler().playSound(PositionedSoundRecord.getRecord(sound, pitch, 1.0f));
    }

    public static void playFocus() {
        play(FOCUS, true);
    }

    public static void playBack() {
        if (LegacyOptions.backSound) play(BACK);
    }

    public static void afterKey(GuiScreen screen, int key) {
        Minecraft minecraft = Minecraft.getMinecraft();
        if (minecraft.currentScreen == screen || screen instanceof GuiMainMenu) return;
        if (key == Keyboard.KEY_ESCAPE || minecraft.currentScreen == null && key != 0 && (key == minecraft.gameSettings.keyBindInventory.getKeyCode() || key == Legacy4JClient.keyCrafting.getKeyCode())) playBack();
    }

    public static void updateHover(GuiScreen screen) {
        GuiButton button = null;
        for (GuiButton candidate : ((GuiScreenAccessor) screen).legacy$getButtonList()) {
            if (candidate.visible && candidate.enabled && candidate.isMouseOver()) button = candidate;
        }
        Slot slot = screen instanceof GuiContainer ? ((GuiContainer) screen).getSlotUnderMouse() : null;
        if (button != null && button != hoveredButton && LegacyOptions.hoverFocusSound && !ControllerManager.getInstance().isControllerTheLastInput()) play(FOCUS);
        else if (slot != null && slot != hoveredSlot && LegacyOptions.inventoryHoverFocusSound) playFocus();
        hoveredButton = button;
        hoveredSlot = slot;
    }
}
