package wily.legacy.client.screen;

import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import com.google.common.cache.RemovalNotification;
import com.google.common.collect.ImmutableList;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.logging.LogUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.CrashReport;
import net.minecraft.SharedConstants;
import net.minecraft.util.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.screens.*;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.storage.LevelStorageException;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.level.storage.LevelSummary;
import net.minecraft.world.level.validation.ContentValidationException;
import net.minecraft.world.level.validation.ForbiddenSymlinkInfo;
import org.apache.commons.io.FileUtils;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import wily.factoryapi.FactoryAPI;
import wily.factoryapi.base.client.FactoryGuiGraphics;
import wily.factoryapi.base.client.UIAccessor;
import wily.legacy.Legacy4J;
import wily.legacy.client.CreateWorldPreload;
import wily.legacy.client.LegacyOptions;
import wily.legacy.client.LegacySaveCache;
import wily.legacy.client.control.tooltip.ControlTooltip;
import wily.legacy.util.LegacyComponents;
import wily.legacy.util.client.LegacyRenderUtil;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

public class SaveRenderableList extends RenderableVList {
    static final Identifier ERROR_HIGHLIGHTED = FactoryAPI.createVanillaLocation("world_list/error_highlighted");
    static final Identifier ERROR = FactoryAPI.createVanillaLocation("world_list/error");
    static final Identifier MARKED_JOIN_HIGHLIGHTED = FactoryAPI.createVanillaLocation("world_list/marked_join_highlighted");
    static final Identifier MARKED_JOIN = FactoryAPI.createVanillaLocation("world_list/marked_join");
    static final Identifier WARNING_HIGHLIGHTED = FactoryAPI.createVanillaLocation("world_list/warning_highlighted");
    static final Identifier WARNING = FactoryAPI.createVanillaLocation("world_list/warning");
    static final Identifier JOIN_HIGHLIGHTED = FactoryAPI.createVanillaLocation("world_list/join_highlighted");
    static final Identifier JOIN = FactoryAPI.createVanillaLocation("world_list/join");
    static final Logger LOGGER = LogUtils.getLogger();
    static final Component FROM_NEWER_TOOLTIP_1 = Component.translatable("selectWorld.tooltip.fromNewerVersion1").withStyle(ChatFormatting.RED);
    static final Component FROM_NEWER_TOOLTIP_2 = Component.translatable("selectWorld.tooltip.fromNewerVersion2").withStyle(ChatFormatting.RED);
    static final Component SNAPSHOT_TOOLTIP_1 = Component.translatable("selectWorld.tooltip.snapshot1").withStyle(ChatFormatting.GOLD);
    static final Component SNAPSHOT_TOOLTIP_2 = Component.translatable("selectWorld.tooltip.snapshot2").withStyle(ChatFormatting.GOLD);
    static final Component WORLD_LOCKED_TOOLTIP = Component.translatable("selectWorld.locked").withStyle(ChatFormatting.RED);
    static final Component WORLD_REQUIRES_CONVERSION = Component.translatable("selectWorld.conversion.tooltip").withStyle(ChatFormatting.RED);
    static final Component WORLD_EXPERIMENTAL = Component.translatable("selectWorld.experimental");
    static final Component INCOMPATIBLE_VERSION_TOOLTIP = Component.translatable("selectWorld.incompatible.tooltip").withStyle(ChatFormatting.RED);
    public static LoadingCache<LevelSummary, Long> sizeCache = CacheBuilder.newBuilder().build(new CacheLoader<>() {
        @Override
        public Long load(LevelSummary key) {
            return FileUtils.sizeOfDirectory(Minecraft.getInstance().getLevelSource().getBaseDir().resolve(key.getLevelId()).toFile());
        }
    });
    private static final LoadingCache<WorldIcon, FaviconTexture> iconCache = CacheBuilder.<WorldIcon, FaviconTexture>newBuilder()
            .maximumSize(128)
            .removalListener((RemovalNotification<WorldIcon, FaviconTexture> notification) -> {
                FaviconTexture icon = notification.getValue();
                if (icon != null) Minecraft.getInstance().execute(icon::close);
            })
            .build(new CacheLoader<>() {
                @Override
                public FaviconTexture load(WorldIcon key) {
                    Minecraft minecraft = Minecraft.getInstance();
                    FaviconTexture icon = FaviconTexture.forWorld(minecraft.getTextureManager(), key.levelId());
                    CompletableFuture.runAsync(() -> loadIcon(minecraft, key, icon), Util.nonCriticalIoPool());
                    return icon;
                }
            });
    @Nullable
    public List<LevelSummary> currentlyDisplayedLevels;
    public boolean firstLoad = true;
    protected Minecraft minecraft;
    private CompletableFuture<List<LevelSummary>> pendingLevels;
    private String filter;

