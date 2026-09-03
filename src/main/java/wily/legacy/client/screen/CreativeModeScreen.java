package wily.legacy.client.screen;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeInventoryListener;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
//? if <1.21.2 {
/*import net.minecraft.client.gui.screens.inventory.EffectRenderingInventoryScreen;
 *///?}
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
//? if >=1.20.5 {
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.component.DataComponents;
//?} else {
/*import net.minecraft.client.searchtree.SearchRegistry;
 *///?}
import net.minecraft.client.player.inventory.Hotbar;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Prediction;
import net.minecraft.util.Unit;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec2;
import org.jetbrains.annotations.Nullable;
import wily.factoryapi.FactoryAPIClient;
import wily.factoryapi.base.Stocker;
import wily.factoryapi.base.client.FactoryGuiGraphics;
import wily.factoryapi.base.client.UIAccessor;
import wily.factoryapi.util.FactoryItemUtil;
import wily.factoryapi.util.PagedList;
import wily.legacy.Legacy4JClient;
import wily.legacy.client.*;
import wily.legacy.client.control.ControlType;
import wily.legacy.client.control.tooltip.ControlTooltipList;
import wily.legacy.mixin.base.client.AbstractContainerScreenAccessor;
import wily.legacy.util.*;
import wily.legacy.client.control.BindingState;
import wily.legacy.client.control.Controller;
import wily.legacy.client.control.ControllerBinding;
import wily.legacy.inventory.LegacySlotDisplay;
import wily.legacy.util.client.LegacyFontUtil;
import wily.legacy.util.client.LegacyRenderUtil;

import java.util.*;
import java.util.function.Supplier;

import static wily.legacy.client.control.tooltip.ControlTooltip.*;

public class CreativeModeScreen extends AbstractContainerScreen<CreativeModeScreen.CreativeModeMenu> implements TabList.Access, Controller.Listener, Listener {
    public static final Container creativeModeGrid = new SimpleContainer(50);
    public static final LegacyTabButton.StateOffset TAB_OFFSET = new LegacyTabButton.StateOffset(Vec2.ZERO, new Vec2(0, 1.4f), Vec2.ZERO);
    public static final LegacySlotDisplay DEFAULT_SLOT_DISPLAY = new LegacySlotDisplay() {
        @Override
        public int getWidth() {
            return 27;
        }
    };
    public final List<Stocker.Sizeable> tabsScrolledList = new ArrayList<>();
    protected final Panel panel;
    protected final List<List<ItemStack>> displayListing = new ArrayList<>();
    protected final Stocker.Sizeable arrangement = new Stocker.Sizeable(0, 2);
    protected final EditBox searchBox = new EditBox(Minecraft.getInstance().font, 0, 0, 200, 20, LegacyComponents.SEARCH_ITEMS);
    protected final UIAccessor accessor = UIAccessor.of(this);
    protected Stocker.Sizeable page = new Stocker.Sizeable(0);
    protected final TabList tabList = new TabList(UIAccessor.of(this), new PagedList<>(page, this::getMaxTabCount));
    protected final LegacyScroller scroller = LegacyScroller.create(135, () -> tabsScrolledList.get(page.get() * getMaxTabCount() + tabList.getIndex()));
    protected boolean hasClickedOutside;
    boolean canRemoveSearch = false;
    private CreativeInventoryListener listener;

