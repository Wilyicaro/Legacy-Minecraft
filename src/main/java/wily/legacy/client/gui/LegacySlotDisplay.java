package wily.legacy.client.gui;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.inventory.Slot;
import net.minecraft.util.ResourceLocation;
import wily.legacy.client.LegacyOptions;
import wily.legacy.client.LegacyRenderUtil;

public final class LegacySlotDisplay {
    private static final ResourceLocation ICON_HOLDER = new ResourceLocation("legacy", "textures/gui/container/icon_holder.png");
    private static final ResourceLocation SIZEABLE_ICON_HOLDER = new ResourceLocation("legacy", "textures/gui/container/sizeable_icon_holder.png");
    private static final Map<Slot, LegacySlotDisplay> DISPLAYS = new WeakHashMap<>();
    public final int size;
    public final float offsetX;
    public final float offsetY;
    public final boolean visible;
    public final ResourceLocation icon;
    public final boolean holder;

    public LegacySlotDisplay(int size, float offsetX, float offsetY, boolean visible, ResourceLocation icon, boolean holder) {
        this.size = size;
        this.offsetX = offsetX;
        this.offsetY = offsetY;
        this.visible = visible;
        this.icon = icon;
        this.holder = holder;
    }

    public LegacySlotDisplay(int size, float offsetX, float offsetY, boolean visible, ResourceLocation icon) {
        this(size, offsetX, offsetY, visible, icon, true);
    }

    public LegacySlotDisplay(int size) {
        this(size, 0.0f, 0.0f, true, null);
    }

    public static void override(Slot slot, int x, int y, LegacySlotDisplay display) {
        slot.xPos = x;
        slot.yPos = y;
        DISPLAYS.put(slot, display);
    }

    public static float[] bounds(Slot slot) {
        LegacySlotDisplay display = DISPLAYS.get(slot);
        if (display == null) return new float[]{slot.xPos - 1, slot.yPos - 1, 18};
        float inset = display.getInset();
        return new float[]{display.getX(slot) - inset, display.getY(slot) - inset, display.size};
    }

    public static LegacySlotDisplay of(Slot slot) {
        return DISPLAYS.get(slot);
    }

    private boolean isSizeable() {
        return size < 18 && LegacyOptions.getUIMode().isHD();
    }

    private float getInset() {
        return isSizeable() ? 1.0f : size / 20.0f;
    }

    public float getX(Slot slot) {
        return slot.xPos + offsetX;
    }

    public float getY(Slot slot) {
        return slot.yPos + offsetY;
    }

    public boolean isMouseOver(Slot slot, int x, int y) {
        float cornerX = getX(slot) - getInset();
        float cornerY = getY(slot) - getInset();
        return x >= cornerX && y >= cornerY && x < cornerX + size && y < cornerY + size;
    }

    public void renderBackground(Slot slot) {
        float inset = getInset();
        GlStateManager.disableLighting();
        GlStateManager.disableDepth();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(770, 771);
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        if (holder) {
            GlStateManager.pushMatrix();
            GlStateManager.translate(getX(slot) - inset, getY(slot) - inset, 0.0f);
            if (isSizeable()) LegacyRenderUtil.blitNineSlice(SIZEABLE_ICON_HOLDER, 0, 0, size, size, 16, 16, 1, 1, 1, 1, 1.0f);
            else LegacyRenderUtil.blit(ICON_HOLDER, 0, 0, size, size);
            GlStateManager.popMatrix();
        }
        if (icon != null && slot.getStack().isEmpty()) {
            float selectable = size - 2 * inset;
            GlStateManager.pushMatrix();
            GlStateManager.translate(getX(slot), getY(slot), 0.0f);
            if (size < 18 || size > 21) GlStateManager.scale(selectable / 16.0f, selectable / 16.0f, 1.0f);
            else GlStateManager.translate((selectable - 16) / 2.0f, (selectable - 16) / 2.0f, 0.0f);
            LegacyRenderUtil.blit(icon, 0, 0, 16, 16);
            GlStateManager.popMatrix();
        }
        GlStateManager.enableLighting();
        GlStateManager.enableDepth();
    }

    public void applyItemTransform(Slot slot) {
        GlStateManager.translate(getX(slot), getY(slot), 0.0f);
        GlStateManager.scale(size / 18.0f, size / 18.0f, 1.0f);
        GlStateManager.translate(-slot.xPos, -slot.yPos, 0.0f);
    }

    public void renderHighlight(Slot slot, int color) {
        float selectable = size - 2 * getInset();
        GlStateManager.pushMatrix();
        GlStateManager.translate(getX(slot), getY(slot), 0.0f);
        GlStateManager.scale(selectable / 16.0f, selectable / 16.0f, 1.0f);
        Gui.drawRect(0, 0, 16, 16, color);
        GlStateManager.popMatrix();
    }
}
