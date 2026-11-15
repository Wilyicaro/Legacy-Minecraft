package wily.legacy.client.control;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.io.Reader;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.GuiChat;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiScreenBook;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.gui.inventory.GuiEditSign;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.resources.IResource;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import wily.legacy.Legacy4J;
import wily.legacy.client.LegacyRenderUtil;
import wily.legacy.mixin.client.GuiScreenAccessor;
import wily.legacy.mixin.client.GuiScreenBookAccessor;

public final class KeyboardOverlay {
    private static final int WIDTH = 385;
    private static final int HEIGHT = 154;
    private static final int ACCENT_DELAY = 500;
    private static final ResourceLocation LAYOUT = new ResourceLocation("legacy", "keyboard_layout/en_us.json");
    private static final ResourceLocation BUTTON_SLOT = new ResourceLocation("legacy", "textures/gui/container/button_slot.png");
    private static final ResourceLocation BUTTON_SLOT_HIGHLIGHTED = new ResourceLocation("legacy", "textures/gui/container/button_slot_highlighted.png");
    private static final ResourceLocation BUTTON_SLOT_SELECTED = new ResourceLocation("legacy", "textures/gui/container/button_slot_selected.png");
    private static final SoundEvent ACTION = sound("random.action");
    private static final SoundEvent BACKSPACE = sound("random.backspace");
    private static final SoundEvent SHIFT_LOCK = sound("random.shift_lock");
    private static final SoundEvent SHIFT_UNLOCK = sound("random.shift_unlock");
    private static final Map<Class<?>, List<Field>> TEXT_FIELDS = new HashMap<>();
    private final Minecraft minecraft;
    private final List<Key> keys = new ArrayList<>();
    private GuiScreen screen;
    private float panelX;
    private float panelY;
    private int focused;
    private boolean shift;
    private boolean shiftLock;
    private long shiftPressedAt;
    private long lastShiftRelease;
    private Key heldKey;
    private long heldSince;
    private int selectedChar;

    KeyboardOverlay(Minecraft minecraft) {
        this.minecraft = minecraft;
    }

    private static SoundEvent sound(String name) {
        return new SoundEvent(new ResourceLocation("legacy", name));
    }

    private static final class Key {
        final int x;
        final int y;
        final int width;
        final int height;
        final String chars;
        final String shiftChars;
        final int action;
        final ResourceLocation icon;
        final int iconWidth;
        final int iconHeight;
        final SoundEvent sound;
        ControllerBinding binding;

        Key(int x, int y, int width, int height, String chars, String shiftChars, int action, ResourceLocation icon, int iconWidth, int iconHeight, SoundEvent sound) {
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
            this.chars = chars;
            this.shiftChars = shiftChars;
            this.action = action;
            this.icon = icon;
            this.iconWidth = iconWidth;
            this.iconHeight = iconHeight;
            this.sound = sound;
        }

        boolean isChar() {
            return action == 0;
        }
    }

    public boolean isOpen(GuiScreen current) {
        return screen != null && screen == current;
    }

    public void close() {
        screen = null;
        heldKey = null;
    }

    public void open(GuiScreen target, int[] anchor) {
        if (keys.isEmpty()) buildKeys();
        if (keys.isEmpty()) return;
        screen = target;
        focused = 0;
        heldKey = null;
        float scale = getScale();
        float width = WIDTH * scale;
        float height = HEIGHT * scale;
        if (anchor != null) {
            panelX = anchor[0] + (anchor[2] - width) / 2;
            panelY = target.height - (anchor[1] + anchor[3]) >= height + 4 ? anchor[1] + anchor[3] + 4 : anchor[1] - height - 4;
        } else {
            panelX = (target.width - width) / 2;
            panelY = target instanceof GuiScreenBook ? target.height - height - 2 : (target.height - height) / 2 + 60;
        }
        clampPanel();
    }

    public boolean autoOpen(GuiScreen target) {
        if (target instanceof GuiChat) {
            List<GuiTextField> fields = getTextFields(target);
            open(target, fields.isEmpty() ? null : bounds(fields.get(0)));
            return true;
        }
        if (target instanceof GuiEditSign || target instanceof GuiScreenBook && ((GuiScreenBookAccessor) target).legacy$isUnsigned()) {
            open(target, null);
            return true;
        }
        return false;
    }

    public void openForClickedField(GuiScreen target, int x, int y) {
        for (GuiTextField field : getTextFields(target)) {
            if (field.isFocused() && x >= field.x && y >= field.y && x < field.x + field.width && y < field.y + field.height) {
                open(target, bounds(field));
                return;
            }
        }
    }