    public SaveRenderableList(UIAccessor accessor) {
        super(accessor);
        layoutSpacing(l -> 0);
        this.minecraft = Minecraft.getInstance();
        this.filter = "";
        reloadSaveList();
    }

    public static void resetIconCache() {
        iconCache.invalidateAll();
    }

    public static FaviconTexture getIcon(LevelSummary summary) {
        return iconCache.getUnchecked(new WorldIcon(summary.getLevelId(), summary.getIcon()));
    }

    private static void loadIcon(Minecraft minecraft, WorldIcon key, FaviconTexture icon) {
        Path iconFile = validateIcon(minecraft, key.path());
        if (iconFile == null) {
            minecraft.execute(() -> {
                if (iconCache.getIfPresent(key) == icon) icon.clear();
            });
            return;
        }
        try (InputStream inputStream = Files.newInputStream(iconFile)) {
            NativeImage image = NativeImage.read(inputStream);
            minecraft.execute(() -> {
                if (iconCache.getIfPresent(key) != icon) {
                    image.close();
                    return;
                }
                try {
                    icon.upload(image);
                } catch (Throwable throwable) {
                    Legacy4J.LOGGER.error("Invalid icon for world {}", key.levelId(), throwable);
                }
            });
        } catch (Throwable throwable) {
            Legacy4J.LOGGER.error("Invalid icon for world {}", key.levelId(), throwable);
        }
    }

    private record WorldIcon(String levelId, Path path) {
    }

    @Nullable
    private static Path validateIcon(Minecraft minecraft, Path iconFile) {
        try {
            BasicFileAttributes attributes = Files.readAttributes(iconFile, BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS);
            if (attributes.isSymbolicLink()) {
                List<ForbiddenSymlinkInfo> links = /*? if >1.20.2 {*/minecraft.directoryValidator().validateSymlink(iconFile)/*?} else {*//*new ArrayList<>()*//*?}*/;
                //? if <=1.20.2
                /*minecraft.getLevelSource().getWorldDirValidator().validateSymlink(iconFile,links);*/
                if (!links.isEmpty()) {
                    Legacy4J.LOGGER.warn("{}", ContentValidationException.getMessage(iconFile, links));
                    return null;
                }
                attributes = Files.readAttributes(iconFile, BasicFileAttributes.class);
            }
            return attributes.isRegularFile() ? iconFile : null;
        } catch (NoSuchFileException noSuchFileException) {
            return null;
        } catch (IOException iOException) {
            Legacy4J.LOGGER.error("could not validate symlink", iOException);
            return null;
        }
    }

    public static void handleLevelLoadFailure(Minecraft minecraft, Component component) {
        minecraft.gui.setScreen(new ConfirmationScreen(new TitleScreen(), Component.translatable("selectWorld.futureworld.error.title"), component, (b) -> {
        }) {
            protected void addButtons() {
                renderableVList.addRenderable(okButton = Button.builder(Component.translatable("gui.ok"), (b) -> onClose()).bounds(panel.x + 15, panel.y + panel.height - 30, 200, 20).build());
            }
        });
    }

    @Nullable
    public List<LevelSummary> pollLevelsIgnoreErrors() {
        try {
            return this.pendingLevels.getNow(null);
        } catch (CancellationException | CompletionException runtimeException) {
            return null;
        }
    }

    void reloadSaveList() {
        this.pendingLevels = this.loadLevels();
    }

    public void updateFilter(String string) {
        if (this.currentlyDisplayedLevels != null && !string.equals(this.filter)) {
            this.fillLevels(string, this.currentlyDisplayedLevels);
        }
        this.filter = string;
    }

