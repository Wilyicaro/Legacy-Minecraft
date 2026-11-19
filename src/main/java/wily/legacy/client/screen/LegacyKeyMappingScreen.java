package wily.legacy.client.screen;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.settings.KeyModifier;
import org.lwjgl.input.Keyboard;
import wily.legacy.client.LegacyOptions;
import wily.legacy.client.LegacyRenderUtil;
import wily.legacy.client.control.ControlTooltips;
import wily.legacy.client.control.ControllerBinding;
import wily.legacy.client.control.ControllerManager;
import wily.legacy.client.gui.CategoryLabel;
import wily.legacy.client.gui.LegacyPanelButton;
import wily.legacy.client.gui.LegacyWidget;
import wily.legacy.client.gui.TickBox;

public class LegacyKeyMappingScreen extends LegacyOptionsScreen {
    private static final String ICON_MARKER = "XX";
    protected MappingButton selected;
    private LegacyWidget tooltipTarget;
    private String tooltip;
    private ResourceLocation tooltipIcon;
    private GuiButton lastHovered;
    private boolean tooltipFresh;

    public LegacyKeyMappingScreen(GuiScreen parent) {
        super(parent);
    }

    @Override
    protected void addOptions() {
        options.add(new LegacyPanelButton(I18n.format("legacy.menu.reset_defaults"), () -> mc.displayGuiScreen(LegacyConfirmationScreen.confirm(this, I18n.format(getResetTitle()), I18n.format(getResetTitle() + "_message"), () -> {
            resetAll();
            mc.displayGuiScreen(this);
        }))));
        addToggles();
        KeyBinding[] keyBindings = mc.gameSettings.keyBindings.clone();
        Arrays.sort(keyBindings);
        String lastCategory = null;
        for (KeyBinding keyBinding : keyBindings) {
            String category = keyBinding.getKeyCategory();
            if (!category.equals(lastCategory)) {
                options.add(new CategoryLabel(I18n.format(category)));
                addCategoryOptions(category);
            }
            lastCategory = category;
            options.add(createMappingButton(keyBinding));
        }
    }

    protected String getResetTitle() {
        return "legacy.menu.reset_keyBinds";
    }

    protected void resetAll() {
        for (KeyBinding keyBinding : mc.gameSettings.keyBindings) keyBinding.setToDefault();
        KeyBinding.resetKeyBindingArrayAndHash();
        mc.gameSettings.saveOptions();
    }

    protected void addToggles() {
        options.add(new TickBox(I18n.format("legacy.options.unbindConflictingKeys"), () -> LegacyOptions.unbindConflictingKeys, () -> LegacyOptions.unbindConflictingKeys = !LegacyOptions.unbindConflictingKeys));
    }

    protected void addCategoryOptions(String category) {
    }

    protected boolean unbindConflicting() {
        return LegacyOptions.unbindConflictingKeys;
    }

    protected boolean allowsKey() {
        return true;
    }

    protected String getCancelTooltip() {
        return "legacy.options.keyMappingTooltip";
    }

    protected ResourceLocation getCancelIcon() {
        return ControllerManager.getInstance().isControllerTheLastInput() ? ControlTooltips.glyph(ControllerBinding.BACK) : ControlTooltips.keySprite(Keyboard.KEY_ESCAPE);
    }

    protected String getConflictTooltip() {
        return "legacy.options.keyMappingConflicting";
    }

    protected MappingButton createMappingButton(KeyBinding keyBinding) {
        return new MappingButton(keyBinding) {
            @Override
            protected boolean isNone() {
                return keyBinding.getKeyCode() == Keyboard.KEY_NONE;
            }

            @Override
            protected ResourceLocation getIcon() {
                return keyBinding.getKeyModifier() == KeyModifier.NONE ? ControlTooltips.keySprite(keyBinding.getKeyCode()) : null;
            }

            @Override
            protected String getText() {
                return keyBinding.getDisplayName();
            }

            @Override
            protected void resetToDefault() {
                keyBinding.setToDefault();
                saveKeyBindings(keyBinding);
            }

            @Override
            protected void setNone() {
                keyBinding.setKeyModifierAndCode(KeyModifier.NONE, Keyboard.KEY_NONE);
                saveKeyBindings(keyBinding);
            }

            @Override
            protected boolean conflictsWith(MappingButton other) {
                return keyBinding.getKeyCode() == other.keyBinding.getKeyCode();
            }

            @Override
            protected boolean canSelect() {
                return true;
            }
        };
    }

