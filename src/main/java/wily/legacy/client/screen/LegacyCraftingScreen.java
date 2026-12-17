package wily.legacy.client.screen;

import wily.legacy.client.LegacyTips;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.inventory.ClickType;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.InventoryCraftResult;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.inventory.Slot;
import net.minecraft.inventory.SlotCrafting;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.item.crafting.Ingredient;
import net.minecraft.util.NonNullList;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.common.crafting.IShapedRecipe;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import wily.legacy.client.Legacy4JClient;
import wily.legacy.client.LegacyClientEvents;
import wily.legacy.client.LegacyCraftingTabs;
import wily.legacy.client.LegacyOptions;
import wily.legacy.client.LegacyRenderUtil;
import wily.legacy.client.LegacyTip;
import wily.legacy.client.control.ControlTooltips;
import wily.legacy.client.control.ControllerScreen;
import wily.legacy.client.LegacySounds;

public class LegacyCraftingScreen extends GuiScreen implements ControlTooltips.Provider, LegacyTips.HoveredItem, LegacyTips.Slidable, ControllerScreen {
    private static final ResourceLocation ICON_HOLDER = sprite("container/icon_holder");
    private static final ResourceLocation RED_ICON_HOLDER = sprite("container/red_icon_holder");
    private static final ResourceLocation SIZEABLE_ICON_HOLDER = sprite("container/sizeable_icon_holder");
    private static final ResourceLocation WARNING_ICON = sprite("container/icon_warning");
    private static final ResourceLocation SMALL_ARROW = sprite("container/small_arrow");
    private static final ResourceLocation SELECT_ICON_HIGHLIGHT = sprite("container/select_icon_highlight");
    private static final ResourceLocation SELECT_ICON_HIGHLIGHT_SMALL = sprite("container/select_icon_highlight_small");
    private static final ResourceLocation CRAFTING_SELECTION = sprite("container/crafting_selection");
    private static final ResourceLocation CRAFTING_2_SLOTS_SELECTION = sprite("container/crafting_2_slots_selection");
    private static final ResourceLocation SCROLL_LEFT = sprite("widget/scroll_left");
    private static final ResourceLocation SCROLL_RIGHT = sprite("widget/scroll_right");
    private static final ResourceLocation SCROLL_UP_SMALL = sprite("widget/scroll_up_small");
    private static final ResourceLocation SCROLL_DOWN_SMALL = sprite("widget/scroll_down_small");
    private static final ResourceLocation[] HIGH_TABS = {sprite("tiles/high_tab_left"), sprite("tiles/high_tab_middle"), sprite("tiles/high_tab_right")};
    private static final ResourceLocation LOW_TAB = sprite("tiles/low_tab");
    private static final ResourceLocation[] BIG_HIGH_TABS = {sprite("tiles/big_high_tab_left"), sprite("tiles/big_high_tab_middle"), sprite("tiles/big_high_tab_right")};
    private static final ResourceLocation BIG_LOW_TAB = sprite("tiles/big_low_tab");
    private static final SoundEvent FOCUS = LegacySounds.FOCUS;
    private static final SoundEvent CRAFT_FAIL = LegacySounds.CRAFT_FAIL;
    private static final Layout HD = Layout.hd();
    private static final Layout SD = Layout.sd();
    private static final int MAX_TABS = 7;
    private static final int MAX_BUTTONS = 12;
    private static final int MAX_CRAFTS = 64;
    private final Container container;
    private final InventoryCrafting craftMatrix;
    private final InventoryCraftResult craftResult;
    private final Slot resultSlot;
    private final Slot[] gridSlots;
    private final Slot[] playerSlots = new Slot[36];
    private final int gridSize;
    private final boolean[] warnings;
    private final List<LegacyCraftingTabs.Tab> tabs = new ArrayList<>();
    private final List<List<List<RecipeEntry>>> recipesByTab = new ArrayList<>();
    private List<List<RecipeEntry>> craftableGroups = Collections.emptyList();
    private Layout layout;
    private int leftPos;
    private int topPos;
    private int selectedTab;
    private int buttonsOffset;
    private int selectedButton;
    private int rotation;
    private int selectionOffset;
    private boolean onlyCraftable;
    private boolean showIngredients;
    private boolean showedIngredientsHint;
    private ItemStack tooltip = ItemStack.EMPTY;

    public LegacyCraftingScreen(Container container) {
        this.container = container;
        Slot result = null;
        InventoryCrafting matrix = null;
        for (Slot slot : container.inventorySlots) {
            if (slot instanceof SlotCrafting) result = slot;
            else if (slot.inventory instanceof InventoryCrafting) matrix = (InventoryCrafting) slot.inventory;
            else if (slot.inventory instanceof InventoryPlayer && slot.getSlotIndex() < playerSlots.length) playerSlots[slot.getSlotIndex()] = slot;
        }
        resultSlot = result;
        craftMatrix = matrix;
        craftResult = (InventoryCraftResult) result.inventory;
        gridSize = matrix.getWidth();
        gridSlots = new Slot[matrix.getSizeInventory()];
        for (Slot slot : container.inventorySlots) {
            if (slot.inventory == matrix) gridSlots[slot.getSlotIndex()] = slot;
        }
        warnings = new boolean[gridSlots.length];
        for (LegacyCraftingTabs.Tab tab : Legacy4JClient.craftingTabs.tabs) {
            List<List<RecipeEntry>> groups = new ArrayList<>();
            for (List<LegacyCraftingTabs.Filter> filters : tab.groups) {
                List<RecipeEntry> group = new ArrayList<>();
                for (LegacyCraftingTabs.Filter filter : filters) {
                    List<RecipeEntry> entries = new ArrayList<>();
                    filter.addRecipes(recipe -> addRecipe(entries, recipe));
                    group.addAll(entries);
                }
                if (!group.isEmpty()) groups.add(group);
            }
            if (groups.isEmpty()) continue;
            tabs.add(tab);
            recipesByTab.add(groups);
        }
    }

