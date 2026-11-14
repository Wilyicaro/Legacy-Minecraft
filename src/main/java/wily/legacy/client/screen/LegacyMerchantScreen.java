package wily.legacy.client.screen;

import wily.legacy.client.LegacyTips;
import io.netty.buffer.Unpooled;
import java.io.IOException;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiMerchant;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.IMerchant;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.inventory.ClickType;
import net.minecraft.inventory.ContainerMerchant;
import net.minecraft.inventory.InventoryMerchant;
import net.minecraft.inventory.Slot;
import net.minecraft.inventory.SlotMerchantResult;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTUtil;
import net.minecraft.network.PacketBuffer;
import net.minecraft.network.play.client.CPacketCustomPayload;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraft.village.MerchantRecipe;
import net.minecraft.village.MerchantRecipeList;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import wily.legacy.client.LegacyClientEvents;
import wily.legacy.client.LegacyOptions;
import wily.legacy.client.LegacyRenderUtil;
import wily.legacy.client.control.ControlTooltips;
import wily.legacy.client.control.ControllerScreen;

public class LegacyMerchantScreen extends GuiMerchant implements ControlTooltips.Provider, LegacyTips.HoveredItem, ControllerScreen {
    private static final ResourceLocation ICON_HOLDER = sprite("container/icon_holder");
    private static final ResourceLocation RED_ICON_HOLDER = sprite("container/red_icon_holder");
    private static final ResourceLocation GRAY_ICON_HOLDER = sprite("container/gray_icon_holder");
    private static final ResourceLocation SIZEABLE_ICON_HOLDER = sprite("container/sizeable_icon_holder");
    private static final ResourceLocation WARNING_ICON = sprite("container/icon_warning");
    private static final ResourceLocation ARROW = sprite("container/arrow");
    private static final ResourceLocation SMALL_ARROW = sprite("container/small_arrow");
    private static final ResourceLocation ERROR_CROSS = sprite("container/error_cross");
    private static final ResourceLocation PADLOCK = sprite("container/padlock");
    private static final ResourceLocation SELECT_ICON_HIGHLIGHT = sprite("container/select_icon_highlight");
    private static final ResourceLocation SELECT_ICON_HIGHLIGHT_SMALL = sprite("container/select_icon_highlight_small");
    private static final ResourceLocation SCROLL_LEFT = sprite("widget/scroll_left");
    private static final ResourceLocation SCROLL_RIGHT = sprite("widget/scroll_right");
    private static final SoundEvent FOCUS = new SoundEvent(new ResourceLocation("legacy", "random.focus"));
    private static final SoundEvent CRAFT_FAIL = new SoundEvent(new ResourceLocation("legacy", "random.craft_fail"));
    private static final Layout HD = Layout.hd();
    private static final Layout SD = Layout.sd();
    private static final int MAX_BUTTONS = 10;
    private static final int MAX_TRADES = 64;
    private final ContainerMerchant container;
    private final Slot[] paymentSlots = new Slot[2];
    private final Slot resultSlot;
    private final Slot[] playerSlots = new Slot[36];
    private final boolean[] warnings = new boolean[2];
    private List<MerchantRecipe> lockedRecipes = Collections.emptyList();
    private Layout layout;
    private int leftPos;
    private int topPos;
    private int buttonsOffset;
    private int selectedButton;
    private ItemStack tooltip = ItemStack.EMPTY;
    private String hoverText;

    public LegacyMerchantScreen(IMerchant merchant) {
        super(Minecraft.getMinecraft().player.inventory, merchant, Minecraft.getMinecraft().world);
        container = (ContainerMerchant) inventorySlots;
        Slot result = null;
        for (Slot slot : container.inventorySlots) {
            if (slot instanceof SlotMerchantResult) result = slot;
            else if (slot.inventory instanceof InventoryMerchant) paymentSlots[slot.getSlotIndex()] = slot;
            else if (slot.inventory instanceof InventoryPlayer && slot.getSlotIndex() < playerSlots.length) playerSlots[slot.getSlotIndex()] = slot;
        }
        resultSlot = result;
    }

    private static ResourceLocation sprite(String path) {
        return new ResourceLocation("legacy", "textures/gui/" + path + ".png");
    }

    private List<MerchantRecipe> recipes() {
        MerchantRecipeList recipes = getMerchant().getRecipes(mc.player);
        return recipes == null ? Collections.<MerchantRecipe>emptyList() : recipes;
    }

