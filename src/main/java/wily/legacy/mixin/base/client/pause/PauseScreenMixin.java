package wily.legacy.mixin.base.client.pause;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
//? if >=26.2 {
import net.minecraft.client.gui.screens.friends.FriendsOverlayScreen;
import net.minecraft.client.gui.screens.options.OnlineOptionsScreen;
//?}
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wily.factoryapi.FactoryAPIClient;
import wily.factoryapi.base.client.UIAccessor;
import wily.legacy.client.LegacyOptions;
import wily.legacy.client.LegacySaveCache;
import wily.legacy.client.control.tooltip.ControlTooltip;
import wily.legacy.client.control.tooltip.ControlTooltipList;
import wily.legacy.client.screen.*;
import wily.legacy.util.LegacyComponents;
import wily.legacy.util.client.LegacyRenderUtil;

import java.util.Collections;
import java.util.List;

@Mixin(PauseScreen.class)
public class PauseScreenMixin extends Screen implements ControlTooltip.Listener, RenderableVList.Access {
    @Unique
    protected RenderableVList renderableVList;
    @Unique
    private List<RenderableVList> renderableVLists;
    private Button leaderboardsButton;
    private Button saveButton;
    protected PauseScreenMixin(Component component) {
        super(component);
    }

    @Override
    public boolean keyPressed(KeyEvent keyEvent) {
        if (renderableVList.keyPressed(keyEvent.key())) return true;
        //? if >=26.2 {
        if (keyEvent.key() == InputConstants.KEY_O) {
            OnlineOptionsScreen.confirmFriendsListEnabled(minecraft, () -> FactoryAPIClient.setScreen(new FriendsOverlayScreen(this)), this);
            return true;
        }
        //?}
        return super.keyPressed(keyEvent);
    }

    //? if >=26.2 {
    @Override
    public void addControlTooltips(ControlTooltipList list) {
        ControlTooltip.setupDefaultScreen(list, this);
        list.add(ControlTooltip.OPTION::get, () -> Component.translatable("gui.friends.open"));
    }
    //?}

    @Unique
    private void setAutoSave(int autoSave, Button button) {
        LegacyOptions.autoSaveInterval.set(autoSave);
        LegacyOptions.autoSaveInterval.save();
        button.setMessage(LegacyOptions.autoSaveInterval.get() > 0 ? LegacyComponents.DISABLE_AUTO_SAVE : LegacyComponents.SAVE_GAME);
    }

    @Unique
    private void startManualSaveFlow(Button button) {
        LegacySaveCache.manualSave = true;
        LegacySaveCache.retakeWorldIcon = true;
        if (LegacyOptions.fakeManualSaveScreen.get()) {
            LegacyLoadingScreen.openFakeManualSaveScreen(PauseScreenMixin.this);
            return;
        }
        FactoryAPIClient.setScreen(new ConfirmationScreen(PauseScreenMixin.this, LegacyComponents.ENABLE_AUTO_SAVE, LegacyComponents.ENABLE_AUTO_SAVE_MESSAGE, b1 -> {
            setAutoSave(1, button);
            FactoryAPIClient.setScreen(PauseScreenMixin.this);
        }));
    }

