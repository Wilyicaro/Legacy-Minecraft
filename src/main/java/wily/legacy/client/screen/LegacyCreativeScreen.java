package wily.legacy.client.screen;

import wily.legacy.client.LegacyTips;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import wily.legacy.client.Legacy4JClient;
import wily.legacy.client.LegacyCreativeTabs;
import wily.legacy.client.LegacyOptions;
import wily.legacy.client.LegacyRenderUtil;
import wily.legacy.client.control.ControlTooltips;
import wily.legacy.client.control.ControllerBinding;
import wily.legacy.client.control.ControllerScreen;

public class LegacyCreativeScreen extends GuiScreen implements ControlTooltips.Provider, LegacyTips.HoveredItem, LegacyTips.Slidable, ControllerScreen {
    private static final ResourceLocation SCROLL_UP = new ResourceLocation("legacy", "textures/gui/widget/scroll_up.png");
    private static final ResourceLocation SCROLL_DOWN = new ResourceLocation("legacy", "textures/gui/widget/scroll_down.png");
    private static final ResourceLocation SCROLLER_TRACK = new ResourceLocation("legacy", "textures/gui/tiles/square_recessed_panel.png");
    private static final Layout HD = new Layout("creative_panel_8", 643, 490, 322, 212, 33, 42, 2, 39, 35, 1.0f, 3.0f, "tab_creative8", 83, 78, 24, -0.5f, 1.0f, 14, 27, 20, 29, 34, 176, 296, 27, 13, 135);
    private static final Layout SD = new Layout("creative_panel_8_small", 418, 294, 209, 123, 24, 27, 1, 28, 24, -1.0f, 1.5f, "tab_creative8_small", 54, 56, 16, 0.5f, 0.0f, 6, 16, 16, 15, 24, 100, 185, 14, 12, 80);
    private static int selectedTab;
    private static int[] pages = new int[0];
    private final ItemStack[] grid = new ItemStack[50];
    private final List<LegacyCreativeTabs.Tab> tabs = Legacy4JClient.creativeTabs.tabs;
    private Layout layout;
    private int panelX;
    private int panelY;
    private boolean draggingScroller;

    @Override
    public void initGui() {
        if (pages.length != tabs.size()) pages = new int[tabs.size()];
        if (selectedTab >= tabs.size()) selectedTab = 0;
        mc.player.openContainer = mc.player.inventoryContainer;
        layout = LegacyOptions.getUIMode().isSD() ? SD : HD;
        panelX = (width - layout.panelWidth) / 2;
        panelY = layout == SD ? (height - layout.panelHeight + 21) / 2 : Math.max(33, (height - 179) / 2);
        fillGrid();
    }

    private int maxPage() {
        return tabs.isEmpty() ? 0 : Math.max(0, (tabs.get(selectedTab).items.size() - 1) / grid.length);
    }

    private void fillGrid() {
        List<ItemStack> items = tabs.isEmpty() ? Collections.<ItemStack>emptyList() : tabs.get(selectedTab).items;
        for (int i = 0; i < grid.length; i++) {
            int index = (tabs.isEmpty() ? 0 : pages[selectedTab]) * grid.length + i;
            grid[i] = index < items.size() ? items.get(index) : ItemStack.EMPTY;
        }
    }

    private void setPage(int page) {
        if (tabs.isEmpty()) return;
        pages[selectedTab] = Math.max(0, Math.min(maxPage(), page));
        fillGrid();
    }

    private int slotX(int slot) {
        return slot < 50 ? panelX + layout.gridX + slot % 10 * layout.slotSize : panelX + layout.hotbarX + (slot - 50) * layout.slotSize;
    }

    private int slotY(int slot) {
        return slot < 50 ? panelY + layout.gridY + slot / 10 * layout.slotSize : panelY + layout.hotbarY;
    }

    private int slotAt(int mouseX, int mouseY) {
        for (int slot = 0; slot < 59; slot++) {
            if (mouseX >= slotX(slot) && mouseY >= slotY(slot) && mouseX < slotX(slot) + layout.slotSize && mouseY < slotY(slot) + layout.slotSize) return slot;
        }
        return -1;
    }

