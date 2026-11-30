package wily.legacy.client.screen;

import wily.legacy.client.control.ControlTooltips;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import org.lwjgl.input.Keyboard;
import wily.legacy.client.LegacyOptions;
import wily.legacy.client.LegacyRenderUtil;
import wily.legacy.client.gui.LegacyPanelButton;

public class LegacyConfirmationScreen extends GuiScreen implements ControlTooltips.Provider {
    protected final GuiScreen parent;
    private final String title;
    private final String message;
    private final int baseHeight;
    private final int baseHeightSD;
    private final List<LegacyPanelButton> buttons = new ArrayList<>();
    private List<String> lines = new ArrayList<>();
    private GuiTextField textField;
    private String initialText;
    private LegacyPanelButton okButton;
    private int panelX;
    private int panelY;
    private int panelWidth;
    private int panelHeight;

    public LegacyConfirmationScreen(GuiScreen parent, String title, String message, int baseHeight, int baseHeightSD) {
        this.parent = parent;
        this.title = title;
        this.message = message;
        this.baseHeight = baseHeight;
        this.baseHeightSD = baseHeightSD;
    }

    public static LegacyConfirmationScreen confirm(GuiScreen parent, String title, String message, Runnable onConfirm) {
        LegacyConfirmationScreen screen = new LegacyConfirmationScreen(parent, title, message, 97, 68);
        screen.addButton(I18n.format("gui.cancel"), screen::close);
        screen.okButton = screen.addButton(I18n.format("gui.ok"), onConfirm);
        return screen;
    }

    public static LegacyConfirmationScreen info(GuiScreen parent, String title, String message) {
        LegacyConfirmationScreen screen = new LegacyConfirmationScreen(parent, title, message, 75, 50);
        screen.okButton = screen.addButton(I18n.format("gui.ok"), screen::close);
        return screen;
    }

    public static LegacyConfirmationScreen textInput(GuiScreen parent, String title, String message, String text, Consumer<String> onConfirm) {
        LegacyConfirmationScreen screen = new LegacyConfirmationScreen(parent, title, message, 121, 92);
        screen.initialText = text;
        screen.addButton(I18n.format("gui.cancel"), screen::close);
        screen.okButton = screen.addButton(I18n.format("gui.ok"), () -> onConfirm.accept(screen.textField.getText().trim()));
        return screen;
    }

    public LegacyPanelButton addButton(String label, Runnable action) {
        LegacyPanelButton button = new LegacyPanelButton(label, action);
        buttons.add(button);
        return button;
    }

    public void close() {
        mc.displayGuiScreen(parent);
    }

    @Override
    public void initGui() {
        boolean sd = LegacyOptions.getUIMode().isSD();;
        if (parent != null) parent.setWorldAndResolution(mc, width, height);
        panelWidth = sd ? 144 : 230;
        int textWidth = panelWidth - (sd ? 12 : 30);
        lines = message.isEmpty() ? new ArrayList<>() : fontRenderer.listFormattedStringToWidth(message, textWidth);
        panelHeight = (sd ? baseHeightSD : baseHeight) + lines.size() * (sd ? 8 : 12);
        panelX = (width - panelWidth) / 2;
        panelY = (height - panelHeight) / 2;
        buttonList.clear();
        int buttonHeight = sd ? 18 : 20;
        int buttonY = panelY + panelHeight - buttons.size() * (sd ? 19 : 22) - (sd ? 6 : 8);
        for (LegacyPanelButton button : buttons) {
            button.x = panelX + (panelWidth - textWidth) / 2;
            button.y = buttonY;
            button.setWidth(textWidth);
            button.setHeight(buttonHeight);
            buttonList.add(button);
            buttonY += buttonHeight + (sd ? 2 : 3);
        }
        if (initialText != null) {
            Keyboard.enableRepeatEvents(true);
            String text = textField == null ? initialText : textField.getText();
            textField = new GuiTextField(0, fontRenderer, panelX + (panelWidth - textWidth) / 2, panelY + (sd ? 32 : 45), textWidth, sd ? 16 : 20);
            textField.setMaxStringLength(64);
            textField.setText(text);
            textField.setFocused(true);
            updateOkButton();
        }
    }

    private void updateOkButton() {
        if (okButton != null && textField != null) okButton.enabledWhen(() -> !textField.getText().trim().isEmpty());
    }

    @Override
    public void updateScreen() {
        if (parent != null) parent.updateScreen();
        if (textField != null) textField.updateCursorCounter();
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
    }

    @Override
    public void addControlTooltips(List<ControlTooltips.Entry> tooltips) {
        ControlTooltips.addSelect(tooltips, buttonList);
        tooltips.add(ControlTooltips.of(Keyboard.KEY_ESCAPE, "gui.back"));
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (keyCode == Keyboard.KEY_ESCAPE) {
            close();
            return;
        }
        if (textField != null) {
            if ((keyCode == Keyboard.KEY_RETURN || keyCode == Keyboard.KEY_NUMPADENTER) && okButton.enabled) {
                okButton.mousePressed(mc, okButton.x, okButton.y);
                return;
            }
            textField.textboxKeyTyped(typedChar, keyCode);
        }
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        if (textField != null) textField.mouseClicked(mouseX, mouseY, mouseButton);
        super.mouseClicked(mouseX, mouseY, mouseButton);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return parent == null || parent.doesGuiPauseGame();
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        boolean sd = LegacyOptions.getUIMode().isSD();;
        if (parent != null) parent.drawScreen(0, 0, partialTicks);
        drawGradientRect(0, 0, width, height, 0xC0101010, 0xD0101010);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        LegacyRenderUtil.renderPanel(panelX, panelY, panelWidth, panelHeight, sd);
        int textX = panelX + (sd ? 6 : 15);
        int textRight = panelX + panelWidth - (sd ? 6 : 15);
        int titleY = panelY + (sd ? 6 : 15);
        LegacyRenderUtil.renderScrollingString(fontRenderer, title, textX, titleY, textRight, titleY + 11, LegacyRenderUtil.GRAY_TEXT, false);
        int messageY = panelY + (title.isEmpty() ? sd ? 6 : 15 : sd ? 18 : 35);
        for (int i = 0; i < lines.size(); i++) fontRenderer.drawString(lines.get(i), textX, messageY + i * (sd ? 8 : 12), LegacyRenderUtil.GRAY_TEXT);
        if (textField != null) textField.drawTextBox();
        super.drawScreen(mouseX, mouseY, partialTicks);
    }
}
