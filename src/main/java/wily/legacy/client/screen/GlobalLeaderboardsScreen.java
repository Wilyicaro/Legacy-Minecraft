package wily.legacy.client.screen;

import wily.legacy.client.control.ControlTooltips;
import java.io.IOException;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import wily.legacy.client.LegacyLeaderboards;
import wily.legacy.client.LegacyLeaderboards.Board;
import wily.legacy.client.LegacyLeaderboards.Column;
import wily.legacy.client.LegacyLeaderboards.Difficulty;
import wily.legacy.client.LegacyLeaderboards.Listing;
import wily.legacy.client.LegacyLeaderboards.Row;
import wily.legacy.client.LegacyOptions;
import wily.legacy.client.LegacyRenderUtil;
import wily.legacy.client.control.ControllerScreen;

public class GlobalLeaderboardsScreen extends GuiScreen implements ControlTooltips.Provider, ControllerScreen {
    private static final ResourceLocation ROW = new ResourceLocation("legacy", "textures/gui/widget/leaderboard_button.png");
    private static final ResourceLocation ROW_HIGHLIGHTED = new ResourceLocation("legacy", "textures/gui/widget/leaderboard_button_highlighted.png");
    private static final ResourceLocation ICON_HOLDER = new ResourceLocation("legacy", "textures/gui/container/icon_holder.png");
    private final GuiScreen parent;
    private final List<Board> boards = LegacyLeaderboards.createBoards();
    private final Map<Difficulty, Map<String, Integer>> localStats = LegacyLeaderboards.loadLocalStats();
    private int selectedBoard = 3;
    private Difficulty difficulty = Difficulty.NORMAL;
    private boolean aroundMe;
    private Row localRow;
    private int scroll;
    private int selectedRow = -1;
    private int visibleRows;
    private boolean canScrollDown;
    private int panelX;
    private int panelY;
    private int panelWidth;
    private int panelHeight;

    public GlobalLeaderboardsScreen(GuiScreen parent) {
        this.parent = parent;
        resetView();
    }

    @Override
    public void initGui() {
        boolean sd = LegacyOptions.getUIMode().isSD();;
        panelWidth = sd ? 328 : 568;
        panelHeight = sd ? 156 : 275;
        panelX = (width - panelWidth) / 2;
        panelY = (height - panelHeight) / 2 + (sd ? 6 : 0);
    }

    private void resetView() {
        scroll = 0;
        selectedRow = -1;
        localRow = LegacyLeaderboards.createLocalRow(boards.get(selectedBoard), localStats.get(difficulty));
    }

    private Listing getListing() {
        return LegacyLeaderboards.getListing(boards.get(selectedBoard), difficulty, aroundMe);
    }

    private List<Row> getRows(Listing listing) {
        if (!listing.rows.isEmpty() || listing.loading) return listing.rows;
        return localRow == null ? Collections.emptyList() : Collections.singletonList(localRow);
    }

    private void changeBoard(int direction) {
        selectedBoard = Math.floorMod(selectedBoard + direction, boards.size());
        if (!boards.get(selectedBoard).supports(difficulty)) difficulty = Difficulty.EASY;
        resetView();
    }

    private void changeDifficulty(int direction) {
        Difficulty[] values = Difficulty.values();
        do difficulty = values[Math.floorMod(difficulty.ordinal() + direction, values.length)];
        while (!boards.get(selectedBoard).supports(difficulty));
        resetView();
    }

    private void moveSelection(int direction) {
        int size = getRows(getListing()).size();
        if (size == 0) return;
        selectedRow = Math.max(0, Math.min(selectedRow + direction, size - 1));
        if (selectedRow < scroll) scroll = selectedRow;
        else if (visibleRows > 0 && selectedRow >= scroll + visibleRows) scroll = selectedRow - visibleRows + 1;
    }