    public static List<GuiTextField> getTextFields(GuiScreen target) {
        List<Field> fields = TEXT_FIELDS.computeIfAbsent(target.getClass(), KeyboardOverlay::findTextFields);
        List<GuiTextField> result = new ArrayList<>();
        for (Field field : fields) {
            try {
                Object value = field.get(target);
                if (value instanceof GuiTextField && ((GuiTextField) value).getVisible()) result.add((GuiTextField) value);
            } catch (IllegalAccessException ignored) {
            }
        }
        return result;
    }

    private static List<Field> findTextFields(Class<?> type) {
        List<Field> fields = new ArrayList<>();
        for (Class<?> current = type; current != null && current != GuiScreen.class; current = current.getSuperclass()) {
            for (Field field : current.getDeclaredFields()) {
                if (!GuiTextField.class.isAssignableFrom(field.getType())) continue;
                try {
                    field.setAccessible(true);
                    fields.add(field);
                } catch (RuntimeException ignored) {
                }
            }
        }
        return fields;
    }

    private static int[] bounds(GuiTextField field) {
        return new int[]{field.x, field.y, field.width, field.height};
    }

    private float getScale() {
        GuiScreen target = screen != null ? screen : minecraft.currentScreen;
        if (target == null) return 1.0f;
        return Math.min(1.0f, Math.min((target.width - 4) / (float) WIDTH, (target.height - 4) / (float) HEIGHT));
    }

    private void clampPanel() {
        float scale = getScale();
        panelX = MathHelper.clamp(panelX, 0, Math.max(0, screen.width - WIDTH * scale));
        panelY = MathHelper.clamp(panelY, 0, Math.max(0, screen.height - HEIGHT * scale));
    }

