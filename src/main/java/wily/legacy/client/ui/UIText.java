package wily.legacy.client.ui;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.resources.IResource;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.input.Keyboard;
import wily.legacy.client.Legacy4JClient;
import wily.legacy.client.LegacyOptions;
import wily.legacy.client.control.ControlTooltips;
import wily.legacy.client.control.ControllerBinding;
import wily.legacy.client.control.ControllerManager;
import wily.legacy.client.control.ControllerMappings;

public final class UIText {
    private static final char FIRST_ICON = '';
    private static final String FOOD = "🍖";

    public final String text;
    public final FontRenderer font;
    private final List<Icon> icons;

    private UIText(String text, List<Icon> icons, FontRenderer font) {
        this.text = text;
        this.icons = icons;
        this.font = font;
    }

    public static UIText of(JsonElement component) {
        Minecraft minecraft = Minecraft.getMinecraft();
        List<Icon> icons = new ArrayList<>();
        FontRenderer[] font = {minecraft.fontRenderer};
        StringBuilder builder = new StringBuilder();
        append(component, builder, icons, font);
        String text = builder.toString().replace("\\n", "\n").replace("\r", "");
        if (text.contains(FOOD)) {
            char placeholder = (char) (FIRST_ICON + icons.size());
            icons.add(new Icon(Arrays.asList(UISprites.get("hud/food_empty"), UISprites.get("hud/food_full")), 9, -1, true));
            text = text.replace(FOOD, String.valueOf(placeholder));
        }
        return new UIText(text, icons, font[0]);
    }

    private static void append(JsonElement component, StringBuilder builder, List<Icon> icons, FontRenderer[] font) {
        if (component == null || component.isJsonNull()) return;
        if (component.isJsonPrimitive()) {
            builder.append(component.getAsString());
            return;
        }
        if (component.isJsonArray()) {
            for (JsonElement element : component.getAsJsonArray()) append(element, builder, icons, font);
            return;
        }
        JsonObject object = component.getAsJsonObject();
        if (object.has("font") && object.get("font").getAsString().equals("minecraft:alt")) font[0] = Minecraft.getMinecraft().standardGalacticFontRenderer;
        String content = object.has("baseDir") ? readBaseDir(object.get("baseDir").getAsString()) : null;
        if (content != null) builder.append(content);
        else if (object.has("translate")) {
            List<Object> args = new ArrayList<>();
            JsonArray array = object.has("args") ? object.getAsJsonArray("args") : object.has("with") ? object.getAsJsonArray("with") : new JsonArray();
            for (JsonElement arg : array) {
                if (arg.isJsonPrimitive() && arg.getAsString().startsWith("controlIcon.")) {
                    args.add(String.valueOf((char) (FIRST_ICON + icons.size())));
                    icons.add(controlIcon(arg.getAsString().substring(12)));
                } else {
                    StringBuilder nested = new StringBuilder();
                    append(arg, nested, icons, font);
                    args.add(nested.toString());
                }
            }
            builder.append(I18n.format(object.get("translate").getAsString(), args.toArray()));
        } else if (object.has("text")) builder.append(object.get("text").getAsString());
        if (object.has("extra")) append(object.get("extra"), builder, icons, font);
    }

