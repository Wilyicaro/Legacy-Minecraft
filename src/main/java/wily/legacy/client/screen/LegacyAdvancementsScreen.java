package wily.legacy.client.screen;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementList;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.multiplayer.ClientAdvancementManager;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import wily.legacy.client.LegacyOptions;
import wily.legacy.client.LegacyRenderUtil;
import wily.legacy.client.control.ControlTooltips;
import wily.legacy.client.control.ControllerScreen;
import wily.legacy.mixin.client.ClientAdvancementManagerAccessor;
import wily.legacy.network.ClientAdvancementsMessage;

public class LegacyAdvancementsScreen extends GuiScreen implements ControlTooltips.Provider, ControllerScreen {
    private static final ResourceLocation PANEL_HIGHLIGHT = new ResourceLocation("legacy", "textures/gui/widget/panel_highlight.png");
    private static final ResourceLocation PANEL_TRANSLUCENT_RECESS = new ResourceLocation("legacy", "textures/gui/tiles/panel_translucent_recess.png");
    private static final ResourceLocation PADLOCK = new ResourceLocation("legacy", "textures/gui/container/padlock.png");
    private static final ResourceLocation[] HIGH_TABS = {tile("high_tab_left"), tile("high_tab_middle"), tile("high_tab_right")};
    private static final ResourceLocation LOW_TAB = tile("low_tab");
    private static final ResourceLocation[] BIG_HIGH_TABS = {tile("big_high_tab_left"), tile("big_high_tab_middle"), tile("big_high_tab_right")};
    private static final ResourceLocation BIG_LOW_TAB = tile("big_low_tab");
    private static final List<ResourceLocation> VANILLA_ORDER = Arrays.asList(new ResourceLocation("story/root"), new ResourceLocation("adventure/root"), new ResourceLocation("husbandry/root"), new ResourceLocation("nether/root"), new ResourceLocation("end/root"));
    private static final int MAX_TABS = 10;
    private static final int BUTTON_SIZE = 38;
    private static final int SPACING = 4;
    private static final int TOOLTIP_WIDTH = 170;
    private final GuiScreen parent;
    private final List<Tab> tabs = new ArrayList<>();
    private int selectedTab;
    private int selected;
    private int scroll;
    private boolean showDescription;
    private boolean oldTooltipScaling;
    private int panelX;
    private int panelY;
    private int panelWidth;
    private int panelHeight;
    private int tabY;
    private int tabWidth;
    private int tabHeight;
    private int listX;
    private int listY;
    private int listWidth;
    private int listHeight;
    private int lastMouseX;
    private int lastMouseY;

    public LegacyAdvancementsScreen(GuiScreen parent) {
        this.parent = parent;
        AdvancementList list = getActualAdvancements();
        List<Advancement> roots = new ArrayList<>();
        for (Advancement root : list.getRoots()) roots.add(root);
        roots.sort(Comparator.comparingInt(root -> VANILLA_ORDER.contains(root.getId()) ? VANILLA_ORDER.indexOf(root.getId()) : Integer.MAX_VALUE));
        for (Advancement root : roots) {
            if (root.getDisplay() == null) continue;
            Tab tab = new Tab(root.getDisplay());
            Deque<Advancement> queue = new ArrayDeque<>();
            for (Advancement child : root.getChildren()) queue.add(child);
            while (!queue.isEmpty()) {
                Advancement advancement = queue.poll();
                if (advancement.getDisplay() != null) tab.advancements.add(advancement);
                for (Advancement child : advancement.getChildren()) queue.add(child);
            }
            tabs.add(tab);
        }
    }

    public LegacyAdvancementsScreen(GuiScreen parent, ResourceLocation focus) {
        this(parent);
        for (int i = 0; i < tabs.size(); i++) {
            List<Advancement> advancements = tabs.get(i).advancements;
            for (int j = 0; j < advancements.size(); j++) {
                if (!advancements.get(j).getId().equals(focus)) continue;
                selectedTab = i;
                selected = j;
                return;
            }
        }
    }

    private static ResourceLocation tile(String name) {
        return new ResourceLocation("legacy", "textures/gui/tiles/" + name + ".png");
    }

    private static AdvancementList getActualAdvancements() {
        AdvancementList synced = ClientAdvancementsMessage.getAdvancements();
        return synced != null ? synced : getManager().getAdvancementList();
    }

    private static ClientAdvancementManager getManager() {
        return Minecraft.getMinecraft().player.connection.getAdvancementManager();
    }

    private static AdvancementProgress getProgress(Advancement advancement) {
        return ((ClientAdvancementManagerAccessor) getManager()).legacy$getProgress().get(advancement);
    }

