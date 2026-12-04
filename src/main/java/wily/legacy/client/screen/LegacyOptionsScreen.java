package wily.legacy.client.screen;

import wily.legacy.client.LegacyOptions;
import wily.legacy.client.LegacyRenderUtil;
import wily.legacy.client.control.ControlTooltips;
import wily.legacy.client.gui.LegacyWidget;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import wily.legacy.client.control.ControllerScreen;

public abstract class LegacyOptionsScreen extends GuiScreen implements ControlTooltips.Provider, ControllerScreen {
    protected final GuiScreen parent;
    protected final List<LegacyWidget> options = new ArrayList<>();
    private int scroll;
    private boolean canScrollDown;
    private int panelX;
    private int panelY;
    private int panelWidth;
    private int panelHeight;
    private int guiScale;
    private LegacyOptions.UIMode uiMode;
    private GuiScreen advancedOptions;

    protected LegacyOptionsScreen(GuiScreen parent) {
        this.parent = parent;
    }

    protected abstract void addOptions();

    protected boolean fitsContent() {
        return false;
    }

    protected int getHeaderHeight() {
        return 0;
    }

    protected int getPanelX() {
        return panelX;
    }

    protected int getPanelY() {
        return panelY;
    }

    protected int getPanelWidth() {
        return panelWidth;
    }

    protected int getPanelHeight() {
        return panelHeight;
    }

    protected int getSpacing() {
        return 3;
    }

    protected int getHDPanelWidth() {
        return 250;
    }

    protected int getHDPanelHeight() {
        return 222;
    }

    protected int getHDPanelYOffset() {
        return 24;
    }

    protected void renderBehindPanel(int mouseX, int mouseY, float delta) {
    }

    protected void scrollTo(LegacyWidget widget) {
        int index = options.indexOf(widget);
        if (index < 0) return;
        if (index < scroll) {
            scroll = index;
            layoutOptions();
        }
        while (!buttonList.contains(widget) && canScrollDown) {
            scroll++;
            layoutOptions();
        }
    }

    protected GuiScreen createAdvancedOptions() {
        return null;
    }

    public void reloadOptions() {
        options.clear();
        advancedOptions = null;
    }

    @Override
    public void initGui() {
        if (options.isEmpty()) addOptions();
        guiScale = mc.gameSettings.guiScale;
        uiMode = LegacyOptions.uiMode;
        if (advancedOptions == null) advancedOptions = createAdvancedOptions();
        boolean sd = LegacyOptions.getUIMode().isSD();;
        panelWidth = sd ? 180 : getHDPanelWidth();
        panelHeight = sd ? height - 56 : getHDPanelHeight();
        panelX = (width - panelWidth) / 2;
        panelY = sd ? 50 : (height - panelHeight) / 2 + getHDPanelYOffset();
        if (fitsContent()) {
            panelHeight = 17 + getHeaderHeight();
            for (LegacyWidget option : options) panelHeight += option.getHeight() + getSpacing();
            if (!sd) panelY = (height - 88) / 2 - 30;
        }
        layoutOptions();
    }

    private void layoutOptions() {
        buttonList.clear();
        canScrollDown = false;
        int listHeight = panelHeight - 20 - getHeaderHeight();
        int y = 0;
        for (int i = scroll; i < options.size(); i++) {
            LegacyWidget option = options.get(i);
            if (y + option.getHeight() + (i == options.size() - 1 && scroll == 0 ? 0 : 12) > listHeight) {
                canScrollDown = true;
                break;
            }
            option.x = panelX + 10;
            option.y = panelY + 10 + getHeaderHeight() + y;
            option.setWidth(panelWidth - 20);
            buttonList.add(option);
            y += option.getHeight() + getSpacing();
        }
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel < 0 && canScrollDown) scroll++;
        else if (wheel > 0 && scroll > 0) scroll--;
        else return;
        layoutOptions();
    }

    @Override
    protected void mouseReleased(int mouseX, int mouseY, int button) {
        super.mouseReleased(mouseX, mouseY, button);
        refreshIfResized();
    }

    @Override
    public void updateScreen() {
        if (!Mouse.isButtonDown(0)) refreshIfResized();
    }

    private void refreshIfResized() {
        if (mc.gameSettings.guiScale == guiScale && LegacyOptions.uiMode == uiMode) return;
        ScaledResolution window = new ScaledResolution(mc);
        setWorldAndResolution(mc, window.getScaledWidth(), window.getScaledHeight());
    }

    @Override
    protected void keyTyped(char character, int keyCode) {
        if (keyCode == Keyboard.KEY_ESCAPE) mc.displayGuiScreen(parent);
        else if (keyCode == Keyboard.KEY_O && advancedOptions != null) mc.displayGuiScreen(advancedOptions);
    }

    @Override
    public void addControlTooltips(List<ControlTooltips.Entry> tooltips) {
        ControlTooltips.addSelect(tooltips, buttonList);
        tooltips.add(ControlTooltips.of(Keyboard.KEY_ESCAPE, "gui.back"));
        if (advancedOptions != null) tooltips.add(ControlTooltips.of(Keyboard.KEY_O, "legacy.action.show_advanced_options"));
    }

    @Override
    public void onGuiClosed() {
        mc.gameSettings.saveOptions();
        mc.gameSettings.onGuiClosed();
        LegacyOptions.save();
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float delta) {
        LegacyRenderUtil.renderDefaultBackground(this);
        renderBehindPanel(mouseX, mouseY, delta);
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        LegacyRenderUtil.renderPanel(panelX, panelY, panelWidth, panelHeight, LegacyOptions.getUIMode().isSD() || LegacyOptions.getUIMode().isFHD());
        super.drawScreen(mouseX, mouseY, delta);
        LegacyRenderUtil.renderScrollArrows(panelX + 10, panelY + 10, panelWidth - 20, panelHeight - 20, scroll > 0, canScrollDown);
    }

    @Override
    public boolean scrollList(int direction) {
        if (direction > 0 ? !canScrollDown : scroll <= 0) return false;
        scroll += direction;
        layoutOptions();
        return true;
    }
}
