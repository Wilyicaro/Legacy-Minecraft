package wily.legacy.client.gui;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.ResourceLocation;
import wily.legacy.client.LegacyAlbums;
import wily.legacy.client.LegacyAlbums.Album;
import wily.legacy.client.LegacyOptions;
import wily.legacy.client.LegacyRenderUtil;
import wily.legacy.client.control.ControllerAdjustable;
import wily.legacy.client.LegacySounds;

public class AlbumSelector extends LegacyWidget implements ControllerAdjustable {
    private static final ResourceLocation PACK_HIGHLIGHTED = new ResourceLocation("legacy", "textures/gui/widget/pack_highlighted.png");
    private static final ResourceLocation SCROLL_LEFT = new ResourceLocation("legacy", "textures/gui/widget/scroll_left.png");
    private static final ResourceLocation SCROLL_RIGHT = new ResourceLocation("legacy", "textures/gui/widget/scroll_right.png");
    private final List<Album> albums = LegacyAlbums.getAlbums();
    private int selectedIndex;
    private int scroll;

    public AlbumSelector(String message) {
        super(45, message);
        select(LegacyAlbums.getCurrentId());
    }

    public static int getTooltipWidth() {
        return LegacyOptions.getUIMode().isSD() ? 105 : 161;
    }

    public void select(String id) {
        for (int i = 0; i < albums.size(); i++) {
            if (albums.get(i).id.equals(id)) selectedIndex = i;
        }
    }

    public Album getSelected() {
        return albums.get(selectedIndex);
    }

    private int getMaxPacks() {
        return (width - 40) / 30;
    }

    public void scroll(int direction) {
        scroll = Math.max(0, Math.min(scroll + direction, albums.size() - getMaxPacks()));
    }

    public boolean isMouseOver(int mouseX, int mouseY) {
        return mouseX >= x && mouseY >= y && mouseX < x + width && mouseY < y + height;
    }

    @Override
    public void drawButton(Minecraft minecraft, int mouseX, int mouseY, float delta) {
        if (!visible) return;
        updateHovered(mouseX, mouseY);
        FontRenderer font = minecraft.fontRenderer;
        scroll(0);
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        LegacyRenderUtil.renderPanelRecess(x - 1, y + font.FONT_HEIGHT - 1, width + 2, height + 2 - font.FONT_HEIGHT, false);
        for (int i = 0; i < getMaxPacks() && scroll + i < albums.size(); i++) {
            GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
            albums.get(scroll + i).bindIcon();
            Gui.drawModalRectWithCustomSizedTexture(x + 21 + 30 * i, y + font.FONT_HEIGHT + 4, 0.0f, 0.0f, 28, 28, 28.0f, 28.0f);
            if (scroll + i == selectedIndex) LegacyRenderUtil.blit(PACK_HIGHLIGHTED, x + 20 + 30 * i, y + font.FONT_HEIGHT + 3, 30, 30);
        }
        GlStateManager.pushMatrix();
        if (!hovered) GlStateManager.translate(0.4f, 0.4f, 0.0f);
        font.drawString(displayString, x + 2, y, hovered ? 0xFFFFA0 : LegacyRenderUtil.GRAY_TEXT, hovered);
        GlStateManager.popMatrix();
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        int arrowY = y + font.FONT_HEIGHT + (height - font.FONT_HEIGHT - 11) / 2;
        if (scroll < albums.size() - getMaxPacks()) LegacyRenderUtil.blit(SCROLL_RIGHT, x + width - 12, arrowY, 6, 11);
        if (scroll > 0) LegacyRenderUtil.blit(SCROLL_LEFT, x + 8, arrowY, 6, 11);
    }

    @Override
    public boolean mousePressed(Minecraft minecraft, int mouseX, int mouseY) {
        if (!isMouseOver(mouseX, mouseY)) return false;
        int iconY = y + minecraft.fontRenderer.FONT_HEIGHT + 3;
        for (int i = 0; i < getMaxPacks() && scroll + i < albums.size(); i++) {
            int iconX = x + 20 + 30 * i;
            if (mouseX < iconX || mouseX >= iconX + 30 || mouseY < iconY || mouseY >= iconY + 30) continue;
            selectedIndex = scroll + i;
            return true;
        }
        return false;
    }

    public void renderTooltipBox(FontRenderer font, int boxX, int boxY, int boxWidth, int boxHeight) {
        boolean sd = LegacyOptions.getUIMode().isSD();;
        Album album = getSelected();
        int lineHeight = sd ? 9 : 12;
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        LegacyRenderUtil.renderPointerPanel(boxX, boxY, boxWidth, boxHeight);
        album.bindIcon();
        Gui.drawModalRectWithCustomSizedTexture(boxX + 7, boxY + 5, 0.0f, 0.0f, 32, 32, 32.0f, 32.0f);
        LegacyRenderUtil.enableScissor(boxX + 40, boxY + 4, boxX + boxWidth - 13, boxY + 44);
        List<String> nameLines = font.listFormattedStringToWidth(album.name, boxWidth - 53);
        for (int i = 0; i < nameLines.size(); i++) font.drawStringWithShadow(nameLines.get(i), boxX + (sd ? 40 : 43), boxY + 8 + i * lineHeight, 0xFFFFFF);
        LegacyRenderUtil.disableScissor();
        List<String> lines = font.listFormattedStringToWidth(album.description, boxWidth - 16);
        int backgroundHeight = album.background == null ? 0 : sd ? 52 : 78;
        for (int i = 0; i < lines.size() && i < (boxHeight - 50 - backgroundHeight) / lineHeight; i++) font.drawStringWithShadow(lines.get(i), boxX + (sd ? 5 : 8), boxY + 40 + i * lineHeight, 0xFFFFFF);
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        if (album.background != null) LegacyRenderUtil.blit(album.background, boxX + (sd ? 5 : 8), boxY + boxHeight - backgroundHeight, sd ? 95 : 145, sd ? 47 : 72);
    }

    @Override
    public boolean adjust(int direction) {
        int previous = scroll;
        scroll(direction);
        if (scroll != previous) LegacySounds.play(LegacySounds.SCROLL);
        return true;
    }
}