    public static LegacyCraftingScreen playerCrafting(EntityPlayer player) {
        return new LegacyCraftingScreen(player.inventoryContainer);
    }

    private static ResourceLocation sprite(String path) {
        return new ResourceLocation("legacy", "textures/gui/" + path + ".png");
    }

    private void addRecipe(List<RecipeEntry> entries, IRecipe recipe) {
        ItemStack output = recipe.getRecipeOutput();
        if (recipe.isDynamic() || output.isEmpty()) return;
        Ingredient[] ingredients = layout(recipe);
        if (ingredients == null) return;
        for (RecipeEntry entry : entries) {
            if (!sameItem(entry.result(), output)) continue;
            entry.add(recipe, ingredients);
            return;
        }
        entries.add(new RecipeEntry(recipe, ingredients));
    }

    private Ingredient[] layout(IRecipe recipe) {
        if (!recipe.canFit(gridSize, gridSize)) return null;
        NonNullList<Ingredient> ingredients = recipe.getIngredients();
        Ingredient[] grid = new Ingredient[gridSize * gridSize];
        Arrays.fill(grid, Ingredient.EMPTY);
        int width = recipe instanceof IShapedRecipe ? ((IShapedRecipe) recipe).getRecipeWidth() : gridSize;
        boolean any = false;
        for (int i = 0; i < ingredients.size(); i++) {
            int index = i / width * gridSize + i % width;
            if (index >= grid.length) return null;
            grid[index] = ingredients.get(i);
            any |= ingredients.get(i) != Ingredient.EMPTY;
        }
        return any ? grid : null;
    }

    private static boolean sameItem(ItemStack first, ItemStack second) {
        return ItemStack.areItemsEqual(first, second) && ItemStack.areItemStackTagsEqual(first, second);
    }

    private static ItemStack displayStack(Ingredient ingredient) {
        ItemStack[] stacks = ingredient.getMatchingStacks();
        return stacks.length == 0 ? ItemStack.EMPTY : stacks[(int) (Minecraft.getSystemTime() / 800 % stacks.length)];
    }

    private boolean canCraft(Ingredient[] ingredients, boolean[] warnings) {
        InventoryPlayer inventory = mc.player.inventory;
        List<ItemStack> stacks = new ArrayList<>(playerSlots.length + 1);
        for (int i = 0; i < playerSlots.length; i++) stacks.add(inventory.getStackInSlot(i).copy());
        stacks.add(inventory.getItemStack().copy());
        boolean craftable = true;
        for (int i = 0; i < ingredients.length; i++) {
            if (warnings != null) warnings[i] = false;
            if (ingredients[i] == Ingredient.EMPTY) continue;
            boolean found = false;
            for (ItemStack stack : stacks) {
                if (stack.isEmpty() || !ingredients[i].apply(stack)) continue;
                stack.shrink(1);
                found = true;
                break;
            }
            if (found) continue;
            craftable = false;
            if (warnings == null) return false;
            warnings[i] = true;
        }
        return craftable;
    }

    private boolean isCraftable(RecipeEntry entry) {
        return onlyCraftable || canCraft(entry.ingredients(), null);
    }

    private List<List<RecipeEntry>> groups() {
        if (tabs.isEmpty()) return Collections.emptyList();
        return onlyCraftable ? craftableGroups : recipesByTab.get(selectedTab);
    }

    private List<RecipeEntry> group(int button) {
        List<List<RecipeEntry>> groups = groups();
        int index = buttonsOffset + button;
        return index < groups.size() ? groups.get(index) : Collections.<RecipeEntry>emptyList();
    }

    private RecipeEntry focusedEntry(int position) {
        List<RecipeEntry> group = group(selectedButton);
        return group.get(Math.floorMod(position + rotation, group.size()));
    }

    private RecipeEntry selectedEntry() {
        List<RecipeEntry> group = group(selectedButton);
        if (group.isEmpty()) return null;
        if (selectionOffset > 0 && group.size() < 2 || selectionOffset < 0 && group.size() <= 2) selectionOffset = 0;
        return focusedEntry(selectionOffset);
    }

    private boolean canScroll(List<RecipeEntry> group) {
        return group.size() >= (layout.sd ? 2 : 3);
    }

    private void refresh() {
        if (tabs.isEmpty()) return;
        List<List<RecipeEntry>> craftable = new ArrayList<>();
        for (List<RecipeEntry> group : recipesByTab.get(selectedTab)) {
            List<RecipeEntry> entries = new ArrayList<>();
            for (RecipeEntry entry : group) {
                entry.update();
                if (onlyCraftable && canCraft(entry.ingredients(), null)) entries.add(entry);
            }
            if (!entries.isEmpty()) craftable.add(entries);
        }
        craftableGroups = craftable;
        int count = groups().size();
        buttonsOffset = Math.max(0, Math.min(buttonsOffset, count - MAX_BUTTONS));
        if (buttonsOffset + selectedButton >= count) focus(Math.max(0, count - 1 - buttonsOffset));
    }

    private void focus(int button) {
        if (button == selectedButton) return;
        selectedButton = button;
        rotation = 0;
        selectionOffset = 0;
    }

    private void setTab(int tab) {
        selectedTab = tab;
        buttonsOffset = 0;
        selectedButton = 0;
        rotation = 0;
        selectionOffset = 0;
        refresh();
    }

    private void moveFocus(int direction) {
        int count = groups().size();
        if (count == 0) return;
        int index = Math.floorMod(buttonsOffset + selectedButton + direction, count);
        if (index < buttonsOffset) buttonsOffset = index;
        else if (index >= buttonsOffset + MAX_BUTTONS) buttonsOffset = index - MAX_BUTTONS + 1;
        focus(index - buttonsOffset);
        playSound(FOCUS);
    }