    private CompletableFuture<List<LevelSummary>> loadLevels() {
        CompletableFuture<?> createWorldPreload = CreateWorldPreload.whenSettled(minecraft);
        if (currentlyDisplayedLevels == null || currentlyDisplayedLevels.isEmpty() || !createWorldPreload.isDone())
            getScreen(PlayGameScreen.class).isLoading = true;
        LevelStorageSource levelSource = minecraft.getLevelSource();
        Path saves = levelSource.getBaseDir();
        CompletableFuture<List<LevelSummary>> levels = CompletableFuture.supplyAsync(() -> {
            try {
                return levelSource.findLevelCandidates();
            } catch (LevelStorageException exception) {
                throw new CompletionException(exception);
            }
        }, Util.nonCriticalIoPool()).thenComposeAsync(candidates -> candidates.isEmpty()
                ? CompletableFuture.<List<LevelSummary>>completedFuture(List.of())
                : levelSource.loadLevelSummaries(candidates), Util.nonCriticalIoPool());
        levels.thenAcceptAsync(summaries -> refreshSizes(saves, summaries), Util.nonCriticalIoPool());
        CompletableFuture<List<LevelSummary>> handledLevels = levels.handleAsync((summaries, throwable) -> {
            if (throwable == null) return summaries;
            Throwable cause = throwable instanceof CompletionException && throwable.getCause() != null ? throwable.getCause() : throwable;
            if (cause instanceof LevelStorageException exception) {
                Legacy4J.LOGGER.error("Couldn't load level list", exception);
                handleLevelLoadFailure(minecraft, exception.getMessageComponent());
                return List.of();
            }
            minecraft.delayCrash(CrashReport.forThrowable(cause, "Couldn't load level list"));
            return List.of();
        }, minecraft);
        return handledLevels.thenCombine(createWorldPreload, (summaries, unused) -> summaries);
    }

    private static void refreshSizes(Path saves, List<LevelSummary> summaries) {
        for (LevelSummary summary : summaries) {
            sizeCache.put(summary, FileUtils.sizeOfDirectory(saves.resolve(summary.getLevelId()).toFile()));
        }
    }

    public void addCreationButtons() {
        if (!accessor.getBoolean("hasTabList", true))
            getScreen(PlayGameScreen.class).creationList.renderables.forEach(this::addRenderable);
    }

    public void fillLevels(String filter, List<LevelSummary> list) {
        getScreen(PlayGameScreen.class).isLoading = false;
        renderables.clear();
        addCreationButtons();
        if (list != null) {
            filter = filter.toLowerCase(Locale.ROOT);
            for (LevelSummary summary : list) {
                if (!this.filterAccepts(filter, summary)) continue;
                addRenderable(new SaveButton(0, 0, 270, 30, summary));
            }

        }
        this.currentlyDisplayedLevels = list;
        getScreen().triggerImmediateNarration(true);
    }

    @Override
    public void init(String name, int leftPos, int topPos, int listWidth, int listHeight) {
        if (firstLoad) {
            addCreationButtons();
            firstLoad = false;
        }
        super.init(name, leftPos, topPos, listWidth, listHeight);
    }

    private boolean filterAccepts(String string, LevelSummary levelSummary) {
        return levelSummary.getLevelName().toLowerCase(Locale.ROOT).contains(string) || levelSummary.getLevelId().toLowerCase(Locale.ROOT).contains(string);
    }

    public LevelSummary getLevelSummary(int saveButtonIndex) {
        if (currentlyDisplayedLevels != null && renderables.get(saveButtonIndex) instanceof AbstractButton && saveButtonIndex < currentlyDisplayedLevels.size())
            return currentlyDisplayedLevels.get(saveButtonIndex);
        return null;
    }

    public void joinWorld(LevelSummary summary) {
        if (summary.primaryActionActive()) {
            if (summary instanceof LevelSummary.SymlinkLevelSummary) {
                this.minecraft.gui.setScreen(NoticeWithLinkScreen.createWorldSymlinkWarningScreen(() -> {
                    this.minecraft.gui.setScreen(getScreen());
                }));
            } else {
                loadWorld(summary);
            }
        }
    }

