package wily.legacy.client.screen;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ComponentPath;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.navigation.FocusNavigationEvent;
import net.minecraft.client.gui.navigation.ScreenDirection;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.phys.Vec2;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import wily.factoryapi.base.ArbitrarySupplier;
import wily.factoryapi.base.client.FactoryGuiGraphics;
import wily.factoryapi.base.client.SimpleLayoutRenderable;
import wily.legacy.client.LegacyOptions;
import wily.legacy.client.control.tooltip.ControlTooltip;
import wily.legacy.client.control.navigation.LegacySlotDisplay;
import wily.legacy.util.LegacySprites;
import wily.legacy.util.LegacyTags;
import wily.legacy.util.client.LegacyFontUtil;
import wily.legacy.util.client.LegacyRenderUtil;
import wily.legacy.util.client.LegacySoundUtil;

public class LegacyIconHolder extends SimpleLayoutRenderable implements GuiEventListener, NarratableEntry, ControlTooltip.ActionHolder {
    private static final float ITEM_PADDING = 1.0f;
    private static final float ITEM_SCALE = 14.0f / 16.0f;
    private static final float TRAPDOOR_Y_OFFSET = -2.0f;
    public Vec2 offset = Vec2.ZERO;
    public Identifier iconSprite = null;
    public ArbitrarySupplier<Identifier> iconHolderOverride = null;
    @NotNull
    public ItemStack itemIcon = ItemStack.EMPTY;

    public boolean allowItemDecorations = true;
    public boolean allowFocusedItemTooltip = false;
    public boolean isHovered;
    private boolean isWarning = false;
    private boolean focused = false;

    public LegacyIconHolder() {
    }

    public LegacyIconHolder(int leftPos, int topPos, Slot slot) {
        slotBounds(leftPos, topPos, slot);
    }


    public LegacyIconHolder(int x, int y, int width, int height) {
        this(width, height);
        setPos(x, y);
    }

    public LegacyIconHolder(int width, int height) {
        setBounds(width, height);
    }

    public static LegacyIconHolder fromSlot(Slot slot) {
        return new LegacyIconHolder() {
            @Override
            public void extractRenderState(GuiGraphicsExtractor graphics, int i, int j, float f) {
                slotBoundsWithItem(0, 0, slot);
                super.extractRenderState(graphics, i, j, f);
            }
        };
    }

