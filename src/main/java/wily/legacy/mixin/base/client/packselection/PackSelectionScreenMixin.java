package wily.legacy.mixin.base.client.packselection;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.util.Util;
import net.minecraft.client.gui.ComponentPath;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.packs.PackSelectionModel;
import net.minecraft.client.gui.screens.packs.PackSelectionScreen;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wily.factoryapi.FactoryAPIClient;
import wily.factoryapi.base.client.FactoryGuiGraphics;
import wily.factoryapi.base.client.UIAccessor;
import wily.factoryapi.util.FactoryScreenUtil;
import wily.legacy.client.CommonColor;
import wily.legacy.client.control.ControlType;
import wily.legacy.client.DownloadedPackMetadata;
import wily.legacy.client.DownloadedResourceAlbums;
import wily.legacy.client.control.tooltip.ControlTooltip;
import wily.legacy.client.control.tooltip.ControlTooltipList;
import wily.legacy.client.control.tooltip.ControlTooltipRenderer;
import wily.legacy.client.control.tooltip.ControlTooltips;
import wily.legacy.skins.skin.CustomSkinPackStore;
import wily.legacy.skins.skin.DownloadedSkinPackStore;
import wily.legacy.util.LegacyComponents;
import wily.legacy.util.LegacySprites;
import wily.legacy.client.control.ControllerBinding;
import wily.legacy.client.screen.*;
import wily.legacy.util.client.LegacyRenderUtil;
import wily.legacy.util.client.LegacySoundUtil;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static wily.legacy.util.LegacySprites.UNSELECT_HIGHLIGHTED;
import static wily.legacy.util.LegacySprites.UNSELECT;

@Mixin(PackSelectionScreen.class)
public abstract class PackSelectionScreenMixin extends Screen implements ControlTooltip.Listener, RenderableVList.Access {
    private static final Component INCOMPATIBLE_TITLE = Component.translatable("pack.incompatible").withStyle(ChatFormatting.RED);
    private static final Component INCOMPATIBLE_CONFIRM_TITLE = Component.translatable("pack.incompatible.confirm.title");
    private static final Component AVAILABLE_PACK = Component.translatable("pack.selected.title");
    private static final Component SELECTED_PACK = Component.translatable("pack.available.title");
    @Shadow
    @Final
    private PackSelectionModel model;
    @Shadow
    private Button doneButton;
    @Shadow
    @Final
    private Path packDir;
    @Unique
    private final Panel panel = Panel.centered(this, 410, 240);
    @Unique
    private final RenderableVList selectedPacksList = new RenderableVList(this).layoutSpacing(l -> 0);
    @Unique
    private final RenderableVList unselectedPacksList = new RenderableVList(this).layoutSpacing(l -> 0);
    @Unique
    private final List<RenderableVList> renderableVLists = List.of(unselectedPacksList, selectedPacksList);
    @Unique
    private final Map<AbstractButton, String> packIds = new IdentityHashMap<>();
    @Unique
    private String lastFocusedPackId;

    protected PackSelectionScreenMixin(Component component) {
        super(component);
    }

    @Shadow
    protected abstract void reload();

    private PackSelectionScreen self() {
        return (PackSelectionScreen) (Object) this;
    }

    @Inject(method = "init", at = @At("HEAD"), cancellable = true)
    public void init(CallbackInfo ci) {
        ci.cancel();
        rememberFocusedPack();
        super.init();
        panel.init();
        unselectedPacksList.init(panel.x + 15, panel.y + 30, 180, 192);
        selectedPacksList.init(panel.x + 215, panel.y + 30, 180, 192);
        this.doneButton = Button.builder(CommonComponents.GUI_DONE, (button) -> this.onClose()).build();
        restoreFocusedPack();
    }

    @Inject(method = "repositionElements", at = @At("HEAD"), cancellable = true)
    public void repositionElements(CallbackInfo ci) {
        super.repositionElements();
        ci.cancel();
    }

    @Override
    public void addControlTooltips(ControlTooltipList list) {
        ControlTooltip.setupDefaultScreen(list, this);
        list.add(() -> ControlType.getActiveType().isKbm() ? ControlTooltip.getKeyIcon(InputConstants.KEY_O) : ControllerBinding.UP_BUTTON.getIcon(), () -> LegacyComponents.OPEN_DIRECTORY);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor GuiGraphicsExtractor, int i, int j, float f) {
    }