    private void buildKeys() {
        keys.clear();
        int x = 0;
        int y = 0;
        try (IResource resource = minecraft.getResourceManager().getResource(LAYOUT); Reader reader = new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8)) {
            JsonArray layout = new JsonParser().parse(reader).getAsJsonObject().getAsJsonArray("layout");
            for (JsonElement element : layout) {
                String chars;
                String shiftChars = null;
                int width = 25;
                ResourceLocation icon = null;
                SoundEvent keySound = null;
                if (element.isJsonObject()) {
                    JsonObject object = element.getAsJsonObject();
                    chars = object.get("chars").getAsString();
                    if (object.has("shiftChars")) shiftChars = object.get("shiftChars").getAsString();
                    if (object.has("width")) width = object.get("width").getAsInt();
                    if (object.has("icon")) icon = texture(object.get("icon").getAsString());
                    if (object.has("soundEvent")) keySound = new SoundEvent(new ResourceLocation(object.get("soundEvent").getAsString()));
                } else {
                    chars = element.getAsString();
                }
                if (x > 0 && x + width > 268) {
                    x = 0;
                    y += 21;
                }
                Key key = new Key(63 + x, 28 + y, width, 20, chars, shiftChars, 0, icon, 20, 11, keySound);
                if (chars.startsWith(" ")) key.binding = ControllerBinding.UP_BUTTON;
                keys.add(key);
                x += width + 1;
            }
        } catch (Exception exception) {
            Legacy4J.LOGGER.warn("Failed to load {}", LAYOUT, exception);
            keys.clear();
            return;
        }
        addActionKey(6, 27, 40, Keyboard.KEY_LEFT, "scroll_left", 6, 11, null, ControllerBinding.LEFT_BUMPER);
        addActionKey(6, 67, 20, Keyboard.KEY_UP, "scroll_up", 13, 7, null, null);
        addActionKey(6, 87, 20, Keyboard.KEY_DOWN, "scroll_down", 13, 7, null, null);
        addActionKey(6, 107, 40, Keyboard.KEY_LSHIFT, "shift", 14, 14, null, ControllerBinding.LEFT_STICK_BUTTON);
        addActionKey(WIDTH - 56, 27, 40, Keyboard.KEY_RIGHT, "scroll_right", 6, 11, null, ControllerBinding.RIGHT_BUMPER);
        addActionKey(WIDTH - 56, 67, 40, Keyboard.KEY_BACK, "back", 18, 16, BACKSPACE, ControllerBinding.LEFT_BUTTON);
        addActionKey(WIDTH - 56, 107, 40, Keyboard.KEY_RETURN, "tick", 28, 24, null, ControllerBinding.START);
    }

    private void addActionKey(int x, int y, int height, int action, String icon, int iconWidth, int iconHeight, SoundEvent sound, ControllerBinding binding) {
        Key key = new Key(x, y, 50, height, null, null, action, texture("legacy:widget/" + icon), iconWidth, iconHeight, sound);
        key.binding = binding;
        keys.add(key);
    }

    private static ResourceLocation texture(String sprite) {
        ResourceLocation location = new ResourceLocation(sprite);
        return new ResourceLocation(location.getNamespace(), "textures/gui/" + location.getPath() + ".png");
    }

    void handleController() {
        if (ControllerBinding.RIGHT_BUTTON.state().justPressed) {
            close();
            return;
        }
        if (ControllerBinding.START.state().justPressed) {
            done();
            return;
        }
        long now = Minecraft.getSystemTime();
        boolean accents = heldKey != null && now - heldSince >= ACCENT_DELAY && getChars(heldKey).length() > 1;
        if (accents) {
            if (ControllerBinding.DPAD_LEFT.state().canClick() || ControllerBinding.LEFT_STICK_LEFT.state().canClick()) selectedChar = Math.floorMod(selectedChar - 1, getChars(heldKey).length());
            if (ControllerBinding.DPAD_RIGHT.state().canClick() || ControllerBinding.LEFT_STICK_RIGHT.state().canClick()) selectedChar = Math.floorMod(selectedChar + 1, getChars(heldKey).length());
        } else {
            moveFocus(ControllerBinding.DPAD_UP, ControllerBinding.LEFT_STICK_UP, 0, -1);
            moveFocus(ControllerBinding.DPAD_DOWN, ControllerBinding.LEFT_STICK_DOWN, 0, 1);
            moveFocus(ControllerBinding.DPAD_LEFT, ControllerBinding.LEFT_STICK_LEFT, -1, 0);
            moveFocus(ControllerBinding.DPAD_RIGHT, ControllerBinding.LEFT_STICK_RIGHT, 1, 0);
        }
        if (ControllerBinding.LEFT_BUTTON.state().canClick()) press(Keyboard.KEY_BACK, BACKSPACE);
        if (ControllerBinding.UP_BUTTON.state().canClick()) typeSpace();
        if (ControllerBinding.LEFT_BUMPER.state().canClick()) press(Keyboard.KEY_LEFT, ACTION);
        if (ControllerBinding.RIGHT_BUMPER.state().canClick()) press(Keyboard.KEY_RIGHT, ACTION);
        if (ControllerBinding.LEFT_STICK_BUTTON.state().justPressed) shiftPressed();
        if (ControllerBinding.LEFT_STICK_BUTTON.state().released) shiftReleased();
        BindingState confirm = ControllerBinding.DOWN_BUTTON.state();
        Key key = focused >= 0 && focused < keys.size() ? keys.get(focused) : null;
        if (key != null && confirm.justPressed) {
            if (key.isChar()) {
                heldKey = key;
                heldSince = now;
                selectedChar = 0;
            } else if (key.action == Keyboard.KEY_LSHIFT) {
                shiftPressed();
            } else {
                activate(key);
            }
        } else if (key != null && !key.isChar() && key.action != Keyboard.KEY_LSHIFT && key.action != Keyboard.KEY_RETURN && confirm.pressed && confirm.canClick()) {
            activate(key);
        }
        if (confirm.released) {
            if (heldKey != null) {
                String chars = getChars(heldKey);
                typeChar(heldKey, chars.charAt(Math.min(selectedChar, chars.length() - 1)));
                heldKey = null;
            } else if (key != null && key.action == Keyboard.KEY_LSHIFT) {
                shiftReleased();
            }
        }
        BindingState.Axis stick = ControllerBinding.RIGHT_STICK.axis();
        if (stick.pressed && screen != null) {
            float speed = 0.25f * ControllerManager.getInstance().getInputTicks();
            panelX += stick.getSmoothX() * speed;
            panelY += stick.getSmoothY() * speed;
            clampPanel();
        }
    }

    private void moveFocus(ControllerBinding dpad, ControllerBinding stick, int dx, int dy) {
        if (!dpad.state().canClick() && !stick.state().canClick()) return;
        if (focused < 0 || focused >= keys.size()) {
            focused = 0;
            return;
        }
        Key from = keys.get(focused);
        float fromX = from.x + from.width / 2.0f;
        float fromY = from.y + from.height / 2.0f;
        int best = -1;
        float bestScore = Float.MAX_VALUE;
        for (int i = 0; i < keys.size(); i++) {
            Key target = keys.get(i);
            if (target == from) continue;
            float primary = dx != 0 ? (target.x + target.width / 2.0f - fromX) * dx : (target.y + target.height / 2.0f - fromY) * dy;
            if (primary <= 0) continue;
            float perpendicular = dx != 0 ? gap(target.y, target.y + target.height, from.y, from.y + from.height) : gap(target.x, target.x + target.width, from.x, from.x + from.width);
            float score = primary + perpendicular * 2;
            if (score < bestScore) {
                bestScore = score;
                best = i;
            }
        }
        if (best >= 0) focused = best;
    }

    private static float gap(int min, int max, int otherMin, int otherMax) {
        if (max <= otherMin) return otherMin - max;
        if (otherMax <= min) return min - otherMax;
        return 0;
    }

    private void activate(Key key) {
        if (key.isChar()) {
            typeChar(key, getChars(key).charAt(0));
        } else if (key.action == Keyboard.KEY_RETURN) {
            done();
        } else if (key.action == Keyboard.KEY_LSHIFT) {
            shiftPressed();
            shiftReleased();
        } else {
            press(key.action, key.sound != null ? key.sound : ACTION);
        }
    }

    private void typeChar(Key key, char character) {
        if (screen == null) return;
        try {
            ((GuiScreenAccessor) screen).legacy$keyTyped(character, 0);
        } catch (Exception exception) {
            Legacy4J.LOGGER.warn("Failed to type {}", character, exception);
        }
        playSound(key.sound != null ? key.sound : ACTION);
        if (key.shiftChars != null && shift && !shiftLock) shift = false;
    }

    private void typeSpace() {
        for (Key key : keys) {
            if (key.isChar() && key.chars.startsWith(" ")) {
                typeChar(key, ' ');
                return;
            }
        }
    }

    private void press(int keyCode, SoundEvent sound) {
        if (screen == null) return;
        ControllerManager.simulateScreenKey(screen, keyCode);
        playSound(sound);
    }

    private void shiftPressed() {
        shiftPressedAt = Minecraft.getSystemTime();
    }

    private void shiftReleased() {
        long now = Minecraft.getSystemTime();
        if (shiftLock) {
            shiftLock = false;
            shift = false;
            playSound(SHIFT_UNLOCK);
        } else if (now - lastShiftRelease <= 300 || now - shiftPressedAt >= 600) {
            shiftLock = true;
            shift = true;
            playSound(SHIFT_LOCK);
        } else {
            shift = !shift;
            playSound(ACTION);
        }
        lastShiftRelease = now;
    }

    private void done() {
        GuiScreen target = screen;
        close();
        playSound(ACTION);
        if (target instanceof GuiChat) ControllerManager.simulateScreenKey(target, Keyboard.KEY_RETURN);
    }

    private String getChars(Key key) {
        return key.shiftChars != null && (shift || shiftLock || Keyboard.isKeyDown(Keyboard.KEY_LSHIFT) || Keyboard.isKeyDown(Keyboard.KEY_RSHIFT)) ? key.shiftChars : key.chars;
    }

    private void playSound(SoundEvent sound) {
        minecraft.getSoundHandler().playSound(PositionedSoundRecord.getMasterRecord(sound, 1.0f));
    }

    private int[] getMouse() {
        return new int[]{Mouse.getX() * screen.width / minecraft.displayWidth, screen.height - Mouse.getY() * screen.height / minecraft.displayHeight - 1};
    }

    private int keyAt(int mouseX, int mouseY) {
        float scale = getScale();
        float localX = (mouseX - panelX) / scale;
        float localY = (mouseY - panelY) / scale;
        for (int i = 0; i < keys.size(); i++) {
            Key key = keys.get(i);
            if (localX >= key.x && localY >= key.y && localX < key.x + key.width && localY < key.y + key.height) return i;
        }
        return -1;
    }

    public boolean handleMouse(GuiScreen current) {
        if (!isOpen(current) || Mouse.getEventButton() != 0) return false;
        if (!Mouse.getEventButtonState()) return true;
        int[] mouse = getMouse();
        float scale = getScale();
        boolean inside = mouse[0] >= panelX && mouse[1] >= panelY && mouse[0] < panelX + WIDTH * scale && mouse[1] < panelY + HEIGHT * scale;
        if (!inside) {
            close();
            return false;
        }
        int index = keyAt(mouse[0], mouse[1]);
        if (index >= 0) {
            focused = index;
            activate(keys.get(index));
        }
        return true;
    }

    public boolean handleKeyboard(GuiScreen current) {
        if (!isOpen(current) || !Keyboard.getEventKeyState()) return false;
        close();
        return Keyboard.getEventKey() == Keyboard.KEY_ESCAPE;
    }

    public void render(GuiScreen current) {
        if (!isOpen(current)) return;
        boolean controller = ControllerManager.getInstance().isControllerTheLastInput();
        int[] mouse = getMouse();
        int hovered = controller ? focused : keyAt(mouse[0], mouse[1]);
        float scale = getScale();
        GlStateManager.pushMatrix();
        GlStateManager.translate(panelX, panelY, 400.0f);
        GlStateManager.scale(scale, scale, 1.0f);
        GlStateManager.disableDepth();
        GlStateManager.disableLighting();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(770, 771);
        GlStateManager.color(1.0f, 1.0f, 1.0f, 0.8f);
        LegacyRenderUtil.renderPanel(0, 0, WIDTH, HEIGHT, true);
        LegacyRenderUtil.renderPanelRecess(4, 25, 53, 123, true);
        LegacyRenderUtil.renderPanelRecess(WIDTH - 58, 25, 53, 123, true);
        LegacyRenderUtil.renderPanelRecess((WIDTH - 267) / 2, 24, 267, 125, false);
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        String title = I18n.format("legacy.menu.keyboard");
        GlStateManager.pushMatrix();
        GlStateManager.translate((WIDTH - minecraft.fontRenderer.getStringWidth(title) * 1.5f) / 2, 8, 0);
        GlStateManager.scale(1.5f, 1.5f, 1.0f);
        minecraft.fontRenderer.drawString(title, 0, 0, LegacyRenderUtil.GRAY_TEXT);
        GlStateManager.popMatrix();
        for (int i = 0; i < keys.size(); i++) renderKey(keys.get(i), i == hovered);
        if (heldKey != null && Minecraft.getSystemTime() - heldSince >= ACCENT_DELAY && getChars(heldKey).length() > 1) renderAccents(heldKey);
        GlStateManager.enableDepth();
        GlStateManager.popMatrix();
    }

    private void renderKey(Key key, boolean highlighted) {
        GlStateManager.enableBlend();
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        if (key.isChar()) {
            LegacyRenderUtil.renderButton(key.x, key.y, key.width, key.height, highlighted, 1.0f);
        } else {
            ResourceLocation slot = highlighted ? BUTTON_SLOT_HIGHLIGHTED : key.action == Keyboard.KEY_LSHIFT && shiftLock ? BUTTON_SLOT_SELECTED : BUTTON_SLOT;
            LegacyRenderUtil.blitNineSlice(slot, key.x, key.y, key.width, key.height, 18, 18, 1, 1, 1, 1, 1.0f);
        }
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        int bindingOffset = 0;
        if (key.binding != null && ControllerManager.getInstance().isConnected()) {
            LegacyRenderUtil.blit(ControlTooltips.glyph(key.binding), key.x + 2, key.y + (key.height - 13) / 2, 13, 13);
            bindingOffset = 15;
        }
        if (key.icon != null) {
            int centered = (key.width - key.iconWidth) / 2;
            LegacyRenderUtil.blit(key.icon, key.x + centered + Math.max(0, 2 + bindingOffset - centered), key.y + (key.height - key.iconHeight) / 2, key.iconWidth, key.iconHeight);
            return;
        }
        String label = String.valueOf(getChars(key).charAt(0));
        minecraft.fontRenderer.drawString(label, key.x + (key.width - minecraft.fontRenderer.getStringWidth(label)) / 2, key.y + (key.height - 8) / 2, highlighted ? 0xFFFF00 : 0xFFFFFF);
    }

    private void renderAccents(Key key) {
        String chars = getChars(key);
        int width = 18;
        for (int i = 0; i < chars.length(); i++) width += minecraft.fontRenderer.getCharWidth(chars.charAt(i)) + (i == 0 ? 0 : 2);
        int x = key.x + (key.width - width) / 2;
        int y = key.y - 17;
        LegacyRenderUtil.renderPointerPanel(x, y, width, 15);
        int offset = 0;
        for (int i = 0; i < chars.length(); i++) {
            String character = String.valueOf(chars.charAt(i));
            minecraft.fontRenderer.drawString(character, x + 9 + offset, y + 3, i == selectedChar ? 0xFFFF00 : 0xFFFFFF);
            offset += minecraft.fontRenderer.getStringWidth(character) + 2;
        }
    }
}
