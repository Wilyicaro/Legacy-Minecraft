package wily.legacy.client.control;

import wily.legacy.client.LegacyTips;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemBow;
import net.minecraft.item.ItemSword;
import net.minecraft.tileentity.TileEntityFurnace;
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraft.inventory.ContainerEnchantment;
import net.minecraft.inventory.ContainerBrewingStand;
import net.minecraft.inventory.ContainerFurnace;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.client.gui.GuiButton;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.EntityLiving;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.ContainerPlayer;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import wily.legacy.client.LegacyOptions;

public final class ControlTooltips {
    public static final int LEFT_MOUSE = -100;
    public static final int RIGHT_MOUSE = -99;
    public static final int MIDDLE_MOUSE = -98;
    public static final int MOUSE_SCROLL = -97;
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
        KEY_SPRITES.put(MOUSE_SCROLL, "mouse_scroll");
    }

    private ControlTooltips() {
    }

    public interface Provider {
        void addControlTooltips(List<Entry> tooltips);
    }

    public static final class Entry {
        private final int[] keys;
        private final String separator;
        private final String action;

        private Entry(int[] keys, String separator, String action) {
            this.keys = keys;
            this.separator = separator;
            this.action = action;
        }
    }

    public static Entry of(int key, String translationKey, Object... args) {
        return new Entry(new int[]{key}, "", I18n.format(translationKey, args));
    }

    public static Entry of(KeyBinding binding, String translationKey) {
        return of(binding.getKeyCode(), translationKey);
    }

    public static Entry of(int first, int second, String translationKey) {
        return new Entry(new int[]{first, second}, "+", I18n.format(translationKey));
    }

    public static Entry either(int first, int second, String translationKey) {
        return new Entry(new int[]{first, second}, "  ", I18n.format(translationKey));
    }

    public static void add(List<Entry> tooltips, int key, String translationKey) {
        if (translationKey != null) tooltips.add(of(key, translationKey));
    }

    public static void addSelect(List<Entry> tooltips, List<GuiButton> buttons) {
        for (GuiButton button : buttons) {
            if (!button.enabled || !button.visible || !button.isMouseOver()) continue;
            tooltips.add(of(LEFT_MOUSE, "mco.template.button.select"));
            return;
        }
    }

    public static void addContainerTooltips(List<Entry> tooltips, Container container, Slot slot, boolean outside, boolean dragging) {
        ItemStack carried = Minecraft.getMinecraft().player.inventory.getItemStack();
        boolean drop = outside && !carried.isEmpty();
        add(tooltips, LEFT_MOUSE, drop ? carried.getCount() > 1 ? "legacy.action.drop_all" : "legacy.action.drop" : dragging ? null : mainAction(slot, carried));
        tooltips.add(of(Keyboard.KEY_ESCAPE, "legacy.action.exit"));
        add(tooltips, RIGHT_MOUSE, drop ? carried.getCount() > 1 ? "legacy.action.drop_one" : "legacy.action.drop" : dragging ? null : offAction(slot, carried));
        if (slot != null && slot.getHasStack()) tooltips.add(of(LEFT_MOUSE, Keyboard.KEY_LSHIFT, quickMoveAction(container, slot)));
        if (slot != null && !dragging && LegacyTips.hasTip(slot.getStack())) tooltips.add(of(Keyboard.KEY_W, "legacy.action.whats_this"));
        if (carried.getCount() > 1 && !outside) tooltips.add(of(LEFT_MOUSE, "legacy.action.distribute"));
    }

    public static String mainAction(Slot slot, ItemStack carried) {
        if (slot == null) return null;
        if (slot.getHasStack() && !sameItem(slot.getStack(), carried)) {
            if (carried.isEmpty()) return "legacy.action.take";
            return slot.isItemValid(carried) ? "legacy.action.swap" : null;
        }
        if (carried.isEmpty() || !slot.isItemValid(carried)) return null;
        return slot.getSlotStackLimit() == 1 ? "legacy.action.place_one" : carried.getCount() > 1 ? "legacy.action.place_all" : "legacy.action.place";
    }

    public static String offAction(Slot slot, ItemStack carried) {
        if (slot == null) return null;
        if (carried.isEmpty()) return slot.getStack().getCount() > 1 ? "legacy.action.take_half" : null;
        if (!slot.isItemValid(carried)) return null;
        if (slot.getHasStack() && !sameItem(slot.getStack(), carried)) return "legacy.action.swap";
        return carried.getCount() > 1 ? "legacy.action.place_one" : "legacy.action.place";
    }

    private static String quickMoveAction(Container container, Slot slot) {
        if (canEquip(container, slot)) return "legacy.action.equip";
        ItemStack stack = slot.getStack();
        if (!(slot.inventory instanceof InventoryPlayer)) return "legacy.action.quick_move";
        if (container instanceof ContainerFurnace) {
            if (!FurnaceRecipes.instance().getSmeltingResult(stack).isEmpty()) return "legacy.action.move_ingredient";
            if (TileEntityFurnace.isItemFuel(stack)) return "legacy.action.move_fuel";
        } else if (container instanceof ContainerBrewingStand) {
            if (container.getSlot(4).isItemValid(stack)) return "legacy.action.move_fuel";
            for (int i = 0; i < 4; i++) {
                if (container.getSlot(i).isItemValid(stack)) return "legacy.action.move_ingredient";
            }
        } else if (container instanceof ContainerEnchantment) {
            if (stack.isItemEnchantable()) return stack.getItem() instanceof ItemSword || stack.getItem() instanceof ItemBow ? "legacy.action.move_weapon" : stack.getItem() instanceof ItemArmor ? "legacy.action.move_armor" : "legacy.action.move_tool";
            if (container.getSlot(1).isItemValid(stack)) return "legacy.action.move_ingredient";
        }
        return "legacy.action.quick_move";
    }

    private static boolean canEquip(Container container, Slot slot) {
        if (!(container instanceof ContainerPlayer) || slot.slotNumber < 9) return false;
        EntityEquipmentSlot equipment = EntityLiving.getSlotForItemStack(slot.getStack());
        if (equipment.getSlotType() == EntityEquipmentSlot.Type.ARMOR) return !container.getSlot(8 - equipment.getIndex()).getHasStack();
        return equipment == EntityEquipmentSlot.OFFHAND && slot.slotNumber != 45 && !container.getSlot(45).getHasStack();
    }

    private static boolean sameItem(ItemStack first, ItemStack second) {
        return ItemStack.areItemsEqual(first, second) && ItemStack.areItemStackTagsEqual(first, second);
    }

    private static boolean isDown(int key) {
        if (key == MOUSE_SCROLL) return false;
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
        FontRenderer font = minecraft.fontRenderer;
        boolean sd = LegacyOptions.getUIMode().isSD();
        boolean inScreen = minecraft.currentScreen != null;
        int iconSize = sd ? 10 : 15;
        float hudDiff = 1.0f - Math.max(0.0f, LegacyOptions.hudDistance - 0.5f) * 2;
        float alpha = Math.max(inScreen ? 0.2f : 0.0f, LegacyOptions.hudOpacity);
        if (alpha * 255 < 4) return;
        int textColor = Math.round(alpha * 255) << 24 | 0xFFFFFF;
        Set<String> rendered = new HashSet<>();
        GlStateManager.pushMatrix();
        GlStateManager.translate(32 - 30 * hudDiff, height - (29 - (15 - (sd ? 9 : 15)) / 2 - 16 * hudDiff), 0.0f);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.disableLighting();
        GlStateManager.disableDepth();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        for (Entry entry : entries) {
            if (!rendered.add(entry.action)) continue;
            int x = 0;
            for (int i = 0; i < entry.keys.length; i++) {
                if (i > 0) {
                    font.drawStringWithShadow(entry.separator, x, 0, textColor);
                    x += font.getStringWidth(entry.separator);
                }
                GlStateManager.color(1.0f, 1.0f, 1.0f, alpha);
                minecraft.getTextureManager().bindTexture(sprite(entry.keys[i], inScreen && isDown(entry.keys[i])));
                Gui.drawModalRectWithCustomSizedTexture(x, sd ? -2 : -4, 0.0f, 0.0f, iconSize, iconSize, iconSize, iconSize);
                x += iconSize;
            }
            int textX = x + (sd ? 0 : 2);
            font.drawStringWithShadow(entry.action, textX, 0, textColor);
            GlStateManager.translate(textX + font.getStringWidth(entry.action) + 10, 0.0f, 0.0f);
        }
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        GlStateManager.popMatrix();
    }
}