    private void saveKeyBindings(KeyBinding keyBinding) {
        mc.gameSettings.setOptionKeyBinding(keyBinding, keyBinding.getKeyCode());
        KeyBinding.resetKeyBindingArrayAndHash();
    }

    private void bindKey(int keyCode) {
        selected.keyBinding.setKeyModifierAndCode(KeyModifier.NONE, keyCode);
        saveKeyBindings(selected.keyBinding);
        finishMapping();
    }

    protected void finishMapping() {
        MappingButton bound = selected;
        selected = null;
        setTooltip(null, null);
        if (bound == null || bound.isNone()) return;
        for (LegacyWidget option : options) {
            if (!(option instanceof MappingButton) || option == bound) continue;
            MappingButton other = (MappingButton) option;
            if (other.isNone() || !bound.conflictsWith(other)) continue;
            if (unbindConflicting()) other.setNone();
            scrollTo(other);
            if (ControllerManager.getInstance().isControllerTheLastInput()) ControllerManager.getInstance().focus(other);
            setTooltip(other, getConflictTooltip());
            return;
        }
    }

    protected void cancelMapping() {
        selected = null;
        setTooltip(null, null);
    }

    protected void setTooltip(LegacyWidget target, String translationKey) {
        tooltipTarget = target;
        tooltipIcon = null;
        if (translationKey == null) {
            tooltip = null;
            return;
        }
        String formatted = I18n.format(translationKey, ICON_MARKER);
        if (formatted.contains(ICON_MARKER)) tooltipIcon = getCancelIcon();
        tooltip = formatted;
        tooltipFresh = true;
    }

    @Override
    public boolean captureControllerInput() {
        if (selected == null) return false;
        if (ControllerBinding.BACK.state().justPressed) {
            selected.setNone();
            finishMapping();
        }
        return true;
    }