    public void setLockedRecipes(List<MerchantRecipe> recipes) {
        lockedRecipes = recipes;
    }

    private int entryCount() {
        return recipes().size() + lockedRecipes.size();
    }

    private MerchantRecipe entry(int index) {
        List<MerchantRecipe> recipes = recipes();
        if (index < recipes.size()) return recipes.get(index);
        index -= recipes.size();
        return index < lockedRecipes.size() ? lockedRecipes.get(index) : null;
    }

    private boolean isLocked(int index) {
        return index >= recipes().size();
    }

    private MerchantRecipe selectedRecipe() {
        return entry(buttonsOffset + selectedButton);
    }

    private void sendSelection() {
        int index = buttonsOffset + selectedButton;
        if (index >= recipes().size()) return;
        container.setCurrentRecipeIndex(index);
        PacketBuffer buffer = new PacketBuffer(Unpooled.buffer());
        buffer.writeInt(index);
        mc.getConnection().sendPacket(new CPacketCustomPayload("MC|TrSel", buffer));
    }

    private void focus(int button) {
        if (button == selectedButton) return;
        selectedButton = button;
        sendSelection();
    }

    private void moveFocus(int direction) {
        int count = entryCount();
        if (count == 0) return;
        int index = Math.floorMod(buttonsOffset + selectedButton + direction, count);
        if (index < buttonsOffset) buttonsOffset = index;
        else if (index >= buttonsOffset + MAX_BUTTONS) buttonsOffset = index - MAX_BUTTONS + 1;
        selectedButton = index - buttonsOffset;
        sendSelection();
        playSound(FOCUS);
    }

    private void scrollButtons(int direction) {
        int count = entryCount();
        int offset = Math.max(0, Math.min(count - MAX_BUTTONS, buttonsOffset + direction));
        if (offset == buttonsOffset) return;
        buttonsOffset = offset;
        selectedButton = Math.min(selectedButton, count - 1 - buttonsOffset);
        sendSelection();
    }

    private static boolean matches(ItemStack stack, ItemStack cost) {
        return !stack.isEmpty() && ItemStack.areItemsEqual(stack, cost) && (!cost.hasTagCompound() || stack.hasTagCompound() && NBTUtil.areNBTEquals(cost.getTagCompound(), stack.getTagCompound(), false));
    }

    private int count(ItemStack cost) {
        InventoryPlayer inventory = mc.player.inventory;
        int count = matches(inventory.getItemStack(), cost) ? inventory.getItemStack().getCount() : 0;
        for (int i = 0; i < playerSlots.length; i++) {
            if (matches(inventory.getStackInSlot(i), cost)) count += inventory.getStackInSlot(i).getCount();
        }
        for (Slot slot : paymentSlots) {
            if (matches(slot.getStack(), cost)) count += slot.getStack().getCount();
        }
        return count;
    }

    private boolean canAfford(MerchantRecipe recipe, boolean[] warnings) {
        boolean first = count(recipe.getItemToBuy()) >= recipe.getItemToBuy().getCount();
        boolean second = !recipe.hasSecondItemToBuy() || count(recipe.getSecondItemToBuy()) >= recipe.getSecondItemToBuy().getCount();
        if (warnings != null) {
            warnings[0] = !first;
            warnings[1] = !second;
        }
        return first && second;
    }

    private void click(int slot, int button, ClickType type) {
        mc.playerController.windowClick(container.windowId, slot, button, type, mc.player);
    }

    private boolean depositCursor() {
        InventoryPlayer inventory = mc.player.inventory;
        for (int pass = 0; pass < 2; pass++) {
            for (int i = 0; i < playerSlots.length && !inventory.getItemStack().isEmpty(); i++) {
                ItemStack stack = inventory.getStackInSlot(i);
                boolean merge = !stack.isEmpty() && ItemStack.areItemsEqual(stack, inventory.getItemStack()) && ItemStack.areItemStackTagsEqual(stack, inventory.getItemStack()) && stack.getCount() < stack.getMaxStackSize();
                if (pass == 0 ? merge : stack.isEmpty()) click(playerSlots[i].slotNumber, 0, ClickType.PICKUP);
            }
        }
        return inventory.getItemStack().isEmpty();
    }