    private static String readBaseDir(String baseDir) {
        ResourceLocation dir = new ResourceLocation(baseDir);
        String language = Minecraft.getMinecraft().gameSettings.language.toLowerCase(Locale.ROOT);
        for (String code : new String[]{language, "en_us"}) {
            try (IResource resource = Minecraft.getMinecraft().getResourceManager().getResource(new ResourceLocation(dir.getNamespace(), dir.getPath() + "/" + code + ".txt"));
                 BufferedReader reader = new BufferedReader(new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8))) {
                return reader.lines().collect(Collectors.joining("\n"));
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    private static boolean usingController() {
        return ControllerManager.getInstance().showsControllerIcons();
    }

    private static int iconSize() {
        return LegacyOptions.getUIMode().isSD() ? 8 : 12;
    }

    private static UISprites.Sprite kbm(String name) {
        LegacyOptions.UIMode mode = LegacyOptions.getUIMode();
        String folder = mode.isSD() ? "sd/" : mode.isFHD() ? "" : "hd/";
        return new UISprites.Sprite(new ResourceLocation("legacy", "textures/gui/control/kbm/" + folder + name + ".png"));
    }

    private static UISprites.Sprite key(int keyCode) {
        ResourceLocation location = ControlTooltips.keySprite(keyCode);
        return location == null ? kbm("unrecognized_key") : new UISprites.Sprite(location);
    }

    private static UISprites.Sprite pad(ControllerBinding binding) {
        return new UISprites.Sprite(ControlTooltips.glyph(binding));
    }

    private static Icon icon(UISprites.Sprite... sprites) {
        List<UISprites.Sprite> parts = new ArrayList<>();
        Collections.addAll(parts, sprites);
        int size = iconSize();
        return new Icon(parts, size, (8 - size) / 2);
    }

    private static Icon binding(KeyBinding keyBinding) {
        if (usingController()) {
            ControllerBinding binding = ControllerMappings.get(keyBinding);
            if (binding != null) return icon(pad(binding));
        }
        return icon(key(keyBinding.getKeyCode()));
    }

    private static Icon either(ControllerBinding binding, int... keys) {
        if (usingController()) return icon(pad(binding));
        UISprites.Sprite[] sprites = new UISprites.Sprite[keys.length];
        for (int i = 0; i < keys.length; i++) sprites[i] = key(keys[i]);
        return icon(sprites);
    }

    private static Icon controlIcon(String name) {
        GameSettings settings = Minecraft.getMinecraft().gameSettings;
        boolean controller = usingController();
        switch (name) {
            case "camera_movement": return controller ? icon(pad(ControllerBinding.RIGHT_STICK)) : icon(kbm("mouse_base"));
            case "pointer_movement": return controller ? icon(pad(ControllerBinding.LEFT_STICK)) : icon(kbm("mouse_base"));
            case "player_movement": return controller ? icon(pad(ControllerBinding.LEFT_STICK)) : icon(key(settings.keyBindForward.getKeyCode()), key(settings.keyBindLeft.getKeyCode()), key(settings.keyBindBack.getKeyCode()), key(settings.keyBindRight.getKeyCode()));
            case "horizontal_navigation": return either(ControllerBinding.LEFT_STICK, Keyboard.KEY_LEFT, Keyboard.KEY_RIGHT);
            case "key.attack": return binding(settings.keyBindAttack);
            case "key.use": return binding(settings.keyBindUseItem);
            case "key.drop": return binding(settings.keyBindDrop);
            case "key.forward": return binding(settings.keyBindForward);
            case "key.jump": return binding(settings.keyBindJump);
            case "key.sneak": return binding(settings.keyBindSneak);
            case "key.inventory":
            case "legacy.key.inventory":
            case "inventory": return binding(settings.keyBindInventory);
            case "legacy.key.crafting": return binding(Legacy4JClient.keyCrafting);
            case "legacy.key.cycleHeldLeft": return binding(Legacy4JClient.keyCycleHeldLeft);
            case "legacy.key.cycleHeldRight": return binding(Legacy4JClient.keyCycleHeldRight);
            case "legacy.key.host_options":
            case "host_options": return binding(Legacy4JClient.keyHostOptions);
            case "legacy.key.flyUp": return controller ? icon(pad(ControllerBinding.DPAD_UP)) : icon(key(settings.keyBindJump.getKeyCode()));
            case "legacy.key.flyDown": return controller ? icon(pad(ControllerBinding.DPAD_DOWN)) : icon(key(settings.keyBindSneak.getKeyCode()));
            case "legacy.key.flyLeft": return either(ControllerBinding.DPAD_LEFT, Keyboard.KEY_LEFT);
            case "legacy.key.flyRight": return either(ControllerBinding.DPAD_RIGHT, Keyboard.KEY_RIGHT);
            case "left_crafting_type": return controller ? icon(pad(ControllerBinding.LEFT_TRIGGER)) : icon(key(Keyboard.KEY_LSHIFT), key(Keyboard.KEY_LBRACKET));
            case "right_crafting_type": return controller ? icon(pad(ControllerBinding.RIGHT_TRIGGER)) : icon(key(Keyboard.KEY_LSHIFT), key(Keyboard.KEY_RBRACKET));
            case "left_tab": return either(ControllerBinding.LEFT_BUMPER, Keyboard.KEY_LBRACKET);
            case "right_tab": return either(ControllerBinding.RIGHT_BUMPER, Keyboard.KEY_RBRACKET);
            case "menu_main_action": return controller ? icon(pad(ControllerBinding.DOWN_BUTTON)) : icon(key(ControlTooltips.LEFT_MOUSE));
            case "menu_off_action": return controller ? icon(pad(ControllerBinding.LEFT_BUTTON)) : icon(key(ControlTooltips.RIGHT_MOUSE));
            case "menu_quick_action": return controller ? icon(pad(ControllerBinding.UP_BUTTON)) : icon(key(ControlTooltips.LEFT_MOUSE), key(Keyboard.KEY_LSHIFT));
            case "option": return either(ControllerBinding.UP_BUTTON, Keyboard.KEY_O);
            case "press": return either(ControllerBinding.DOWN_BUTTON, Keyboard.KEY_RETURN);
            default: return icon(kbm("unrecognized_key"));
        }
    }

    private Icon iconAt(char c) {
        int index = c - FIRST_ICON;
        return index >= 0 && index < icons.size() ? icons.get(index) : null;
    }

    public UIText withIconSize(int size) {
        List<Icon> resized = new ArrayList<>();
        for (Icon icon : icons) resized.add(new Icon(icon.parts, size, (8 - size) / 2, icon.layered));
        return new UIText(text, resized, font);
    }

    public String plain() {
        StringBuilder builder = new StringBuilder();
        for (char c : text.toCharArray()) if (iconAt(c) == null) builder.append(c);
        return builder.toString();
    }

    public int width() {
        return measure(text);
    }

    private int measure(String line) {
        int width = 0;
        StringBuilder plain = new StringBuilder();
        for (char c : line.toCharArray()) {
            Icon icon = iconAt(c);
            if (icon == null) plain.append(c);
            else width += icon.width();
        }
        return width + font.getStringWidth(plain.toString());
    }

    public List<String> wrap(int maxWidth) {
        List<String> lines = new ArrayList<>();
        String format = "";
        for (String paragraph : text.split("\n", -1)) {
            String current = "";
            for (String word : paragraph.split(" ", -1)) {
                String candidate = current.isEmpty() ? word : current + " " + word;
                if (current.isEmpty() || measure(format + candidate) <= maxWidth) {
                    current = candidate;
                    continue;
                }
                lines.add(format + current);
                format = FontRenderer.getFormatFromString(format + current);
                current = word;
            }
            while (measure(format + current) > maxWidth && current.length() > 1) {
                int cut = current.length() - 1;
                while (cut > 1 && measure(format + current.substring(0, cut)) > maxWidth) cut--;
                if (cut > 0 && current.charAt(cut - 1) == '§') cut--;
                if (cut <= 0) break;
                lines.add(format + current.substring(0, cut));
                format = FontRenderer.getFormatFromString(format + current.substring(0, cut));
                current = current.substring(cut);
            }
            lines.add(format + current);
            format = FontRenderer.getFormatFromString(format + current);
        }
        return lines;
    }

    public void drawLine(String line, float x, float y, int color, boolean shadow) {
        if ((color & 0xFC000000) == 0) color |= 0xFF000000;
        StringBuilder run = new StringBuilder();
        String format = "";
        float cursor = x;
        for (char c : line.toCharArray()) {
            Icon icon = iconAt(c);
            if (icon == null) {
                run.append(c);
                continue;
            }
            if (run.length() > 0) {
                String part = format + run;
                font.drawString(part, cursor, y, color, shadow);
                cursor += font.getStringWidth(part);
                format = FontRenderer.getFormatFromString(part);
                run.setLength(0);
            }
            icon.draw(cursor, y, (color >>> 24) / 255.0f);
            cursor += icon.width();
        }
        if (run.length() > 0) font.drawString(format + run, cursor, y, color, shadow);
    }

    public void draw(float x, float y, int color, boolean shadow) {
        drawLine(text, x, y, color, shadow);
    }

    private static final class Icon {
        private final List<UISprites.Sprite> parts;
        private final int size;
        private final int yOffset;
        private final boolean layered;

        private Icon(List<UISprites.Sprite> parts, int size, int yOffset) {
            this(parts, size, yOffset, false);
        }

        private Icon(List<UISprites.Sprite> parts, int size, int yOffset, boolean layered) {
            this.parts = parts;
            this.size = size;
            this.yOffset = yOffset;
            this.layered = layered;
        }

        private int width() {
            return layered ? size : parts.size() * size + Math.max(0, parts.size() - 1);
        }

        private void draw(float x, float y, float alpha) {
            GlStateManager.enableBlend();
            GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
            GlStateManager.color(1.0f, 1.0f, 1.0f, alpha);
            for (int i = 0; i < parts.size(); i++) parts.get(i).draw(layered ? x : x + i * (size + 1), y + yOffset, size, size);
            GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        }
    }
}
