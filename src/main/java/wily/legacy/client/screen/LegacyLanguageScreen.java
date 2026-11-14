package wily.legacy.client.screen;

import wily.legacy.client.control.ControlTooltips;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.resources.Language;
import net.minecraft.client.resources.LanguageManager;
import net.minecraft.client.settings.GameSettings.Options;
import net.minecraftforge.client.resource.VanillaResourceType;
import net.minecraftforge.fml.client.FMLClientHandler;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import wily.legacy.client.LegacyOptions;
import wily.legacy.client.LegacyRenderUtil;
import wily.legacy.client.gui.LegacyWidget;
import wily.legacy.client.gui.TickBox;
import wily.legacy.client.control.ControllerScreen;

public class LegacyLanguageScreen extends GuiScreen implements ControlTooltips.Provider, ControllerScreen {
    private final GuiScreen parent;
    private final List<LanguageButton> languages = new ArrayList<>();
    private TickBox forceUnicodeFont;
    private LanguageButton selected;
    private int scroll;
    private boolean canScrollDown;
    private int panelX;
    private int panelY;
    private int panelWidth;
    private int panelHeight;

    public LegacyLanguageScreen(GuiScreen parent) {
        this.parent = parent;
    }

    public static String getSystemLanguageCode() {
        String code = Locale.getDefault().toString().toLowerCase(Locale.ENGLISH);
        return Minecraft.getMinecraft().getLanguageManager().getLanguage(code) != null ? code : "en_us";
    }

    @Override
    public void initGui() {
        if (languages.isEmpty()) {
            languages.add(new LanguageButton(I18n.format("legacy.menu.system_language"), getSystemLanguageCode()));
            for (Language language : mc.getLanguageManager().getLanguages()) languages.add(new LanguageButton(language.toString(), language.getLanguageCode()));
            forceUnicodeFont = TickBox.of(mc.gameSettings, Options.FORCE_UNICODE_FONT);
        }
        boolean sd = LegacyOptions.getUIMode().isSD();;
        panelWidth = 255;
        panelHeight = sd ? 170 : 240;
        panelX = (width - panelWidth) / 2;
        panelY = (height - panelHeight) / 2 + (sd ? 8 : 24);
        forceUnicodeFont.x = panelX + 10;
        forceUnicodeFont.y = panelY + 10;
        forceUnicodeFont.setWidth(panelWidth - 20);
        layoutList();
    }

    private void layoutList() {
        buttonList.clear();
        buttonList.add(forceUnicodeFont);
        int listHeight = panelHeight - 46;
        int spacing = LegacyOptions.getUIMode().isSD() ? 2 : 3;
        canScrollDown = false;
        int y = 0;
        for (int i = scroll; i < languages.size(); i++) {
            LanguageButton button = languages.get(i);
            if (y + button.getHeight() + (i == languages.size() - 1 && scroll == 0 ? 0 : 12) > listHeight) {
                canScrollDown = true;
                break;
            }
            button.x = panelX + 10;
            button.y = panelY + 30 + y;
            button.setWidth(panelWidth - 20);
            buttonList.add(button);
            y += button.getHeight() + spacing;
        }
    }

    private void applyLanguage() {
        LanguageManager manager = mc.getLanguageManager();
        Language language = selected == null ? null : manager.getLanguage(selected.lang);
        if (language == null || language.equals(manager.getCurrentLanguage())) return;
        manager.setCurrentLanguage(language);
        mc.gameSettings.language = language.getLanguageCode();
        FMLClientHandler.instance().refreshResources(VanillaResourceType.LANGUAGES);
        mc.fontRenderer.setUnicodeFlag(manager.isCurrentLocaleUnicode() || mc.gameSettings.forceUnicodeFont);
        mc.fontRenderer.setBidiFlag(manager.isCurrentLanguageBidirectional());
        if (parent instanceof LegacyOptionsScreen) ((LegacyOptionsScreen) parent).reloadOptions();
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel < 0 && canScrollDown) scroll++;
        else if (wheel > 0 && scroll > 0) scroll--;
        else return;
        layoutList();
    }

    @Override
    public void addControlTooltips(List<ControlTooltips.Entry> tooltips) {
        ControlTooltips.addSelect(tooltips, buttonList);
        tooltips.add(ControlTooltips.of(Keyboard.KEY_ESCAPE, "gui.back"));
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) {
        if (keyCode != Keyboard.KEY_ESCAPE) return;
        applyLanguage();
        mc.displayGuiScreen(parent);
    }

    @Override
    public void onGuiClosed() {
        mc.gameSettings.saveOptions();
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        LegacyRenderUtil.renderDefaultBackground(this);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        LegacyRenderUtil.renderPanel(panelX, panelY, panelWidth, panelHeight, false);
        LegacyRenderUtil.renderPanelRecess(panelX + 6, panelY + 24, panelWidth - 12, panelHeight - 34, LegacyOptions.getUIMode().isSD());
        super.drawScreen(mouseX, mouseY, partialTicks);
        LegacyRenderUtil.renderScrollArrows(panelX + 10, panelY + 30, panelWidth - 20, panelHeight - 46, scroll > 0, canScrollDown);
    }

    private class LanguageButton extends LegacyWidget {
        private final String lang;

        private LanguageButton(String message, String lang) {
            super(20, message);
            this.lang = lang;
        }

        @Override
        public void drawButton(Minecraft minecraft, int mouseX, int mouseY, float delta) {
            if (!visible) return;
            updateHovered(mouseX, mouseY);
            boolean highlighted = hovered || this == selected || lang.equals(minecraft.getLanguageManager().getCurrentLanguage().getLanguageCode());
            LegacyRenderUtil.renderButton(x, y, width, height, highlighted, 1.0f);
            drawCenteredString(minecraft.fontRenderer, displayString, x + width / 2, y + (height - 8) / 2, highlighted ? 0xFFFF00 : 0xFFFFFF);
        }

        @Override
        public boolean mousePressed(Minecraft minecraft, int mouseX, int mouseY) {
            if (!super.mousePressed(minecraft, mouseX, mouseY)) return false;
            selected = this;
            return true;
        }
    }

    @Override
    public boolean scrollList(int direction) {
        if (direction > 0 ? !canScrollDown : scroll <= 0) return false;
        scroll += direction;
        layoutList();
        return true;
    }
}