    public void loadWorld(LevelSummary summary) {
        SaveRenderableList.this.reloadSaveList();
        if (LegacyOptions.directSaveLoad.get()) {
            if (LegacyOptions.saveCache.get())
                LegacySaveCache.copySaveBtwSources(LoadSaveScreen.getSummaryAccess(Minecraft.getInstance().getLevelSource(), summary), LegacySaveCache.getLevelStorageSource());
            LoadSaveScreen.loadWorld(getScreen(), minecraft, LegacySaveCache.getLevelStorageSource(), summary);
        } else minecraft.gui.setScreen(new LoadSaveScreen(getScreen(), summary, LegacySaveCache.getLevelStorageSource()) {
            @Override
            public void completeLoad() {
                if (LegacyOptions.saveCache.get())
                    LegacySaveCache.copySaveBtwSources(LoadSaveScreen.getSummaryAccess(Minecraft.getInstance().getLevelSource(), summary), LegacySaveCache.currentWorldSource);
                super.completeLoad();
            }
        });
    }

    public void deleteSave(LevelSummary summary) {
        LevelStorageSource levelStorageSource = this.minecraft.getLevelSource();
        String string = summary.getLevelId();
        try (LevelStorageSource.LevelStorageAccess levelStorageAccess = levelStorageSource.createAccess(string)) {
            levelStorageAccess.deleteLevel();
            renderables.removeIf(renderable -> renderable instanceof SaveButton button && button.summary.getLevelId().equals(string));
            iconCache.invalidate(new WorldIcon(string, summary.getIcon()));
            sizeCache.invalidate(summary);
            try (LevelStorageSource.LevelStorageAccess currentAccess = LegacySaveCache.currentWorldSource.createAccess(string)) {
                currentAccess.deleteLevel();
            } catch (IOException _) {
            }
        } catch (IOException iOException) {
            SystemToast.onWorldDeleteFailure(this.minecraft, string);
            LOGGER.error("Failed to delete world {}", string, iOException);
        }

        reloadSaveList();
        minecraft.gui.setScreen(getScreen());
    }

    public class SaveButton extends IconButton implements ControlTooltip.ActionHolder {
        public final LevelSummary summary;

        public SaveButton(int i, int j, int k, int l, LevelSummary summary) {
            super(SaveRenderableList.this, i, j, k, l, Component.literal(summary.getLevelName()));
            this.summary = summary;
        }

        @Override
        public void onPress(InputWithModifiers input) {
            joinWorld(summary);
        }

        @Override
        public void onClick(MouseButtonEvent event, boolean bl) {
            if (summary.isDisabled()) return;
            boolean hoverIcon = LegacyRenderUtil.isMouseOver(event.x(), event.y(), getX() + 5, getY() + 5, 20, height);
            if (hoverIcon || isFocused()) onPress(event);
        }

        @Override
        public boolean keyPressed(KeyEvent keyEvent) {
            if (keyEvent.key() == InputConstants.KEY_O) {
                minecraft.gui.setScreen(new SaveOptionsScreen(getScreen(PlayGameScreen.class), summary));
                getScreen().setFocused(this);
                return true;
            }
            return super.keyPressed(keyEvent);
        }

        @Override
        protected MutableComponent createNarrationMessage() {
            MutableComponent component = Component.translatable("narrator.select.world_info", summary.getLevelName(), new Date(summary.getLastPlayed()).toString(), summary.getInfo());
            if (summary.isLocked()) {
                component = CommonComponents.joinForNarration(component, WORLD_LOCKED_TOOLTIP);
            }
            if (summary.isExperimental()) {
                component = CommonComponents.joinForNarration(component, WORLD_EXPERIMENTAL);
            }
            return Component.translatable("narrator.select", component);
        }

        @Override
        public void renderIcon(GuiGraphicsExtractor GuiGraphicsExtractor, int mouseX, int mouseY, int x, int y, int width, int height) {
            FactoryGuiGraphics.of(GuiGraphicsExtractor).blit(getIcon(summary).textureLocation(), getX() + x, getY() + y, 0, 0, width, height, width, height);
        }

