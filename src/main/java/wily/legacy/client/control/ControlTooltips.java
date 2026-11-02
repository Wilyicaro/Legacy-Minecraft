package wily.legacy.client.control;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import wily.legacy.client.LegacyOptions;

public final class ControlTooltips {
    public static final int LEFT_MOUSE = -100;
    public static final int RIGHT_MOUSE = -99;
    public static final int MIDDLE_MOUSE = -98;
    private static final Map<Integer, String> KEY_SPRITES = new HashMap<>();

    static {
        for (char c = 'A'; c <= 'Z'; c++) KEY_SPRITES.put(Keyboard.getKeyIndex(String.valueOf(c)), Character.toLowerCase(c) + "_key");
        for (int i = 0; i <= 9; i++) KEY_SPRITES.put(Keyboard.getKeyIndex(String.valueOf(i)), i + "_key");
        for (int i = 1; i <= 12; i++) KEY_SPRITES.put(Keyboard.getKeyIndex("F" + i), "f" + i + "_key");
        KEY_SPRITES.put(Keyboard.KEY_SPACE, "space_key");
        KEY_SPRITES.put(Keyboard.KEY_RETURN, "enter_key");
        KEY_SPRITES.put(Keyboard.KEY_NUMPADENTER, "return_key");
        KEY_SPRITES.put(Keyboard.KEY_ESCAPE, "esc_key");
        KEY_SPRITES.put(Keyboard.KEY_TAB, "tab_key");
        KEY_SPRITES.put(Keyboard.KEY_BACK, "backspace_key");
        KEY_SPRITES.put(Keyboard.KEY_CAPITAL, "caps_key");
        KEY_SPRITES.put(Keyboard.KEY_DELETE, "delete_key");
        KEY_SPRITES.put(Keyboard.KEY_INSERT, "insert_key");
        KEY_SPRITES.put(Keyboard.KEY_HOME, "home_key");
        KEY_SPRITES.put(Keyboard.KEY_END, "end_key");
        KEY_SPRITES.put(Keyboard.KEY_PRIOR, "pg_up_key");
        KEY_SPRITES.put(Keyboard.KEY_NEXT, "pg_down_key");
        KEY_SPRITES.put(Keyboard.KEY_UP, "up_key");
        KEY_SPRITES.put(Keyboard.KEY_DOWN, "down_key");
        KEY_SPRITES.put(Keyboard.KEY_LEFT, "left_key");
        KEY_SPRITES.put(Keyboard.KEY_RIGHT, "right_key");
        KEY_SPRITES.put(Keyboard.KEY_LSHIFT, "left_shift_key");
        KEY_SPRITES.put(Keyboard.KEY_RSHIFT, "right_shift_key");
        KEY_SPRITES.put(Keyboard.KEY_LCONTROL, "left_control_key");
        KEY_SPRITES.put(Keyboard.KEY_RCONTROL, "right_control_key");
        KEY_SPRITES.put(Keyboard.KEY_LMENU, "left_alt_key");
        KEY_SPRITES.put(Keyboard.KEY_RMENU, "right_alt_key");
        KEY_SPRITES.put(Keyboard.KEY_MINUS, "minus_key");
        KEY_SPRITES.put(Keyboard.KEY_EQUALS, "equals_key");
        KEY_SPRITES.put(Keyboard.KEY_ADD, "plus_key");
        KEY_SPRITES.put(Keyboard.KEY_LBRACKET, "left_bracket_key");
        KEY_SPRITES.put(Keyboard.KEY_RBRACKET, "right_bracket_key");
        KEY_SPRITES.put(Keyboard.KEY_SEMICOLON, "semicolon_key");
        KEY_SPRITES.put(Keyboard.KEY_APOSTROPHE, "quote_key");
        KEY_SPRITES.put(Keyboard.KEY_GRAVE, "grave_key");
        KEY_SPRITES.put(Keyboard.KEY_BACKSLASH, "backslash_key");
        KEY_SPRITES.put(Keyboard.KEY_COMMA, "comma_key");
        KEY_SPRITES.put(Keyboard.KEY_PERIOD, "period_key");
        KEY_SPRITES.put(Keyboard.KEY_SLASH, "slash_key");
        KEY_SPRITES.put(LEFT_MOUSE, "left_mouse");
        KEY_SPRITES.put(RIGHT_MOUSE, "right_mouse");
        KEY_SPRITES.put(MIDDLE_MOUSE, "mouse_scroll_button");
    }

    private ControlTooltips() {
    }

    public interface Provider {
        void addControlTooltips(List<Entry> tooltips);
    }

    public static final class Entry {
        private final int key;
        private final String action;

        private Entry(int key, String action) {
            this.key = key;
            this.action = action;
        }
    }

    public static Entry of(int key, String translationKey) {
        return new Entry(key, I18n.format(translationKey));
    }

    public static Entry of(KeyBinding binding, String translationKey) {
        return of(binding.getKeyCode(), translationKey);
    }

    private static boolean isDown(int key) {
        if (key < 0) return Mouse.isButtonDown(key + 100);
        return key > 0 && Keyboard.isKeyDown(key);
    }

    private static ResourceLocation sprite(int key, boolean pressed) {
        String name = KEY_SPRITES.get(key);
        if (name == null) name = key < 0 ? "mouse_base" : "unrecognized_key";
        else if (pressed) name += "_pressed";
        String folder = LegacyOptions.getUIMode().isSD() ? "sd/" : LegacyOptions.getUIMode().isFHD() ? "" : "hd/";
        return new ResourceLocation("legacy", "textures/gui/control/kbm/" + folder + name + ".png");
    }

    public static void render(List<Entry> entries, int height) {
        if (!LegacyOptions.displayControlTooltips || entries.isEmpty()) return;
        Minecraft minecraft = Minecraft.getMinecraft();
        boolean sd = LegacyOptions.getUIMode().isSD();
        boolean inScreen = minecraft.currentScreen != null;
        int iconSize = sd ? 10 : 15;
        float hudDiff = 1.0f - Math.max(0.0f, LegacyOptions.hudDistance - 0.5f) * 2;
        float alpha = Math.max(inScreen ? 0.2f : 0.0f, LegacyOptions.hudOpacity);
        int textColor = Math.round(alpha * 255) << 24 | 0xFFFFFF;
        GlStateManager.pushMatrix();
        GlStateManager.translate(32 - 30 * hudDiff, height - (29 - (15 - (sd ? 9 : 15)) / 2 - 16 * hudDiff), 0.0f);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        for (Entry entry : entries) {
            GlStateManager.color(1.0f, 1.0f, 1.0f, alpha);
            minecraft.getTextureManager().bindTexture(sprite(entry.key, inScreen && isDown(entry.key)));
            Gui.drawModalRectWithCustomSizedTexture(0, sd ? -2 : -4, 0.0f, 0.0f, iconSize, iconSize, iconSize, iconSize);
            int textX = iconSize + (sd ? 0 : 2);
            minecraft.fontRenderer.drawStringWithShadow(entry.action, textX, 0, textColor);
            GlStateManager.translate(textX + minecraft.fontRenderer.getStringWidth(entry.action) + 10, 0.0f, 0.0f);
        }
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        GlStateManager.popMatrix();
    }
}