    private static boolean isUnlocked(Advancement advancement) {
        AdvancementProgress progress = getProgress(advancement);
        return progress != null && progress.isDone();
    }

    @Override
    public void initGui() {
        boolean sd = LegacyOptions.getUIMode().isSD();
        panelWidth = sd ? 240 : 450;
        panelHeight = sd ? 170 : 252;
        panelX = (width - panelWidth) / 2;
        panelY = sd ? (height - panelHeight + 21) / 2 : (height - panelHeight) / 2 + (tabs.isEmpty() ? 0 : 18);
        tabY = panelY - (sd ? 21 : 37);
        tabWidth = sd ? 24 : 45;
        tabHeight = sd ? 27 : 43;
        listX = panelX + 17;
        listY = panelY + 55;
        listWidth = panelWidth - 34;
        listHeight = panelHeight - 76;
        lastMouseX = Mouse.getX() * width / mc.displayWidth;
        lastMouseY = height - Mouse.getY() * height / mc.displayHeight - 1;
        ensureVisible();
    }

    @Override
    public void onGuiClosed() {
        LegacyOptions.legacyItemTooltipScaling = oldTooltipScaling;
    }

    @Override
    public void setWorldAndResolution(Minecraft mc, int width, int height) {
        if (this.mc == null) {
            oldTooltipScaling = LegacyOptions.legacyItemTooltipScaling;
            LegacyOptions.legacyItemTooltipScaling = false;
        }
        super.setWorldAndResolution(mc, width, height);
    }

    private List<Advancement> getButtons() {
        return tabs.isEmpty() ? new ArrayList<>() : tabs.get(selectedTab).advancements;
    }

    private int getColumns() {
        return Math.max(1, (listWidth + SPACING) / (BUTTON_SIZE + SPACING));
    }

    private int getVisibleCount() {
        int size = getButtons().size();
        int columns = getColumns();
        int start = scroll * columns;
        int count = 0;
        for (int i = start; i < size; i++) {
            int y = (i - start) / columns * (BUTTON_SIZE + SPACING);
            if (y + BUTTON_SIZE + (i == size - 1 && scroll == 0 ? 0 : 12) > listHeight) break;
            count++;
        }
        return count;
    }

    private boolean canScrollDown() {
        return scroll * getColumns() + getVisibleCount() < getButtons().size();
    }

    private void ensureVisible() {
        int row = selected / getColumns();
        if (row < scroll) scroll = row;
        while (scroll < row && selected >= scroll * getColumns() + getVisibleCount()) scroll++;
    }

    private void select(int index) {
        int size = getButtons().size();
        if (size == 0) return;
        selected = Math.max(0, Math.min(index, size - 1));
        ensureVisible();
    }

    private void selectTab(int index) {
        if (tabs.isEmpty() || index == selectedTab) return;
        selectedTab = index;
        selected = 0;
        scroll = 0;
        mc.getSoundHandler().playSound(PositionedSoundRecord.getMasterRecord(SoundEvents.UI_BUTTON_CLICK, 1.0f));
    }

    private int getPageStart() {
        return selectedTab / MAX_TABS * MAX_TABS;
    }

    private int getButtonAt(int mouseX, int mouseY) {
        int columns = getColumns();
        int start = scroll * columns;
        int count = getVisibleCount();
        for (int i = 0; i < count; i++) {
            int x = listX + i % columns * (BUTTON_SIZE + SPACING);
            int y = listY + i / columns * (BUTTON_SIZE + SPACING);
            if (mouseX >= x && mouseX < x + BUTTON_SIZE && mouseY >= y && mouseY < y + BUTTON_SIZE) return start + i;
        }
        return -1;
    }

    private float getTabOffset(int index) {
        return index == selectedTab ? 0.0f : 4.4f;
    }