    public CreativeModeScreen(Player player) {
        super(new CreativeModeMenu(player), player.getInventory(), Component.empty(), 321, 212);
        searchBox.setResponder(s -> {
            fillCreativeGrid();
            tabsScrolledList.get(page.get() * getMaxTabCount() + tabList.getIndex()).set(0);
        });
        searchBox.setMaxLength(50);
        LegacyCreativeTabListing.rebuildVanillaCreativeTabsItems(Minecraft.getInstance());
        for (LegacyCreativeTabListing tab : Legacy4JClient.legacyCreativeListingManager.map().values()) {
            if (!tab.isValid()) continue;
            displayListing.add(tab.displayItems().stream().map(Supplier::get).filter(i -> !i.isEmpty() && i.isItemEnabled(Minecraft.getInstance().getConnection().enabledFeatures())).toList());
            tabList.add(LegacyTabButton.Type.LEFT, tab.icon(), tab.nameOrEmpty(), b -> pressCommonTab());
        }
        BuiltInRegistries.CREATIVE_MODE_TAB.stream().filter(CreativeModeScreen::canDisplayVanillaCreativeTab).forEach(c -> {
            List<ItemStack> displayItems;
            if (c.getType() == CreativeModeTab.Type.HOTBAR) {
                displayItems = new ArrayList<>();
                for (int i = 0; i < 9; i++) {
                    Hotbar hotbar = Minecraft.getInstance().getHotbarManager().get(i);
                    if (hotbar.isEmpty()) {
                        for (int j = 0; j < 10; j++) {
                            if (j == i) {
                                ItemStack itemStack = new ItemStack(Items.PAPER);
                                Component component = Minecraft.getInstance().options.keyHotbarSlots[i].getTranslatedKeyMessage();
                                Component component2 = Minecraft.getInstance().options.keySaveHotbarActivator.getTranslatedKeyMessage();
                                itemStack.set(DataComponents.CREATIVE_SLOT_LOCK, Unit.INSTANCE);
                                itemStack.set(DataComponents.ITEM_NAME, Component.translatable("inventory.hotbarInfo", component2, component));
                                displayItems.add(itemStack);
                            } else {
                                displayItems.add(ItemStack.EMPTY);
                            }
                        }
                    } else {
                        displayItems.addAll(hotbar.load(Minecraft.getInstance().level.registryAccess()));
                        displayItems.add(ItemStack.EMPTY);
                    }
                }
            } else displayItems = List.copyOf(c.getDisplayItems());
            displayListing.add(displayItems);
            tabList.add(LegacyTabButton.Type.LEFT, LegacyTabButton.iconOf(c.getIconItem()), c.getDisplayName(), b -> pressCommonTab());
        });
        LegacyCreativeTabListing searchTab = Legacy4JClient.legacyCreativeListingManager.map().get(LegacyCreativeTabListing.SEARCH);
        if (LegacyOptions.searchCreativeTab.get() && searchTab != null) {
            displayListing.add(List.copyOf(CreativeModeTabs.searchTab().getDisplayItems()));
            tabList.add(LegacyTabButton.Type.LEFT, searchTab.icon(), searchTab.nameOrEmpty(), b -> {
                canRemoveSearch = arrangement.get() != 2 && !canRemoveSearch;
                arrangement.set(2);
                repositionElements();
            });
        }
        player.containerMenu = this.menu;
        panel = Panel.createPanel(this, p -> p.appearance(LegacySprites.CREATIVE_PANEL, 321, 212), p -> p.pos(p.centeredLeftPos(this), Math.max(33, (height - 179) / 2)));
        displayListing.forEach(t -> tabsScrolledList.add(new Stocker.Sizeable(0)));
    }

    public static AbstractContainerScreen<?> getActualCreativeScreenInstance(Minecraft minecraft) {
        return LegacyOptions.legacyCreativeTab.get() ? new CreativeModeScreen(minecraft.player) : new CreativeModeInventoryScreen(minecraft.player, minecraft.player.connection.enabledFeatures(), minecraft.options.operatorItemsTab().get());
    }

    public static boolean canDisplayVanillaCreativeTab(CreativeModeTab c) {
        Identifier location = BuiltInRegistries.CREATIVE_MODE_TAB.getKey(c);
        return c.shouldDisplay() && (c.getType() == CreativeModeTab.Type.CATEGORY || c.getType() == CreativeModeTab.Type.HOTBAR) && location != null && (LegacyOptions.vanillaTabs.get() || !location.getNamespace().equals("minecraft") || location.equals(CreativeModeTabs.OP_BLOCKS.identifier()));
    }

    public static List<ItemStack> getItemsSearchResult(Minecraft minecraft, String value) {
        return (value.startsWith("#") ? minecraft.getConnection().searchTrees().creativeTagSearch().search(value.substring(1).toLowerCase(Locale.ROOT)) : minecraft.getConnection().searchTrees().creativeNameSearch().search(value.toLowerCase(Locale.ROOT)));
    }

    public void pressCommonTab() {
        if (canRemoveSearch) {
            canRemoveSearch = false;
            arrangement.set(0);
            repositionElements();
        } else fillCreativeGrid();
    }

