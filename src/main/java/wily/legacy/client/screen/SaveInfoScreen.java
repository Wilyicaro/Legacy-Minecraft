package wily.legacy.client.screen;

import wily.legacy.client.control.ControlTooltips;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import org.lwjgl.input.Keyboard;
import wily.legacy.client.LegacyOptions;
import wily.legacy.client.LegacyRenderUtil;
import wily.legacy.client.gui.LegacyPanelButton;

public class SaveInfoScreen extends GuiScreen implements ControlTooltips.Provider {
    private final GuiScreen next;
    private final LegacyPanelButton okButton;
    private List<String> lines = new ArrayList<>();
    private int panelX;
    private int panelY;
    private int panelWidth;
    private int panelHeight;

    public SaveInfoScreen(GuiScreen next) {
        this.next = next;
        this.okButton = new LegacyPanelButton(I18n.format("gui.ok"), () -> mc.displayGuiScreen(next));
    }

    @Override
    public void initGui() {
        boolean sd = LegacyOptions.getUIMode().isSD();;
        lines = fontRenderer.listFormattedStringToWidth(I18n.format("legacy.menu.autoSave_message").replace("\\n", "\n"), sd ? 176 : 220);
        panelWidth = sd ? 200 : 275;
        panelHeight = (sd ? 92 : 130) + lines.size() * (sd ? 8 : 12);
        panelX = (width - panelWidth) / 2;
        panelY = (height - panelHeight) / 2 + (sd ? 0 : 25);
        int listWidth = panelWidth - (sd ? 24 : 55);
        okButton.x = panelX + (panelWidth - listWidth) / 2;
        okButton.y = panelY + panelHeight - (sd ? 28 : 40);
        okButton.setWidth(listWidth);
        okButton.setHeight(sd ? 18 : 20);
        buttonList.add(okButton);
    }

    @Override
    public void addControlTooltips(List<ControlTooltips.Entry> tooltips) {
        ControlTooltips.addSelect(tooltips, buttonList);
        tooltips.add(ControlTooltips.of(Keyboard.KEY_RETURN, "gui.ok"));
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) {
        if (keyCode == Keyboard.KEY_RETURN || keyCode == Keyboard.KEY_NUMPADENTER) mc.displayGuiScreen(next);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        boolean sd = LegacyOptions.getUIMode().isSD();;
        LegacyRenderUtil.renderDefaultBackground(this);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        LegacyRenderUtil.renderPanel(panelX, panelY, panelWidth, panelHeight, sd);
        LegacyRenderUtil.drawAutoSavingIcon(panelX + (panelWidth - 24) / 2, panelY + (sd ? 28 : 36));
        int textX = panelX + (panelWidth - (sd ? 176 : 220)) / 2;
        for (int i = 0; i < lines.size(); i++) fontRenderer.drawString(lines.get(i), textX, panelY + (sd ? 57 : 68) + i * (sd ? 8 : 12), LegacyRenderUtil.GRAY_TEXT);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }
}