    private boolean fillPayment(Slot payment, ItemStack cost) {
        InventoryPlayer inventory = mc.player.inventory;
        for (int i = 0; i < playerSlots.length && payment.getStack().getCount() < cost.getCount(); i++) {
            int source = (i + 9) % playerSlots.length;
            if (!matches(inventory.getStackInSlot(source), cost)) continue;
            click(playerSlots[source].slotNumber, 0, ClickType.PICKUP);
            click(payment.slotNumber, 0, ClickType.PICKUP);
            if (!inventory.getItemStack().isEmpty()) click(playerSlots[source].slotNumber, 0, ClickType.PICKUP);
        }
        return matches(payment.getStack(), cost) && payment.getStack().getCount() >= cost.getCount();
    }

    private void returnPayment() {
        for (Slot slot : paymentSlots) {
            if (slot.getHasStack()) click(slot.slotNumber, 0, ClickType.QUICK_MOVE);
        }
    }

    private boolean canFit(ItemStack result) {
        int space = 0;
        for (int i = 0; i < playerSlots.length; i++) {
            ItemStack stack = mc.player.inventory.getStackInSlot(i);
            if (stack.isEmpty()) space += result.getMaxStackSize();
            else if (ItemStack.areItemsEqual(stack, result) && ItemStack.areItemStackTagsEqual(stack, result)) space += stack.getMaxStackSize() - stack.getCount();
        }
        return space >= result.getCount();
    }

    private void trade(boolean all) {
        MerchantRecipe recipe = selectedRecipe();
        if (recipe == null || isLocked(buttonsOffset + selectedButton) || recipe.isRecipeDisabled() || !canAfford(recipe, null) || !depositCursor()) {
            playSound(CRAFT_FAIL);
            return;
        }
        sendSelection();
        returnPayment();
        int traded = 0;
        while (traded < (all ? MAX_TRADES : 1) && !recipe.isRecipeDisabled() && fillPayment(paymentSlots[0], recipe.getItemToBuy()) && (!recipe.hasSecondItemToBuy() || fillPayment(paymentSlots[1], recipe.getSecondItemToBuy()))) {
            ItemStack result = resultSlot.getStack();
            if (result.isEmpty() || !canFit(result)) break;
            click(resultSlot.slotNumber, 0, ClickType.PICKUP);
            traded++;
            if (!depositCursor()) break;
        }
        returnPayment();
        playSound(traded > 0 ? SoundEvents.ENTITY_ITEM_PICKUP : CRAFT_FAIL);
    }

    private void playSound(SoundEvent sound) {
        mc.getSoundHandler().playSound(PositionedSoundRecord.getMasterRecord(sound, 1.0f));
    }

    private static boolean isOver(int mouseX, int mouseY, float x, float y, float width, float height) {
        return mouseX >= x && mouseY >= y && mouseX < x + width && mouseY < y + height;
    }

    private static boolean isSizeable(int size) {
        return size < 18 && LegacyOptions.getUIMode().isHD();
    }

    private static float corner(float position, int size) {
        return position - (isSizeable(size) ? 1 : size / 20.0f);
    }

    private float buttonX(int button) {
        return leftPos + layout.buttonsX + button * layout.buttonSize + 0.5f;
    }

    private float buttonY() {
        return topPos + layout.buttonsY + 0.5f;
    }

    private boolean isOverButton(int button, int mouseX, int mouseY) {
        return isOver(mouseX, mouseY, corner(buttonX(button), layout.buttonSize), corner(buttonY(), layout.buttonSize), layout.buttonSize, layout.buttonSize);
    }

    private float slotX(int index) {
        return leftPos + layout.inventoryPanelX + layout.slotX + (index < 9 ? index : (index - 9) % 9) * layout.slotSize + 0.5f;
    }

    private float slotY(int index) {
        return topPos + layout.bottomY + (index < 9 ? layout.hotbarY : layout.slotY + (index - 9) / 9 * layout.slotSize) + 0.5f;
    }

    private int playerSlotAt(int mouseX, int mouseY) {
        for (int i = 0; i < playerSlots.length; i++) {
            if (isOver(mouseX, mouseY, corner(slotX(i), layout.slotSize), corner(slotY(i), layout.slotSize), layout.slotSize, layout.slotSize)) return i;
        }
        return -1;
    }

    private boolean isOverPanel(int mouseX, int mouseY) {
        return isOver(mouseX, mouseY, leftPos, topPos, layout.imageWidth, layout.imageHeight);
    }

    @Override
    public void initGui() {
        mc.player.openContainer = container;
        layout = LegacyOptions.getUIMode().isSD() ? SD : HD;
        leftPos = guiLeft = (width - layout.imageWidth) / 2;
        topPos = guiTop = (height - layout.imageHeight) / 2;
        xSize = layout.imageWidth;
        ySize = layout.imageHeight;
    }