    @Inject(method = "<init>", at = @At("RETURN"))
    private void initScreen(CallbackInfo ci) {
        renderableVList = new RenderableVList(this).layoutSpacing(l -> LegacyOptions.getUIMode().isSD() ? 4 : 5);
        renderableVLists = Collections.singletonList(renderableVList);
        renderableVList.addRenderables(
                Button.builder(Component.translatable("menu.returnToGame"), button -> {
                    FactoryAPIClient.setScreen(null);
                    this.minecraft.mouseHandler.grabMouse();
                }).build(),
                Button.builder(Component.translatable("menu.options"), button -> FactoryAPIClient.setScreen(new HelpAndOptionsScreen(this))).build(),
                leaderboardsButton = Button.builder(Component.empty(), button -> FactoryAPIClient.setScreen(LeaderboardsScreen.getActualLeaderboardsScreenInstance(this))).build(),
                Button.builder(Component.translatable("gui.advancements"), button -> FactoryAPIClient.setScreen(LegacyAdvancementsScreen.getActualAdvancementsScreenInstance(this))).build()
        );
        if (LegacySaveCache.hasSaveSystem(minecraft))
            renderableVList.addRenderable(saveButton = Button.builder(LegacyOptions.autoSaveInterval.get() > 0 ? LegacyComponents.DISABLE_AUTO_SAVE : LegacyComponents.SAVE_GAME, button -> FactoryAPIClient.setScreen(new ConfirmationScreen(this, LegacyOptions.autoSaveInterval.get() > 0 ? Component.translatable("legacy.menu.disable_autosave_title") : LegacyComponents.SAVE_GAME, LegacyOptions.autoSaveInterval.get() > 0 ? LegacyComponents.DISABLE_AUTO_SAVE_MESSAGE : LegacyComponents.SAVE_GAME_MESSAGE, b -> {
                if (LegacyOptions.autoSaveInterval.get() > 0) {
                    setAutoSave(0, button);
                    FactoryAPIClient.setScreen(PauseScreenMixin.this);
                } else {
                    startManualSaveFlow(button);
                }
            }))).build());
        renderableVList.addRenderable(Button.builder(Component.translatable("menu.quit"), button -> FactoryAPIClient.setScreen(new ExitConfirmationScreen(this))).build());
        /*? if fabric && >=26.1 {*/wily.legacy.client.screen.compat.FlashbackCompat.addBelowRecordingButtons(renderableVList, this);/*?}*/
    }

    //? if >1.20.1 {
    @Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true)
    public void extractBackground(GuiGraphicsExtractor GuiGraphicsExtractor, int i, int j, float f, CallbackInfo ci) {
        ci.cancel();
        LegacyRenderUtil.renderDefaultBackground(UIAccessor.of(this), GuiGraphicsExtractor);
    }
    //?}

    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    public void extractRenderState(GuiGraphicsExtractor GuiGraphicsExtractor, int i, int j, float f, CallbackInfo ci) {
        ci.cancel();
        //? if <=1.20.1
        /*ScreenUtil.renderDefaultBackground(UIAccessor.of(this), GuiGraphicsExtractor);*/
        super.extractRenderState(GuiGraphicsExtractor, i, j, f);
    }

    @Inject(method = "init", at = @At("HEAD"), cancellable = true)
    public void init(CallbackInfo ci) {
        ci.cancel();
        renderableVListInit();
        if (saveButton != null) {
            if (minecraft.isDemo()) saveButton.active = false;
            else if (LegacySaveCache.hasSaveSystem(minecraft))
                setAutoSave(LegacyOptions.autoSaveInterval.get(), saveButton);
        }

        if (leaderboardsButton != null)
            leaderboardsButton.setMessage(LegacyOptions.legacyLeaderboards.get() ? Component.translatable("legacy.menu.leaderboards") : Component.translatable("gui.stats"));

        /*? if fabric && >=26.1 {*/wily.legacy.client.screen.compat.FlashbackCompat.createSideRecordingButtons(this, renderables).forEach(this::addRenderableWidget);/*?}*/
    }

    @Override
    public void initRenderableVListEntry(RenderableVList renderableVList, Renderable renderable) {
        if (renderable instanceof AbstractWidget widget)
            widget.setHeight(UIAccessor.of(this).getInteger("buttonsHeight", 20));
    }

    @Override
    public void renderableVListInit() {
        renderableVList.init(width / 2 - 112, this.height / 3 + 5, 225, 0);
    }

    @Override
    public RenderableVList getRenderableVList() {
        return renderableVList;
    }

    @Override
    public List<RenderableVList> getRenderableVLists() {
        return renderableVLists;
    }
}
