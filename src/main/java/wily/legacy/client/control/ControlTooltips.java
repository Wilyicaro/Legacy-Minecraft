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

    private static final Map<Integer, ControllerBinding> SCREEN_KEYS = new HashMap<>();
    private static final Map<ControllerBinding, String> GLYPHS = new HashMap<>();
    private static final Map<ResourceLocation, Boolean> EXISTING_GLYPHS = new HashMap<>();

    static {
        SCREEN_KEYS.put(Keyboard.KEY_ESCAPE, ControllerBinding.RIGHT_BUTTON);
        SCREEN_KEYS.put(Keyboard.KEY_RETURN, ControllerBinding.DOWN_BUTTON);
        SCREEN_KEYS.put(Keyboard.KEY_NUMPADENTER, ControllerBinding.DOWN_BUTTON);
        SCREEN_KEYS.put(Keyboard.KEY_SPACE, ControllerBinding.DOWN_BUTTON);
        SCREEN_KEYS.put(Keyboard.KEY_X, ControllerBinding.LEFT_BUTTON);
        SCREEN_KEYS.put(Keyboard.KEY_O, ControllerBinding.UP_BUTTON);
        SCREEN_KEYS.put(Keyboard.KEY_LBRACKET, ControllerBinding.LEFT_BUMPER);
        SCREEN_KEYS.put(Keyboard.KEY_RBRACKET, ControllerBinding.RIGHT_BUMPER);
        SCREEN_KEYS.put(Keyboard.KEY_TAB, ControllerBinding.RIGHT_BUMPER);
        SCREEN_KEYS.put(Keyboard.KEY_W, ControllerBinding.RIGHT_TRIGGER);
        SCREEN_KEYS.put(Keyboard.KEY_UP, ControllerBinding.DPAD_UP);
        SCREEN_KEYS.put(Keyboard.KEY_DOWN, ControllerBinding.DPAD_DOWN);
        SCREEN_KEYS.put(Keyboard.KEY_LEFT, ControllerBinding.DPAD_LEFT);
        SCREEN_KEYS.put(Keyboard.KEY_RIGHT, ControllerBinding.DPAD_RIGHT);
        SCREEN_KEYS.put(LEFT_MOUSE, ControllerBinding.DOWN_BUTTON);
        SCREEN_KEYS.put(RIGHT_MOUSE, ControllerBinding.LEFT_BUTTON);
        SCREEN_KEYS.put(MOUSE_SCROLL, ControllerBinding.RIGHT_STICK);
        GLYPHS.put(ControllerBinding.DOWN_BUTTON, "down_button");
        GLYPHS.put(ControllerBinding.RIGHT_BUTTON, "right_button");
        GLYPHS.put(ControllerBinding.LEFT_BUTTON, "left_button");
        GLYPHS.put(ControllerBinding.UP_BUTTON, "up_button");
        GLYPHS.put(ControllerBinding.BACK, "back_button");
        GLYPHS.put(ControllerBinding.START, "start_button");
        GLYPHS.put(ControllerBinding.GUIDE, "guide_button");
        GLYPHS.put(ControllerBinding.LEFT_STICK_BUTTON, "left_stick_button");
        GLYPHS.put(ControllerBinding.RIGHT_STICK_BUTTON, "right_stick_button");
        GLYPHS.put(ControllerBinding.LEFT_BUMPER, "left_bumper");
        GLYPHS.put(ControllerBinding.RIGHT_BUMPER, "right_bumper");
        GLYPHS.put(ControllerBinding.LEFT_TRIGGER, "left_trigger");
        GLYPHS.put(ControllerBinding.RIGHT_TRIGGER, "right_trigger");
        GLYPHS.put(ControllerBinding.DPAD_UP, "dpad_up");
        GLYPHS.put(ControllerBinding.DPAD_DOWN, "dpad_down");
        GLYPHS.put(ControllerBinding.DPAD_LEFT, "dpad_left");
        GLYPHS.put(ControllerBinding.DPAD_RIGHT, "dpad_right");
        GLYPHS.put(ControllerBinding.TOUCHPAD_BUTTON, "touchpad");
        GLYPHS.put(ControllerBinding.CAPTURE, "capture_button");
        for (ControllerBinding binding : new ControllerBinding[]{ControllerBinding.LEFT_STICK, ControllerBinding.LEFT_STICK_UP, ControllerBinding.LEFT_STICK_DOWN, ControllerBinding.LEFT_STICK_LEFT, ControllerBinding.LEFT_STICK_RIGHT}) GLYPHS.put(binding, "left_stick");
        for (ControllerBinding binding : new ControllerBinding[]{ControllerBinding.RIGHT_STICK, ControllerBinding.RIGHT_STICK_UP, ControllerBinding.RIGHT_STICK_DOWN, ControllerBinding.RIGHT_STICK_LEFT, ControllerBinding.RIGHT_STICK_RIGHT}) GLYPHS.put(binding, "right_stick");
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
        private ControllerBinding[] pad;

        private Entry(int[] keys, String separator, String action) {
            this.keys = keys;
            this.separator = separator;
            this.action = action;
        }

        public Entry pad(ControllerBinding... bindings) {
            this.pad = bindings;
            return this;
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
        if (slot != null && slot.getHasStack()) tooltips.add(of(LEFT_MOUSE, Keyboard.KEY_LSHIFT, quickMoveAction(container, slot)).pad(ControllerBinding.UP_BUTTON));
        if (slot != null && !dragging && LegacyTips.hasTip(slot.getStack())) tooltips.add(of(Keyboard.KEY_W, "legacy.action.whats_this"));
        if (carried.getCount() > 1 && !outside) tooltips.add(of(LEFT_MOUSE, "legacy.action.distribute").pad(ControllerBinding.LEFT_TRIGGER));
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

    private static ResourceLocation[] padSprites(Entry entry, boolean inScreen) {
        ControllerBinding[] bindings = entry.pad;
        if (bindings == null) {
            bindings = new ControllerBinding[entry.keys.length];
            for (int i = 0; i < entry.keys.length; i++) {
                bindings[i] = inScreen ? SCREEN_KEYS.get(entry.keys[i]) : null;
                if (bindings[i] == null) bindings[i] = findBinding(entry.keys[i]);
                if (bindings[i] == null) return null;
            }
        }
        ResourceLocation[] sprites = new ResourceLocation[bindings.length];
        for (int i = 0; i < bindings.length; i++) sprites[i] = glyph(bindings[i], true);
        return sprites;
    }

    private static ControllerBinding findBinding(int key) {
        if (key == Keyboard.KEY_NONE) return null;
        for (KeyBinding keyBinding : Minecraft.getMinecraft().gameSettings.keyBindings) {
            if (keyBinding.getKeyCode() != key) continue;
            ControllerBinding binding = ControllerMappings.get(keyBinding);
            if (binding != null) return binding;
        }
        return null;
    }

    public static ResourceLocation glyph(ControllerBinding binding) {
        return glyph(binding, false);
    }

    public static ResourceLocation glyph(ControllerBinding binding, boolean allowPressed) {
        String name = GLYPHS.get(binding);
        String set = ControllerManager.getInstance().getGlyphSet();
        String folder = LegacyOptions.getUIMode().isSD() ? "sd/" : LegacyOptions.getUIMode().isFHD() ? "" : "hd/";
        if (name == null) return glyphPath(set, "", "unknown");
        boolean stick = name.endsWith("_stick");
        if (allowPressed && !stick && binding.state().pressed) {
            ResourceLocation pressed = findGlyph(set, folder, name + "_pressed");
            if (pressed != null) return pressed;
        }
        ResourceLocation normal = findGlyph(set, folder, name);
        return normal != null ? normal : glyphPath(set, "", "unknown");
    }

    private static ResourceLocation findGlyph(String set, String folder, String name) {
        ResourceLocation location = glyphPath(set, folder, name);
        if (glyphExists(location)) return location;
        if (folder.isEmpty()) return null;
        location = glyphPath(set, "", name);
        return glyphExists(location) ? location : null;
    }

    private static ResourceLocation glyphPath(String set, String folder, String name) {
        return new ResourceLocation("legacy", "textures/gui/control/" + set + "/" + folder + name + ".png");
    }

    private static boolean glyphExists(ResourceLocation location) {
        return EXISTING_GLYPHS.computeIfAbsent(location, l -> {
            try {
                Minecraft.getMinecraft().getResourceManager().getResource(l).close();
                return true;
            } catch (Exception exception) {
                return false;
            }
        });
    }

    public static ResourceLocation keySprite(int key) {
        return key != MOUSE_SCROLL && KEY_SPRITES.containsKey(key) ? sprite(key, false) : null;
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
        boolean controller = ControllerManager.getInstance().showsControllerIcons();
        for (Entry entry : entries) {
            ResourceLocation[] sprites = controller ? padSprites(entry, inScreen) : null;
            if (controller && sprites == null || !rendered.add(entry.action)) continue;
            int count = sprites != null ? sprites.length : entry.keys.length;
            int x = 0;
            for (int i = 0; i < count; i++) {
                if (i > 0) {
                    font.drawStringWithShadow(entry.separator, x, 0, textColor);
                    x += font.getStringWidth(entry.separator);
                }
                GlStateManager.color(1.0f, 1.0f, 1.0f, alpha);
                minecraft.getTextureManager().bindTexture(sprites != null ? sprites[i] : sprite(entry.keys[i], inScreen && isDown(entry.keys[i])));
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