    @Override
    public void addControlTooltips(ControlTooltipList list) {
        Listener.super.addControlTooltips(list);
        list.
                replace(2, i -> i, a -> canClearQuickSelect() && !ControlType.getActiveType().isKbm() ? LegacyComponents.CLEAR_QUICK_SELECT : a).
                replace(3, i -> i, a -> hoveredSlot != null && hoveredSlot.hasItem() && hoveredSlot.container != creativeModeGrid ? LegacyComponents.CLEAR : a).
                add(() -> page.max > 0 ? CONTROL_PAGE.get() : null, () -> LegacyComponents.PAGE).
                add(() -> canClearQuickSelect() && ControlType.getActiveType().isKbm() ? getKeyIcon(InputConstants.KEY_X) : null, () -> LegacyComponents.CLEAR_QUICK_SELECT);
    }

    public boolean canClearQuickSelect() {
        return ControlType.getActiveType().isKbm() || hoveredSlot == null || hoveredSlot.container == minecraft.player.getInventory() && hoveredSlot.getItem().getCount() <= 1;
    }

    public void removed() {
        super.removed();
        if (this.minecraft.player != null) {
            this.minecraft.player.inventoryMenu.removeSlotListener(this.listener);
        }
    }

    @Override
    protected void init() {
        super.init();
        if (!Legacy4JClient.playerHasInfiniteMaterials()) {
            FactoryAPIClient.setScreen(new InventoryScreen(minecraft.player));
            return;
        }
        for (int i = 0; i < creativeModeGrid.getContainerSize(); i++) {
            LegacySlotDisplay.override(menu.getSlot(i), 20 + (i % 10) * 27, 29 + i / 10 * 27, DEFAULT_SLOT_DISPLAY);
        }
        for (int i = 0; i < 9; i++) {
            LegacySlotDisplay.override(menu.getSlot(creativeModeGrid.getContainerSize() + i), 34 + i * 27, 176, DEFAULT_SLOT_DISPLAY);
        }
        panel.init();
        int panelTop = accessor.getInteger("panel.top", 0);
        float panelScale = accessor.getFloat("panel.scale", 1);
        int panelRenderWidth = accessor.getInteger("panel.renderWidth", panel.width);
        int panelRenderHeight = accessor.getInteger("panel.renderHeight", panel.height + panelTop);
        if (panelTop == 0 && panelScale == 1) addRenderableOnly(panel);
        else addRenderableOnly((graphics, i, j, f) -> {
            graphics.pose().pushMatrix();
            graphics.pose().translate(panel.x + accessor.getFloat("panel.offset.x", 0), panel.y - panelTop + accessor.getFloat("panel.offset.y", 0));
            graphics.pose().scale(panelScale, panelScale);
            FactoryGuiGraphics.of(graphics).blitSprite(panel.panelSprite, 0, 0, panelRenderWidth, panelRenderHeight);
            graphics.pose().popMatrix();
        });
        addRenderableWidget(tabList);
        addRenderableOnly(this::renderSelectedIconUnderlay);
        addRenderableOnly(tabList::renderSelected);
        ((AbstractContainerScreenAccessor)this).legacy$setImageWidth(panel.width);
        ((AbstractContainerScreenAccessor)this).legacy$setImageHeight(panel.height);
        leftPos = panel.x;
        topPos = panel.y;
        addRenderableOnly(scroller);
        scroller.setPosition(accessor.getInteger("scroller.x", panel.x + 296), accessor.getInteger("scroller.y", panel.y + 27));
        scroller.height = accessor.getInteger("scroller.height", 135);
        scroller.width = accessor.getInteger("scroller.width", 13);
        scroller.trackSprite = accessor.getResourceLocation("scroller.trackSprite", scroller.trackSprite);
        scroller.thumbSprite = accessor.getResourceLocation("scroller.thumbSprite", scroller.thumbSprite);
        scroller.offset(new Vec2(LegacyRenderUtil.hasHorizontalArtifacts() ? 0.0f : 0.5f, 0.4f));
        boolean sd = LegacyOptions.getUIMode().isSD();
        if (arrangement.get() == 2) {
            searchBox.setWidth(sd ? 70 : 200);
            searchBox.setHeight(sd ? 10 : 20);
            searchBox.setPosition(panel.getX() + (panel.getWidth() - searchBox.getWidth()) / 2 - 6, panel.getY() + (sd ? 3 : 7));
            addRenderableWidget(accessor.putWidget("searchBox", searchBox));
        }
        this.minecraft.player.inventoryMenu.removeSlotListener(this.listener);
        this.listener = new CreativeInventoryListener(this.minecraft);
        this.minecraft.player.inventoryMenu.addSlotListener(this.listener);
        tabList.init(panel.x, panel.y - 33, panel.width, 39, (t, i) -> {
            int index = tabList.tabButtons.indexOf(t);
            t.type = LegacyTabButton.Type.bySize(index, getMaxTabCount());
            t.offset = accessor.getElementValue("tabList.offset", TAB_OFFSET, LegacyTabButton.StateOffset.class);
            t.iconOffset = new Vec2(accessor.getFloat("tabList.iconOffset.x", 0), accessor.getFloat("tabList.iconOffset.y", 0));
            t.setWidth(accessor.getInteger("tabList.buttonWidth", 41));
            t.spriteScale = accessor.getFloat("tabList.spriteScale", 1);
            int spriteWidth = accessor.getInteger("tabList.spriteWidth", t.getWidth());
            t.spriteWidth = t.type == LegacyTabButton.Type.RIGHT ? accessor.getInteger("tabList.rightSpriteWidth", spriteWidth) : spriteWidth;
            t.spriteHeight = accessor.getInteger("tabList.spriteHeight", t.getHeight());
            t.setX(t.getX() - index * accessor.getInteger("tabList.buttonOverlap", 1));
        });
        fillCreativeGrid();
    }

