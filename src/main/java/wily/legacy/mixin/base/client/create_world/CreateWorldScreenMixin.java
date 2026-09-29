package wily.legacy.mixin.base.client.create_world;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.ChatFormatting;
import net.minecraft.CrashReport;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.GenericMessageScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.*;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.WorldLoader;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.level.storage.LevelDataAndDimensions;
import net.minecraft.world.level.levelgen.WorldGenSettings;
import net.minecraft.world.level.levelgen.presets.WorldPreset;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import org.apache.commons.io.FileUtils;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import wily.factoryapi.FactoryAPIPlatform;
import wily.factoryapi.base.Bearer;
import wily.factoryapi.base.client.UIAccessor;
import wily.legacy.Legacy4J;
import wily.legacy.Legacy4JClient;
import wily.legacy.client.*;
import wily.legacy.client.control.tooltip.ControlTooltip;
import wily.legacy.client.control.tooltip.ControlTooltipList;
import wily.legacy.client.control.tooltip.ControlTooltipRenderer;
import wily.legacy.client.control.tooltip.ControlTooltips;
import wily.legacy.client.screen.*;
import wily.legacy.util.client.LegacyRenderUtil;
import wily.legacy.util.client.LegacySoundUtil;
import wily.legacy.world.PlayerTrustAdmin;
import wily.legacy.world.SeedStart;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;

@Mixin(CreateWorldScreen.class)
public abstract class CreateWorldScreenMixin extends Screen implements ControlTooltip.Listener {
    @Shadow
    @Final
    private static Component GAME_MODEL_LABEL;
    @Shadow
    @Final
    private static Component NAME_LABEL;
    protected Bearer<Boolean> trustPlayers = Bearer.of(true);
    @Unique
    private final Bearer<BlockPos> legacy$seedStart = Bearer.of(null);
    protected Bearer<ResourceKey<WorldPreset>> legacyBiomeScale = Bearer.of(WorldPresets.NORMAL);
    protected Panel panel;
    protected PublishScreen publishScreen;
    protected TickBox onlineTickBox;
    protected PackAlbum.Selector resourceAlbumSelector;
    @Unique
    private boolean legacy$restoreAllowCommandsAfterGameModeChange;
    @Unique
    private boolean legacy$restoringAllowCommands;
    @Unique
    private boolean legacy$preservedAllowCommands;
    @Unique
    private boolean legacy$preparingRemoteResourceAlbum;
    @Unique
    private boolean legacy$resourceAlbumPrepared;
    @Unique
    private static final AtomicReference<CompletableFuture<WorldCreationContext>> legacy$worldCreationPreload = new AtomicReference<>();
    @Unique
    private static final AtomicBoolean legacy$openingWorldCreation = new AtomicBoolean();
    @Shadow
    @Final
    private WorldCreationUiState uiState;
    protected CreateWorldScreenMixin(Component component) {
        super(component);
    }