    @Override
    protected void keyTyped(char character, int keyCode) {
        if (selected != null && allowsKey()) {
            bindKey(keyCode == Keyboard.KEY_ESCAPE ? Keyboard.KEY_NONE : keyCode != 0 ? keyCode : character > 0 ? character + 256 : Keyboard.KEY_NONE);
            return;
        }
        super.keyTyped(character, keyCode);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
        if (selected != null && allowsKey()) {
            bindKey(button - 100);
            return;
        }
        super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void addControlTooltips(List<ControlTooltips.Entry> tooltips) {
        if (selected == null) {
            super.addControlTooltips(tooltips);
            return;
        }
        tooltips.add(ControlTooltips.of(Keyboard.KEY_ESCAPE, "legacy.action.cancel").pad(ControllerBinding.BACK));
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float delta) {
        super.drawScreen(mouseX, mouseY, delta);
        GuiButton hovered = null;
        for (GuiButton button : buttonList) {
            if (button.isMouseOver()) hovered = button;
        }
        if (tooltipFresh) {
            tooltipFresh = false;
            lastHovered = hovered;
        } else if (hovered != lastHovered) {
            if (hovered != null && hovered != tooltipTarget && selected == null) setTooltip(null, null);
            lastHovered = hovered;
        }
    }

    @Override
    protected int getSpacing() {
        return 1;
    }

    @Override
    protected int getHDPanelWidth() {
        return 255;
    }

    @Override
    protected int getHDPanelHeight() {
        return Math.min(293, height - 20);
    }

    @Override
    protected int getHDPanelYOffset() {
        return 0;
    }

    @Override
    protected void renderBehindPanel(int mouseX, int mouseY, float delta) {
        if (tooltip == null || tooltipTarget == null || !buttonList.contains(tooltipTarget)) return;
        List<String> lines = fontRenderer.listFormattedStringToWidth(tooltip, 120);
        int tooltipHeight = lines.size() * 12 + 14;
        int tooltipX = getPanelX() + getPanelWidth() - 2;
        int tooltipY = Math.max(getPanelY() + 2, Math.min(tooltipTarget.y + (tooltipTarget.getHeight() - tooltipHeight) / 2, getPanelY() + getPanelHeight() - tooltipHeight - 2));
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        LegacyRenderUtil.renderPointerPanel(tooltipX, tooltipY, 129, tooltipHeight);
        int lineY = tooltipY + 9;
        for (String line : lines) {
            int marker = tooltipIcon == null ? -1 : line.indexOf(ICON_MARKER);
            if (marker < 0) {
                fontRenderer.drawString(line, tooltipX + 4, lineY, 0xFFFFFF);
            } else {
                String before = line.substring(0, marker);
                int iconX = tooltipX + 4 + fontRenderer.getStringWidth(before);
                int markerWidth = fontRenderer.getStringWidth(ICON_MARKER);
                fontRenderer.drawString(before, tooltipX + 4, lineY, 0xFFFFFF);
                GlStateManager.enableBlend();
                GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
                LegacyRenderUtil.blit(tooltipIcon, iconX + (markerWidth - 11) / 2, lineY - 2, 11, 11);
                fontRenderer.drawString(line.substring(marker + ICON_MARKER.length()), iconX + markerWidth, lineY, 0xFFFFFF);
            }
            lineY += 12;
        }
    }

    protected abstract class MappingButton extends LegacyWidget {
        protected final KeyBinding keyBinding;

        protected MappingButton(KeyBinding keyBinding) {
            super(20, I18n.format(keyBinding.getKeyDescription()));
            this.keyBinding = keyBinding;
        }

        protected abstract boolean isNone();

        protected abstract ResourceLocation getIcon();

        protected abstract String getText();

        protected abstract void resetToDefault();

        protected abstract void setNone();

        protected abstract boolean conflictsWith(MappingButton other);

        protected abstract boolean canSelect();

        @Override
        public void drawButton(Minecraft minecraft, int mouseX, int mouseY, float delta) {
            if (!visible) return;
            updateHovered(mouseX, mouseY);
            LegacyRenderUtil.renderButton(x, y, width, height, hovered, 1.0f);
            int color = hovered ? 0xFFFF00 : 0xFFFFFF;
            int centerX = x + width - 20;
            int labelEnd = x + width - 36;
            String text = selected == this ? "..." : isNone() ? I18n.format("legacy.options.none") : null;
            ResourceLocation icon = text == null ? getIcon() : null;
            if (icon != null) {
                int size = LegacyOptions.getUIMode().isSD() ? 10 : 13;
                GlStateManager.enableBlend();
                GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
                LegacyRenderUtil.blit(icon, centerX - size / 2, y + (height - size) / 2, size, size);
            } else {
                if (text == null) text = getText();
                int textWidth = minecraft.fontRenderer.getStringWidth(text);
                int textX = textWidth > 32 ? x + width - 6 - textWidth : centerX - textWidth / 2;
                labelEnd = Math.min(labelEnd, textX - 4);
                minecraft.fontRenderer.drawStringWithShadow(text, textX, y + (height - 8) / 2, color);
            }
            LegacyRenderUtil.renderScrollingString(minecraft.fontRenderer, displayString, x + 8, y, labelEnd, y + height, color, true);
        }

        @Override
        public boolean mousePressed(Minecraft minecraft, int mouseX, int mouseY) {
            if (!super.mousePressed(minecraft, mouseX, mouseY)) return false;
            if (GuiScreen.isShiftKeyDown() || ControllerBinding.LEFT_STICK_BUTTON.state().pressed) {
                resetToDefault();
                cancelMapping();
            } else if (canSelect()) {
                selected = this;
                setTooltip(this, getCancelTooltip());
            }
            return true;
        }
    }
}