    public static LegacyIconHolder entityHolder(int x, int y, int width, int height, EntityType<?> entityType) {
        return new LegacyIconHolder(x, y, width, height) {
            Entity entity;

            @Override
            public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
                super.extractRenderState(graphics, mouseX, mouseY, delta);
                if (entity == null && Minecraft.getInstance().level != null) {
                    entity = entityType.create(Minecraft.getInstance().level, EntitySpawnReason.EVENT);
                }
                if (entity != null) renderEntity(graphics, entity, mouseX, mouseY, delta);
            }
        };
    }

    public void setBounds(int width, int height) {
        this.width = width;
        this.height = height;
    }

    public void setPos(int x, int y) {
        setX(x);
        setY(y);
    }

    public LegacyIconHolder slotBoundsWithItem(int leftPos, int topPos, Slot slot) {
        return slotBounds(leftPos, topPos, slot, slot.getItem());
    }

    public LegacyIconHolder slotBounds(Slot slot) {
        return slotBounds(0, 0, slot);
    }

    public LegacyIconHolder slotBounds(int leftPos, int topPos, Slot slot) {
        return slotBounds(leftPos, topPos, slot, ItemStack.EMPTY);
    }

    public LegacyIconHolder slotBounds(int leftPos, int topPos, Slot slot, ItemStack stack) {
        return itemHolder(leftPos + slot.x, topPos + slot.y, LegacySlotDisplay.of(slot).getWidth(), LegacySlotDisplay.of(slot).getHeight(), stack, LegacySlotDisplay.of(slot).isWarning(), LegacySlotDisplay.of(slot).getIconSprite(), LegacySlotDisplay.of(slot).getOffset(), LegacySlotDisplay.of(slot).getIconHolderOverride());
    }

    public LegacyIconHolder itemHolder(ItemStack itemIcon, boolean isWarning) {
        return itemHolder(itemIcon, isWarning, Vec2.ZERO);
    }

    public LegacyIconHolder itemHolder(ItemStack itemIcon, boolean isWarning, Vec2 offset) {
        return itemHolder(0, 0, 21, 21, itemIcon, isWarning, offset);
    }

    public LegacyIconHolder itemHolder(int x, int y, int width, int height, ItemStack itemIcon, boolean isWarning, Vec2 offset) {
        return itemHolder(x, y, width, height, itemIcon, isWarning, null, offset, null);
    }

    public LegacyIconHolder itemHolder(int x, int y, int width, int height, ItemStack itemIcon, boolean isWarning, Identifier iconSprite, Vec2 offset, ArbitrarySupplier<Identifier> override) {
        setPos(x, y);
        setBounds(width, height);
        this.iconSprite = iconSprite;
        this.iconHolderOverride = override;
        this.itemIcon = itemIcon;
        this.isWarning = isWarning;
        this.allowItemDecorations = true;
        this.offset = offset;
        return this;
    }

    public double getMiddleX() {
        return getXCorner() + offset.x + getWidth() / 2f;
    }

    public double getMiddleY() {
        return getYCorner() + offset.y + getHeight() / 2f;
    }

    public float getXCorner() {
        return getX() - (isSizeable() ? 1 : getWidth() / 20f);
    }

    public float getYCorner() {
        return getY() - (isSizeable() ? 1 : getHeight() / 20f);
    }

    public float getSelectableWidth() {
        return getWidth() - 2 * (isSizeable() ? 1 : getWidth() / 20f);
    }

    public float getSelectableHeight() {
        return getHeight() - 2 * (isSizeable() ? 1 : getHeight() / 20f);
    }

    public float getScaleX() {
        return getWidth() / 18f;
    }

    public float getScaleY() {
        return getHeight() / 18f;
    }

    public boolean isSizeable() {
        return Math.min(getWidth(), getHeight()) < 18 && LegacyOptions.getUIMode().isHD();
    }

    public boolean canSizeIcon() {
        return getMinSize() < 18 || getMinSize() > 21;
    }

    public void applyOffset(GuiGraphicsExtractor graphics) {
        if (!offset.equals(Vec2.ZERO)) graphics.pose().translate(offset.x, offset.y);
    }

    public boolean isWarning() {
        return isWarning;
    }

    public void setWarning(boolean warning) {
        this.isWarning = warning;
    }

    public Identifier getIconHolderSprite() {
        return iconHolderOverride == null ? isWarning() ? LegacySprites.RED_ICON_HOLDER : isSizeable() ? LegacySprites.SIZEABLE_ICON_HOLDER : LegacySprites.ICON_HOLDER : iconHolderOverride.get();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int i, int j, float f) {
        isHovered = isHovered(i, j);
        Identifier sprite = getIconHolderSprite();
        if (sprite != null)
            renderChild(graphics, getXCorner(), getYCorner(), () -> FactoryGuiGraphics.of(graphics).blitSprite(sprite, 0, 0, getWidth(), getHeight()));
        if (iconSprite != null) {
            renderIcon(iconSprite, graphics, canSizeIcon(), 16, 16);
        }
        renderItem(graphics, i, j, f);
    }

    public void renderIcon(Identifier location, GuiGraphicsExtractor graphics, boolean scaled, int width, int height) {
        renderChild(graphics, getX(), getY(), () -> {
            if (scaled) {
                graphics.pose().scale(getSelectableWidth() / width, getSelectableHeight() / height);
            } else graphics.pose().translate((getSelectableWidth() - width) / 2, (getSelectableHeight() - height) / 2);
            FactoryGuiGraphics.of(graphics).blitSprite(location, 0, 0, width, height);
        });
    }

    public void renderItem(GuiGraphicsExtractor graphics, int i, int j, float f) {
        renderItem(graphics, itemIcon, getX(), getY(), isWarning());
    }

    public void renderItem(GuiGraphicsExtractor graphics, ItemStack item, int x, int y, boolean isWarning) {
        if (!item.isEmpty()) renderItem(graphics, () -> {
            renderPaddedItem(graphics, item, () -> graphics.fakeItem(item, 0, 0));
            if (allowItemDecorations)
                graphics.itemDecorations(Minecraft.getInstance().font, item, 0, 0);
        }, x, y, isWarning);
    }

    public void renderItem(GuiGraphicsExtractor graphics, Runnable itemRender, int x, int y, boolean isWarning) {
        renderScaled(graphics, x, y, itemRender);
        if (isWarning) renderWarning(graphics);
    }

    public void renderWarning(GuiGraphicsExtractor graphics) {
        renderChild(graphics, x, y, () -> FactoryGuiGraphics.of(graphics).blitSprite(LegacySprites.WARNING_ICON, 0, 0, 8, 8));
    }

    public void renderEntity(GuiGraphicsExtractor graphics, Entity entity, int mouseX, int mouseY, float deltaTime) {
        entity.setYRot(180);
        entity.yRotO = entity.getYRot();
        entity.setXRot(entity.xRotO = 0);
        if (entity instanceof LivingEntity e) {
            e.yBodyRotO = e.yBodyRot = 180.0f;
            e.yHeadRot = 180;
            e.yHeadRotO = e.yHeadRot;
        }
        LegacyRenderUtil.renderEntity(graphics, getX(), getY(), getX() + Math.round(getSelectableWidth()), getY() + Math.round(getSelectableHeight() * 2), (int) Math.min(getSelectableWidth(), getSelectableHeight()), new Vector3f(), new Quaternionf().rotationXYZ(0.0f, (float) Math.PI / 4, (float) Math.PI), null, entity, true);
    }

    public void renderSelection(GuiGraphicsExtractor graphics, int i, int j, float f) {
        if (LegacyOptions.getUIMode().isSD() && getMinSize() == 20)
            renderChild(graphics, getXCorner() - (21f - getWidth()) / 2, getYCorner() - (21f - getHeight()) / 2, () -> FactoryGuiGraphics.of(graphics).blitSprite(LegacySprites.SELECT_ICON_HIGHLIGHT_SMALL, 0, 0, 21, 21));
        else
            renderChild(graphics, getXCorner() + (getWidth() - 36f) / 2, getYCorner() + (getHeight() - 36f) / 2, () -> FactoryGuiGraphics.of(graphics).blitSprite(LegacySprites.SELECT_ICON_HIGHLIGHT, 0, 0, 36, 36));
    }

    public void renderScroll(GuiGraphicsExtractor graphics, LegacyScrollRenderer scrollRenderer) {
        if (LegacyOptions.getUIMode().isSD() && getMinSize() == 20) {
            renderChild(graphics, getXCorner() + (getWidth() - 7) / 2.0f, getYCorner() - 0.5f, () -> {
                scrollRenderer.renderSmallScroll(graphics, true, 0, -5);
                scrollRenderer.renderSmallScroll(graphics, false, 0, getHeight() + 2);
            });
        } else {
            renderChild(graphics, getXCorner() + (getWidth() - 13) / 2.0f, getYCorner(), () -> {
                scrollRenderer.renderScroll(graphics, ScreenDirection.UP, -1, -12);
                scrollRenderer.renderScroll(graphics, ScreenDirection.DOWN, -1, getHeight() + 5);
            });
        }
    }

    public void renderScaled(GuiGraphicsExtractor graphics, float x, float y, Runnable render) {
        renderChild(graphics, x, y, () -> {
            graphics.pose().scale(getWidth() / 18f, getHeight() / 18f);
            render.run();
        });
    }

    public void renderChild(GuiGraphicsExtractor graphics, float x, float y, Runnable render) {
        graphics.pose().pushMatrix();
        graphics.pose().translate(x, y);
        applyOffset(graphics);
        render.run();
        graphics.pose().popMatrix();
    }

    public static void renderPaddedItem(GuiGraphicsExtractor graphics, ItemStack item, Runnable render) {
        renderPaddedItem(graphics, item, 0, 0, render);
    }

    public static void renderPaddedItem(GuiGraphicsExtractor graphics, ItemStack item, float x, float y, Runnable render) {
        if (!usesSlotPadding(item)) {
            render.run();
            return;
        }
        graphics.pose().pushMatrix();
        graphics.pose().translate(x + ITEM_PADDING, y + ITEM_PADDING + getSlotYOffset(item));
        graphics.pose().scale(ITEM_SCALE, ITEM_SCALE);
        render.run();
        graphics.pose().popMatrix();
    }

    private static float getSlotYOffset(ItemStack item) {
        return item.getItem() instanceof BlockItem blockItem && blockItem.getBlock() instanceof TrapDoorBlock ? TRAPDOOR_Y_OFFSET : 0;
    }

    public static boolean usesSlotPadding(ItemStack item) {
        return item.is(LegacyTags.PADDED_SLOT_ITEMS) || (!item.has(DataComponents.TOOL) && !item.is(LegacyTags.FULL_SIZE_SLOT_ITEMS));
    }

    public void renderHighlight(GuiGraphicsExtractor graphics) {
        renderChild(graphics, x, y, () -> {
            graphics.pose().scale(getSelectableWidth() / 16f, getSelectableHeight() / 16f);
            FactoryGuiGraphics.of(graphics).blitSprite(LegacySprites.SLOT_HIGHLIGHT, 0, 0, 16, 16);
        });
    }

    public void renderTooltip(Minecraft minecraft, GuiGraphicsExtractor graphics, int i, int j) {
        if (isHovered || (allowFocusedItemTooltip && isFocused()))
            renderTooltip(minecraft, graphics, itemIcon, !isHovered ? (int) getMiddleX() : i, !isHovered ? (int) getMiddleY() : j);
    }

    public void renderTooltip(Minecraft minecraft, GuiGraphicsExtractor graphics, ItemStack stack, int i, int j) {
        if (!stack.isEmpty())
            LegacyFontUtil.applySmallerFont(LegacyFontUtil.MOJANGLES_11_FONT, b -> graphics.setTooltipForNextFrame(minecraft.font, stack, i, j));
    }

    @Override
    public boolean isHovered(double mouseX, double mouseY) {
        return LegacyRenderUtil.isMouseOver(mouseX, mouseY, getXCorner(), getYCorner(), width, height);
    }

    public boolean isHoveredOrFocused() {
        return isHovered || isFocused();
    }

    @Override
    public boolean isMouseOver(double d, double e) {
        return isHovered(d, e);
    }

    @Override
    public boolean keyPressed(KeyEvent keyEvent) {
        if (keyEvent.isSelection()) {
            onPress(keyEvent);
        }
        return false;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent mouseButtonEvent, boolean bl) {
        if (isMouseOver(mouseButtonEvent.x(), mouseButtonEvent.y()) && mouseButtonEvent.button() == InputConstants.MOUSE_BUTTON_LEFT) {
            onClick(mouseButtonEvent, bl);
            return !isFocused();
        }
        return false;
    }

    public void playClickSound() {
        if (!isFocused()) LegacySoundUtil.playSimpleUISound(SoundEvents.UI_BUTTON_CLICK.value(), 1.0F);
    }

    public void onClick(MouseButtonEvent event, boolean bl) {
        playClickSound();
        onPress(event);
    }

    public void onPress(InputWithModifiers inputWithModifiers) {

    }

    @Override
    public boolean isFocused() {
        return focused;
    }

    @Override
    public void setFocused(boolean bl) {
        focused = bl;
    }

    @Override
    public NarrationPriority narrationPriority() {
        if (this.isFocused()) {
            return NarrationPriority.FOCUSED;
        }
        if (this.isHovered) {
            return NarrationPriority.HOVERED;
        }
        return NarrationPriority.NONE;
    }

    @Override
    public void updateNarration(NarrationElementOutput narrationElementOutput) {

    }

    public ComponentPath nextFocusPath(FocusNavigationEvent focusNavigationEvent) {
        return !this.isFocused() ? ComponentPath.leaf(this) : null;
    }

    public ScreenRectangle getRectangle() {
        return new ScreenRectangle((int) (offset.x + getXCorner()), (int) (offset.y + getYCorner()), getWidth(), getHeight());
    }

    public int getMinSize() {
        return Math.min(getWidth(), getHeight());
    }

    @Override
    public @Nullable Component getAction(Object context) {
        return ControlTooltip.getSelectAction(this, context);
    }
}