    private void moveSelection(int direction) {
        List<RecipeEntry> group = group(selectedButton);
        if (group.isEmpty()) return;
        int previous = selectionOffset;
        if (!layout.sd) selectionOffset = Math.max(group.size() > 2 ? -1 : 0, Math.min(group.size() >= 2 ? 1 : 0, selectionOffset + direction));
        if (previous == selectionOffset && !canScroll(group)) return;
        playSound(FOCUS);
        if (previous == selectionOffset && (layout.sd || selectionOffset != 0)) rotation += direction;
    }

    private void scrollButtons(int direction) {
        int offset = Math.max(0, Math.min(groups().size() - MAX_BUTTONS, buttonsOffset + direction));
        if (offset == buttonsOffset) return;
        buttonsOffset = offset;
        rotation = 0;
        selectionOffset = 0;
    }

    private void click(int slot, int button, ClickType type) {
        mc.playerController.windowClick(container.windowId, slot, button, type, mc.player);
    }

    private void predictResult() {
        IRecipe recipe = CraftingManager.findMatchingRecipe(craftMatrix, mc.world);
        craftResult.setRecipeUsed(recipe);
        craftResult.setInventorySlotContents(0, recipe == null ? ItemStack.EMPTY : recipe.getCraftingResult(craftMatrix));
    }

    private void clearGrid() {
        for (Slot slot : gridSlots) {
            if (slot.getHasStack()) click(slot.slotNumber, 0, ClickType.QUICK_MOVE);
        }
        predictResult();
    }

    private boolean depositCursor() {
        InventoryPlayer inventory = mc.player.inventory;
        for (int pass = 0; pass < 2; pass++) {
            for (int i = 0; i < playerSlots.length && !inventory.getItemStack().isEmpty(); i++) {
                ItemStack stack = inventory.getStackInSlot(i);
                boolean merge = !stack.isEmpty() && sameItem(stack, inventory.getItemStack()) && stack.getCount() < stack.getMaxStackSize();
                if (pass == 0 ? merge : stack.isEmpty()) click(playerSlots[i].slotNumber, 0, ClickType.PICKUP);
            }
        }
        return inventory.getItemStack().isEmpty();
    }

    private boolean placeIngredients(Ingredient[] ingredients) {
        InventoryPlayer inventory = mc.player.inventory;
        int[] remaining = new int[playerSlots.length];
        int[] sources = new int[ingredients.length];
        for (int i = 0; i < remaining.length; i++) remaining[i] = inventory.getStackInSlot(i).getCount();
        for (int i = 0; i < ingredients.length; i++) {
            sources[i] = -1;
            if (ingredients[i] == Ingredient.EMPTY) continue;
            for (int j = 0; j < remaining.length && sources[i] < 0; j++) {
                int source = (j + 9) % remaining.length;
                if (remaining[source] > 0 && ingredients[i].apply(inventory.getStackInSlot(source))) sources[i] = source;
            }
            if (sources[i] < 0) return false;
            remaining[sources[i]]--;
        }
        for (int source = 0; source < playerSlots.length; source++) {
            boolean picked = false;
            for (int i = 0; i < sources.length; i++) {
                if (sources[i] != source) continue;
                if (!picked) click(playerSlots[source].slotNumber, 0, ClickType.PICKUP);
                picked = true;
                click(gridSlots[i].slotNumber, 1, ClickType.PICKUP);
            }
            if (picked && !inventory.getItemStack().isEmpty()) click(playerSlots[source].slotNumber, 0, ClickType.PICKUP);
        }
        predictResult();
        return true;
    }

    private boolean canFit(ItemStack result) {
        int space = 0;
        for (int i = 0; i < playerSlots.length; i++) {
            ItemStack stack = mc.player.inventory.getStackInSlot(i);
            if (stack.isEmpty()) space += result.getMaxStackSize();
            else if (sameItem(stack, result)) space += stack.getMaxStackSize() - stack.getCount();
        }
        return space >= result.getCount();
    }

    private void craft(RecipeEntry entry, boolean all) {
        if (!canCraft(entry.ingredients(), null)) {
            if (LegacyOptions.hints && !showedIngredientsHint) {
                showedIngredientsHint = true;
                LegacyTips.show(new LegacyTip(null, I18n.format("legacy.hint.not_enough_ingredients"), ItemStack.EMPTY));
            }
            playSound(CRAFT_FAIL);
            return;
        }
        if (!depositCursor()) {
            playSound(CRAFT_FAIL);
            return;
        }
        clearGrid();
        int crafted = 0;
        while (crafted < (all ? MAX_CRAFTS : 1) && canCraft(entry.ingredients(), null) && placeIngredients(entry.ingredients())) {
            ItemStack result = resultSlot.getStack();
            if (result.isEmpty() || !canFit(result)) break;
            click(resultSlot.slotNumber, 0, ClickType.QUICK_MOVE);
            predictResult();
            clearGrid();
            crafted++;
        }
        clearGrid();
        playSound(crafted > 0 ? SoundEvents.ENTITY_ITEM_PICKUP : CRAFT_FAIL);
    }

    private void craftSelected() {
        RecipeEntry entry = selectedEntry();
        if (entry != null) craft(entry, isShiftKeyDown());
    }

    private void playSound(SoundEvent sound) {
        if (sound == SoundEvents.UI_BUTTON_CLICK) mc.getSoundHandler().playSound(PositionedSoundRecord.getMasterRecord(sound, 1.0f));
        else LegacySounds.play(sound, sound == FOCUS);
    }

    private static boolean isOver(int mouseX, int mouseY, float x, float y, int width, int height) {
        return mouseX >= x && mouseY >= y && mouseX < x + width && mouseY < y + height;
    }