    @Inject(method = "<init>", at = @At("RETURN"))
    public void initConstruct(CallbackInfo info) {
        reload();
    }

    @Inject(method = "populateLists", at = @At("HEAD"), cancellable = true)
    private void populateLists(CallbackInfo ci) {
        ci.cancel();
        rememberFocusedPack();
        packIds.clear();
        addPacks(unselectedPacksList, model.getUnselected());
        addPacks(selectedPacksList, model.getSelected());
        repositionElements();
        restoreFocusedPack();
    }

    @Inject(method = "onClose", at = @At("RETURN"))
    public void onClose(CallbackInfo info) {
        LegacySoundUtil.playBackSound();
    }

    private void addPacks(RenderableVList list, Stream<PackSelectionModel.Entry> stream) {
        list.renderables.clear();
        stream.forEach(e -> {
            if (DownloadedResourceAlbums.isManagedPack(e.getId())) return;
            if (DownloadedSkinPackStore.isManagedResourcePackId(e.getId())) return;
            if (CustomSkinPackStore.isManagedResourcePackId(e.getId())) return;
            Component title = DownloadedPackMetadata.getTitle(e.getId(), e.getTitle());
            Component descriptionText = DownloadedPackMetadata.getDescription(e.getId(), e.getExtendedDescription());
            List<Component> description = new ArrayList<>();
            if (!e.getCompatibility().isCompatible()) {
                description.add(INCOMPATIBLE_TITLE);
                description.add(e.getCompatibility().getDescription());
            }
            if (!descriptionText.getString().isEmpty()) description.add(descriptionText);
            AbstractButton button = new AbstractButton(0, 0, 180, 30, title) {
                @Override
                protected void extractContents(GuiGraphicsExtractor GuiGraphicsExtractor, int mouseX, int mouseY, float partialTicks) {
                    extractDefaultSprite(GuiGraphicsExtractor);
                    renderScrollingString(GuiGraphicsExtractor, Minecraft.getInstance().font, 2, e.getCompatibility().isCompatible() ? LegacyRenderUtil.getDefaultTextColor(!isHoveredOrFocused()) : 0xFF0000FF);
                    FactoryScreenUtil.enableBlend();
                    FactoryGuiGraphics.of(GuiGraphicsExtractor).blit(e.getIconTexture(), getX() + 5, getY() + 5, 0.0f, 0.0f, 20, 20, 20, 20);
                    FactoryScreenUtil.disableBlend();
                    if ((
                            //? if <26.2 {
                            /*minecraft.options.touchscreen().get().booleanValue() ||
                            *///?}
                         isHovered) && showHoverOverlay()) {
                        GuiGraphicsExtractor.fill(getX() + 5, getY() + 5, getX() + 25, getY() + 25, -1601138544);
                        int p = mouseX - getX();
                        int q = mouseY - getY();
                        if (e.canSelect()) {
                            if (p < 32) {
                                FactoryGuiGraphics.of(GuiGraphicsExtractor).blitSprite(LegacySprites.JOIN_HIGHLIGHTED, getX() + 5, getY() + 5, 20, 20);
                            } else {
                                FactoryGuiGraphics.of(GuiGraphicsExtractor).blitSprite(LegacySprites.JOIN, getX() + 5, getY() + 5, 20, 20);
                            }
                        } else {
                            if (e.canUnselect()) {
                                if (p < 16) {
                                    FactoryGuiGraphics.of(GuiGraphicsExtractor).blitSprite(UNSELECT_HIGHLIGHTED, getX() + 5, getY() + 5, 20, 20);
                                } else {
                                    FactoryGuiGraphics.of(GuiGraphicsExtractor).blitSprite(UNSELECT, getX() + 5, getY() + 5, 20, 20);
                                }
                            }
                            if (e.canMoveUp()) {
                                if (p < 32 && p > 16 && q < 16) {
                                    FactoryGuiGraphics.of(GuiGraphicsExtractor).blitSprite(LegacySprites.TRANSFER_MOVE_UP_HIGHLIGHTED, getX(), getY(), 32, 32);
                                } else {
                                    FactoryGuiGraphics.of(GuiGraphicsExtractor).blitSprite(LegacySprites.TRANSFER_MOVE_UP, getX(), getY(), 32, 32);
                                }
                            }
                            if (e.canMoveDown()) {
                                if (p < 32 && p > 16 && q > 16) {
                                    FactoryGuiGraphics.of(GuiGraphicsExtractor).blitSprite(LegacySprites.TRANSFER_MOVE_DOWN_HIGHLIGHTED, getX(), getY(), 32, 32);
                                } else {
                                    FactoryGuiGraphics.of(GuiGraphicsExtractor).blitSprite(LegacySprites.TRANSFER_MOVE_DOWN, getX(), getY(), 32, 32);
                                }
                            }
                        }
                    }
                }

                protected void renderScrollingString(GuiGraphicsExtractor GuiGraphicsExtractor, Font font, int i, int j) {
                    LegacyRenderUtil.renderScrollingString(GuiGraphicsExtractor, font, getMessage(), getX() + 30, getY(), getX() + width - 2, getY() + height, e.getCompatibility().isCompatible() ? LegacyRenderUtil.getDefaultTextColor(!isHoveredOrFocused()) : 0xFF0000FF, true);
                }

                @Override
                public void onClick(MouseButtonEvent event, boolean bl) {
                    double f = event.x() - getX();
                    double g = event.y() - getY();
                    if (this.showHoverOverlay() && f <= 32.0) {
                        if (e.canSelect()) {
                            onPress(event);
                            return;
                        }
                        if (f < 16.0 && e.canUnselect()) {
                            e.unselect();
                            return;
                        }
                        if (f > 16.0 && g < 16.0 && e.canMoveUp()) {
                            e.moveUp();
                            return;
                        }
                        if (f > 16.0 && g > 16.0 && e.canMoveDown()) {
                            e.moveDown();
                            return;
                        }
                    }
                    if (isFocused()) onPress(event);
                }

                private boolean showHoverOverlay() {
                    return !e.isFixedPosition() || !e.isRequired();
                }

                @Override
                public void onPress(InputWithModifiers input) {
                    if (e.isSelected() && e.canUnselect()) {
                        e.unselect();
                        return;
                    }
                    if (e.getCompatibility().isCompatible()) {
                        e.select();
                    } else
                        FactoryAPIClient.setScreen(new ConfirmationScreen(self(), INCOMPATIBLE_CONFIRM_TITLE, e.getCompatibility().getConfirmation(), (b) -> {
                            e.select();
                            if (FactoryAPIClient.getScreen() != null) FactoryAPIClient.getScreen().onClose();
                        }));
                }

                @Override
                public boolean keyPressed(KeyEvent keyEvent) {
                    if (keyEvent.hasShiftDown() || ControllerBinding.LEFT_BUTTON.state().pressed) {
                        switch (keyEvent.key()) {
                            case 265 -> {
                                int oldFocused = getFocused() == null ? -1 : children().indexOf(getFocused());
                                if (e.canMoveUp()) e.moveUp();
                                if (oldFocused >= 0 && oldFocused < children.size())
                                    PackSelectionScreenMixin.this.setFocused(children().get(oldFocused));
                                return false;
                            }
                            case 264 -> {
                                int oldFocused = getFocused() == null ? -1 : children().indexOf(getFocused());
                                if (e.canMoveDown()) e.moveDown();
                                if (oldFocused >= 0 && oldFocused < children.size())
                                    PackSelectionScreenMixin.this.setFocused(children().get(oldFocused));
                                return false;
                            }
                        }
                    }
                    return super.keyPressed(keyEvent);
                }

                @Override
                protected void updateWidgetNarration(NarrationElementOutput narrationElementOutput) {
                    defaultButtonNarrationText(narrationElementOutput);
                }
            };
            packIds.put(button, e.getId());
            if (!description.isEmpty()) button.setTooltip(Tooltip.create(LegacyRenderUtil.getAppendedComponent(description)));
            list.addRenderable(button);
        });
    }