    @Override
    public boolean scrollList(int direction) {
        if (direction > 0 ? !canScrollDown() : scroll <= 0) return false;
        scroll += direction;
        int columns = getColumns();
        int start = scroll * columns;
        int end = start + getVisibleCount() - 1;
        if (selected < start) selected = Math.min(start + selected % columns, getButtons().size() - 1);
        else if (selected > end) selected = Math.max(start, end - (columns - 1 - selected % columns));
        return true;
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0) scrollList(wheel < 0 ? 1 : -1);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        super.mouseClicked(mouseX, mouseY, mouseButton);
        if (mouseButton != 0) return;
        int pageStart = getPageStart();
        for (int i = pageStart; i < Math.min(tabs.size(), pageStart + MAX_TABS); i++) {
            int x = panelX + (i - pageStart) * tabWidth;
            float y = tabY + getTabOffset(i);
            if (mouseX >= x && mouseX < x + tabWidth && mouseY >= y && mouseY < y + tabHeight) {
                selectTab(i);
                return;
            }
        }
        int button = getButtonAt(mouseX, mouseY);
        if (button >= 0) {
            select(button);
            mc.getSoundHandler().playSound(PositionedSoundRecord.getMasterRecord(SoundEvents.UI_BUTTON_CLICK, 1.0f));
        }
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) {
        int columns = getColumns();
        int size = getButtons().size();
        if (keyCode == Keyboard.KEY_ESCAPE) mc.displayGuiScreen(parent);
        else if (keyCode == Keyboard.KEY_X) showDescription = !showDescription;
        else if (keyCode == Keyboard.KEY_LBRACKET && tabs.size() > 1) selectTab(Math.floorMod(selectedTab - 1, tabs.size()));
        else if ((keyCode == Keyboard.KEY_RBRACKET || keyCode == Keyboard.KEY_TAB) && tabs.size() > 1) selectTab(Math.floorMod(selectedTab + 1, tabs.size()));
        else if (keyCode == Keyboard.KEY_LEFT && selected > 0) select(selected - 1);
        else if (keyCode == Keyboard.KEY_RIGHT && selected < size - 1) select(selected + 1);
        else if (keyCode == Keyboard.KEY_UP && selected >= columns) select(selected - columns);
        else if (keyCode == Keyboard.KEY_DOWN && selected / columns < (size - 1) / columns) select(selected + columns);
    }

    @Override
    public void addControlTooltips(List<ControlTooltips.Entry> tooltips) {
        tooltips.add(ControlTooltips.of(Keyboard.KEY_ESCAPE, "gui.back"));
        tooltips.add(ControlTooltips.of(Keyboard.KEY_X, "legacy.action.show_description"));
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        boolean sd = LegacyOptions.getUIMode().isSD();
        if (mouseX != lastMouseX || mouseY != lastMouseY) {
            int hovered = getButtonAt(mouseX, mouseY);
            if (hovered >= 0) selected = hovered;
            lastMouseX = mouseX;
            lastMouseY = mouseY;
        }
        LegacyRenderUtil.renderDefaultBackground(this, false);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        int pageStart = getPageStart();
        int pageEnd = Math.min(tabs.size(), pageStart + MAX_TABS);
        for (int i = pageStart; i < pageEnd; i++) {
            if (i != selectedTab) renderTab(i, i - pageStart, sd);
        }
        GlStateManager.enableBlend();
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        LegacyRenderUtil.renderPanel(panelX, panelY, panelWidth, panelHeight, sd);
        if (!tabs.isEmpty()) renderTab(selectedTab, selectedTab - pageStart, sd);

        int recessWidth = panelWidth - 24;
        String title = showDescription && !tabs.isEmpty() ? tabs.get(selectedTab).info.getTitle().getFormattedText() : I18n.format("gui.advancements");
        fontRenderer.drawString(title, panelX + (panelWidth - fontRenderer.getStringWidth(title)) / 2, panelY + 10, LegacyRenderUtil.GRAY_TEXT, false);
        GlStateManager.enableBlend();
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        ResourceLocation background = tabs.isEmpty() ? null : tabs.get(selectedTab).info.getBackground();
        if (background != null) {
            mc.getTextureManager().bindTexture(background);
            Gui.drawModalRectWithCustomSizedTexture(panelX + 14, panelY + 24, 0.0f, 0.0f, recessWidth - 4, 23, 16.0f, 16.0f);
        }
        LegacyRenderUtil.blitNineSlice(PANEL_TRANSLUCENT_RECESS, panelX + 12, panelY + 22, recessWidth, 27, 48, 48, 8, 8, 8, 8, 2.0f);
        List<Advancement> buttons = getButtons();
        Advancement focused = buttons.isEmpty() ? null : buttons.get(selected);
        if (focused != null) {
            String name = focused.getDisplay().getTitle().getFormattedText();
            fontRenderer.drawStringWithShadow(name, panelX + (panelWidth - fontRenderer.getStringWidth(name)) / 2, panelY + 32, 0xFFFFFF);
        }
        GlStateManager.enableBlend();
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        LegacyRenderUtil.renderPanelRecess(panelX + 12, panelY + 50, recessWidth, panelHeight - 66, sd);

        int columns = getColumns();
        int start = scroll * columns;
        int count = getVisibleCount();
        for (int i = 0; i < count; i++) {
            int index = start + i;
            renderButton(buttons.get(index), listX + i % columns * (BUTTON_SIZE + SPACING), listY + i / columns * (BUTTON_SIZE + SPACING), index == selected);
        }
        LegacyRenderUtil.renderScrollArrows(listX, listY, listWidth, listHeight, scroll > 0, canScrollDown());
        super.drawScreen(mouseX, mouseY, partialTicks);

        if (showDescription && focused != null && selected >= start && selected < start + count) {
            int index = selected - start;
            int x = listX + index % columns * (BUTTON_SIZE + SPACING);
            int y = listY + index / columns * (BUTTON_SIZE + SPACING);
            renderDescription(focused, x, y, mouseX, mouseY);
        }
    }

    private void renderTab(int index, int slot, boolean sd) {
        int x = panelX + slot * tabWidth;
        int type = slot == 0 ? 0 : slot + 1 >= MAX_TABS ? 2 : 1;
        boolean high = index == selectedTab;
        GlStateManager.pushMatrix();
        GlStateManager.translate(0.0f, getTabOffset(index), 0.0f);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        if (sd) LegacyRenderUtil.blitNineSlice(high ? BIG_HIGH_TABS[type] : BIG_LOW_TAB, x, tabY, tabWidth, tabHeight, 48, 48, 8, 8, 8, 8, 2.0f);
        else LegacyRenderUtil.blitNineSlice(high ? HIGH_TABS[type] : LOW_TAB, x, tabY, tabWidth, tabHeight, 159, 159, 16, 16, 16, 16, 159.0f / 49.0f);
        if (!high) GlStateManager.translate(0.0f, -1.0f, 0.0f);
        GlStateManager.translate(x + tabWidth / 2.0f, tabY + tabHeight / 2.0f, 0.0f);
        float scale = sd ? 0.75f : 1.5f;
        GlStateManager.scale(scale, scale, 1.0f);
        renderItem(tabs.get(index).info.getIcon(), -8, -8);
        GlStateManager.popMatrix();
    }

    private void renderButton(Advancement advancement, int x, int y, boolean focused) {
        boolean unlocked = isUnlocked(advancement);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        if (focused) LegacyRenderUtil.blit(PANEL_HIGHLIGHT, x - 1.5f, y - 1.4f, 41.0f, 41.0f, 0.0f, 0.0f, 1.0f, 1.0f);
        if (!unlocked) GlStateManager.color(1.0f, 1.0f, 1.0f, 0.5f);
        LegacyRenderUtil.renderPanel(x, y, BUTTON_SIZE, BUTTON_SIZE, true);
        if (!unlocked) LegacyRenderUtil.blit(PADLOCK, x + (BUTTON_SIZE - 32) / 2, y + (BUTTON_SIZE - 32) / 2, 32, 32);
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        if (!unlocked) return;
        GlStateManager.pushMatrix();
        GlStateManager.translate(x + (BUTTON_SIZE - 32) / 2.0f, y + (BUTTON_SIZE - 32) / 2.0f, 0.0f);
        GlStateManager.scale(2.0f, 2.0f, 1.0f);
        renderItem(advancement.getDisplay().getIcon(), 0, 0);
        GlStateManager.popMatrix();
    }

    private void renderItem(ItemStack stack, int x, int y) {
        GlStateManager.enableDepth();
        RenderHelper.enableGUIStandardItemLighting();
        itemRender.renderItemAndEffectIntoGUI(stack, x, y);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.disableDepth();
        GlStateManager.enableBlend();
    }

    private void renderDescription(Advancement advancement, int x, int y, int mouseX, int mouseY) {
        DisplayInfo info = advancement.getDisplay();
        List<String> lines = new ArrayList<>(fontRenderer.listFormattedStringToWidth(info.getDescription().getFormattedText(), TOOLTIP_WIDTH));
        AdvancementProgress progress = getProgress(advancement);
        String progressText = progress == null ? null : progress.getProgressText();
        if (progressText != null) lines.add(progressText);
        if (mouseX >= x && mouseX < x + BUTTON_SIZE && mouseY >= y && mouseY < y + BUTTON_SIZE) {
            drawHoveringText(lines, mouseX, mouseY);
            return;
        }
        int textWidth = 0;
        for (String line : lines) textWidth = Math.max(textWidth, fontRenderer.getStringWidth(line));
        int anchorX = x + BUTTON_SIZE + 12 + textWidth <= width ? x + BUTTON_SIZE - 4 : x - 22 - textWidth;
        drawHoveringText(lines, anchorX, y + 12);
    }

    @Override
    public boolean usesKeyNavigation() {
        return true;
    }

    private static class Tab {
        private final DisplayInfo info;
        private final List<Advancement> advancements = new ArrayList<>();

        private Tab(DisplayInfo info) {
            this.info = info;
        }
    }
}