    @Override
    public void updateScreen() {
        Listing listing = getListing();
        if (listing.rows.size() - scroll - visibleRows <= 5) LegacyLeaderboards.requestNextPage(listing);
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel < 0 && canScrollDown) scroll++;
        else if (wheel > 0 && scroll > 0) scroll--;
    }

    @Override
    public void addControlTooltips(List<ControlTooltips.Entry> tooltips) {
        tooltips.add(ControlTooltips.of(Keyboard.KEY_ESCAPE, "gui.back"));
        tooltips.add(ControlTooltips.of(Keyboard.KEY_O, "legacy.menu.leaderboard.toggle_view"));
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) {
        if (keyCode == Keyboard.KEY_ESCAPE) mc.displayGuiScreen(parent);
        else if (keyCode == Keyboard.KEY_O) {
            aroundMe = !aroundMe;
            resetView();
        } else if (keyCode == Keyboard.KEY_LEFT) changeBoard(-1);
        else if (keyCode == Keyboard.KEY_RIGHT) changeBoard(1);
        else if (keyCode == Keyboard.KEY_LBRACKET) changeDifficulty(-1);
        else if (keyCode == Keyboard.KEY_RBRACKET || keyCode == Keyboard.KEY_D) changeDifficulty(1);
        else if (keyCode == Keyboard.KEY_UP) moveSelection(-1);
        else if (keyCode == Keyboard.KEY_DOWN) moveSelection(1);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        boolean sd = LegacyOptions.getUIMode().isSD();;
        Board board = boards.get(selectedBoard);
        Listing listing = getListing();
        List<Row> rows = getRows(listing);
        String tooltip = null;
        LegacyRenderUtil.renderDefaultBackground(this, false);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        LegacyRenderUtil.renderPanel(panelX, panelY, panelWidth, panelHeight, sd);

        int topHeight = sd ? 24 : 18;
        int topY = panelY - topHeight;
        int sideWidth = sd ? 96 : 166;
        int boardWidth = sd ? 110 : 211;
        int boardX = panelX + (panelWidth - boardWidth) / 2;
        int entriesX = panelX + panelWidth - sideWidth - 8;
        int sideTextY = topY + (sd ? 10 : 6);
        float topScale = sd ? 0.5f : 2.0f / 3.0f;
        LegacyRenderUtil.renderPointerPanel(panelX + 8, topY, sideWidth, topHeight);
        LegacyRenderUtil.renderPointerPanel(boardX, topY, boardWidth, topHeight);
        LegacyRenderUtil.renderPointerPanel(entriesX, topY, sideWidth, topHeight);
        drawCentered(I18n.format("legacy.menu.leaderboard.filter", I18n.format(aroundMe ? "legacy.menu.leaderboard.view.around_me" : "legacy.menu.leaderboard.view.top")), panelX + 8 + sideWidth / 2.0f, sideTextY, topScale, 0xFFFFFF, true);
        drawCentered(I18n.format("legacy.menu.leaderboard.board_difficulty", board.name, difficulty.getDisplayName()), boardX + boardWidth / 2.0f, topY + (sd ? 4 : 6), topScale, 0xFFFFFF, true);
        drawCentered(I18n.format("legacy.menu.leaderboard.entries", Math.max(rows.size(), listing.totalEntries)), entriesX + sideWidth / 2.0f, sideTextY, topScale, 0xFFFFFF, true);
        int controlY = topY + (sd ? 12 : 6);
        drawScaled("< >", boardX + 4, controlY, topScale, 0xFFFFFF, true);
        drawScaled("[ ]", boardX + boardWidth - 4 - fontRenderer.getStringWidth("[ ]") * topScale, controlY, topScale, 0xFFFFFF, true);

        float textScale = sd ? 2.0f / 3.0f : 1.0f;
        drawScaled(I18n.format("legacy.menu.leaderboard.rank"), panelX + (sd ? 10 : 40), panelY + 20, textScale, LegacyRenderUtil.GRAY_TEXT, false);
        drawScaled(I18n.format("legacy.menu.leaderboard.username"), panelX + (sd ? 60 : 108), panelY + 20, textScale, LegacyRenderUtil.GRAY_TEXT, false);
        int statsWidth = sd ? 230 : 351;
        int statsY = panelY + (sd ? 18 : 22);
        int count = board.columns.size();
        int[] columnX = new int[count];
        int[] columnWidth = new int[count];
        int totalWidth = 0;
        for (int i = 0; i < count; i++) {
            Column column = board.columns.get(i);
            columnWidth[i] = column.hasIcon() ? 24 : fontRenderer.getStringWidth(column.name) * 2 / 3 + 8;
            totalWidth += columnWidth[i];
        }
        int x = (statsWidth - totalWidth) / (count + 1);
        for (int i = 0; i < count; i++) {
            Column column = board.columns.get(i);
            int columnHeight = column.hasIcon() ? 24 : 7;
            int columnY = statsY - columnHeight / 2;
            columnX[i] = panelX + (sd ? 90 : 182) + x;
            if (column.hasIcon()) renderIcon(column, columnX[i], columnY);
            else drawScaled(column.name, columnX[i] + 4, columnY, 2.0f / 3.0f, LegacyRenderUtil.GRAY_TEXT, false);
            if (mouseX >= columnX[i] && mouseX < columnX[i] + columnWidth[i] && mouseY >= columnY && mouseY < columnY + columnHeight) tooltip = column.name;
            x += columnWidth[i] + (statsWidth - totalWidth) / count;
        }

        int listX = panelX + (sd ? 5 : 9);
        int listY = panelY + (sd ? 34 : 39);
        int listWidth = panelWidth - (sd ? 10 : 17);
        int listHeight = panelHeight - 49;
        int rowHeight = sd ? 18 : 20;
        scroll = Math.max(0, Math.min(scroll, rows.size() - 1));
        canScrollDown = false;
        visibleRows = 0;
        int y = 0;
        for (int i = scroll; i < rows.size(); i++) {
            if (y + rowHeight + (i == rows.size() - 1 && scroll == 0 ? 0 : 12) > listHeight) {
                canScrollDown = true;
                break;
            }
            Row row = rows.get(i);
            int rowY = listY + y;
            boolean highlighted = i == selectedRow || mouseX >= listX && mouseX < listX + listWidth && mouseY >= rowY && mouseY < rowY + rowHeight;
            int color = highlighted ? 0xFFFF00 : 0xFFFFFF;
            float textY = rowY + (rowHeight - 9 * textScale) / 2.0f + 1.0f;
            GlStateManager.enableBlend();
            GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
            LegacyRenderUtil.blitNineSlice(highlighted ? ROW_HIGHLIGHTED : ROW, listX, rowY, listWidth, rowHeight, 335, 20, 1, 1, 1, 1, 1.0f);
            drawCentered(Integer.toString(row.rank > 0 ? row.rank : i + 1), listX + (sd ? 25 : 40), textY, textScale, color, true);
            drawCentered(row.name, listX + (sd ? 65 : 120), textY, textScale, color, true);
            for (int c = 0; c < count; c++) drawCentered(board.columns.get(c).format(row.getValue(board.columns.get(c))), columnX[c] + columnWidth[c] / 2.0f, textY, textScale, color, true);
            visibleRows++;
            y += rowHeight + 1;
        }
        if (listing.loading && rows.isEmpty()) {
            int blockSize = sd ? 10 : 21;
            int blockDistance = sd ? 3 : 6;
            int size = blockSize * 3 + blockDistance * 2;
            LegacyRenderUtil.drawGenericLoading(listX + (listWidth - size) / 2, listY + (listHeight - size) / 2, blockSize, blockDistance);
        }
        LegacyRenderUtil.renderScrollArrows(listX, listY, listWidth, listHeight, scroll > 0, canScrollDown);
        super.drawScreen(mouseX, mouseY, partialTicks);
        if (tooltip != null) drawHoveringText(tooltip, mouseX, mouseY);
    }

    private void renderIcon(Column column, int x, int y) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(x - 1.2f, y - 1.2f, 0.0f);
        GlStateManager.enableBlend();
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        mc.getTextureManager().bindTexture(ICON_HOLDER);
        Gui.drawScaledCustomSizeModalRect(0, 0, 0.0f, 0.0f, 20, 20, 24, 24, 20.0f, 20.0f);
        GlStateManager.translate(1.2f, 1.2f, 0.0f);
        GlStateManager.scale(1.35f, 1.35f, 1.0f);
        if (column.sprite != null) {
            mc.getTextureManager().bindTexture(column.sprite);
            Gui.drawScaledCustomSizeModalRect(0, 0, 0.0f, 0.0f, 64, 64, 16, 16, 64.0f, 64.0f);
        } else {
            GlStateManager.enableDepth();
            RenderHelper.enableGUIStandardItemLighting();
            LegacyRenderUtil.renderSlotItem(itemRender, null, column.item, 0, 0);
            RenderHelper.disableStandardItemLighting();
        }
        GlStateManager.popMatrix();
    }

    private void drawScaled(String text, float x, float y, float scale, int color, boolean shadow) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 0.0f);
        GlStateManager.scale(scale, scale, 1.0f);
        fontRenderer.drawString(text, 0.0f, 0.0f, color, shadow);
        GlStateManager.popMatrix();
    }

    private void drawCentered(String text, float centerX, float y, float scale, int color, boolean shadow) {
        drawScaled(text, centerX - fontRenderer.getStringWidth(text) * scale / 2.0f, y, scale, color, shadow);
    }

    @Override
    public boolean usesKeyNavigation() {
        return true;
    }
}