    @Inject(method = "createNewWorldDirectory", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/storage/LevelStorageSource;createAccess(Ljava/lang/String;)Lnet/minecraft/world/level/storage/LevelStorageSource$LevelStorageAccess;"))
    private /*? >=1.21.2 {*/ static/*?}*/ void createNewWorldDirectory(/*? >=1.21.2 {*/Minecraft minecraft, String string, @Nullable Path path, /*?}*/CallbackInfoReturnable<Optional<LevelStorageSource.LevelStorageAccess>> cir) {
        if (!LegacyOptions.saveCache.get()) return;
        try {
            LevelStorageSource.LevelStorageAccess access = LegacySaveCache.currentWorldSource.createAccess(/*? <1.21.2 {*//*uiState.getTargetFolder()*//*?} else {*/string/*?}*/);
            Path levelDirectory = LegacySaveCache.getLevelDirectory(access);
            access.close();
            if (Files.exists(levelDirectory))
                FileUtils.deleteDirectory(levelDirectory.toFile());
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    @ModifyExpressionValue(method = "createNewWorldDirectory", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;getLevelSource()Lnet/minecraft/world/level/storage/LevelStorageSource;"))
    private /*? if >=1.21.2 {*/ static/*?}*/ LevelStorageSource createNewWorldDirectory(LevelStorageSource original) {
        return LegacyOptions.saveCache.get() ? LegacySaveCache.currentWorldSource : original;
    }

    @Shadow
    public abstract void popScreen();

    @Shadow
    protected abstract void onCreate();

    @Inject(method = "openCreateWorldScreen", at = @At("HEAD"), cancellable = true)
    private static void legacy$usePreloadedWorldCreation(Minecraft minecraft, Runnable runnable, Function<WorldLoader.DataLoadContext, WorldGenSettings> settingsFactory, WorldCreationContextMapper contextMapper, ResourceKey<WorldPreset> preset, CreateWorldCallback callback, CallbackInfo ci) {
        if (!WorldPresets.NORMAL.equals(preset)) return;
        if (PlayGameScreen.isPreloadingCreateWorld()) {
            if (legacy$getWorldCreationPreload() != null) ci.cancel();
            return;
        }
        if (!legacy$openingWorldCreation.compareAndSet(false, true)) {
            ci.cancel();
            return;
        }
        CompletableFuture<WorldCreationContext> future = legacy$getWorldCreationPreload();
        if (future == null) {
            legacy$openingWorldCreation.set(false);
            return;
        }
        legacy$openWorldCreationWhenReady(minecraft, runnable, preset, callback, future);
        ci.cancel();
    }

    @Redirect(method = "openCreateWorldScreen", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/worldselection/CreateWorldScreen;queueLoadScreen(Lnet/minecraft/client/Minecraft;Lnet/minecraft/network/chat/Component;)V"))
    private static void legacy$showWorldPreparationScreen(Minecraft targetMinecraft, Component component, Minecraft minecraft, Runnable runnable, Function<WorldLoader.DataLoadContext, WorldGenSettings> settingsFactory, WorldCreationContextMapper contextMapper, ResourceKey<WorldPreset> preset, CreateWorldCallback callback) {
        if (!PlayGameScreen.isPreloadingCreateWorld() || !WorldPresets.NORMAL.equals(preset)) {
            targetMinecraft.setScreenAndShow(new GenericMessageScreen(component));
        }
    }

    @ModifyArg(method = "openCreateWorldScreen", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/WorldLoader;load(Lnet/minecraft/server/WorldLoader$InitConfig;Lnet/minecraft/server/WorldLoader$WorldDataSupplier;Lnet/minecraft/server/WorldLoader$ResultFactory;Ljava/util/concurrent/Executor;Ljava/util/concurrent/Executor;)Ljava/util/concurrent/CompletableFuture;"), index = 4)
    private static Executor legacy$queuePreloadApply(Executor executor) {
        return PlayGameScreen.isPreloadingCreateWorld() && executor instanceof Minecraft minecraft ? minecraft::schedule : executor;
    }

    @Inject(method = "openCreateWorldScreen", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;managedBlock(Ljava/util/function/BooleanSupplier;)V"), cancellable = true)
    private static void legacy$avoidBlockingWorldCreation(Minecraft minecraft, Runnable runnable, Function<WorldLoader.DataLoadContext, WorldGenSettings> settingsFactory, WorldCreationContextMapper contextMapper, ResourceKey<WorldPreset> preset, CreateWorldCallback callback, CallbackInfo ci, @Local CompletableFuture<WorldCreationContext> future) {
        if (!WorldPresets.NORMAL.equals(preset)) return;
        if (PlayGameScreen.isPreloadingCreateWorld()) {
            if (legacy$worldCreationPreload.compareAndSet(null, future)) {
                PlayGameScreen.setCreateWorldPreload(future);
                future.whenComplete((context, throwable) -> {
                    if (throwable != null) legacy$worldCreationPreload.compareAndSet(future, null);
                });
            }
        } else {
            legacy$openingWorldCreation.set(true);
            legacy$openWorldCreationWhenReady(minecraft, runnable, preset, callback, future);
        }
        ci.cancel();
    }

    @Unique
    private static CompletableFuture<WorldCreationContext> legacy$getWorldCreationPreload() {
        while (true) {
            CompletableFuture<WorldCreationContext> future = legacy$worldCreationPreload.get();
            if (future == null) return null;
            if (!future.isCancelled() && !future.isCompletedExceptionally()) return future;
            if (legacy$worldCreationPreload.compareAndSet(future, null)) return null;
        }
    }

    @Unique
    private static void legacy$openWorldCreationWhenReady(Minecraft minecraft, Runnable runnable, ResourceKey<WorldPreset> preset, CreateWorldCallback callback, CompletableFuture<WorldCreationContext> future) {
        future.thenAcceptAsync(context -> {
            legacy$openingWorldCreation.set(false);
            minecraft.gui.setScreen(new CreateWorldScreen(minecraft, runnable, context, Optional.of(preset), OptionalLong.empty(), callback));
        }, minecraft).exceptionallyAsync(throwable -> {
            legacy$openingWorldCreation.set(false);
            minecraft.delayCrash(CrashReport.forThrowable(throwable, "Couldn't prepare world creation"));
            return null;
        }, minecraft);
    }

    private CreateWorldScreen self() {
        return (CreateWorldScreen) (Object) this;
    }

    @Inject(method = "<init>", at = @At("RETURN"))
    public void initReturn(Minecraft minecraft, Runnable runnable, WorldCreationContext worldCreationContext, Optional optional, OptionalLong optionalLong, CreateWorldCallback createWorldCallback, CallbackInfo ci     /*? if >=1.21.2 {*/  /*?}*/) {
        LegacyOptions.resetAdvancedWorldOptions();
        uiState.setDifficulty(LegacyOptions.createWorldDifficulty.get());
        panel = Panel.createPanel(this, p -> (width - (p.width + (LegacyRenderUtil.hasTooltipBoxes(UIAccessor.of(this)) ? PackAlbum.Selector.getDefaultWidth() : 0))) / 2, p -> (height - p.height) / 2, 245, 228);
        resourceAlbumSelector = PackAlbum.Selector.creationResources(panel.x + 13, panel.y + 106, 220, 45, !LegacyRenderUtil.hasTooltipBoxes());
        publishScreen = new PublishScreen(this, uiState.getGameMode().gameType);
        legacyBiomeScale.set(WorldMoreOptionsScreen.getLegacyBiomeScalePreset(uiState.getWorldType().preset()));
        if (uiState.getSeed().isBlank()) uiState.setSeed("");
    }

    @Override
    public void addControlTooltips(ControlTooltipList list) {
        ControlTooltip.setupDefaultScreen(list, this);
        OptionsScreen.setupSelectorControlTooltips(list, this);
    }

    @Inject(method = "init", at = @At("HEAD"), cancellable = true)
    public void init(CallbackInfo ci) {
        ci.cancel();
        UIAccessor accessor = UIAccessor.of(this);
        panel.init();
        int layoutX = accessor.getInteger("layout.x", panel.x + 13);
        int layoutWidth = accessor.getInteger("layout.width", 220);
        addRenderableOnly(panel);
        EditBox nameEdit = new EditBox(font, layoutX, panel.y + 25, layoutWidth, 20, Component.translatable("selectWorld.enterName"));
        nameEdit.setValue(uiState.getName());
        nameEdit.setResponder(uiState::setName);
        uiState.addListener(worldCreationUiState -> nameEdit.setTooltip(Tooltip.create(Component.translatable("selectWorld.targetFolder", Component.literal(worldCreationUiState.getTargetFolder()).withStyle(ChatFormatting.ITALIC)))));
        setInitialFocus(nameEdit);
        addRenderableWidget(accessor.putWidget("nameEditBox", nameEdit));
        LegacySliderButton<WorldCreationUiState.SelectedGameMode> gameModeButton = addRenderableWidget(accessor.putWidget("gameTypeSlider", new LegacySliderButton<>(layoutX, panel.y + 51, layoutWidth, 16, b -> b.getDefaultMessage(GAME_MODEL_LABEL, b.getObjectValue().displayName), b -> Tooltip.create(uiState.getGameMode().getInfo()), uiState.getGameMode(), () -> List.of(WorldCreationUiState.SelectedGameMode.SURVIVAL, WorldCreationUiState.SelectedGameMode.HARDCORE, WorldCreationUiState.SelectedGameMode.CREATIVE), b -> {
            if (LegacyOptions.useLegacyWorldOptions()) {
                legacy$preservedAllowCommands = uiState./*? if <1.20.5 {*//*isAllowCheats*//*?} else {*/isAllowCommands/*?}*/();
                legacy$restoreAllowCommandsAfterGameModeChange = true;
            }
            uiState.setGameMode(b.getObjectValue());
        }, uiState::getGameMode)));
        uiState.addListener(worldCreationUiState -> gameModeButton.active = !worldCreationUiState.isDebug());
        uiState.addListener(worldCreationUiState -> {
            if (!legacy$restoreAllowCommandsAfterGameModeChange || legacy$restoringAllowCommands) return;
            legacy$restoringAllowCommands = true;
            uiState./*? if <1.20.5 {*//*setAllowCheats*//*?} else {*/setAllowCommands/*?}*/(legacy$preservedAllowCommands);
            legacy$restoreAllowCommandsAfterGameModeChange = false;
            legacy$restoringAllowCommands = false;
        });
        LegacySliderButton<Difficulty> difficultyButton = addRenderableWidget(accessor.putWidget("difficultySlider", new LegacySliderButton<>(layoutX, panel.y + 77, layoutWidth, 16, b -> b.getDefaultMessage(Component.translatable("options.difficulty"), b.getObjectValue().getDisplayName()), b -> Tooltip.create(uiState.getDifficulty().getInfo()), uiState.getDifficulty(), () -> Arrays.asList(Difficulty.values()), b -> uiState.setDifficulty(b.getObjectValue()), uiState::getDifficulty)));
        uiState.addListener(worldCreationUiState -> {
            difficultyButton.updateValue();
            difficultyButton.updateMessage();
            difficultyButton.active = !uiState.isHardcore();
        });

        addRenderableWidget(accessor.putWidget("moreOptionsButton", Button.builder(Component.translatable("createWorld.tab.more.title"), button -> minecraft.gui.setScreen(new WorldMoreOptionsScreen(self(), trustPlayers, Bearer.of(() -> publishScreen.publish, b -> publishScreen.publish = b), legacyBiomeScale, legacy$seedStart))).bounds(layoutX, panel.y + 172, layoutWidth, 20).build()));
        addRenderableWidget(accessor.putWidget("createButton", Button.builder(Component.translatable("selectWorld.create"), button -> legacy$createWorld()).bounds(layoutX, panel.y + 197, layoutWidth, 20).build()));
        onlineTickBox = addRenderableWidget(accessor.putWidget("onlineTickBox", new TickBox(layoutX + 1, panel.y + 155, layoutWidth, publishScreen.publish, b -> PublishScreen.getPublishComponent(), b -> PublishScreen.getPublishTooltip(), button -> {
            if (LegacyOptions.useLegacyWorldOptions()) {
                if (button.selected) publishScreen.setGameType(uiState.getGameMode().gameType);
                publishScreen.publish = button.selected;
                return;
            }
            if (!button.selected) {
                publishScreen.publish = false;
                return;
            }
            publishScreen.setGameType(uiState.getGameMode().gameType);
            minecraft.gui.setScreen(publishScreen);
        }, () -> publishScreen.publish)));
        resourceAlbumSelector.setX(layoutX);
        resourceAlbumSelector.setY(panel.y + 106);
        resourceAlbumSelector.setWidth(layoutWidth);
        addRenderableWidget(accessor.putWidget("resourceAlbumSelector", resourceAlbumSelector));
        resourceAlbumSelector.hasTooltip = !LegacyRenderUtil.hasTooltipBoxes(UIAccessor.of(this));
        this.uiState.onChanged();
    }

    @Inject(method = "repositionElements", at = @At("HEAD"), cancellable = true)
    public void repositionElements(CallbackInfo ci) {
        rebuildWidgets();
        ci.cancel();
    }

    @Inject(method = "createWorldAndCleanup", at = @At("RETURN"))
    private void onCreate(CallbackInfo ci) {
        resourceAlbumSelector.applyChanges(!legacy$resourceAlbumPrepared);
        legacy$resourceAlbumPrepared = false;
        Legacy4JClient.serverPlayerJoinConsumer = s -> {
            MinecraftServer server = FactoryAPIPlatform.getEntityServer(s);
            PlayerTrustAdmin.setTrustPlayers(server, trustPlayers.get());
            server.getPlayerList().sendPlayerPermissionLevel(s);
            publishScreen.setGameType(uiState.getGameMode().gameType);
            publishScreen.publish((IntegratedServer) server);
            LegacyClientWorldSettings.of(minecraft.getSingleplayerServer().getWorldData()).setSelectedResourceAlbum(resourceAlbumSelector.getSelectedAlbum());
        };
    }

    @Inject(method = "createWorldAndCleanup", at = @At("HEAD"))
    private void setSeedStart(CallbackInfo ci, @Local(argsOnly = true) LevelDataAndDimensions.WorldDataAndGenSettings worldData) {
        ((SeedStart) worldData.data()).setSeedStart(legacy$seedStart.get());
    }

    @Unique
    private void legacy$createWorld() {
        if (legacy$preparingRemoteResourceAlbum) return;
        legacy$resourceAlbumPrepared = false;
        Optional<CompletableFuture<PackAlbum>> install = RemoteResourceAlbums.install(resourceAlbumSelector.getSelectedAlbum());
        if (install.isEmpty()) {
            onCreate();
            return;
        }
        legacy$preparingRemoteResourceAlbum = true;
        LegacyLoadingScreen loadingScreen = new LegacyLoadingScreen();
        loadingScreen.setGenericLoading(true);
        loadingScreen.setBlackBackground(true);
        minecraft.gui.setScreen(loadingScreen);
        install.get().whenComplete((installedAlbum, throwable) -> minecraft.execute(() -> {
            if (throwable != null || installedAlbum == null) {
                legacy$finishRemoteResourceAlbum(throwable == null ? new IOException("Failed to install resource pack") : throwable);
                return;
            }
            try {
                minecraft.getResourcePackRepository().reload();
                resourceAlbumSelector.selectAlbum(installedAlbum);
                resourceAlbumSelector.applyChanges(false);
                PackAlbum.updateSavedResourcePacks();
                minecraft.reloadResourcePacks().whenComplete((unused, reloadThrowable) -> minecraft.execute(() -> legacy$finishRemoteResourceAlbum(reloadThrowable)));
            } catch (Throwable preparationThrowable) {
                legacy$finishRemoteResourceAlbum(preparationThrowable);
            }
        }));
    }

    @Unique
    private void legacy$finishRemoteResourceAlbum(@Nullable Throwable throwable) {
        legacy$preparingRemoteResourceAlbum = false;
        if (throwable != null) {
            Legacy4J.LOGGER.warn("Failed to prepare remote resource album before world creation", throwable);
            minecraft.gui.setScreen(self());
            return;
        }
        legacy$resourceAlbumPrepared = true;
        onCreate();
    }

    @ModifyExpressionValue(method = "createNewWorld", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;createWorldOpenFlows()Lnet/minecraft/client/gui/screens/worldselection/WorldOpenFlows;"))
    private WorldOpenFlows createNewWorld(WorldOpenFlows original) {
        return LegacyOptions.saveCache.get() ? new WorldOpenFlows(minecraft, LegacySaveCache.currentWorldSource) : original;
    }

    //? if >1.20.1 {
    @Override
    public void extractBackground(GuiGraphicsExtractor GuiGraphicsExtractor, int i, int j, float f) {
    }
    //?}

    @Override
    public boolean mouseScrolled(double d, double e/*? if >1.20.1 {*/, double f/*?}*/, double g) {
        if (resourceAlbumSelector.scrollableRenderer.mouseScrolled(g)) return true;
        return super.mouseScrolled(d, e/*? if >1.20.1 {*/, f/*?}*/, g);
    }

    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    public void extractRenderState(GuiGraphicsExtractor GuiGraphicsExtractor, int i, int j, float f, CallbackInfo ci) {
        ci.cancel();
        if (onlineTickBox != null) onlineTickBox.updateValue();
        LegacyRenderUtil.renderDefaultBackground(UIAccessor.of(this), GuiGraphicsExtractor, false);
        resourceAlbumSelector.renderTooltipBox(GuiGraphicsExtractor, panel);
        super.extractRenderState(GuiGraphicsExtractor, i, j, f);
        if (LegacyOptions.useLegacyWorldOptions()) GuiGraphicsExtractor.deferredTooltip = null;
        UIAccessor accessor = UIAccessor.of(this);
        GuiGraphicsExtractor.pose().pushMatrix();
        GuiGraphicsExtractor.pose().translate(accessor.getInteger("nameLabel.x", panel.x + 14), accessor.getInteger("nameLabel.y", panel.y + 15));
        if (LegacyOptions.getUIMode().isSD()) GuiGraphicsExtractor.pose().scale(0.5f, 0.5f);
        GuiGraphicsExtractor.text(font, NAME_LABEL, 0, 0, CommonColor.GRAY_TEXT.get(), false);
        GuiGraphicsExtractor.pose().popMatrix();
    }

    @Override
    public boolean keyPressed(KeyEvent keyEvent) {
        if (keyEvent.key() == InputConstants.KEY_O && LegacyOptions.revealAdvancedWorldOptions()) {
            onlineTickBox.setMessage(PublishScreen.getPublishComponent());
            onlineTickBox.updateMessage();
            return true;
        }
        return super.keyPressed(keyEvent);
    }

    @Override
    public void onClose() {
        LegacySoundUtil.playBackSound();
        popScreen();
    }
}