    private int tabAt(int mouseX, int mouseY) {
        int tabY = panelY - layout.tabY;
        if (mouseY < tabY || mouseY >= tabY + layout.tabHeight) return -1;
        for (int tab = 0; tab < tabs.size(); tab++) {
            int tabX = panelX + tab * (layout.tabWidth - layout.tabOverlap);
            if (mouseX >= tabX && mouseX < tabX + layout.tabWidth) return tab;
        }
        return -1;
    }

    private boolean overScroller(int mouseX, int mouseY) {
        return mouseX >= panelX + layout.scrollerX && mouseX < panelX + layout.scrollerX + layout.scrollerWidth && mouseY >= panelY + layout.scrollerY && mouseY < panelY + layout.scrollerY + layout.scrollerHeight;
    }

    private void dragScroller(int mouseY) {
        setPage(Math.round(maxPage() * (mouseY - (panelY + layout.scrollerY)) / (float) layout.scrollerHeight));
    }

    private ItemStack getStack(int slot) {
        return slot < 50 ? grid[slot] : mc.player.inventory.getStackInSlot(slot - 50);
    }

    private void setHotbar(int index, ItemStack stack) {
        mc.player.inventory.setInventorySlotContents(index, stack);
        mc.playerController.sendSlotPacket(stack, 36 + index);
    }

    private static ItemStack withSize(ItemStack stack, int size) {
        ItemStack copy = stack.copy();
        copy.setCount(size);
        return copy;
    }

    private static boolean sameItem(ItemStack first, ItemStack second) {
        return ItemStack.areItemsEqual(first, second) && ItemStack.areItemStackTagsEqual(first, second);
    }

    private boolean addToHotbar(ItemStack stack) {
        InventoryPlayer inventory = mc.player.inventory;
        for (int i = 0; i < 9 && !stack.isEmpty(); i++) {
            ItemStack existing = inventory.getStackInSlot(i);
            if (existing.isEmpty() || !sameItem(existing, stack) || existing.getCount() >= existing.getMaxStackSize()) continue;
            int moved = Math.min(stack.getCount(), existing.getMaxStackSize() - existing.getCount());
            stack.shrink(moved);
            setHotbar(i, withSize(existing, existing.getCount() + moved));
        }
        for (int i = 0; i < 9 && !stack.isEmpty(); i++) {
            if (!inventory.getStackInSlot(i).isEmpty()) continue;
            setHotbar(i, stack.copy());
            stack.setCount(0);
        }
        return stack.isEmpty();
    }

    private void clickGrid(ItemStack clicked, int button) {
        InventoryPlayer inventory = mc.player.inventory;
        ItemStack cursor = inventory.getItemStack();
        if (button == 2) {
            if (cursor.isEmpty() && !clicked.isEmpty()) inventory.setItemStack(withSize(clicked, clicked.getMaxStackSize()));
        } else if (!cursor.isEmpty() && !clicked.isEmpty() && sameItem(cursor, clicked)) {
            if (button != 0) cursor.shrink(1);
            else if (isShiftKeyDown()) cursor.setCount(cursor.getMaxStackSize());
            else if (cursor.getCount() < cursor.getMaxStackSize()) cursor.grow(1);
        } else if (clicked.isEmpty() || !cursor.isEmpty()) {
            if (button == 0) inventory.setItemStack(ItemStack.EMPTY);
            else if (!cursor.isEmpty()) cursor.shrink(1);
        } else {
            ItemStack stack = withSize(clicked, isShiftKeyDown() ? clicked.getMaxStackSize() : 1);
            if (!addToHotbar(stack)) inventory.setItemStack(stack);
        }
    }

    private void clickHotbar(int index, int button) {
        InventoryPlayer inventory = mc.player.inventory;
        ItemStack cursor = inventory.getItemStack();
        ItemStack existing = inventory.getStackInSlot(index);
        if (button == 2) {
            if (cursor.isEmpty() && !existing.isEmpty()) inventory.setItemStack(withSize(existing, existing.getMaxStackSize()));
        } else if (cursor.isEmpty()) {
            if (existing.isEmpty()) return;
            int taken = button == 0 ? existing.getCount() : (existing.getCount() + 1) / 2;
            inventory.setItemStack(withSize(existing, taken));
            setHotbar(index, taken == existing.getCount() ? ItemStack.EMPTY : withSize(existing, existing.getCount() - taken));
        } else if (existing.isEmpty() || sameItem(existing, cursor)) {
            int space = existing.isEmpty() ? cursor.getMaxStackSize() : existing.getMaxStackSize() - existing.getCount();
            int moved = Math.min(space, button == 0 ? cursor.getCount() : 1);
            if (moved <= 0) return;
            setHotbar(index, withSize(cursor, existing.getCount() + moved));
            cursor.shrink(moved);
        } else {
            inventory.setItemStack(existing.copy());
            setHotbar(index, cursor);
        }
    }