    @Override
    public void updateScreen() {
        if (!mc.player.isEntityAlive() || mc.player.isDead) mc.player.closeScreen();
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) {
        for (int i = 0; i < MAX_BUTTONS; i++) {
            if (!isOverButton(i, mouseX, mouseY)) continue;
            if (button != 0 || buttonsOffset + i >= entryCount()) return;
            if (i == selectedButton) {
                trade(isShiftKeyDown());
            } else {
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
    protected void mouseReleased(int mouseX, int mouseY, int state) {
    }

    @Override
    protected void mouseClickMove(int mouseX, int mouseY, int button, long timeSinceLastClick) {
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0) scrollButtons(wheel > 0 ? -1 : 1);
    }

    @Override
    public ItemStack getHoveredItem() {
        int slot = playerSlotAt(LegacyTips.getMouseX(this), height - Mouse.getY() * height / mc.displayHeight - 1);
        return slot < 0 ? ItemStack.EMPTY : playerSlots[slot].getStack();
    }

    @Override
    public void addControlTooltips(List<ControlTooltips.Entry> tooltips) {
        MerchantRecipe recipe = selectedRecipe();
        if (recipe != null && !isLocked(buttonsOffset + selectedButton) && !recipe.isRecipeDisabled() && canAfford(recipe, null)) tooltips.add(ControlTooltips.of(Keyboard.KEY_RETURN, "legacy.action.trade"));
        int mouseX = LegacyTips.getMouseX(this);
        int mouseY = height - Mouse.getY() * height / mc.displayHeight - 1;
        int slot = playerSlotAt(mouseX, mouseY);
        ControlTooltips.addContainerTooltips(tooltips, container, slot >= 0 ? playerSlots[slot] : null, slot < 0 && !isOverPanel(mouseX, mouseY), false);
    }

    @Override
    protected void keyTyped(char character, int keyCode) {
        if (keyCode == Keyboard.KEY_ESCAPE || mc.gameSettings.keyBindInventory.isActiveAndMatches(keyCode)) {
            mc.player.closeScreen();
        } else if (keyCode == Keyboard.KEY_LEFT || keyCode == Keyboard.KEY_RIGHT) {
            moveFocus(keyCode == Keyboard.KEY_LEFT ? -1 : 1);
        } else if (keyCode == Keyboard.KEY_RETURN || keyCode == Keyboard.KEY_NUMPADENTER || keyCode == Keyboard.KEY_SPACE) {
            trade(isShiftKeyDown());
        } else {
            int slot = playerSlotAt(LegacyTips.getMouseX(this), height - Mouse.getY() * height / mc.displayHeight - 1);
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

    private void renderHolder(float x, float y, int width, int height, ItemStack stack, boolean warning, boolean locked, boolean decorations, boolean translucent, int mouseX, int mouseY) {
        int size = Math.min(width, height);
        float cornerX = corner(x, size);
        float cornerY = corner(y, size);
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(770, 771);
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        if (warning || locked || !isSizeable(size)) {
            blit(warning ? RED_ICON_HOLDER : locked ? GRAY_ICON_HOLDER : ICON_HOLDER, cornerX, cornerY, width, height);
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

    private void renderTradeButtons(int mouseX, int mouseY) {
        int size = layout.buttonSize;
        for (int i = 0; i < MAX_BUTTONS; i++) {
            int index = buttonsOffset + i;
            MerchantRecipe recipe = entry(index);
            boolean locked = recipe != null && isLocked(index);
            boolean disabled = recipe != null && !locked && recipe.isRecipeDisabled();
            renderHolder(buttonX(i), buttonY(), size, size, recipe == null ? ItemStack.EMPTY : recipe.getItemToSell(), recipe != null && !locked && !disabled && !canAfford(recipe, null), locked, true, disabled, mouseX, mouseY);
            if (locked) blit(PADLOCK, corner(buttonX(i), size) + (size - 16) / 2.0f, corner(buttonY(), size) + (size - 16) / 2.0f, 16, 16);
            else if (disabled) blit(ERROR_CROSS, corner(buttonX(i), size) + (size - 15) / 2.0f, corner(buttonY(), size) + (size - 15) / 2.0f, 15, 15);
        }
        float cornerX = corner(buttonX(selectedButton), size);
        float cornerY = corner(buttonY(), size);
        GlStateManager.enableBlend();
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        if (layout.sd) blit(SELECT_ICON_HIGHLIGHT_SMALL, cornerX - (21 - size) / 2.0f, cornerY - (21 - size) / 2.0f, 21, 21);
        else blit(SELECT_ICON_HIGHLIGHT, cornerX + (size - 36) / 2.0f, cornerY + (size - 36) / 2.0f, 36, 36);
        int max = Math.max(0, entryCount() - MAX_BUTTONS);
        if (buttonsOffset > 0) LegacyRenderUtil.blit(SCROLL_LEFT, leftPos + layout.scrollX, topPos + layout.scrollY, 6, 11);
        if (buttonsOffset < max) LegacyRenderUtil.blit(SCROLL_RIGHT, leftPos + layout.imageWidth - 6 - layout.scrollX, topPos + layout.scrollY, 6, 11);
    }

    private void renderTradePanel(int mouseX, int mouseY) {
        MerchantRecipe recipe = selectedRecipe();
        int panelX = leftPos + layout.tradePanelX;
        int panelY = topPos + layout.bottomY;
        float slotsX = leftPos + layout.tradeSlotsX + layout.tradeSlotX;
        int size = layout.tradeSlotSize;
        boolean second = recipe != null && recipe.hasSecondItemToBuy();
        boolean locked = recipe != null && isLocked(buttonsOffset + selectedButton);
        boolean disabled = recipe != null && !locked && recipe.isRecipeDisabled();
        if (recipe == null) warnings[0] = warnings[1] = false;
        else canAfford(recipe, warnings);
        int arrowWidth = layout.sd ? 16 : 22;
        int arrowHeight = layout.sd ? 14 : 16;
        GlStateManager.pushMatrix();
        GlStateManager.translate(panelX + layout.arrowX, panelY + layout.arrowY, 0.0f);
        GlStateManager.scale(1.5f, 1.5f, 1.0f);
        LegacyRenderUtil.blit(layout.sd ? SMALL_ARROW : ARROW, 0, 0, arrowWidth, arrowHeight);
        if (disabled) LegacyRenderUtil.blit(ERROR_CROSS, 4, 0, 15, 15);
        GlStateManager.popMatrix();
        if (locked) blit(PADLOCK, panelX + layout.arrowX + 9, panelY + layout.arrowY + 3, 16, 16);
        if (disabled && isOver(mouseX, mouseY, panelX + layout.arrowX, panelY + layout.arrowY, arrowWidth * 1.5f, arrowHeight * 1.5f)) hoverText = I18n.format("merchant.deprecated");
        renderHolder(slotsX, panelY + (second ? layout.firstTradeSlotY : layout.tradeSlotY), size, size, recipe == null ? ItemStack.EMPTY : recipe.getItemToBuy(), warnings[0], false, true, false, mouseX, mouseY);
        if (second) renderHolder(slotsX, panelY + layout.secondTradeSlotY, size, size, recipe.getSecondItemToBuy(), warnings[1], false, true, false, mouseX, mouseY);
        renderHolder(leftPos + layout.tradeSlotsX + layout.resultX, panelY + layout.tradeSlotY, size, size, recipe == null ? ItemStack.EMPTY : recipe.getItemToSell(), warnings[0] || warnings[1], false, true, false, mouseX, mouseY);
    }

    private void renderInventoryPanel(int mouseX, int mouseY) {
        int panelX = leftPos + layout.inventoryPanelX;
        int panelY = topPos + layout.bottomY;
        String title = I18n.format("container.inventory");
        fontRenderer.drawString(title, panelX + (layout.inventoryPanelWidth - fontRenderer.getStringWidth(title)) / 2, panelY + layout.inventoryTitleY, LegacyRenderUtil.GRAY_TEXT);
        int hovered = mc.player.inventory.getItemStack().isEmpty() ? playerSlotAt(mouseX, mouseY) : -1;
        for (int i = 0; i < playerSlots.length; i++) {
            renderHolder(slotX(i), slotY(i), layout.slotSize, layout.slotSize, playerSlots[i].getStack(), false, false, true, false, mouseX, mouseY);
            if (i != hovered) continue;
            float inset = layout.slotSize - 2 * (isSizeable(layout.slotSize) ? 1 : layout.slotSize / 20.0f);
            GlStateManager.pushMatrix();
            GlStateManager.translate(slotX(i), slotY(i), 0.0f);
            GlStateManager.scale(inset / 16.0f, inset / 16.0f, 1.0f);
            Gui.drawRect(0, 0, 16, 16, 0x80FFFFFF);
            GlStateManager.popMatrix();
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float delta) {
        tooltip = ItemStack.EMPTY;
        hoverText = null;
        GlStateManager.disableLighting();
        GlStateManager.disableDepth();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(770, 771);
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        LegacyRenderUtil.renderPanel(leftPos, topPos, layout.imageWidth, layout.imageHeight, layout.sd);
        String title = getMerchant().getDisplayName().getUnformattedText();
        fontRenderer.drawString(title, leftPos + (layout.imageWidth - fontRenderer.getStringWidth(title)) / 2, topPos + layout.titleY, LegacyRenderUtil.GRAY_TEXT);
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        LegacyRenderUtil.renderPanelRecess(leftPos + layout.tradePanelX, topPos + layout.bottomY, layout.tradePanelWidth, layout.bottomHeight, true);
        LegacyRenderUtil.renderPanelRecess(leftPos + layout.inventoryPanelX, topPos + layout.bottomY, layout.inventoryPanelWidth, layout.bottomHeight, true);
        renderTradePanel(mouseX, mouseY);
        renderInventoryPanel(mouseX, mouseY);
        renderTradeButtons(mouseX, mouseY);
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
        } else if (hoverText != null) {
            drawHoveringText(hoverText, mouseX, mouseY);
        } else if (!tooltip.isEmpty()) {
            renderToolTip(tooltip, mouseX, mouseY);
        }
    }

    private static final class Layout {
        boolean sd;
        int imageWidth;
        int imageHeight;
        int titleY;
        int buttonSize;
        int buttonsX;
        int buttonsY;
        int scrollX;
        int scrollY;
        int bottomY;
        int bottomHeight;
        int tradePanelX;
        int tradePanelWidth;
        int tradeSlotsX;
        int tradeSlotSize;
        int tradeSlotX;
        int tradeSlotY;
        int firstTradeSlotY;
        int secondTradeSlotY;
        int resultX;
        int arrowX;
        int arrowY;
        int inventoryPanelX;
        int inventoryPanelWidth;
        int inventoryTitleY;
        int slotSize;
        int slotX;
        int slotY;
        int hotbarY;

        static Layout hd() {
            Layout layout = new Layout();
            layout.imageWidth = 294;
            layout.imageHeight = 181;
            layout.titleY = 12;
            layout.buttonSize = 27;
            layout.buttonsX = 13;
            layout.buttonsY = 44;
            layout.scrollX = 5;
            layout.scrollY = 52;
            layout.bottomY = 79;
            layout.bottomHeight = 93;
            layout.tradePanelX = 12;
            layout.tradePanelWidth = 110;
            layout.tradeSlotsX = 9;
            layout.tradeSlotSize = 27;
            layout.tradeSlotX = 8;
            layout.tradeSlotY = 51;
            layout.firstTradeSlotY = 35;
            layout.secondTradeSlotY = 65;
            layout.resultX = 77;
            layout.arrowX = 35;
            layout.arrowY = 52;
            layout.inventoryPanelX = 126;
            layout.inventoryPanelWidth = 157;
            layout.inventoryTitleY = 8;
            layout.slotSize = 16;
            layout.slotX = 7;
            layout.slotY = 19;
            layout.hotbarY = 75;
            return layout;
        }

        static Layout sd() {
            Layout layout = new Layout();
            layout.sd = true;
            layout.imageWidth = 213;
            layout.imageHeight = 121;
            layout.titleY = 6;
            layout.buttonSize = 20;
            layout.buttonsX = (213 - 20 * MAX_BUTTONS) / 2;
            layout.buttonsY = 22;
            layout.scrollX = -7;
            layout.scrollY = 27;
            layout.bottomY = 44;
            layout.bottomHeight = 71;
            layout.tradePanelX = 5;
            layout.tradePanelWidth = 90;
            layout.tradeSlotsX = 5;
            layout.tradeSlotSize = 25;
            layout.tradeSlotX = 8;
            layout.tradeSlotY = 30;
            layout.firstTradeSlotY = 16;
            layout.secondTradeSlotY = 44;
            layout.resultX = 64;
            layout.arrowX = 35;
            layout.arrowY = 30;
            layout.inventoryPanelX = 98;
            layout.inventoryPanelWidth = 110;
            layout.inventoryTitleY = 3;
            layout.slotSize = 11;
            layout.slotX = 6;
            layout.slotY = 16;
            layout.hotbarY = 53;
            return layout;
        }
    }

    @Override
    public boolean usesKeyNavigation() {
        return true;
    }
}
