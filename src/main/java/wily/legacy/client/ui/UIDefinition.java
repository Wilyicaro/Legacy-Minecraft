package wily.legacy.client.ui;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.IResource;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.JsonToNBT;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import wily.legacy.Legacy4J;
import wily.legacy.client.LegacyOptions;
import wily.legacy.client.LegacyRenderUtil;
import wily.legacy.client.control.ControllerManager;

public final class UIDefinition implements UIExpression.Resolver {
    private static final Map<String, Integer> COMMON_COLORS = new HashMap<>();
    private static final UISprites.Sprite ICON_HOLDER = new UISprites.Sprite(new ResourceLocation("legacy", "textures/gui/container/icon_holder.png"));
    private static final UISprites.Sprite RED_ICON_HOLDER = new UISprites.Sprite(new ResourceLocation("legacy", "textures/gui/container/red_icon_holder.png"));
    private static final UISprites.Sprite SIZEABLE_ICON_HOLDER = new UISprites.Sprite(new ResourceLocation("legacy", "textures/gui/container/sizeable_icon_holder.png"));
    private static final UISprites.Sprite WARNING_ICON = new UISprites.Sprite(new ResourceLocation("legacy", "textures/gui/container/icon_warning.png"));

    static {
        COMMON_COLORS.put("inventory_gray_text", 0x323232);
        COMMON_COLORS.put("experience_text", 0x80FF20);
        COMMON_COLORS.put("insufficient_experience_text", 0xCF1F1D);
        COMMON_COLORS.put("enchantment_text", 0x685E4A);
        COMMON_COLORS.put("invalid_enchantment_text", 0x383222);
        COMMON_COLORS.put("highlighted_enchantment_text", 0xFFFF80);
        SIZEABLE_ICON_HOLDER.nineSlice = new int[]{16, 16, 1, 1, 1, 1};
    }

    private final GuiScreen screen;
    private final Minecraft minecraft = Minecraft.getMinecraft();
    private final Map<String, Element> elements = new HashMap<>();
    private final List<Element> drawList = new ArrayList<>();
    private int depth;

    private UIDefinition(GuiScreen screen) {
        this.screen = screen;
    }