        @Override
        public void renderIconHighlight(GuiGraphicsExtractor GuiGraphicsExtractor, int mouseX, int mouseY, int x, int y, int width, int height) {
            super.renderIconHighlight(GuiGraphicsExtractor, mouseX, mouseY, x, y, width, height);

            boolean hoverIcon = LegacyRenderUtil.isMouseOver(mouseX, mouseY, getX() + x, getY() + y, width, height);
            Identifier resourceLocation = hoverIcon ? JOIN_HIGHLIGHTED : JOIN;
            Identifier resourceLocation2 = hoverIcon ? WARNING_HIGHLIGHTED : WARNING;
            Identifier resourceLocation3 = hoverIcon ? ERROR_HIGHLIGHTED : ERROR;
            Identifier resourceLocation4 = hoverIcon ? MARKED_JOIN_HIGHLIGHTED : MARKED_JOIN;
            if (summary instanceof LevelSummary.SymlinkLevelSummary/*? if >=1.20.3 {*/ || summary instanceof LevelSummary.CorruptedLevelSummary/*?}*/) {
                FactoryGuiGraphics.of(GuiGraphicsExtractor).blitSprite(resourceLocation3, getX() + x, getY() + y, width, height);
                FactoryGuiGraphics.of(GuiGraphicsExtractor).blitSprite(resourceLocation4, getX() + x, getY() + y, width, height);
                return;
            }
            if (summary.isLocked()) {
                FactoryGuiGraphics.of(GuiGraphicsExtractor).blitSprite(resourceLocation3, getX() + x, getY() + y, width, height);
                if (hoverIcon) {
                    GuiGraphicsExtractor.setTooltipForNextFrame(minecraft.font, minecraft.font.split(WORLD_LOCKED_TOOLTIP, 175), mouseX, mouseY);
                }
            } else if (summary.requiresManualConversion()) {
                FactoryGuiGraphics.of(GuiGraphicsExtractor).blitSprite(resourceLocation3, getX() + x, getY() + y, width, height);
                if (hoverIcon) {
                    GuiGraphicsExtractor.setTooltipForNextFrame(minecraft.font, minecraft.font.split(WORLD_REQUIRES_CONVERSION, 175), mouseX, mouseY);
                }
            } else if (!summary.isCompatible()) {
                FactoryGuiGraphics.of(GuiGraphicsExtractor).blitSprite(resourceLocation3, getX() + x, getY() + y, width, height);
                if (hoverIcon) {
                    GuiGraphicsExtractor.setTooltipForNextFrame(minecraft.font, minecraft.font.split(INCOMPATIBLE_VERSION_TOOLTIP, 175), mouseX, mouseY);
                }
            } else if (summary./*? if >1.20.2 {*/shouldBackup/*?} else {*//*markVersionInList*//*?}*/()) {
                FactoryGuiGraphics.of(GuiGraphicsExtractor).blitSprite(resourceLocation4, getX() + x, getY() + y, width, height);
                if (summary./*? if >1.20.2 {*/isDowngrade/*?} else {*//*requiresManualConversion*//*?}*/()) {
                    FactoryGuiGraphics.of(GuiGraphicsExtractor).blitSprite(resourceLocation3, getX() + x, getY() + y, width, height);
                    if (hoverIcon) {
                        GuiGraphicsExtractor.setTooltipForNextFrame(minecraft.font, ImmutableList.of(FROM_NEWER_TOOLTIP_1.getVisualOrderText(), FROM_NEWER_TOOLTIP_2.getVisualOrderText()), mouseX, mouseY);
                    }
                } else if (!SharedConstants.getCurrentVersion().stable()) {
                    FactoryGuiGraphics.of(GuiGraphicsExtractor).blitSprite(resourceLocation2, getX() + x, getY() + y, width, height);
                    if (hoverIcon) {
                        GuiGraphicsExtractor.setTooltipForNextFrame(minecraft.font, ImmutableList.of(SNAPSHOT_TOOLTIP_1.getVisualOrderText(), SNAPSHOT_TOOLTIP_2.getVisualOrderText()), mouseX, mouseY);
                    }
                }
            } else {
                FactoryGuiGraphics.of(GuiGraphicsExtractor).blitSprite(resourceLocation, getX() + x, getY() + y, width, height);
            }
        }

        @Override
        public @Nullable Component getAction(Object context) {
            return context instanceof KeyContext c ? c.key() == InputConstants.KEY_O && isFocused() ? LegacyComponents.SAVE_OPTIONS : ControlTooltip.getSelectAction(this, c) : null;
        }
    }

}
