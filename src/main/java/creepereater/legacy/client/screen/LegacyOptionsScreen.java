package creepereater.legacy.client.screen;

import creepereater.legacy.client.LegacyOptions;
import creepereater.legacy.client.LegacyRenderUtil;
import creepereater.legacy.client.gui.LegacyWidget;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.render.Window;
import net.minecraft.client.render.platform.GlStateManager;
import net.minecraft.client.resource.language.I18n;
import net.minecraft.resource.Identifier;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

public abstract class LegacyOptionsScreen extends Screen {
    private static final Identifier SCROLL_UP = new Identifier("legacy", "textures/gui/widget/scroll_up.png");
    private static final Identifier SCROLL_DOWN = new Identifier("legacy", "textures/gui/widget/scroll_down.png");
    protected final Screen parent;
    protected final List<LegacyWidget> options = new ArrayList<>();
    private int scroll;
    private boolean canScrollDown;
    private int panelX;
    private int panelY;
    private int panelWidth;
    private int panelHeight;
    private int guiScale;
    private Screen advancedOptions;

    protected LegacyOptionsScreen(Screen parent) {
        this.parent = parent;
    }

    protected abstract void addOptions();

    protected boolean fitsContent() {
        return false;
    }

    protected Screen createAdvancedOptions() {
        return null;
    }

    @Override
    public void init() {
        if (options.isEmpty()) addOptions();
        guiScale = minecraft.options.guiScale;
        if (advancedOptions == null) advancedOptions = createAdvancedOptions();
        boolean sd = LegacyRenderUtil.isSD();
        panelWidth = sd ? 180 : 250;
        panelHeight = sd ? height - 56 : 222;
        panelX = (width - panelWidth) / 2;
        panelY = sd ? 50 : (height - panelHeight) / 2 + 24;
        if (fitsContent()) {
            panelHeight = 17;
            for (LegacyWidget option : options) panelHeight += option.getHeight() + 3;
            if (!sd) panelY = (height - 88) / 2 - 30;
        }
        layoutOptions();
    }

    private void layoutOptions() {
        buttons.clear();
        canScrollDown = false;
        int listHeight = panelHeight - 20;
        int y = 0;
        for (int i = scroll; i < options.size(); i++) {
            LegacyWidget option = options.get(i);
            if (y + option.getHeight() + (i == options.size() - 1 && scroll == 0 ? 0 : 12) > listHeight) {
                canScrollDown = true;
                break;
            }
            option.x = panelX + 10;
            option.y = panelY + 10 + y;
            option.setWidth(panelWidth - 20);
            buttons.add(option);
            y += option.getHeight() + 3;
        }
    }

    @Override
    public void handleMouse() {
        super.handleMouse();
        int wheel = Mouse.getEventDWheel();
        if (wheel < 0 && canScrollDown) scroll++;
        else if (wheel > 0 && scroll > 0) scroll--;
        else return;
        layoutOptions();
    }

    @Override
    protected void mouseReleased(int mouseX, int mouseY, int button) {
        super.mouseReleased(mouseX, mouseY, button);
        if (minecraft.options.guiScale != guiScale) {
            Window window = new Window(minecraft);
            init(minecraft, window.getWidth(), window.getHeight());
        }
    }

    @Override
    protected void keyPressed(char character, int keyCode) {
        if (keyCode == Keyboard.KEY_ESCAPE) minecraft.openScreen(parent);
        else if (keyCode == Keyboard.KEY_O && advancedOptions != null) minecraft.openScreen(advancedOptions);
    }

    @Override
    public void removed() {
        minecraft.options.save();
        LegacyOptions.save();
    }

    @Override
    public void render(int mouseX, int mouseY, float delta) {
        LegacyRenderUtil.renderDefaultBackground(this);
        GlStateManager.color4f(1.0f, 1.0f, 1.0f, 1.0f);
        LegacyRenderUtil.blitNineSlice(LegacyRenderUtil.PANEL, panelX, panelY, panelWidth, panelHeight, 48, 48, 8, 8, 8, 8, 2);
        super.render(mouseX, mouseY, delta);
        GlStateManager.color4f(1.0f, 1.0f, 1.0f, 1.0f);
        int arrowY = panelY + panelHeight - 18;
        if (scroll > 0) LegacyRenderUtil.blit(SCROLL_UP, panelX + panelWidth - 39, arrowY, 13, 7);
        if (canScrollDown) LegacyRenderUtil.blit(SCROLL_DOWN, panelX + panelWidth - 23, arrowY, 13, 7);
        if (advancedOptions != null) textRenderer.drawWithShadow("[O] " + I18n.translate("legacy.action.show_advanced_options"), 16, height - 20, 0xFFFFFF);
    }
}