    private static boolean isSizeable(int size) {
        return size < 18 && LegacyOptions.getUIMode().isHD();
    }

    private static float corner(float position, int size) {
        return position - (isSizeable(size) ? 1 : size / 20.0f);
    }

    private float tabX(int tab) {
        return leftPos + tab * layout.tabStride;
    }

    private float tabY(int tab) {
        return topPos - layout.tabY + (tab == (selectedTab % MAX_TABS) ? 0.0f : layout.tabUnselectedOffset);
    }

    private int tabAt(int mouseX, int mouseY) {
        for (int tab = 0; tab < tabs.size(); tab++) {
            if (isOver(mouseX, mouseY, tabX(tab), tabY(tab), layout.tabWidth, layout.tabHeight)) return tab;
        }
        return -1;
    }

    private float buttonX(int button) {
        return leftPos + layout.buttonsX + button * layout.buttonSize + 0.5f;
    }

    private float buttonY() {
        return topPos + layout.buttonsY + 0.5f;
    }

    private boolean isOverButton(int button, int mouseX, int mouseY, int position) {
        return isOver(mouseX, mouseY, corner(buttonX(button), layout.buttonSize), corner(buttonY(), layout.buttonSize) + position * 27, layout.buttonSize, layout.buttonSize);
    }

    private int focusedPositionAt(int mouseX, int mouseY) {
        List<RecipeEntry> group = group(selectedButton);
        if (isOverButton(selectedButton, mouseX, mouseY, 0)) return 0;
        if (layout.sd || group.isEmpty()) return 2;
        if (group.size() > 2 && isOverButton(selectedButton, mouseX, mouseY, -1)) return -1;
        if (group.size() >= 2 && isOverButton(selectedButton, mouseX, mouseY, 1)) return 1;
        return 2;
    }

    private float slotX(int index) {
        return leftPos + layout.inventoryPanelX + layout.slotX + (index < 9 ? index : (index - 9) % 9) * layout.slotSize + 0.5f;
    }

    private float slotY(int index) {
        return topPos + layout.bottomY + (index < 9 ? layout.hotbarY : layout.slotY + (index - 9) / 9 * layout.slotSize) + 0.5f;
    }

    private int playerSlotAt(int mouseX, int mouseY) {
        if (showIngredients) return -1;
        for (int i = 0; i < playerSlots.length; i++) {
            if (isOver(mouseX, mouseY, corner(slotX(i), layout.slotSize), corner(slotY(i), layout.slotSize), layout.slotSize, layout.slotSize)) return i;
        }
        return -1;
    }

    private boolean isOverPanel(int mouseX, int mouseY) {
        return isOver(mouseX, mouseY, leftPos, topPos - layout.tabY, layout.imageWidth, layout.imageHeight + layout.tabY);
    }

    @Override
    public void initGui() {
        mc.player.openContainer = container;
        layout = LegacyOptions.getUIMode().isSD() ? SD : HD;
        leftPos = (width - layout.imageWidth) / 2;
        topPos = (height - layout.imageHeight) / 2 + layout.tabYOffset;
        refresh();
    }

    @Override
    public void updateScreen() {
        if (!mc.player.isEntityAlive() || mc.player.isDead) mc.player.closeScreen();
        else refresh();
    }