    protected void renderSelectedIconUnderlay(GuiGraphicsExtractor graphics, int i, int j, float f) {
        LegacyTabButton button = tabList.selected;
        if (button == null || !button.active || button.icon == null) return;
        graphics.pose().pushMatrix();
        boolean selected = button.selected;
        button.selected = false;
        Vec2 translate = button.offset.apply(button);
        button.selected = selected;
        float guiScale = (float) minecraft.getWindow().getGuiScale();
        graphics.pose().translate(Math.round((translate.x + button.iconOffset.x) * guiScale) / guiScale, Math.round((translate.y - 1 + button.iconOffset.y) * guiScale) / guiScale);
        button.icon.render(button, graphics, i, j, f);
        graphics.pose().popMatrix();
    }

    protected int getMaxTabCount() {
        return accessor.getInteger("maxTabCount", 8);
    }

    public void fillCreativeGrid() {
        if (displayListing.isEmpty()) return;
        List<ItemStack> list = displayListing.get(page.get() * getMaxTabCount() + tabList.getIndex());
        if (arrangement.get() != 0 && (arrangement.get() == 1 || !searchBox.getValue().isEmpty() && minecraft.getConnection() != null))
            list = arrangement.get() == 1 ? list.stream().sorted(Comparator.comparing(i -> i.getDisplayName().getString())).toList() : getItemsSearchResult(minecraft, searchBox.getValue());
        for (int i = 0; i < creativeModeGrid.getContainerSize(); i++) {
            int index = tabsScrolledList.get(page.get() * getMaxTabCount() + tabList.getIndex()).get() * 50 + i;
            creativeModeGrid.setItem(i, list.size() > index ? list.get(index) : ItemStack.EMPTY);
        }
        tabsScrolledList.get(page.get() * getMaxTabCount() + tabList.getIndex()).max = Math.max(0, (list.size() - 1) / creativeModeGrid.getContainerSize());
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor GuiGraphicsExtractor, int i, int j, float f) {
        renderBg(GuiGraphicsExtractor, f, i, j);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor GuiGraphicsExtractor, int i, int j, float f) {
        super.extractRenderState(GuiGraphicsExtractor, i, j, f);

        this.extractTooltip(GuiGraphicsExtractor, i, j);
        LegacyRenderUtil.renderContainerEffects(GuiGraphicsExtractor, leftPos, topPos, imageWidth, imageHeight, i, j);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor GuiGraphicsExtractor, int i, int j) {
        if (arrangement.get() == 2) return;
        Component tabTitle = tabList.tabButtons.get(tabList.getIndex()).getMessage();
        LegacyFontUtil.applySDFont(b -> GuiGraphicsExtractor.text(this.font, tabTitle, (imageWidth - font.width(tabTitle)) / 2, accessor.getInteger("title.y", 11), CommonColor.GRAY_TEXT.get(), false));
    }

