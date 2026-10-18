package wily.legacy.client.gui;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.ResourceLocation;
import wily.legacy.client.LegacyOptions;
import wily.legacy.client.LegacyRenderUtil;

public class LegacyTabList {
    private static final ResourceLocation[] HIGH_TABS = {tile("high_tab_left"), tile("high_tab_middle"), tile("high_tab_right")};
    private static final ResourceLocation LOW_TAB = tile("low_tab");
    private static final ResourceLocation[] BIG_HIGH_TABS = {tile("big_high_tab_left"), tile("big_high_tab_middle"), tile("big_high_tab_right")};
    private static final ResourceLocation BIG_LOW_TAB = tile("big_low_tab");
    private final List<String> labels = new ArrayList<>();
    private int selected;
    private int x;
    private int y;
    private int tabWidth;
    private int tabHeight;

    private static ResourceLocation tile(String name) {
        return new ResourceLocation("legacy", "textures/gui/tiles/" + name + ".png");
    }

    public LegacyTabList add(String label) {
        labels.add(label);
        return this;
    }

    public int getSelected() {
        return selected;
    }

    public void setSelected(int selected) {
        this.selected = selected;
    }

    public void init(int x, int y, int width, int height) {
        this.x = x;
        this.y = y;
        this.tabWidth = width / labels.size();
        this.tabHeight = height;
    }

    public void renderUnselected(FontRenderer font) {
        for (int i = 0; i < labels.size(); i++) {
            if (i != selected) renderTab(font, i);
        }
    }

    public void renderSelected(FontRenderer font) {
        renderTab(font, selected);
    }

    private float getOffset(int index) {
        return index == selected ? 0.0f : LegacyOptions.getUIMode().isSD() ? 1.4f : 4.0f;
    }

    private void renderTab(FontRenderer font, int index) {
        boolean sd = LegacyOptions.getUIMode().isSD();;
        boolean high = index == selected;
        int tabX = x + index * tabWidth;
        int type = index == 0 ? 0 : index == labels.size() - 1 ? 2 : 1;
        GlStateManager.pushMatrix();
        GlStateManager.translate(0.0f, getOffset(index), 0.0f);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        if (sd) LegacyRenderUtil.blitNineSlice(high ? BIG_HIGH_TABS[type] : BIG_LOW_TAB, tabX, y, tabWidth, tabHeight, 48, 48, 8, 8, 8, 8, 2.0f);
        else LegacyRenderUtil.blitNineSlice(high ? HIGH_TABS[type] : LOW_TAB, tabX, y, tabWidth, tabHeight, 159, 159, 16, 16, 16, 16, 159.0f / 49.0f);
        if (!high) GlStateManager.translate(0.0f, -1.0f, 0.0f);
        String label = labels.get(index);
        LegacyRenderUtil.renderScrollingString(font, label, tabX + Math.max(6, (tabWidth - font.getStringWidth(label)) / 2), y - 2, tabX + tabWidth - 6, y + tabHeight - 1, LegacyRenderUtil.GRAY_TEXT, false);
        GlStateManager.popMatrix();
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
    }

    public boolean mouseClicked(int mouseX, int mouseY) {
        for (int i = 0; i < labels.size(); i++) {
            int tabX = x + i * tabWidth;
            float tabY = y + getOffset(i);
            if (mouseX < tabX || mouseX >= tabX + tabWidth || mouseY < tabY || mouseY >= tabY + tabHeight) continue;
            if (i != selected) {
                selected = i;
                playClick();
            }
            return true;
        }
        return false;
    }

    public boolean cycle(int direction) {
        if (labels.size() < 2) return false;
        selected = Math.floorMod(selected + direction, labels.size());
        playClick();
        return true;
    }

    private static void playClick() {
        Minecraft.getMinecraft().getSoundHandler().playSound(PositionedSoundRecord.getMasterRecord(SoundEvents.UI_BUTTON_CLICK, 1.0f));
    }
}
