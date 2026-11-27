package wily.legacy.client.screen;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.IResource;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import wily.legacy.Legacy4J;
import wily.legacy.client.LegacyOptions;
import wily.legacy.client.LegacyRenderUtil;
import wily.legacy.client.control.ControlTooltips;
import wily.legacy.client.control.ControllerBinding;
import wily.legacy.client.control.ControllerScreen;
import wily.legacy.client.ui.UISprites;
import wily.legacy.client.ui.UIText;

public class HowToPlayScreen extends GuiScreen implements ControlTooltips.Provider, ControllerScreen {
    private static final ResourceLocation SECTIONS = new ResourceLocation("legacy", "how_to_play_sections.json");
    private final GuiScreen parent;
    private final List<Section> sections;
    private final List<GuiButton> sectionButtons = new ArrayList<>();
    private int scroll;
    private int visible;
    private int panelX;
    private int panelY;
    private int panelWidth;
    private int panelHeight;

    public HowToPlayScreen(GuiScreen parent) {
        this.parent = parent;
        UISprites.reload();
        this.sections = loadSections();
    }

    public static List<Section> loadSections() {
        List<Section> list = new ArrayList<>();
        try (IResource resource = Minecraft.getMinecraft().getResourceManager().getResource(SECTIONS); Reader reader = new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8)) {
            JsonArray array = new JsonParser().parse(reader).getAsJsonArray();
            for (JsonElement element : array) {
                JsonObject object = element.getAsJsonObject();
                String title = UIText.of(object.get("title")).plain();
                ResourceLocation definition = new ResourceLocation(object.get("ui_definition").getAsString());
                boolean hasButton = !object.has("hasButton") || object.get("hasButton").getAsBoolean();
                list.add(new Section(title, definition, hasButton));
            }
        } catch (Exception exception) {
            Legacy4J.LOGGER.warn("Failed to load How To Play sections", exception);
        }
        return Collections.unmodifiableList(list);
    }

    @Override
    public void initGui() {
        boolean sd = LegacyOptions.getUIMode().isSD();
        int buttonHeight = sd ? 18 : 20;
        if (sectionButtons.isEmpty()) {
            for (int i = 0; i < sections.size(); i++) {
                Section section = sections.get(i);
                if (section.hasButton) sectionButtons.add(new GuiButton(i, 0, 0, 200, buttonHeight, section.title));
            }
        }
        for (GuiButton button : sectionButtons) button.height = buttonHeight;
        visible = Math.min(sd ? 5 : 7, sectionButtons.size());
        panelWidth = 240;
        panelHeight = visible * LegacyRenderUtil.getMenuButtonPitch() + 24;
        panelX = (width - panelWidth) / 2;
        panelY = (height - panelHeight) / 2 + 20;
        scroll = Math.max(0, Math.min(scroll, sectionButtons.size() - visible));
        layoutList();
    }

    private void layoutList() {
        buttonList.clear();
        int pitch = LegacyRenderUtil.getMenuButtonPitch();
        for (int i = 0; i < visible && scroll + i < sectionButtons.size(); i++) {
            GuiButton button = sectionButtons.get(scroll + i);
            button.x = panelX + 8;
            button.y = panelY + 8 + i * pitch;
            button.width = panelWidth - 16;
            buttonList.add(button);
        }
    }

    private boolean canScrollDown() {
        return scroll + visible < sectionButtons.size();
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        mc.displayGuiScreen(new HowToPlayPageScreen(this, sections, button.id));
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0) scrollList(wheel < 0 ? 1 : -1);
    }

    @Override
    public boolean scrollList(int direction) {
        if (direction > 0 ? !canScrollDown() : scroll <= 0) return false;
        scroll += direction;
        layoutList();
        return true;
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) {
        if (keyCode == Keyboard.KEY_ESCAPE) mc.displayGuiScreen(parent);
    }

    @Override
    public void addControlTooltips(List<ControlTooltips.Entry> tooltips) {
        ControlTooltips.addSelect(tooltips, buttonList);
        tooltips.add(ControlTooltips.of(Keyboard.KEY_ESCAPE, "gui.back").pad(ControllerBinding.RIGHT_BUTTON));
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        LegacyRenderUtil.renderDefaultBackground(this);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        LegacyRenderUtil.renderPanel(panelX, panelY, panelWidth, panelHeight, true);
        super.drawScreen(mouseX, mouseY, partialTicks);
        LegacyRenderUtil.renderScrollArrows(panelX + 8, panelY + 8, panelWidth - 16, panelHeight - 16, scroll > 0, canScrollDown());
    }

    public static final class Section {
        public final String title;
        public final ResourceLocation definition;
        public final boolean hasButton;

        private Section(String title, ResourceLocation definition, boolean hasButton) {
            this.title = title;
            this.definition = definition;
            this.hasButton = hasButton;
        }
    }
}