    @Unique
    private void rememberFocusedPack() {
        if (getFocused() instanceof AbstractButton button) {
            String packId = packIds.get(button);
            if (packId != null) lastFocusedPackId = packId;
        }
    }

    @Unique
    private void restoreFocusedPack() {
        if (lastFocusedPackId == null) return;
        for (RenderableVList list : renderableVLists) {
            for (var renderable : list.renderables) {
                if (renderable instanceof AbstractButton button && lastFocusedPackId.equals(packIds.get(button))) {
                    list.focusRenderable(button);
                    return;
                }
            }
        }
    }

    @Unique
    private boolean legacy$wrapPackFocus(KeyEvent keyEvent) {
        boolean up = keyEvent.key() == InputConstants.KEY_UP;
        boolean down = keyEvent.key() == InputConstants.KEY_DOWN;
        if (!up && !down) return false;
        if (!(getFocused() instanceof GuiEventListener focused)) return false;
        for (RenderableVList list : renderableVLists) {
            int index = list.renderables.indexOf(focused);
            if (index < 0) continue;
            int first = legacy$getPackEdge(list, false);
            int last = legacy$getPackEdge(list, true);
            if (up && index == first) return legacy$focusPack(list, last);
            if (down && index == last) return legacy$focusPack(list, first);
            return false;
        }
        return false;
    }