    protected void renderBg(GuiGraphicsExtractor GuiGraphicsExtractor, float f, int i, int j) {

    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        scroller.mouseReleased(event);
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double d, double e, double f, double g) {
        if (super.mouseScrolled(d, e, f, g)) return true;
        else if (scroller.mouseScrolled(g)) {
            fillCreativeGrid();
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean bl) {
        if (searchBox.isFocused() && !searchBox.isMouseOver(event.x(), event.y())) setFocused(null);
        if (scroller.mouseClicked(event)) fillCreativeGrid();
        return super.mouseClicked(event, bl);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double f, double g) {
        if (scroller.mouseDragged(event.y())) fillCreativeGrid();
        return super.mouseDragged(event, f, g);
    }

    @Override
    public int getBindingMouseClick(BindingState state) {
        return state.is(ControllerBinding.LEFT_BUTTON) && canClearQuickSelect() ? 0 : Controller.Listener.super.getBindingMouseClick(state);
    }

    @Override
    public boolean keyPressed(KeyEvent keyEvent) {
        if (tabList.controlTab(keyEvent)) return true;
        if (!keyEvent.isEscape() && searchBox.isFocused()) return searchBox.keyPressed(keyEvent);

        if (tabList.controlPage(page, keyEvent))
            repositionElements();
        if (keyEvent.key() == InputConstants.KEY_X && canClearQuickSelect()) {
            for (int n = 36; n < 45; ++n) {
                this.minecraft.player.inventoryMenu.getSlot(n).set(ItemStack.EMPTY);
                this.minecraft.gameMode.handleCreativeModeItemAdd(ItemStack.EMPTY, n);
            }
            return true;
        }
        return super.keyPressed(keyEvent);
    }

    protected void slotClicked(@Nullable Slot slot, int i, int j, ContainerInput ContainerInput) {
        boolean bl = ContainerInput == ContainerInput.QUICK_MOVE;
        ContainerInput = i == -999 && ContainerInput == ContainerInput.PICKUP ? ContainerInput.THROW : ContainerInput;
        if (slot != null || ContainerInput == ContainerInput.QUICK_CRAFT) {
            if (slot != null && !slot.mayPickup(this.minecraft.player)) {
                return;
            }
            if (ContainerInput != ContainerInput.QUICK_CRAFT && slot.container == creativeModeGrid) {
                ItemStack itemStack = menu.getCarried();
                ItemStack itemStack2 = slot.getItem();
                if (ContainerInput == ContainerInput.SWAP) {
                    if (!itemStack2.isEmpty()) {
                        this.minecraft.player.getInventory().setItem(j, itemStack2.copyWithCount(itemStack2.getMaxStackSize()));
                        this.minecraft.player.inventoryMenu.broadcastChanges();
                    }
                    return;
                }
                if (ContainerInput == ContainerInput.CLONE) {
                    if (menu.getCarried().isEmpty() && slot.hasItem()) {
                        ItemStack itemStack3 = slot.getItem();
                        menu.setCarried(itemStack3.copyWithCount(itemStack3.getMaxStackSize()));
                    }
                    return;
                }
                if (ContainerInput == ContainerInput.THROW) {
                    if (!itemStack2.isEmpty()/*? if >=1.21.2 {*/ && minecraft.player.canDropItems()/*?}*/) {
                        ItemStack itemStack3 = itemStack2.copyWithCount(j == 0 ? 1 : itemStack2.getMaxStackSize());
                        this.minecraft.player.drop(itemStack3, true, Prediction.PREDICTED);
                        this.minecraft.gameMode.handleCreativeModeItemDrop(itemStack3);
                    }
                    return;
                }
                if (!itemStack.isEmpty() && !itemStack2.isEmpty() && FactoryItemUtil.equalItems(itemStack, itemStack2)) {
                    if (j == 0) {
                        if (bl) {
                            itemStack.setCount(itemStack.getMaxStackSize());
                        } else if (itemStack.getCount() < itemStack.getMaxStackSize()) {
                            itemStack.grow(1);
                        }
                    } else {
                        itemStack.shrink(1);
                    }
                } else if (itemStack2.isEmpty() || !itemStack.isEmpty()) {
                    if (j == 0) {
                        menu.setCarried(ItemStack.EMPTY);
                    } else if (!menu.getCarried().isEmpty()) {
                        menu.getCarried().shrink(1);
                    }
                } else {
                    ItemStack stack = itemStack2.copyWithCount(bl ? itemStack2.getMaxStackSize() : itemStack2.getCount());
                    if (!menu.moveItemStackTo(stack, 50, 59, false))
                        if (!stack.isEmpty()) {
                            menu.setCarried(stack);
                            ((LegacyMenuAccess<?>) this).movePointerToSlot(menu.slots.get(58));
                        }
                    menu.inventoryMenu.broadcastChanges();
                }
            } else {
                ItemStack itemStack = slot == null ? ItemStack.EMPTY : menu.getSlot(slot.index).getItem();
                menu.clicked(slot == null ? i : slot.index, j, ContainerInput, this.minecraft.player);
                if (AbstractContainerMenu.getQuickcraftHeader(j) == 2) {
                    for (int m = 0; m < 9; ++m) {
                        this.minecraft.gameMode.handleCreativeModeItemAdd(menu.getSlot(50 + m).getItem(), 36 + m);
                    }
                } else if (slot != null) {
                    ItemStack itemStack2 = menu.getSlot(slot.index).getItem();
                    this.minecraft.gameMode.handleCreativeModeItemAdd(itemStack2, slot.index - menu.slots.size() + 9 + 36);
                    int l = 50 + j;
                    if (ContainerInput == ContainerInput.SWAP) {
                        this.minecraft.gameMode.handleCreativeModeItemAdd(itemStack, l - menu.slots.size() + 9 + 36);
                    }
                    this.minecraft.player.inventoryMenu.broadcastChanges();
                }
            }
        } else if (!menu.getCarried().isEmpty() && this.hasClickedOutside) {
            if (!this.minecraft.player.canDropItems()) {
                return;
            }
            if (j == 0) {
                this.minecraft.player.drop(menu.getCarried(), true, Prediction.PREDICTED);
                this.minecraft.gameMode.handleCreativeModeItemDrop(menu.getCarried());
                menu.setCarried(ItemStack.EMPTY);
            }
            if (j == 1) {
                ItemStack itemStack = menu.getCarried().split(1);
                this.minecraft.player.drop(itemStack, true, Prediction.PREDICTED);
                this.minecraft.gameMode.handleCreativeModeItemDrop(itemStack);
            }
        }
    }

    protected boolean hasClickedOutside(double d, double e, int j, int k) {
        return this.hasClickedOutside = super.hasClickedOutside(d, e, j, k) && !tabList.isMouseOver(d, e);
    }

    @Override
    public void bindingStateTick(BindingState state) {
        if (state.is(ControllerBinding.RIGHT_STICK) && state instanceof BindingState.Axis s && s.pressed && s.canClick() && tabList.controlPage(page, s.x < 0 && -s.x > Math.abs(s.y), s.x > 0 && s.x > Math.abs(s.y))) {
            repositionElements();
        }
    }

    @Override
    public TabList getTabList() {
        return tabList;
    }

    @Override
    public int getTabYOffset() {
        return 19;
    }

    public static class CreativeModeMenu extends AbstractContainerMenu {
        private final AbstractContainerMenu inventoryMenu;

        public CreativeModeMenu(Player player) {
            super(null, 0);
            this.inventoryMenu = player.inventoryMenu;
            for (int h = 0; h < 5; h++) {
                for (int x = 0; x < 10; x++) {
                    addSlot(new Slot(creativeModeGrid, h * 10 + x, 21 + x * 27, 29 + h * 27) {
                        @Override
                        public boolean mayPickup(Player player) {
                            return super.mayPickup(player) && !getItem().isEmpty() ? getItem().isItemEnabled(player.level().enabledFeatures()) && /*? if <1.20.5 {*//*getItem().getTagElement("CustomCreativeLock") == null*//*?} else {*/!getItem().has(DataComponents.CREATIVE_SLOT_LOCK)/*?}*/ : getItem().isEmpty();
                        }
                    });
                }
            }
            for (int x = 0; x < 9; x++) {
                addSlot(new Slot(player.getInventory(), x, 35 + x * 27, 176));
            }
        }

        @Override
        public ItemStack quickMoveStack(Player player, int i) {
            Slot slot;
            if (i >= this.slots.size() - 9 && i < this.slots.size() && (slot = this.slots.get(i)) != null && slot.hasItem()) {
                slot.setByPlayer(ItemStack.EMPTY);
            }
            return ItemStack.EMPTY;
        }

        @Override
        public boolean stillValid(Player player) {
            return true;
        }

        @Override
        public boolean canTakeItemForPickAll(ItemStack itemStack, Slot slot) {
            return slot.container != creativeModeGrid;
        }

        @Override
        public boolean canDragTo(Slot slot) {
            return slot.container != creativeModeGrid;
        }

        @Override
        public ItemStack getCarried() {
            return this.inventoryMenu.getCarried();
        }

        @Override
        public void setCarried(ItemStack itemStack) {
            this.inventoryMenu.setCarried(itemStack);
        }
    }
}