    public static UIDefinition load(ResourceLocation location, GuiScreen screen) throws IOException {
        UIDefinition definition = new UIDefinition(screen);
        ResourceLocation file = new ResourceLocation(location.getNamespace(), "ui_definitions/" + location.getPath() + ".json");
        try (IResource resource = Minecraft.getMinecraft().getResourceManager().getResource(file); Reader reader = new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8)) {
            JsonObject root = new JsonParser().parse(reader).getAsJsonObject();
            definition.register(root.get("elements"), "", definition.drawList);
        }
        return definition;
    }

    private void register(JsonElement json, String prefix, List<Element> into) {
        if (json == null) return;
        if (json.isJsonArray()) {
            for (JsonElement element : json.getAsJsonArray()) {
                JsonObject object = element.getAsJsonObject();
                add(object.has("name") ? object.get("name").getAsString() : "", object, prefix, into);
            }
        } else if (json.isJsonObject()) {
            for (Map.Entry<String, JsonElement> entry : json.getAsJsonObject().entrySet()) add(entry.getKey(), entry.getValue().getAsJsonObject(), prefix, into);
        }
    }

    private void add(String name, JsonObject json, String prefix, List<Element> into) {
        if (json.has("applyCondition") && !UIExpression.truthy(value(json.get("applyCondition")))) return;
        String type = json.has("type") ? json.get("type").getAsString() : "";
        String fullName = prefix + name;
        if (type.equals("children")) {
            boolean applyPrefix = !json.has("applyPrefix") || json.get("applyPrefix").getAsBoolean();
            register(json.get("elements"), applyPrefix ? fullName + "." : prefix, into);
            return;
        }
        Element element = new Element(fullName, type, json);
        elements.put(fullName, element);
        into.add(element);
        if (type.equals("put_scrollable_renderer")) register(json.get("elements"), "", element.children);
        if (type.equals("render_enchanted_book")) element.book = new UIBook();
    }

    private Object value(JsonElement json) {
        if (json == null || json.isJsonNull()) return null;
        if (json.isJsonPrimitive()) {
            JsonPrimitive primitive = json.getAsJsonPrimitive();
            if (primitive.isBoolean()) return primitive.getAsBoolean();
            if (primitive.isNumber()) {
                String text = primitive.getAsString();
                if (text.contains(".") || text.contains("e") || text.contains("E")) return primitive.getAsDouble();
                return primitive.getAsInt();
            }
            return UIExpression.eval(primitive.getAsString(), this);
        }
        if (json.isJsonObject() && json.getAsJsonObject().has("reference")) return resolve(json.getAsJsonObject().get("reference").getAsString());
        return null;
    }

    @Override
    public Object resolve(String reference) {
        if (++depth > 64) {
            depth--;
            return 0;
        }
        try {
            return resolveReference(reference);
        } finally {
            depth--;
        }
    }

    private Object resolveReference(String reference) {
        switch (reference) {
            case "width": return screen.width;
            case "height": return screen.height;
            case "uiMode.sd": return LegacyOptions.getUIMode().isSD();
            case "uiMode.hd": return LegacyOptions.getUIMode().isHD();
            case "uiMode.fhd": return LegacyOptions.getUIMode().isFHD();
            default: break;
        }
        if (reference.startsWith("commonColor.")) return COMMON_COLORS.getOrDefault(reference.substring(12), 0xFFFFFF);
        if (reference.startsWith("loadedMods.")) return false;
        for (int i = reference.lastIndexOf('.'); i > 0; i = reference.lastIndexOf('.', i - 1)) {
            Element element = elements.get(reference.substring(0, i));
            if (element != null) return element.property(reference.substring(i + 1));
        }
        return 0;
    }

    public void tick() {
        for (Element element : elements.values()) if (element.book != null) element.book.tick();
    }

    public boolean scroll(int direction) {
        for (Element element : drawList) {
            if (!element.type.equals("put_scrollable_renderer") || element.maxScroll <= 0) continue;
            int next = MathHelper.clamp(element.scrolled + direction, 0, element.maxScroll);
            if (next == element.scrolled) return false;
            element.scrolled = next;
            return true;
        }
        return false;
    }

    public void render(float partialTicks) {
        GlStateManager.disableDepth();
        GlStateManager.disableLighting();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        for (Element element : drawList) renderElement(element, partialTicks);
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
    }

    private void renderElement(Element element, float partialTicks) {
        int[] range = element.range();
        for (int i = 0; i < range[1]; i++) {
            element.index = range[0] + i;
            try {
                draw(element, partialTicks);
            } catch (RuntimeException exception) {
                element.fail(exception);
            }
        }
        element.index = range[0] + Math.max(0, range[1] - 1);
    }

    private void draw(Element element, float partialTicks) {
        if (element.type.equals("put_scrollable_renderer")) {
            drawScrollable(element, partialTicks);
            return;
        }
        GlStateManager.pushMatrix();
        GlStateManager.translate(element.number("translateX", 0), element.number("translateY", 0), element.number("translateZ", 0));
        GlStateManager.scale(element.number("scaleX", 1), element.number("scaleY", 1), element.number("scaleZ", 1));
        float x = element.number("x", 0);
        float y = element.number("y", 0);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        switch (element.type) {
            case "blit_sprite":
                UISprites.get(element.string("sprite")).draw(x, y, element.number("width", 0), element.number("height", 0));
                break;
            case "blit": {
                float width = element.number("width", 0);
                float height = element.number("height", 0);
                float imageWidth = element.number("imageWidth", 256);
                float imageHeight = element.number("imageHeight", 256);
                UISprites.get(element.string("texture")).drawRegion(x, y, width, height, element.number("uvX", 0) / imageWidth, element.number("uvY", 0) / imageHeight, width / imageWidth, height / imageHeight);
                break;
            }
            case "draw_string":
                element.text().draw(x, y, element.integer("color", 0xFFFFFF), element.bool("shadow", true));
                break;
            case "draw_outlined_string": {
                UIText text = element.text();
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dy = -1; dy <= 1; dy++) if (dx != 0 || dy != 0) text.draw(x + dx * 0.5f, y + dy * 0.5f, 0x000000, false);
                }
                text.draw(x, y, element.integer("color", 0xFFFFFF), false);
                break;
            }
            case "draw_multiline_string":
                drawMultiline(element, x, y);
                break;
            case "render_item":
                renderStack(element.stack("item"), x, y, 1.0f, 1.0f, false);
                break;
            case "render_items":
                renderStack(element.stackAt("items"), x, y, 1.0f, 1.0f, false);
                break;
            case "render_enchanted_book":
                element.book.render(x, y, element.number("width", 38), element.number("height", 31), element.number("scale", 40), partialTicks);
                break;
            case "put_legacy_slot":
                drawSlot(element, x, y);
                break;
            default:
                break;
        }
        GlStateManager.popMatrix();
    }

    private void drawSlot(Element element, float x, float y) {
        float width = element.number("width", 21);
        float height = element.number("height", width);
        JsonElement offset = element.json.get("offset");
        if (offset != null && offset.isJsonObject()) {
            JsonObject object = offset.getAsJsonObject();
            GlStateManager.translate(object.has("x") ? (float) UIExpression.number(value(object.get("x"))) : 0, object.has("y") ? (float) UIExpression.number(value(object.get("y"))) : 0, 0.0f);
        }
        boolean warning = element.bool("isWarning", false);
        boolean sizeable = Math.min(width, height) < 18 && LegacyOptions.getUIMode().isHD();
        float insetX = sizeable ? 1 : width / 20.0f;
        float insetY = sizeable ? 1 : height / 20.0f;
        if (element.bool("iconHolderCondition", true)) {
            UISprites.Sprite holder = element.json.has("spriteOverride") ? UISprites.get(element.string("spriteOverride")) : warning ? RED_ICON_HOLDER : sizeable ? SIZEABLE_ICON_HOLDER : ICON_HOLDER;
            holder.draw(x - insetX, y - insetY, width, height);
        }
        if (element.json.has("iconSprite")) {
            float selectableWidth = width - 2 * insetX;
            float selectableHeight = height - 2 * insetY;
            float min = Math.min(width, height);
            UISprites.Sprite icon = UISprites.get(element.string("iconSprite"));
            if (min < 18 || min > 21) icon.draw(x, y, selectableWidth, selectableHeight);
            else icon.draw(x + (selectableWidth - 16) / 2, y + (selectableHeight - 16) / 2, 16, 16);
        }
        ItemStack stack = ItemStack.EMPTY;
        if (element.bool("isFake", false)) stack = element.json.has("fakeContainer") ? element.stackAt("fakeContainer") : element.stack("fakeItem");
        renderStack(stack, x, y, width / 18.0f, height / 18.0f, true);
        if (warning) {
            GlStateManager.enableBlend();
            GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
            WARNING_ICON.draw(x, y, 8, 8);
        }
    }

    private void renderStack(ItemStack stack, float x, float y, float scaleX, float scaleY, boolean padded) {
        if (stack.isEmpty()) return;
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 0.0f);
        GlStateManager.scale(scaleX, scaleY, 1.0f);
        RenderHelper.enableGUIStandardItemLighting();
        GlStateManager.enableRescaleNormal();
        GlStateManager.enableDepth();
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240.0f, 240.0f);
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        if (padded) LegacyRenderUtil.renderSlotItem(minecraft.getRenderItem(), minecraft.player, stack, 0, 0);
        else minecraft.getRenderItem().renderItemAndEffectIntoGUI(minecraft.player, stack, 0, 0);
        minecraft.getRenderItem().renderItemOverlayIntoGUI(minecraft.fontRenderer, stack, 0, 0, null);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.disableRescaleNormal();
        GlStateManager.disableLighting();
        GlStateManager.disableDepth();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        GlStateManager.popMatrix();
    }

    private int drawMultiline(Element element, float x, float y) {
        List<String> lines = element.lines();
        int lineSpacing = element.integer("lineSpacing", 12);
        UIText text = element.text();
        for (int i = 0; i < lines.size(); i++) text.drawLine(lines.get(i), x, y + i * lineSpacing, 0xFFFFFF, true);
        return lines.size() * lineSpacing;
    }

    private void drawScrollable(Element element, float partialTicks) {
        int x = element.integer("x", 0);
        int y = element.integer("y", 0);
        int contentX = element.integer("contentX", 11);
        int contentY = element.integer("contentY", 11);
        int width = element.integer("width", 0);
        int height = element.integer("height", 0);
        int lineHeight = Math.max(1, element.integer("lineHeight", 12));
        if (element.bool("hasBackground", true)) {
            GlStateManager.enableBlend();
            GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
            LegacyRenderUtil.renderPointerPanel(x, y, width, height);
        }
        int innerX = x + contentX;
        int innerY = y + contentY;
        int innerWidth = width - 2 * contentX;
        int innerHeight = height - 2 * contentY - 6;
        element.smoothScrolled += (element.scrolled - element.smoothScrolled) * Math.min(1.0f, partialTicks * 0.5f + 0.25f);
        if (Math.abs(element.scrolled - element.smoothScrolled) < 0.01f) element.smoothScrolled = element.scrolled;
        LegacyRenderUtil.enableScissor(innerX, innerY, innerX + innerWidth, innerY + innerHeight);
        GlStateManager.pushMatrix();
        GlStateManager.translate(0.0f, -element.smoothScrolled * lineHeight, 0.0f);
        int offset = 0;
        for (Element child : element.children) {
            if (!child.type.equals("draw_multiline_string")) continue;
            try {
                offset += drawMultiline(child, innerX, innerY + 4 + offset);
            } catch (RuntimeException exception) {
                child.fail(exception);
            }
        }
        GlStateManager.popMatrix();
        LegacyRenderUtil.disableScissor();
        element.maxScroll = Math.max(0, MathHelper.ceil((offset - innerHeight) / (float) lineHeight));
        element.scrolled = Math.min(element.scrolled, element.maxScroll);
        if (element.maxScroll > 0) LegacyRenderUtil.renderScrollArrows(innerX, innerY + 11, innerWidth, innerHeight, element.scrolled > 0, element.scrolled < element.maxScroll);
    }

    private static ItemStack parseStack(JsonElement json) {
        if (json == null || json.isJsonNull()) return ItemStack.EMPTY;
        String id;
        int meta = 0;
        int count = 1;
        JsonObject object = json.isJsonObject() ? json.getAsJsonObject() : null;
        if (object != null) {
            id = object.get("item").getAsString();
            if (object.has("meta")) meta = object.get("meta").getAsInt();
            if (object.has("count")) count = object.get("count").getAsInt();
        } else id = json.getAsString();
        Item item = Item.getByNameOrId(id);
        if (item == null || id.endsWith("air")) return ItemStack.EMPTY;
        ItemStack stack = new ItemStack(item, count, meta);
        if (object != null && object.has("nbt")) {
            try {
                stack.setTagCompound(JsonToNBT.getTagFromJson(object.get("nbt").toString()));
            } catch (Exception ignored) {
            }
        }
        return stack;
    }

    private final class Element {
        private final String name;
        private final String type;
        private final JsonObject json;
        private final List<Element> children = new ArrayList<>();
        private final Map<String, Object> stacks = new HashMap<>();
        private UIBook book;
        private int index;
        private int scrolled;
        private int maxScroll;
        private float smoothScrolled;
        private String textKey;
        private UIText text;
        private int linesWidth = -1;
        private List<String> lines = Collections.emptyList();
        private boolean failed;

        private Element(String name, String type, JsonObject json) {
            this.name = name;
            this.type = type;
            this.json = json;
            int[] range = range();
            this.index = range[0] + Math.max(0, range[1] - 1);
        }

        private void fail(RuntimeException exception) {
            if (failed) return;
            failed = true;
            Legacy4J.LOGGER.warn("Failed to draw How To Play element " + name, exception);
        }

        private int[] range() {
            if (json.has("range")) {
                String[] parts = json.get("range").getAsString().replace("[", "").replace("]", "").split(",");
                int start = Integer.parseInt(parts[0].trim());
                int end = Integer.parseInt(parts[1].trim());
                return new int[]{start, Math.max(0, end - start + 1)};
            }
            if (json.has("amount")) return new int[]{0, Math.max(0, (int) UIExpression.number(value(json.get("amount"))))};
            if (type.equals("render_items") && json.has("items")) return new int[]{0, json.getAsJsonArray("items").size()};
            return new int[]{0, 1};
        }

        private Object property(String key) {
            if (key.equals("index")) return index;
            if (key.equals("component.width")) return text().width();
            if (json.has(key) && !json.get(key).isJsonArray()) {
                Object value = value(json.get(key));
                if (value != null) return value;
            }
            switch (key) {
                case "width": return type.equals("put_legacy_slot") ? 21 : type.equals("render_enchanted_book") ? 38 : 0;
                case "height": return type.equals("put_legacy_slot") ? property("width") : type.equals("render_enchanted_book") ? 31 : 0;
                case "scaleX":
                case "scaleY":
                case "scaleZ": return 1;
                default: return 0;
            }
        }

        private float number(String key, float fallback) {
            if (!json.has(key)) return fallback;
            Object value = value(json.get(key));
            return value == null ? fallback : (float) UIExpression.number(value);
        }

        private int integer(String key, int fallback) {
            if (!json.has(key)) return fallback;
            Object value = value(json.get(key));
            if (value == null) return fallback;
            if (value instanceof Integer) return (Integer) value;
            return (int) Math.floor(UIExpression.number(value));
        }

        private boolean bool(String key, boolean fallback) {
            if (!json.has(key)) return fallback;
            Object value = value(json.get(key));
            return value == null ? fallback : UIExpression.truthy(value);
        }

        private String string(String key) {
            return json.has(key) ? json.get(key).getAsString() : "";
        }

        private ItemStack stack(String key) {
            return (ItemStack) stacks.computeIfAbsent(key, k -> parseStack(json.get(k)));
        }

        private ItemStack stackAt(String key) {
            JsonElement list = json.get(key);
            if (list == null || !list.isJsonArray()) return ItemStack.EMPTY;
            JsonArray array = list.getAsJsonArray();
            if (index < 0 || index >= array.size()) return ItemStack.EMPTY;
            return (ItemStack) stacks.computeIfAbsent(key + "#" + index, k -> parseStack(array.get(index)));
        }

        private UIText text() {
            ControllerManager manager = ControllerManager.getInstance();
            String key = manager.isConnected() && manager.isControllerTheLastInput() ? "pad:" + manager.getGlyphSet() : "kbm";
            if (text == null || !key.equals(textKey)) {
                textKey = key;
                text = UIText.of(json.get("component"));
                linesWidth = -1;
            }
            return text;
        }

        private List<String> lines() {
            UIText current = text();
            int width = integer("width", 200);
            if (width != linesWidth) {
                linesWidth = width;
                lines = current.wrap(width);
            }
            return lines;
        }
    }
}