    private void dropCursor(int button) {
        InventoryPlayer inventory = mc.player.inventory;
        ItemStack cursor = inventory.getItemStack();
        if (cursor.isEmpty()) return;
        ItemStack dropped = button == 0 ? cursor : cursor.splitStack(1);
        if (button == 0) inventory.setItemStack(ItemStack.EMPTY);
        mc.player.dropItem(dropped, true);
        mc.playerController.sendPacketDropItem(dropped);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) {
        int tab = tabAt(mouseX, mouseY);
        int slot = slotAt(mouseX, mouseY);
        if (tab >= 0) {
            selectedTab = tab;
            fillGrid();
        } else if (overScroller(mouseX, mouseY)) {
            draggingScroller = true;
            dragScroller(mouseY);
        } else if (slot >= 50) {
            clickHotbar(slot - 50, button);
        } else if (slot >= 0) {
            clickGrid(grid[slot], button);
        } else if (mouseX < panelX || mouseY < panelY || mouseX >= panelX + layout.panelWidth || mouseY >= panelY + layout.panelHeight) {
            dropCursor(button);
        }
    }

    @Override
    protected void mouseClickMove(int mouseX, int mouseY, int button, long duration) {
        if (draggingScroller) dragScroller(mouseY);
    }

    @Override
    protected void mouseReleased(int mouseX, int mouseY, int button) {
        draggingScroller = false;
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0 && !tabs.isEmpty()) setPage(pages[selectedTab] + (wheel < 0 ? 1 : -1));
    }

    @Override
    public int getMenuLeft() {
        return panelX;
    }

    @Override
    public ItemStack getHoveredItem() {
        int slot = slotAt(LegacyTips.getMouseX(this), LegacyTips.getMouseY(this));
        return slot < 0 ? ItemStack.EMPTY : getStack(slot);
    }

    @Override
    public void addControlTooltips(List<ControlTooltips.Entry> tooltips) {
        int mouseX = LegacyTips.getMouseX(this);
        int mouseY = LegacyTips.getMouseY(this);
        int slot = slotAt(mouseX, mouseY);
        ItemStack carried = mc.player.inventory.getItemStack();
        String main = null;
        String off = null;
        String quick = null;
        if (slot >= 50) {
            Slot hotbar = mc.player.inventoryContainer.getSlot(36 + slot - 50);
            main = ControlTooltips.mainAction(hotbar, carried);
            off = ControlTooltips.offAction(hotbar, carried);
        } else if (slot >= 0) {
            if (carried.isEmpty()) {
                if (!grid[slot].isEmpty()) {
                    main = "legacy.action.take";
                    quick = "legacy.action.quick_move";
                }
            } else {
                main = sameItem(carried, grid[slot]) ? "legacy.action.take" : carried.getCount() > 1 ? "legacy.action.place_all" : "legacy.action.place";
                off = carried.getCount() > 1 ? "legacy.action.place_one" : "legacy.action.place";
            }
        } else if (!carried.isEmpty() && tabAt(mouseX, mouseY) < 0 && !overScroller(mouseX, mouseY) && (mouseX < panelX || mouseY < panelY || mouseX >= panelX + layout.panelWidth || mouseY >= panelY + layout.panelHeight)) {
            main = carried.getCount() > 1 ? "legacy.action.drop_all" : "legacy.action.drop";
            off = carried.getCount() > 1 ? "legacy.action.drop_one" : "legacy.action.drop";
        }
        ControlTooltips.add(tooltips, ControlTooltips.LEFT_MOUSE, main);
        tooltips.add(ControlTooltips.of(Keyboard.KEY_ESCAPE, "legacy.action.exit"));
        ControlTooltips.add(tooltips, ControlTooltips.RIGHT_MOUSE, off);
        if (quick != null) tooltips.add(ControlTooltips.of(ControlTooltips.LEFT_MOUSE, Keyboard.KEY_LSHIFT, quick).pad(ControllerBinding.UP_BUTTON));
        if (slot >= 0 && LegacyTips.hasTip(getStack(slot))) tooltips.add(ControlTooltips.of(Keyboard.KEY_W, "legacy.action.whats_this"));
        if (maxPage() > 0) tooltips.add(ControlTooltips.of(ControlTooltips.MOUSE_SCROLL, "legacy.action.page"));
        for (int i = 0; i < 9; i++) {
            if (mc.player.inventory.getStackInSlot(i).isEmpty()) continue;
            tooltips.add(ControlTooltips.of(Keyboard.KEY_X, "legacy.action.clear_quick_select"));
            break;
        }
    }

    @Override
    protected void keyTyped(char character, int keyCode) {
        if (keyCode == Keyboard.KEY_ESCAPE || keyCode == mc.gameSettings.keyBindInventory.getKeyCode() || keyCode != 0 && keyCode == Legacy4JClient.keyCrafting.getKeyCode()) {
            mc.displayGuiScreen(null);
        } else if ((keyCode == Keyboard.KEY_TAB || keyCode == Keyboard.KEY_LBRACKET || keyCode == Keyboard.KEY_RBRACKET) && !tabs.isEmpty()) {
            selectedTab = (selectedTab + (keyCode == Keyboard.KEY_LBRACKET || keyCode == Keyboard.KEY_TAB && isShiftKeyDown() ? tabs.size() - 1 : 1)) % tabs.size();
            fillGrid();
        } else if (keyCode == Keyboard.KEY_X) {
            for (int i = 0; i < 9; i++) setHotbar(i, ItemStack.EMPTY);
        } else {
            int slot = slotAt(LegacyTips.getMouseX(this), LegacyTips.getMouseY(this));
            for (int i = 0; i < 9 && slot >= 0; i++) {
                if (keyCode != mc.gameSettings.keyBindsHotbar[i].getKeyCode()) continue;
                ItemStack stack = getStack(slot);
                if (slot < 50) {
                    if (!stack.isEmpty()) setHotbar(i, withSize(stack, stack.getMaxStackSize()));
                } else if (slot - 50 != i) {
                    ItemStack other = mc.player.inventory.getStackInSlot(i);
                    setHotbar(i, stack);
                    setHotbar(slot - 50, other);
                }
            }
        }
    }

    @Override
    public void updateScreen() {
        if (!mc.playerController.isInCreativeMode()) mc.displayGuiScreen(null);
    }

    @Override
    public void onGuiClosed() {
        if (mc.player != null) mc.player.inventory.setItemStack(ItemStack.EMPTY);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    private void blitScaled(ResourceLocation texture, float x, float y, int textureWidth, int textureHeight, float scale) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 0.0f);
        GlStateManager.scale(scale, scale, 1.0f);
        LegacyRenderUtil.blit(texture, 0, 0, textureWidth, textureHeight);
        GlStateManager.popMatrix();
    }

    private void renderTab(int tab, boolean selected) {
        int tabX = panelX + (tab % 8) * (layout.tabWidth - layout.tabOverlap);
        int tabY = panelY - layout.tabY;
        int index = Math.floorDiv(selectedTab, 8);
        float offset = selected ? layout.selectedOffset : layout.unselectedOffset;
        if (selected) {
            String side = tab == 0 ? "_l" : tab == tabs.size() - 1 ? "_r" : "_m";
            blitScaled(new ResourceLocation("legacy", "textures/gui/creative/" + layout.tabSprite + side + ".png"), tabX, tabY + offset, layout.tabSpriteWidth, layout.tabSpriteHeight, 0.5f);
        }
        if(!(tab > tabs.size()) && (tab > ((index * 8) - 1)) && (tab < ((index + 1) * 8)))
        {
            LegacyCreativeTabs.Tab entry = tabs.get(tab);
            float iconX = tabX + layout.tabWidth / 2 - layout.iconSize / 2 + layout.iconOffsetX;
            float iconY = tabY + layout.tabHeight / 2 - layout.iconSize / 2 + layout.iconOffsetY + offset;
            if(entry.itemIcon == null) // No item is being used for an icon, use png
            {
                GlStateManager.pushMatrix();
                GlStateManager.translate(iconX, iconY, 0.0f);
                LegacyRenderUtil.blit(layout == SD ? entry.smallIcon : entry.icon, 0, 0, layout.iconSize, layout.iconSize);
                GlStateManager.popMatrix();
            }
            else // Item is used for icon
            {   
                float scale = layout.slotSize / 18.0f;
                ItemStack stack = entry.itemIcon;
                GlStateManager.pushMatrix();
                GlStateManager.translate(iconX, iconY, 0.0f);
                GlStateManager.scale(scale, scale, 1.0f);
                GlStateManager.disableLighting();
                GlStateManager.disableDepth();
                if (!stack.isEmpty()) renderStack(stack, 1, 1, true);
                GlStateManager.popMatrix();
            }
        }
    }

    private void renderSlot(int slot, boolean hovered) {
        float scale = layout.slotSize / 18.0f;
        ItemStack stack = getStack(slot);
        GlStateManager.pushMatrix();
        GlStateManager.translate(slotX(slot), slotY(slot), 0.0f);
        GlStateManager.scale(scale, scale, 1.0f);
        GlStateManager.disableLighting();
        GlStateManager.disableDepth();
        Gui.drawRect(0, 0, 18, 18, 0xFF8B8B8B);
        Gui.drawRect(0, 0, 17, 1, 0xFF373737);
        Gui.drawRect(0, 0, 1, 17, 0xFF373737);
        Gui.drawRect(1, 17, 18, 18, 0xFFFFFFFF);
        Gui.drawRect(17, 1, 18, 18, 0xFFFFFFFF);
        if (!stack.isEmpty()) renderStack(stack, 1, 1, true);
        if (hovered) {
            GlStateManager.disableLighting();
            GlStateManager.disableDepth();
            Gui.drawRect(1, 1, 17, 17, 0x80FFFFFF);
        }
        GlStateManager.popMatrix();
    }

    private void renderStack(ItemStack stack, int x, int y, boolean padded) {
        RenderHelper.enableGUIStandardItemLighting();
        GlStateManager.enableRescaleNormal();
        GlStateManager.enableDepth();
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240.0f, 240.0f);
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        if (padded) LegacyRenderUtil.renderSlotItem(itemRender, mc.player, stack, x, y);
        else itemRender.renderItemAndEffectIntoGUI(mc.player, stack, x, y);
        itemRender.renderItemOverlayIntoGUI(fontRenderer, stack, x, y, null);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.disableRescaleNormal();
        GlStateManager.disableLighting();
        GlStateManager.disableDepth();
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float delta) {
        GlStateManager.disableLighting();
        GlStateManager.disableDepth();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(770, 771);
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        blitScaled(new ResourceLocation("legacy", "textures/gui/creative/" + layout.panelSprite + ".png"), panelX, panelY - layout.panelTop + (layout == SD ? 0.0f : 0.5f), layout.panelSpriteWidth, layout.panelSpriteHeight, 0.5f);
        for (int tab = 0; tab < tabs.size(); tab++) {
            if (tab != selectedTab) renderTab(tab, false);
        }
        if (!tabs.isEmpty()) {
            renderTab(selectedTab, true);
            String title = I18n.format(tabs.get(selectedTab).name);
            fontRenderer.drawString(title, panelX + (layout.panelWidth - fontRenderer.getStringWidth(title)) / 2, panelY + layout.titleY, 0x323232);
        }
        int hovered = slotAt(mouseX, mouseY);
        for (int slot = 0; slot < 59; slot++) renderSlot(slot, slot == hovered);
        renderScroller();
        ItemStack cursor = mc.player.inventory.getItemStack();
        if (!cursor.isEmpty()) {
            float scale = layout.slotSize / 18.0f;
            GlStateManager.pushMatrix();
            GlStateManager.translate(mouseX - 8 * scale, mouseY - 8 * scale, 0.0f);
            GlStateManager.scale(scale, scale, 1.0f);
            itemRender.zLevel = 200.0f;
            renderStack(cursor, 0, 0, false);
            itemRender.zLevel = 0.0f;
            GlStateManager.popMatrix();
        } else if (hovered >= 0 && !getStack(hovered).isEmpty()) {
            renderToolTip(getStack(hovered), mouseX, mouseY);
        }
    }

    private void renderScroller() {
        int x = panelX + layout.scrollerX;
        int y = panelY + layout.scrollerY;
        int max = maxPage();
        int page = tabs.isEmpty() ? 0 : pages[selectedTab];
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(770, 771);
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        if (max > 0) {
            int arrowX = x + (layout.scrollerWidth - 13) / 2;
            if (page != max) LegacyRenderUtil.blit(SCROLL_DOWN, arrowX, y + layout.scrollerHeight + 4, 13, 7);
            if (page > 0) LegacyRenderUtil.blit(SCROLL_UP, arrowX, y - 11, 13, 7);
        } else {
            GlStateManager.color(1.0f, 1.0f, 1.0f, 0.5f);
        }
        LegacyRenderUtil.blitNineSlice(SCROLLER_TRACK, x, y, layout.scrollerWidth, layout.scrollerHeight, 66, 66, 8, 8, 8, 8, 2.75f);
        int thumbY = y - 1 + (max > 0 ? Math.round(page * (layout.scrollerHeight - 13.5f) / max) : 0);
        LegacyRenderUtil.blitNineSlice(LegacyRenderUtil.PANEL, x - 2, thumbY, 16, 16, 48, 48, 8, 8, 8, 8, 2);
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
    }

    private static final class Layout {
        final String panelSprite;
        final int panelSpriteWidth;
        final int panelSpriteHeight;
        final int panelWidth;
        final int panelHeight;
        final int panelTop;
        final int tabWidth;
        final int tabOverlap;
        final int tabHeight;
        final int tabY;
        final float selectedOffset;
        final float unselectedOffset;
        final String tabSprite;
        final int tabSpriteWidth;
        final int tabSpriteHeight;
        final int iconSize;
        final float iconOffsetX;
        final float iconOffsetY;
        final int titleY;
        final int slotSize;
        final int gridX;
        final int gridY;
        final int hotbarX;
        final int hotbarY;
        final int scrollerX;
        final int scrollerY;
        final int scrollerWidth;
        final int scrollerHeight;

        Layout(String panelSprite, int panelSpriteWidth, int panelSpriteHeight, int panelWidth, int panelHeight, int panelTop, int tabWidth, int tabOverlap, int tabHeight, int tabY, float selectedOffset, float unselectedOffset, String tabSprite, int tabSpriteWidth, int tabSpriteHeight, int iconSize, float iconOffsetX, float iconOffsetY, int titleY, int slotSize, int gridX, int gridY, int hotbarX, int hotbarY, int scrollerX, int scrollerY, int scrollerWidth, int scrollerHeight) {
            this.panelSprite = panelSprite;
            this.panelSpriteWidth = panelSpriteWidth;
            this.panelSpriteHeight = panelSpriteHeight;
            this.panelWidth = panelWidth;
            this.panelHeight = panelHeight;
            this.panelTop = panelTop;
            this.tabWidth = tabWidth;
            this.tabOverlap = tabOverlap;
            this.tabHeight = tabHeight;
            this.tabY = tabY;
            this.selectedOffset = selectedOffset;
            this.unselectedOffset = unselectedOffset;
            this.tabSprite = tabSprite;
            this.tabSpriteWidth = tabSpriteWidth;
            this.tabSpriteHeight = tabSpriteHeight;
            this.iconSize = iconSize;
            this.iconOffsetX = iconOffsetX;
            this.iconOffsetY = iconOffsetY;
            this.titleY = titleY;
            this.slotSize = slotSize;
            this.gridX = gridX;
            this.gridY = gridY;
            this.hotbarX = hotbarX;
            this.hotbarY = hotbarY;
            this.scrollerX = scrollerX;
            this.scrollerY = scrollerY;
            this.scrollerWidth = scrollerWidth;
            this.scrollerHeight = scrollerHeight;
        }
    }

    @Override
    public List<int[]> pointerTargets() {
        List<int[]> targets = new ArrayList<>();
        for (int slot = 0; slot < 59; slot++) targets.add(new int[]{slotX(slot), slotY(slot), layout.slotSize, layout.slotSize});
        return targets;
    }

    @Override
    public boolean scrollList(int direction) {
        if (tabs.isEmpty()) return false;
        int page = pages[selectedTab];
        setPage(page + direction);
        return pages[selectedTab] != page;
    }
}