    @Override
    public void onGuiClosed() {
        if (mc.player != null) container.onContainerClosed(mc.player);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) {
        int tab = tabAt(mouseX, mouseY);
        if (tab >= 0) {
            if (tab != selectedTab) {
                setTab(tab);
                playSound(SoundEvents.UI_BUTTON_CLICK);
            }
            return;
        }
        int position = focusedPositionAt(mouseX, mouseY);
        if (position != 2) {
            if (button != 0) return;
            if (position != selectionOffset) {
                selectionOffset = position;
                playSound(SoundEvents.UI_BUTTON_CLICK);
            } else {
                craftSelected();
            }
            return;
        }
        for (int i = 0; i < MAX_BUTTONS; i++) {
            if (!isOverButton(i, mouseX, mouseY, 0)) continue;
            if (button == 0) {
                focus(i);
                playSound(SoundEvents.UI_BUTTON_CLICK);
            }
            return;
        }
        int slot = playerSlotAt(mouseX, mouseY);
        if (slot >= 0) {
            click(playerSlots[slot].slotNumber, button, button == 2 ? ClickType.CLONE : isShiftKeyDown() ? ClickType.QUICK_MOVE : ClickType.PICKUP);
        } else if (!isOverPanel(mouseX, mouseY) && !mc.player.inventory.getItemStack().isEmpty() && button != 2) {
            click(-999, button, ClickType.PICKUP);
        }
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel == 0) return;
        int mouseX = LegacyTips.getEventMouseX(this);
        int mouseY = height - Mouse.getEventY() * height / mc.displayHeight - 1;
        List<RecipeEntry> group = group(selectedButton);
        if (!group.isEmpty() && focusedPositionAt(mouseX, mouseY) != 2) {
            if (canScroll(group)) rotation += wheel > 0 ? -1 : 1;
            else moveSelection(wheel > 0 ? -1 : 1);
        } else {
            scrollButtons(wheel > 0 ? -1 : 1);
        }
    }

    @Override
    public int getMenuLeft() {
        return leftPos;
    }

    @Override
    public ItemStack getHoveredItem() {
        int slot = playerSlotAt(LegacyTips.getMouseX(this), LegacyTips.getMouseY(this));
        return slot < 0 ? ItemStack.EMPTY : playerSlots[slot].getStack();
    }

    @Override
    public void addControlTooltips(List<ControlTooltips.Entry> tooltips) {
        RecipeEntry entry = selectedEntry();
        if (entry != null && canCraft(entry.ingredients(), null)) tooltips.add(ControlTooltips.of(Keyboard.KEY_RETURN, "legacy.action.create"));
        int mouseX = LegacyTips.getMouseX(this);
        int mouseY = LegacyTips.getMouseY(this);
        int slot = playerSlotAt(mouseX, mouseY);
        ControlTooltips.addContainerTooltips(tooltips, container, slot >= 0 ? playerSlots[slot] : null, slot < 0 && !isOverPanel(mouseX, mouseY), false);
        tooltips.add(ControlTooltips.of(Keyboard.KEY_X, "legacy.action.info"));
        tooltips.add(ControlTooltips.of(Keyboard.KEY_O, onlyCraftable ? "legacy.action.all_recipes" : "legacy.action.show_craftable_recipes"));
        if (tabs.size() > 1) tooltips.add(ControlTooltips.either(Keyboard.KEY_LBRACKET, Keyboard.KEY_RBRACKET, "legacy.action.group"));
    }

    @Override
    protected void keyTyped(char character, int keyCode) {
        if (keyCode == Keyboard.KEY_ESCAPE || mc.gameSettings.keyBindInventory.isActiveAndMatches(keyCode) || keyCode != 0 && keyCode == Legacy4JClient.keyCrafting.getKeyCode()) {
            mc.player.closeScreen();
        } else if ((keyCode == Keyboard.KEY_TAB || keyCode == Keyboard.KEY_LBRACKET || keyCode == Keyboard.KEY_RBRACKET) && tabs.size() > 1) {
            int direction = keyCode == Keyboard.KEY_LBRACKET || keyCode == Keyboard.KEY_TAB && isShiftKeyDown() ? -1 : 1;
            setTab(Math.floorMod(selectedTab + direction, tabs.size()));
            playSound(FOCUS);
        } else if (keyCode == Keyboard.KEY_LEFT || keyCode == Keyboard.KEY_RIGHT) {
            moveFocus(keyCode == Keyboard.KEY_LEFT ? -1 : 1);
        } else if (keyCode == Keyboard.KEY_UP || keyCode == Keyboard.KEY_DOWN) {
            moveSelection(keyCode == Keyboard.KEY_UP ? -1 : 1);
        } else if (keyCode == Keyboard.KEY_RETURN || keyCode == Keyboard.KEY_NUMPADENTER || keyCode == Keyboard.KEY_SPACE) {
            craftSelected();
        } else if (keyCode == Keyboard.KEY_O) {
            onlyCraftable = !onlyCraftable;
            rotation = 0;
            selectionOffset = 0;
            refresh();
            playSound(FOCUS);
        } else if (keyCode == Keyboard.KEY_X) {
            showIngredients = !showIngredients;
            playSound(FOCUS);
        } else {
            int slot = playerSlotAt(LegacyTips.getMouseX(this), LegacyTips.getMouseY(this));
            if (slot < 0 || !mc.player.inventory.getItemStack().isEmpty()) return;
            if (mc.gameSettings.keyBindDrop.isActiveAndMatches(keyCode)) {
                click(playerSlots[slot].slotNumber, isCtrlKeyDown() ? 1 : 0, ClickType.THROW);
                return;
            }
            for (int i = 0; i < 9; i++) {
                if (mc.gameSettings.keyBindsHotbar[i].isActiveAndMatches(keyCode)) click(playerSlots[slot].slotNumber, i, ClickType.SWAP);
            }
        }
    }

    private void renderItem(ItemStack stack, float x, float y, int width, int height, boolean decorations, boolean translucent) {
        if (stack.isEmpty()) return;
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 0.0f);
        GlStateManager.scale(width / 18.0f, height / 18.0f, 1.0f);
        if (translucent) LegacyClientEvents.hudAlpha = 0.5f;
        RenderHelper.enableGUIStandardItemLighting();
        GlStateManager.enableRescaleNormal();
        GlStateManager.enableDepth();
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240.0f, 240.0f);
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        LegacyRenderUtil.renderSlotItem(itemRender, mc.player, stack, 0, 0);
        if (decorations) itemRender.renderItemOverlayIntoGUI(fontRenderer, stack, 0, 0, null);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.disableRescaleNormal();
        GlStateManager.disableLighting();
        GlStateManager.disableDepth();
        LegacyClientEvents.hudAlpha = 1.0f;
        GlStateManager.enableBlend();
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        GlStateManager.popMatrix();
    }

    private void blit(ResourceLocation texture, float x, float y, int width, int height) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 0.0f);
        LegacyRenderUtil.blit(texture, 0, 0, width, height);
        GlStateManager.popMatrix();
    }

    private void renderHolder(float x, float y, int width, int height, ItemStack stack, boolean warning, boolean decorations, boolean translucent, int mouseX, int mouseY) {
        int size = Math.min(width, height);
        float cornerX = corner(x, size);
        float cornerY = corner(y, size);
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(770, 771);
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        if (warning || !isSizeable(size)) {
            blit(warning ? RED_ICON_HOLDER : ICON_HOLDER, cornerX, cornerY, width, height);
        } else {
            GlStateManager.pushMatrix();
            GlStateManager.translate(cornerX, cornerY, 0.0f);
            LegacyRenderUtil.blitNineSlice(SIZEABLE_ICON_HOLDER, 0, 0, width, height, 16, 16, 1, 1, 1, 1, 1.0f);
            GlStateManager.popMatrix();
        }
        renderItem(stack, x, y, width, height, decorations, translucent);
        if (warning) blit(WARNING_ICON, x, y, 8, 8);
        if (!stack.isEmpty() && isOver(mouseX, mouseY, cornerX, cornerY, width, height)) tooltip = stack;
    }

    private void renderTab(int tab) {
        boolean selected = tab == selectedTab;
        int index = Math.floorDiv(selectedTab, MAX_TABS);
        int type = (tab % MAX_TABS) == 0 ? 0 : (tab % MAX_TABS) == MAX_TABS - 1 ? 2 : 1;
        if(!(tab > tabs.size()) && (tab > ((index * MAX_TABS) - 1)) && (tab < ((index + 1) * MAX_TABS)))
        {
            LegacyCraftingTabs.Tab entry = tabs.get(tab);
            int icon = layout.tabIconSize;

            GlStateManager.pushMatrix();
            GlStateManager.translate(tabX(tab % MAX_TABS), tabY(tab % MAX_TABS), 0.0f);
            GlStateManager.enableBlend();
            GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
            GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
            if (layout.sd) LegacyRenderUtil.blitNineSlice(selected ? BIG_HIGH_TABS[type] : BIG_LOW_TAB, 0, 0, layout.tabWidth, layout.tabHeight, 48, 48, 8, 8, 8, 8, 2.0f);
            else LegacyRenderUtil.blitNineSlice(selected ? HIGH_TABS[type] : LOW_TAB, 0, 0, layout.tabWidth, layout.tabHeight, 159, 159, 16, 16, 16, 16, 159.0f / 49.0f);
            if (!selected) GlStateManager.translate(0.0f, -1.0f, 0.0f); 
            if(entry.itemIcon == null) // PNG is the icon
            {
                LegacyRenderUtil.blit(layout.sd ? entry.smallIcon : entry.icon, layout.tabWidth / 2 - icon / 2, layout.tabHeight / 2 - icon / 2, icon, icon);
            }
            else
            {
                renderItem(entry.itemIcon, layout.tabWidth / 2 - icon / 2, layout.tabHeight / 2 - icon / 2, icon, icon, true, false);
            }
            GlStateManager.popMatrix();
        }
    }

    private void renderRecipeButtons(int mouseX, int mouseY) {
        int size = layout.buttonSize;
        for (int i = 0; i < MAX_BUTTONS; i++) {
            List<RecipeEntry> group = group(i);
            RecipeEntry entry = group.isEmpty() ? null : i == selectedButton ? focusedEntry(0) : group.get(0);
            renderHolder(buttonX(i), buttonY(), size, size, entry == null ? ItemStack.EMPTY : entry.result(), false, false, entry != null && !isCraftable(entry), mouseX, mouseY);
        }
        List<RecipeEntry> group = group(selectedButton);
        float x = buttonX(selectedButton);
        float y = buttonY();
        float cornerX = corner(x, size);
        float cornerY = corner(y, size);
        GlStateManager.enableBlend();
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        if (!group.isEmpty()) {
            if (layout.sd) {
                if (canScroll(group)) {
                    blit(SCROLL_UP_SMALL, cornerX + (size - 7) / 2.0f, cornerY - 5.5f, 7, 4);
                    blit(SCROLL_DOWN_SMALL, cornerX + (size - 7) / 2.0f, cornerY + size + 1.5f, 7, 4);
                }
            } else {
                if (group.size() == 2) blit(CRAFTING_2_SLOTS_SELECTION, cornerX - 4.5f, cornerY - 12, 36, 78);
                else if (group.size() > 2) blit(CRAFTING_SELECTION, cornerX - 4.5f, cornerY - 39, 36, 105);
                if (group.size() >= 2) {
                    RecipeEntry bottom = focusedEntry(1);
                    renderItem(bottom.result(), x, y + 27, size, size, false, !isCraftable(bottom));
                    if (isOverButton(selectedButton, mouseX, mouseY, 1)) tooltip = bottom.result();
                }
                if (group.size() >= 3) {
                    RecipeEntry top = focusedEntry(-1);
                    renderItem(top.result(), x, y - 27, size, size, false, !isCraftable(top));
                    if (isOverButton(selectedButton, mouseX, mouseY, -1)) tooltip = top.result();
                }
            }
        }
        if (layout.sd) blit(SELECT_ICON_HIGHLIGHT_SMALL, cornerX - (21 - size) / 2.0f, cornerY - (21 - size) / 2.0f, 21, 21);
        else blit(SELECT_ICON_HIGHLIGHT, cornerX + (size - 36) / 2.0f, cornerY + (size - 36) / 2.0f + selectionOffset * 27, 36, 36);
        int max = Math.max(0, groups().size() - MAX_BUTTONS);
        if (buttonsOffset > 0) LegacyRenderUtil.blit(SCROLL_LEFT, leftPos + layout.scrollX, topPos + layout.scrollY, 6, 11);
        if (buttonsOffset < max) LegacyRenderUtil.blit(SCROLL_RIGHT, leftPos + layout.imageWidth - 6 - layout.scrollX, topPos + layout.scrollY, 6, 11);
    }

    private void renderCraftingGrid(RecipeEntry entry, int mouseX, int mouseY) {
        boolean is2x2 = gridSize == 2;
        int slot = layout.gridSlotSize;
        int panelX = leftPos + layout.gridPanelX;
        int panelY = topPos + layout.bottomY;
        LegacyRenderUtil.blit(SMALL_ARROW, panelX + layout.arrowX + (is2x2 ? 0 : slot / 2), panelY + layout.arrowY, 16, 14);
        boolean craftable = entry == null || canCraft(entry.ingredients(), warnings);
        int gridX = panelX + (is2x2 ? layout.gridSlotX2 : layout.gridSlotX3);
        int gridY = panelY + layout.gridSlotY + (is2x2 ? slot / 2 : 0);
        for (int i = 0; i < gridSlots.length; i++) {
            ItemStack stack = entry == null ? ItemStack.EMPTY : displayStack(entry.ingredients()[i]);
            renderHolder(gridX + i % gridSize * slot + (is2x2 ? 0.0f : 0.5f), gridY + i / gridSize * slot + (is2x2 ? 0.0f : 0.4f), slot, slot, stack, !onlyCraftable && !stack.isEmpty() && warnings[i], true, false, mouseX, mouseY);
        }
        ItemStack result = entry == null ? ItemStack.EMPTY : entry.result();
        renderHolder(panelX + layout.resultX + (is2x2 ? 0 : slot / 2) + 0.5f, panelY + layout.resultY, layout.resultSize, layout.resultSize, result, !onlyCraftable && !craftable, true, false, mouseX, mouseY);
        if (result.isEmpty()) return;
        String name = result.getDisplayName();
        int titleY = panelY + layout.craftingTitleY;
        LegacyRenderUtil.renderScrollingString(fontRenderer, name, panelX + 2 + Math.max(layout.gridPanelWidth - fontRenderer.getStringWidth(name), 0) / 2, titleY, panelX + layout.gridPanelWidth - 2, titleY + 11, LegacyRenderUtil.GRAY_TEXT, false);
    }

    private void renderInventoryPanel(RecipeEntry entry, int mouseX, int mouseY) {
        int panelX = leftPos + layout.inventoryPanelX;
        int panelY = topPos + layout.bottomY;
        if (!showIngredients) {
            String title = I18n.format("container.inventory");
            fontRenderer.drawString(title, panelX + (layout.inventoryPanelWidth - fontRenderer.getStringWidth(title)) / 2, panelY + layout.inventoryTitleY, LegacyRenderUtil.GRAY_TEXT);
            int hovered = mc.player.inventory.getItemStack().isEmpty() ? playerSlotAt(mouseX, mouseY) : -1;
            for (int i = 0; i < playerSlots.length; i++) {
                renderHolder(slotX(i), slotY(i), layout.slotSize, layout.slotSize, playerSlots[i].getStack(), false, true, false, mouseX, mouseY);
                if (i != hovered) continue;
                float inset = layout.slotSize - 2 * (isSizeable(layout.slotSize) ? 1 : layout.slotSize / 20.0f);
                GlStateManager.pushMatrix();
                GlStateManager.translate(slotX(i), slotY(i), 0.0f);
                GlStateManager.scale(inset / 16.0f, inset / 16.0f, 1.0f);
                Gui.drawRect(0, 0, 16, 16, 0x80FFFFFF);
                GlStateManager.popMatrix();
            }
            return;
        }
        String title = I18n.format("legacy.container.ingredients");
        fontRenderer.drawString(title, panelX + (layout.inventoryPanelWidth - fontRenderer.getStringWidth(title)) / 2, panelY + layout.ingredientsTitleY, LegacyRenderUtil.GRAY_TEXT);
        if (entry == null) return;
        List<ItemStack> ingredients = new ArrayList<>();
        for (Ingredient ingredient : entry.ingredients()) {
            ItemStack stack = displayStack(ingredient);
            if (stack.isEmpty()) continue;
            boolean merged = false;
            for (ItemStack other : ingredients) {
                if (!sameItem(other, stack)) continue;
                other.grow(1);
                merged = true;
                break;
            }
            if (!merged) {
                ItemStack copy = stack.copy();
                copy.setCount(1);
                ingredients.add(copy);
            }
        }
        int size = layout.ingredientSize;
        int rows = (layout.bottomHeight - layout.ingredientY) / (size + 1);
        float scale = LegacyOptions.getUIMode().isFHD() ? 2 / 3.0f : layout.sd ? 0.5f : 1.0f;
        int textWidth = Math.round((layout.inventoryPanelWidth - layout.ingredientX - size - layout.ingredientTextX - 4) / scale);
        for (int i = 0; i < Math.min(rows, ingredients.size()); i++) {
            ItemStack stack = ingredients.get(i);
            float y = panelY + layout.ingredientY + i * (size + 1);
            renderHolder(panelX + layout.ingredientX, y, size, size, stack, false, true, false, mouseX, mouseY);
            GlStateManager.pushMatrix();
            GlStateManager.translate(panelX + layout.ingredientX + size + layout.ingredientTextX, y + size / 2.0f, 0.0f);
            GlStateManager.scale(scale, scale, 1.0f);
            fontRenderer.drawString(fontRenderer.trimStringToWidth(stack.getDisplayName(), textWidth), 0, -fontRenderer.FONT_HEIGHT / 2, LegacyRenderUtil.GRAY_TEXT);
            GlStateManager.popMatrix();
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float delta) {
        tooltip = ItemStack.EMPTY;
        GlStateManager.disableLighting();
        GlStateManager.disableDepth();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(770, 771);
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        for (int tab = 0; tab < tabs.size(); tab++) {
            if (tab != selectedTab) renderTab(tab);
        }
        LegacyRenderUtil.renderPanel(leftPos, topPos, layout.imageWidth, layout.imageHeight, layout.sd);
        if (!tabs.isEmpty()) {
            renderTab(selectedTab);
            String title = I18n.format(tabs.get(selectedTab).name);
            fontRenderer.drawString(title, leftPos + (layout.imageWidth - fontRenderer.getStringWidth(title)) / 2, topPos + layout.titleY, LegacyRenderUtil.GRAY_TEXT);
        }
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        LegacyRenderUtil.renderPanelRecess(leftPos + layout.gridPanelX, topPos + layout.bottomY, layout.gridPanelWidth, layout.bottomHeight, true);
        LegacyRenderUtil.renderPanelRecess(leftPos + layout.inventoryPanelX, topPos + layout.bottomY, layout.inventoryPanelWidth, layout.bottomHeight, true);
        RecipeEntry entry = selectedEntry();
        renderCraftingGrid(entry, mouseX, mouseY);
        renderInventoryPanel(entry, mouseX, mouseY);
        renderRecipeButtons(mouseX, mouseY);
        ItemStack cursor = mc.player.inventory.getItemStack();
        if (!cursor.isEmpty()) {
            float scale = layout.slotSize / 16.0f;
            GlStateManager.pushMatrix();
            GlStateManager.translate(mouseX - 8 * scale, mouseY - 8 * scale, 0.0f);
            GlStateManager.scale(scale, scale, 1.0f);
            itemRender.zLevel = 200.0f;
            renderItem(cursor, 0, 0, 18, 18, true, false);
            itemRender.zLevel = 0.0f;
            GlStateManager.popMatrix();
        } else if (!tooltip.isEmpty()) {
            renderToolTip(tooltip, mouseX, mouseY);
        }
    }

    private final class RecipeEntry {
        private final List<IRecipe> recipes = new ArrayList<>();
        private final List<Ingredient[]> layouts = new ArrayList<>();
        private int current;

        private RecipeEntry(IRecipe recipe, Ingredient[] ingredients) {
            add(recipe, ingredients);
        }

        private void add(IRecipe recipe, Ingredient[] ingredients) {
            if (recipes.contains(recipe)) return;
            recipes.add(recipe);
            layouts.add(ingredients);
        }

        private ItemStack result() {
            return recipes.get(current).getRecipeOutput();
        }

        private Ingredient[] ingredients() {
            return layouts.get(current);
        }

        private void update() {
            if (layouts.size() < 2 || canCraft(ingredients(), null)) return;
            for (int i = 0; i < layouts.size(); i++) {
                if (!canCraft(layouts.get(i), null)) continue;
                current = i;
                return;
            }
        }
    }

    private static final class Layout {
        boolean sd;
        int imageWidth;
        int imageHeight;
        int tabYOffset;
        int tabWidth;
        int tabHeight;
        int tabY;
        float tabStride;
        float tabUnselectedOffset;
        int tabIconSize;
        int titleY;
        int buttonSize;
        int buttonsX;
        int buttonsY;
        int scrollX;
        int scrollY;
        int bottomY;
        int bottomHeight;
        int gridPanelX;
        int gridPanelWidth;
        int inventoryPanelX;
        int inventoryPanelWidth;
        int gridSlotSize;
        int gridSlotX2;
        int gridSlotX3;
        int gridSlotY;
        int resultSize;
        int resultX;
        int resultY;
        int arrowX;
        int arrowY;
        int craftingTitleY;
        int inventoryTitleY;
        int slotSize;
        int slotX;
        int slotY;
        int hotbarY;
        int ingredientsTitleY;
        int ingredientSize;
        int ingredientX;
        int ingredientY;
        int ingredientTextX;

        static Layout hd() {
            Layout layout = new Layout();
            layout.imageWidth = 348;
            layout.imageHeight = 215;
            layout.tabYOffset = 18;
            layout.tabWidth = 51;
            layout.tabHeight = 43;
            layout.tabY = 37;
            layout.tabStride = 49.5f;
            layout.tabUnselectedOffset = 4.4f;
            layout.tabIconSize = 24;
            layout.titleY = 17;
            layout.buttonSize = 27;
            layout.buttonsX = 13;
            layout.buttonsY = 38;
            layout.scrollX = 5;
            layout.scrollY = 45;
            layout.bottomY = 103;
            layout.bottomHeight = 105;
            layout.gridPanelX = 9;
            layout.gridPanelWidth = 163;
            layout.inventoryPanelX = 176;
            layout.inventoryPanelWidth = 163;
            layout.gridSlotSize = 23;
            layout.gridSlotX2 = 24;
            layout.gridSlotX3 = 12;
            layout.gridSlotY = 30;
            layout.resultSize = 36;
            layout.resultX = 104;
            layout.resultY = 48;
            layout.arrowX = 77;
            layout.arrowY = 57;
            layout.craftingTitleY = 11;
            layout.inventoryTitleY = 11;
            layout.slotSize = 16;
            layout.slotX = 10;
            layout.slotY = 30;
            layout.hotbarY = 83;
            layout.ingredientsTitleY = 5;
            layout.ingredientSize = 14;
            layout.ingredientX = 4;
            layout.ingredientY = 21;
            layout.ingredientTextX = 4;
            return layout;
        }

        static Layout sd() {
            Layout layout = new Layout();
            layout.sd = true;
            layout.imageWidth = 253;
            layout.imageHeight = 121;
            layout.tabYOffset = 11;
            layout.tabWidth = 37;
            layout.tabHeight = 29;
            layout.tabY = 23;
            layout.tabStride = 36.0f;
            layout.tabUnselectedOffset = 2.5f;
            layout.tabIconSize = 16;
            layout.titleY = 6;
            layout.buttonSize = 20;
            layout.buttonsX = (253 - 20 * MAX_BUTTONS) / 2;
            layout.buttonsY = 18;
            layout.scrollX = -7;
            layout.scrollY = 23;
            layout.bottomY = 44;
            layout.bottomHeight = 71;
            layout.gridPanelX = 7;
            layout.gridPanelWidth = 117;
            layout.inventoryPanelX = 128;
            layout.inventoryPanelWidth = 117;
            layout.gridSlotSize = 16;
            layout.gridSlotX2 = 10;
            layout.gridSlotX3 = 10;
            layout.gridSlotY = 20;
            layout.resultSize = 25;
            layout.resultX = 80;
            layout.resultY = 32;
            layout.arrowX = 56;
            layout.arrowY = 37;
            layout.craftingTitleY = 7;
            layout.inventoryTitleY = 3;
            layout.slotSize = 11;
            layout.slotX = 9;
            layout.slotY = 16;
            layout.hotbarY = 53;
            layout.ingredientsTitleY = 2;
            layout.ingredientSize = 10;
            layout.ingredientX = 4;
            layout.ingredientY = 12;
            layout.ingredientTextX = 2;
            return layout;
        }
    }

    @Override
    public boolean usesKeyNavigation() {
        return true;
    }
}