    @Unique
    private int legacy$getPackEdge(RenderableVList list, boolean last) {
        int start = last ? list.renderables.size() - 1 : 0;
        int step = last ? -1 : 1;
        for (int i = start; i >= 0 && i < list.renderables.size(); i += step) {
            if (list.renderables.get(i) instanceof GuiEventListener) return i;
        }
        return -1;
    }

    @Unique
    private boolean legacy$focusPack(RenderableVList list, int index) {
        if (index < 0 || index >= list.renderables.size()) return false;
        Renderable renderable = list.renderables.get(index);
        if (!(renderable instanceof GuiEventListener listener)) return false;
        if (renderable instanceof AbstractButton button) lastFocusedPackId = packIds.get(button);
        setFocused(listener);
        list.focusRenderable(renderable);
        changeFocus(ComponentPath.path(listener, this));
        return true;
    }


    @Override
    public RenderableVList getRenderableVList() {
        return unselectedPacksList;
    }

    @Override
    public List<RenderableVList> getRenderableVLists() {
        return renderableVLists;
    }

    @Override
    public boolean mouseScrolled(double d, double e/*? if >1.20.1 {*/, double f/*?}*/, double g) {
        RenderableVList vList = getRenderableVListAt(d, e);
        if (vList != null) vList.mouseScrolled(g);
        return super.mouseScrolled(d, e/*? if >1.20.1 {*/, f/*?}*/, g);
    }

    @Override
    public boolean keyPressed(KeyEvent keyEvent) {
        if (legacy$wrapPackFocus(keyEvent)) return true;
        for (RenderableVList renderableVList : getRenderableVLists()) {
            if (renderableVList.keyPressed(keyEvent.key())) return true;
        }
        if (keyEvent.key() == InputConstants.KEY_O) {
            //? if <1.20.5 {
            /*Util.getPlatform().openUri(this.packDir.toUri());
             *///?} else {
            Util.getPlatform().openPath(this.packDir);
            //?}
            return true;
        }
        return super.keyPressed(keyEvent);
    }

    //? if <=1.20.1 {
    /*@Inject(method = "render", at = @At("HEAD"), cancellable = true)
     *///?} else {
    @Override
            //?}
    public void extractRenderState(GuiGraphicsExtractor GuiGraphicsExtractor, int i, int j, float f/*? if <=1.20.1 {*//*, CallbackInfo ci*//*?}*/) {
        //? if <=1.20.1
        /*ci.cancel();*/
        LegacyRenderUtil.renderDefaultBackground(UIAccessor.of(this), GuiGraphicsExtractor, false);
        panel.extractRenderState(GuiGraphicsExtractor, i, j, f);
        FactoryScreenUtil.enableBlend();
        FactoryGuiGraphics.of(GuiGraphicsExtractor).setBlitColor(1.0f, 1.0f, 1.0f, 0.6f);
        FactoryGuiGraphics.of(GuiGraphicsExtractor).blitSprite(LegacySprites.PANEL_RECESS, panel.x + 10, panel.y + 10, 190, 220);
        FactoryGuiGraphics.of(GuiGraphicsExtractor).clearBlitColor();
        FactoryScreenUtil.disableBlend();
        FactoryGuiGraphics.of(GuiGraphicsExtractor).blitSprite(LegacySprites.PANEL_RECESS, panel.x + 210, panel.y + 10, 190, 220);
        GuiGraphicsExtractor.text(this.font, SELECTED_PACK, panel.x + 10 + (190 - font.width(SELECTED_PACK)) / 2, panel.y + 18, CommonColor.GRAY_TEXT.get(), false);
        GuiGraphicsExtractor.text(this.font, AVAILABLE_PACK, panel.x + 210 + (190 - font.width(AVAILABLE_PACK)) / 2, panel.y + 18, CommonColor.GRAY_TEXT.get(), false);
        super.extractRenderState(GuiGraphicsExtractor, i, j, f);
    }
}
