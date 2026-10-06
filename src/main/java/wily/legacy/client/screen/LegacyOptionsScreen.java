package wily.legacy.client.screen;

import wily.legacy.client.LegacyOptions;
import wily.legacy.client.LegacyRenderUtil;
import wily.legacy.client.gui.LegacyWidget;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

public abstract class LegacyOptionsScreen extends GuiScreen {
    private static final ResourceLocation SCROLL_UP = new ResourceLocation("legacy", "textures/gui/widget/scroll_up.png");
    private static final ResourceLocation SCROLL_DOWN = new ResourceLocation("legacy", "textures/gui/widget/scroll_down.png");
    protected final GuiScreen parent;
    protected final List<LegacyWidget> options = new ArrayList<>();
    private int scroll;
    private boolean canScrollDown;
    private int panelX;
    private int panelY;
    private int panelWidth;
    private int panelHeight;
    private int guiScale;
    private GuiScreen advancedOptions;

    protected LegacyOptionsScreen(GuiScreen parent) {
        this.parent = parent;
    }

    protected abstract void addOptions();

    protected boolean fitsContent() {
        return false;
    }

    protected GuiScreen createAdvancedOptions() {
        return null;
    }

    @Override
    public void initGui() {
        if (options.isEmpty()) addOptions();
        guiScale = mc.gameSettings.guiScale;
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
        buttonList.clear();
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
            buttonList.add(option);
            y += option.getHeight() + 3;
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
        if (mc.gameSettings.guiScale != guiScale) {
            ScaledResolution window = new ScaledResolution(mc);
            setWorldAndResolution(mc, window.getScaledWidth(), window.getScaledHeight());
        }
    }

    @Override
    protected void keyTyped(char character, int keyCode) {
        if (keyCode == Keyboard.KEY_ESCAPE) mc.displayGuiScreen(parent);
        else if (keyCode == Keyboard.KEY_O && advancedOptions != null) mc.displayGuiScreen(advancedOptions);
    }

    @Override
    public void onGuiClosed() {
        mc.gameSettings.saveOptions();
        LegacyOptions.save();
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float delta) {
        LegacyRenderUtil.renderDefaultBackground(this);
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        LegacyRenderUtil.renderPanel(panelX, panelY, panelWidth, panelHeight, LegacyRenderUtil.isSD() || LegacyRenderUtil.isFHD());
        super.drawScreen(mouseX, mouseY, delta);
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        int arrowY = panelY + panelHeight - 18;
        if (scroll > 0) LegacyRenderUtil.blit(SCROLL_UP, panelX + panelWidth - 39, arrowY, 13, 7);
        if (canScrollDown) LegacyRenderUtil.blit(SCROLL_DOWN, panelX + panelWidth - 23, arrowY, 13, 7);
        if (advancedOptions != null) fontRenderer.drawStringWithShadow("[O] " + I18n.format("legacy.action.show_advanced_options"), 16, height - 20, 0xFFFFFF);
    }
}
