package wily.legacy.client.screen;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.DataResult;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.TextAlignment;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.layouts.LayoutElement;
import net.minecraft.client.gui.screens.packs.PackSelectionScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.PresetEditor;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRuleCategory;
import net.minecraft.world.level.gamerules.GameRuleTypeVisitor;
import net.minecraft.world.level.gamerules.GameRuleMap;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.level.levelgen.presets.WorldPreset;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.storage.LevelResource;
import wily.factoryapi.base.Bearer;
import wily.factoryapi.base.client.DatapackRepositoryAccessor;
import wily.factoryapi.base.client.SimpleLayoutRenderable;
import wily.legacy.client.LegacyOptions;
import wily.legacy.client.LegacySaveCache;
import wily.legacy.client.control.tooltip.CommonIcon;
import wily.legacy.client.control.tooltip.ControlTooltip;
import wily.legacy.client.control.tooltip.ControlTooltipList;
import wily.legacy.init.LegacyGameRules;
import wily.legacy.mixin.base.GameRuleCategoryAccessor;
import wily.legacy.mixin.base.client.AbstractWidgetAccessor;
import wily.legacy.util.LegacyComponents;
import wily.legacy.util.client.LegacyRenderUtil;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Collectors;

public class WorldMoreOptionsScreen extends PanelVListScreen implements ControlTooltip.Listener, DatapackRepositoryAccessor {
    public static final Component ENTER_SEED = Component.translatable("selectWorld.enterSeed");
    public static final Component SEED_INFO = Component.translatable("selectWorld.seedInfo");
    public static final Component ENTER_SEED_DESCRIPTION = Component.translatable("legacy.menu.selectWorld.enterSeed.description");
    private static final List<ResourceKey<WorldPreset>> LEGACY_BIOME_SCALE_PRESETS = List.of(WorldPresets.NORMAL, WorldPresets.LARGE_BIOMES);
    private static final List<GameRule<Boolean>> HOST_PRIVILEGES_GATED_RULES = List.of(
            GameRules.ADVANCE_TIME,
            GameRules.ADVANCE_WEATHER,
            GameRules.KEEP_INVENTORY,
            GameRules.SPAWN_MOBS,
            GameRules.MOB_GRIEFING
    );
    protected final TabList tabList = new TabList(accessor).add(LegacyTabButton.Type.LEFT, Component.translatable("createWorld.tab.world.title"), t -> rebuildWidgets()).add(LegacyTabButton.Type.RIGHT, Component.translatable("legacy.menu.game_options"), t -> rebuildWidgets());

    protected final RenderableVList gameRenderables = new RenderableVList(accessor);
    protected final List<Runnable> hostPrivilegesStateUpdaters = new ArrayList<>();
    protected final java.util.Map<GameRule<Boolean>, Boolean> hostPrivilegesRuleSnapshot = new java.util.HashMap<>();
    protected Boolean lastHostPrivilegesState = null;

    protected final Panel tooltipBox = Panel.tooltipBoxOf(panel, () -> LegacyOptions.getUIMode().isSD() ? 106 : 188);
    protected ScrollableRenderer scrollableRenderer = new ScrollableRenderer(new LegacyScrollRenderer());
    protected Runnable onClose = () -> {
    };
    protected final Supplier<WorldMoreOptionsScreen> advancedOptionsScreen;
    private final Bearer<BlockPos> seedStart;

    public WorldMoreOptionsScreen(CreateWorldScreen parent, Bearer<Boolean> trustPlayers, Bearer<Boolean> onlineGame, Bearer<ResourceKey<WorldPreset>> biomeScale, Bearer<BlockPos> seedStart) {
        super(parent, 244, 199, Component.translatable("createWorld.tab.more.title"));
        this.seedStart = seedStart;
        advancedOptionsScreen = () -> new WorldMoreOptionsScreen(parent, trustPlayers, onlineGame, biomeScale, seedStart);
        renderableVLists.add(gameRenderables);
        if (LegacyOptions.useLegacyWorldOptions()) {
            initLegacyCreateWorldOptions(parent, trustPlayers, onlineGame, biomeScale);
        } else {
            initDefaultCreateWorldOptions(parent, trustPlayers);
        }
        parent.getUiState().onChanged();
    }

    private void initDefaultCreateWorldOptions(CreateWorldScreen parent, Bearer<Boolean> trustPlayers) {
        addSeedOptions(parent);
        renderableVList.addCategory(Component.translatable("selectWorld.mapType"));
        renderableVList.addRenderable(new LegacySliderButton<>(0, 0, 0, 16,
                s -> s.getObjectValue().describePreset(),
                b -> Tooltip.create(LegacyComponents.getWorldTypeDescription(b.getObjectValue().preset())),
                parent.getUiState().getWorldType(),
                () -> CycleButton.DEFAULT_ALT_LIST_SELECTOR.getAsBoolean() ? parent.getUiState().getAltPresetList()
                        : parent.getUiState().getNormalPresetList(),
                b -> parent.getUiState().setWorldType(b.objectValue)));
        Button customizeButton = createCustomizeButton(parent);
        renderableVList.addRenderable(customizeButton);
        renderableVList.addRenderable(new TickBox(0, 0, parent.getUiState().isGenerateStructures(), b -> Component.translatable("selectWorld.mapFeatures"), b -> Tooltip.create(Component.translatable("selectWorld.mapFeatures.info")), b -> parent.getUiState().setGenerateStructures(b.selected)));
        renderableVList.addRenderable(new TickBox(0, 0, parent.getUiState().isBonusChest(), b -> Component.translatable("selectWorld.bonusItems"), b -> Tooltip.create(Component.translatable("legacy.menu.selectWorld.bonusItems.description")), b -> parent.getUiState().setBonusChest(b.selected)));
        renderableVList.addRenderable(SimpleLayoutRenderable.create(0, 9, r -> ((GuiGraphicsExtractor, i, j, f) -> {
        })));
        TickBox hostPrivileges = createHostPrivilegesTickBox(parent);
        GameRules gameRules = parent.getUiState().getGameRules();
        Pair<Path, PackRepository> pair = parent.getDataPackSelectionSettings(parent.getUiState().getSettings().dataConfiguration());
        if (pair != null) {
            renderableVList.addCategory(Component.translatable("selectWorld.experiments"));
            PackRepository dataRepository = pair.getSecond();
            List<String> selectedExperiments = new ArrayList<>(dataRepository.getSelectedIds());
            dataRepository.getAvailablePacks().forEach(p -> {
                if (p.getPackSource() != PackSource.FEATURE) return;
                String id = "dataPack." + p.getId() + ".name";
                Component name = Language.getInstance().has(id) ? Component.translatable(id) : p.getTitle();
                renderableVList.addRenderable(new TickBox(0, 0, selectedExperiments.contains(p.getId()), b -> name, b -> Tooltip.create(p.getDescription()), b -> {
                    if (b.selected && !selectedExperiments.contains(p.getId())) selectedExperiments.add(p.getId());
                    else if (!b.selected) selectedExperiments.remove(p.getId());
                }));
            });
            onClose = () -> {
                dataRepository.setSelected(selectedExperiments);
                parent.tryApplyNewDataPacks(dataRepository, false, w -> minecraft.gui.setScreen(this));
            };
        }
        renderableVList.addRenderable(new LegacyButton(Component.translatable("selectWorld.dataPacks"), button -> openDataPackSelectionScreen(parent, parent.getUiState().getSettings().dataConfiguration()), Tooltip.create(Component.translatable("legacy.menu.selectWorld.dataPacks.description"))));
        renderableVList.addRenderable(new TickBox(0, 0, trustPlayers.get(), b -> Component.translatable("legacy.menu.selectWorld.trust_players"), b -> Tooltip.create(Component.translatable("legacy.menu.selectWorld.trust_players.description")), t -> trustPlayers.set(t.selected)));
        addGameRulesOptions(renderableVList, gameRules, k -> k.category() == GameRuleCategory.UPDATES);
        gameRenderables.addRenderable(hostPrivileges);
        for (GameRuleCategory value : GameRuleCategoryAccessor.getSortOrder()) {
            if (value == GameRuleCategory.UPDATES) continue;
            addGameRulesOptions(gameRenderables, gameRules, k -> k.category() == value);
        }
    }

    private void initLegacyCreateWorldOptions(CreateWorldScreen parent, Bearer<Boolean> trustPlayers, Bearer<Boolean> onlineGame, Bearer<ResourceKey<WorldPreset>> biomeScale) {
        addSeedOptions(parent);

        TickBox amplifiedWorld = new TickBox(0, 0, isPresetSelected(parent, WorldPresets.AMPLIFIED), b -> Component.translatable("legacy.menu.selectWorld.amplified_world"), b -> Tooltip.create(LegacyComponents.AMPLIFIED_DESCRIPTION), b -> {
            if (b.selected) setWorldPreset(parent, WorldPresets.AMPLIFIED);
            else setWorldPreset(parent, biomeScale.get());
        });
        TickBox superflatWorld = new TickBox(0, 0, isPresetSelected(parent, WorldPresets.FLAT), b -> Component.translatable("legacy.menu.selectWorld.superflat_world"), b -> Tooltip.create(LegacyComponents.FLAT_DESCRIPTION), b -> {
            if (b.selected) setWorldPreset(parent, WorldPresets.FLAT);
            else setWorldPreset(parent, biomeScale.get());
        });
        parent.getUiState().addListener(s -> {
            amplifiedWorld.selected = isPreset(s.getWorldType().preset(), WorldPresets.AMPLIFIED);
            superflatWorld.selected = isPreset(s.getWorldType().preset(), WorldPresets.FLAT);
            if (!amplifiedWorld.selected && !superflatWorld.selected) {
                biomeScale.set(getLegacyBiomeScalePreset(s.getWorldType().preset()));
            }
        });
        renderableVList.addRenderable(amplifiedWorld);
        renderableVList.addRenderable(SimpleLayoutRenderable.create(0, 9, r -> ((GuiGraphicsExtractor, i, j, f) -> {
        })));
        renderableVList.addRenderable(new LegacySliderButton<>(0, 0, 0, 16,
                b -> b.getDefaultMessage(Component.translatable("legacy.menu.selectWorld.biome_scale"), getLegacyBiomeScaleName(b.getObjectValue())),
                b -> Tooltip.create(Component.translatable("legacy.menu.selectWorld.biome_scale.description")),
                biomeScale.get(),
                () -> LEGACY_BIOME_SCALE_PRESETS,
                b -> {
                    biomeScale.set(b.objectValue);
                    setWorldPreset(parent, b.objectValue);
                },
                biomeScale::get));
        renderableVList.addRenderable(new TickBox(0, 0, parent.getUiState().isGenerateStructures(), b -> Component.translatable("selectWorld.mapFeatures"), b -> Tooltip.create(Component.translatable("selectWorld.mapFeatures.info")), b -> parent.getUiState().setGenerateStructures(b.selected)));
        renderableVList.addRenderable(new TickBox(0, 0, parent.getUiState().isBonusChest(), b -> Component.translatable("selectWorld.bonusItems"), b -> Tooltip.create(Component.translatable("legacy.menu.selectWorld.bonusItems.description")), b -> parent.getUiState().setBonusChest(b.selected)));
        renderableVList.addRenderable(superflatWorld);

        renderableVList.addRenderable(createCustomizeButton(parent));
        renderableVList.addRenderable(new TickBox(0, 0, trustPlayers.get(), b -> Component.translatable("legacy.menu.selectWorld.trust_players"), b -> Tooltip.create(Component.translatable("legacy.menu.selectWorld.trust_players.description")), t -> trustPlayers.set(t.selected)));

        GameRules gameRules = parent.getUiState().getGameRules();
        addBooleanGameRuleOption(renderableVList, gameRules, LegacyGameRules.FIRE_SPREADS.get());
        addBooleanGameRuleOption(renderableVList, gameRules, LegacyGameRules.getTntExplodes());

        gameRenderables.addRenderable(new TickBox(0, 0, 200, onlineGame.get(), b -> PublishScreen.getPublishComponent(), b -> PublishScreen.getPublishTooltip(), b -> onlineGame.set(b.selected), onlineGame::get));
        addLegacyOnlineOptions(gameRenderables);
        addBooleanGameRuleOption(gameRenderables, gameRules, LegacyGameRules.getPvp());
        gameRenderables.addRenderable(createHostPrivilegesTickBox(parent));
        addBooleanGameRuleOption(gameRenderables, gameRules, GameRules.ADVANCE_TIME, () -> parent.getUiState()./*? if <1.20.5 {*//*isAllowCheats*//*?} else {*/isAllowCommands/*?}*/());
        addBooleanGameRuleOption(gameRenderables, gameRules, GameRules.ADVANCE_WEATHER, () -> parent.getUiState()./*? if <1.20.5 {*//*isAllowCheats*//*?} else {*/isAllowCommands/*?}*/());
        addBooleanGameRuleOption(gameRenderables, gameRules, GameRules.KEEP_INVENTORY, () -> parent.getUiState()./*? if <1.20.5 {*//*isAllowCheats*//*?} else {*/isAllowCommands/*?}*/());
        addBooleanGameRuleOption(gameRenderables, gameRules, GameRules.SPAWN_MOBS, () -> parent.getUiState()./*? if <1.20.5 {*//*isAllowCheats*//*?} else {*/isAllowCommands/*?}*/());
        addBooleanGameRuleOption(gameRenderables, gameRules, GameRules.MOB_GRIEFING, () -> parent.getUiState()./*? if <1.20.5 {*//*isAllowCheats*//*?} else {*/isAllowCommands/*?}*/());
        addBooleanGameRuleOption(gameRenderables, gameRules, GameRules.MOB_DROPS);
        addBooleanGameRuleOption(gameRenderables, gameRules, GameRules.BLOCK_DROPS);
        addBooleanGameRuleOption(gameRenderables, gameRules, GameRules.NATURAL_HEALTH_REGENERATION);
        addBooleanGameRuleOption(gameRenderables, gameRules, GameRules.IMMEDIATE_RESPAWN);
    }

    private void addSeedOptions(CreateWorldScreen parent) {
        renderableVList.addCategory(ENTER_SEED);
        renderableVList.addRenderable(createSeedEditBox(parent));
        renderableVList.addCategory(SEED_INFO);
        renderableVList.addRenderable(new LegacyButton(Component.translatable("legacy.menu.seed_preview"),
                b -> minecraft.gui.setScreen(new SeedPreviewScreen(this, parent.getUiState().getSettings(), seedStart))));
    }

    private EditBox createSeedEditBox(CreateWorldScreen parent) {
        EditBox editBox = new EditBox(Minecraft.getInstance().font, 0, 0, 308, 20, ENTER_SEED) {
            protected MutableComponent createNarrationMessage() {
                return super.createNarrationMessage().append(CommonComponents.NARRATION_SEPARATOR).append(SEED_INFO);
            }
        };
        editBox.setTooltip(Tooltip.create(ENTER_SEED_DESCRIPTION));
        editBox.setValue(parent.getUiState().getSeed());
        editBox.setResponder(string -> parent.getUiState().setSeed(editBox.getValue()));
        return editBox;
    }

    private TickBox createHostPrivilegesTickBox(CreateWorldScreen parent) {
        TickBox hostPrivileges = new TickBox(0, 0, parent.getUiState()./*? if <1.20.5 {*//*isAllowCheats*//*?} else {*/isAllowCommands/*?}*/(), b -> LegacyComponents.HOST_PRIVILEGES, b -> Tooltip.create(LegacyComponents.HOST_PRIVILEGES_INFO), b -> {
            handleHostPrivilegesToggle(parent.getUiState().getGameRules(), b.selected);
            parent.getUiState()./*? if <1.20.5 {*//*setAllowCheats*//*?} else {*/setAllowCommands/*?}*/(b.selected);
        });
        parent.getUiState().addListener(s -> {
            hostPrivileges.active = !s.isDebug() && !s.isHardcore();
            handleHostPrivilegesToggle(s.getGameRules(), s./*? if <1.20.5 {*//*isAllowCheats*//*?} else {*/isAllowCommands/*?}*/());
        });
        return hostPrivileges;
    }

    private Button createCustomizeButton(CreateWorldScreen parent) {
        Component defaultMessage = LegacyOptions.useLegacyWorldOptions()
                ? Component.translatable("legacy.menu.selectWorld.customize_superflat")
                : Component.translatable("selectWorld.customizeType");
        Button customizeButton = new LegacyButton(defaultMessage, button -> {
            PresetEditor presetEditor = parent.getUiState().getPresetEditor();
            if (presetEditor != null)
                minecraft.gui.setScreen(presetEditor.createEditScreen(parent, parent.getUiState().getSettings()));
        });
        parent.getUiState().addListener(s -> {
            customizeButton.active = !s.isDebug() && s.getPresetEditor() != null;
            customizeButton.setMessage(LegacyOptions.useLegacyWorldOptions()
                    ? Component.translatable("legacy.menu.selectWorld.customize_superflat")
                    : Component.translatable("selectWorld.customizeType"));
            customizeButton.setTooltip(Tooltip.create(LegacyComponents.getWorldPresetCustomizeDescription(s.getWorldType().preset())));
        });
        return customizeButton;
    }

    private void addBooleanGameRuleOption(RenderableVList list, GameRules gameRules, GameRule<Boolean> key) {
        addBooleanGameRuleOption(list, gameRules, key, null);
    }

    private void addBooleanGameRuleOption(RenderableVList list, GameRules gameRules, GameRule<Boolean> key, BooleanSupplier activeSupplier) {
        String descriptionId = key.getDescriptionId();
        Tooltip tooltip = Tooltip.create(Component.translatable(descriptionId + ".description"));
        TickBox tickBox = new TickBox(0, 0, gameRules.get(key), b -> LegacyComponents.getMenuGameRuleName(key), b -> tooltip, b -> gameRules.set(key, b.selected, null));
        if (activeSupplier != null) {
            tickBox.active = activeSupplier.getAsBoolean();
            hostPrivilegesStateUpdaters.add(() -> {
                tickBox.active = activeSupplier.getAsBoolean();
                boolean currentValue = gameRules.get(key);
                if (tickBox.selected != currentValue) {
                    tickBox.selected = currentValue;
                    tickBox.updateMessage();
                }
            });
        }
        list.addRenderable(tickBox);
    }

    private void handleHostPrivilegesToggle(GameRules gameRules, boolean enabled) {
        if (lastHostPrivilegesState == null) {
            lastHostPrivilegesState = enabled;
            if (enabled) captureHostPrivilegesRuleSnapshot(gameRules);
            return;
        }
        if (lastHostPrivilegesState == enabled) return;
        if (enabled) captureHostPrivilegesRuleSnapshot(gameRules);
        else restoreHostPrivilegesRuleSnapshot(gameRules);
        lastHostPrivilegesState = enabled;
    }

    private void captureHostPrivilegesRuleSnapshot(GameRules gameRules) {
        hostPrivilegesRuleSnapshot.clear();
        for (GameRule<Boolean> key : HOST_PRIVILEGES_GATED_RULES) {
            hostPrivilegesRuleSnapshot.put(key, gameRules.get(key));
        }
    }

    private void restoreHostPrivilegesRuleSnapshot(GameRules gameRules) {
        for (GameRule<Boolean> key : HOST_PRIVILEGES_GATED_RULES) {
            Boolean value = hostPrivilegesRuleSnapshot.get(key);
            if (value != null) {
                gameRules.set(key, value, null);
            }
        }
    }

    private Component getResetDimensionComponent(ResourceKey<Level> dimension) {
        if (LegacyOptions.useLegacyWorldOptions()) {
            if (Level.NETHER.equals(dimension)) return Component.translatable("legacy.menu.load_save.reset_nether");
            if (Level.END.equals(dimension)) return Component.translatable("legacy.menu.load_save.reset_end");
        }
        return Component.translatable("legacy.menu.load_save.reset", LegacyComponents.getDimensionName(dimension));
    }

    private Tooltip getResetDimensionTooltip(ResourceKey<Level> dimension) {
        return Tooltip.create(Component.translatable("legacy.menu.load_save.reset_" + (Level.NETHER.equals(dimension) ? "nether" : "end") + ".description"));
    }

    private boolean shouldUseExpandedResetDimensionTooltip(Component message) {
        return message != null && LegacyOptions.useLegacyWorldOptions() && (message.equals(Component.translatable("legacy.menu.load_save.reset_nether.description")) || message.equals(Component.translatable("legacy.menu.load_save.reset_end.description")));
    }

    private void setWorldPreset(CreateWorldScreen parent, ResourceKey<WorldPreset> presetKey) {
        findWorldTypeEntry(parent, presetKey).ifPresent(parent.getUiState()::setWorldType);
    }

    public static ResourceKey<WorldPreset> getLegacyBiomeScalePreset(Holder<WorldPreset> preset) {
        return preset != null && preset.is(WorldPresets.LARGE_BIOMES) ? WorldPresets.LARGE_BIOMES : WorldPresets.NORMAL;
    }

    private Component getLegacyBiomeScaleName(ResourceKey<WorldPreset> presetKey) {
        return Component.translatable("legacy.menu.selectWorld.biome_scale." + (WorldPresets.LARGE_BIOMES.equals(presetKey) ? "large" : "medium"));
    }

    private Optional<WorldCreationUiState.WorldTypeEntry> findWorldTypeEntry(CreateWorldScreen parent, ResourceKey<WorldPreset> presetKey) {
        return parent.getUiState().getSettings().worldgenLoadContext().lookupOrThrow(Registries.WORLD_PRESET).get(presetKey)
                .map(WorldCreationUiState.WorldTypeEntry::new)
                .or(() -> List.of(parent.getUiState().getNormalPresetList(), parent.getUiState().getAltPresetList()).stream()
                        .flatMap(List::stream)
                        .filter(entry -> isPreset(entry.preset(), presetKey))
                        .findFirst());
    }

    private boolean isPresetSelected(CreateWorldScreen parent, ResourceKey<WorldPreset> presetKey) {
        return isPreset(parent.getUiState().getWorldType().preset(), presetKey);
    }

    private boolean isPreset(Holder<WorldPreset> preset, ResourceKey<WorldPreset> presetKey) {
        return preset != null && preset.is(presetKey);
    }

    public WorldMoreOptionsScreen(LoadSaveScreen parent) {
        super(parent,
                s -> LegacyOptions.useLegacyWorldOptions()
                        ? Panel.createPanel(s,
                                p -> p.appearance(244, ((WorldMoreOptionsScreen) s).getLegacyPanelHeight(199, true)),
                                p -> p.pos(p.centeredLeftPos(s), (s.height - 199) / 2))
                        : Panel.centered(s, 244, 199),
                Component.translatable("createWorld.tab.more.title"));
        advancedOptionsScreen = () -> new WorldMoreOptionsScreen(parent);
        seedStart = Bearer.of(null);
        renderableVLists.add(gameRenderables);
        tabList.setSelected(1);
        GameRules gameRules = parent.gameRules == null ? loadSavedGameRules(parent) : parent.gameRules;
        parent.gameRules = gameRules;
        if (LegacyOptions.useLegacyWorldOptions()) {
            initLegacyLoadSaveOptions(parent, gameRules);
        } else {
            initDefaultLoadSaveOptions(parent, gameRules);
        }
        parent.applyGameRules = (g, s) -> {
            g.setAll(gameRules, s);
        };
    }

    private GameRules loadSavedGameRules(LoadSaveScreen parent) {
        GameRules gameRules = new GameRules(FeatureFlags.DEFAULT_FLAGS);
        Path gameRulesPath = getSavedGameRulesPath(parent);
        if (!Files.exists(gameRulesPath)) return gameRules;
        try {
            GameRules.codec(FeatureFlags.DEFAULT_FLAGS)
                    .parse(NbtOps.INSTANCE, NbtIo.readCompressed(gameRulesPath, NbtAccounter.defaultQuota()).getCompoundOrEmpty("data"))
                    .result()
                    .ifPresent(savedRules -> gameRules.setAll(savedRules, null));
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        return gameRules;
    }

    private Path getSavedGameRulesPath(LoadSaveScreen parent) {
        if (LegacyOptions.saveCache.get() && LegacySaveCache.currentWorldSource != null && LegacySaveCache.isCurrentWorldSource(parent.access)) {
            return getGameRulesPath(Minecraft.getInstance().getLevelSource().getLevelPath(parent.summary.getLevelId()).resolve(LevelResource.DATA.id()));
        }
        return getGameRulesPath(parent.access.getLevelPath(LevelResource.DATA));
    }

    private Path getGameRulesPath(Path dataPath) {
        return GameRuleMap.TYPE.id().withSuffix(".dat").resolveAgainst(dataPath);
    }

    private void initDefaultLoadSaveOptions(LoadSaveScreen parent, GameRules gameRules) {
        LoadSaveScreen.RESETTABLE_DIMENSIONS.forEach(d -> renderableVList.addRenderable(new TickBox(0, 0, parent.dimensionsToReset.contains(d), b -> getResetDimensionComponent(d), b -> getResetDimensionTooltip(d), t -> {
            if (t.selected) parent.dimensionsToReset.add(d);
            else parent.dimensionsToReset.remove(d);
        })));
        renderableVList.addRenderable(new TickBox(0, 0, parent.trustPlayers, b -> Component.translatable("legacy.menu.selectWorld.trust_players"), b -> Tooltip.create(Component.translatable("legacy.menu.selectWorld.trust_players.description")), t -> parent.trustPlayers = t.selected));
        addGameRulesOptions(renderableVList, gameRules, k -> k.category() == GameRuleCategory.UPDATES);
        gameRenderables.addRenderable(new TickBox(0, 0, parent.hostPrivileges, b -> LegacyComponents.HOST_PRIVILEGES, b -> Tooltip.create(LegacyComponents.HOST_PRIVILEGES_INFO), b -> parent.hostPrivileges = b.selected));
        for (GameRuleCategory value : GameRuleCategoryAccessor.getSortOrder()) {
            if (value == GameRuleCategory.UPDATES) continue;
            addGameRulesOptions(gameRenderables, gameRules, k -> k.category() == value);
        }
    }

    private void initLegacyLoadSaveOptions(LoadSaveScreen parent, GameRules gameRules) {
        LoadSaveScreen.RESETTABLE_DIMENSIONS.forEach(d -> renderableVList.addRenderable(new TickBox(0, 0, parent.dimensionsToReset.contains(d), b -> getResetDimensionComponent(d), b -> getResetDimensionTooltip(d), t -> {
            if (t.selected) parent.dimensionsToReset.add(d);
            else parent.dimensionsToReset.remove(d);
        })));
        renderableVList.addRenderable(new TickBox(0, 0, parent.trustPlayers, b -> Component.translatable("legacy.menu.selectWorld.trust_players"), b -> Tooltip.create(Component.translatable("legacy.menu.selectWorld.trust_players.description")), t -> parent.trustPlayers = t.selected));
        addBooleanGameRuleOption(renderableVList, gameRules, LegacyGameRules.FIRE_SPREADS.get());
        addBooleanGameRuleOption(renderableVList, gameRules, LegacyGameRules.getTntExplodes());

        gameRenderables.addRenderable(new TickBox(0, 0, 200, parent.publishScreen.publish, b -> PublishScreen.getPublishComponent(), b -> PublishScreen.getPublishTooltip(), b -> {
            if (b.selected) parent.publishScreen.setGameType(parent.gameTypeSlider.getObjectValue());
            parent.publishScreen.publish = b.selected;
        }, () -> parent.publishScreen.publish));
        addLegacyOnlineOptions(gameRenderables);
        addBooleanGameRuleOption(gameRenderables, gameRules, LegacyGameRules.getPvp());
        handleHostPrivilegesToggle(gameRules, parent.hostPrivileges);
        gameRenderables.addRenderable(new TickBox(0, 0, parent.hostPrivileges, b -> LegacyComponents.HOST_PRIVILEGES, b -> Tooltip.create(LegacyComponents.HOST_PRIVILEGES_INFO), b -> {
            handleHostPrivilegesToggle(gameRules, b.selected);
            parent.hostPrivileges = b.selected;
        }));
        addBooleanGameRuleOption(gameRenderables, gameRules, GameRules.ADVANCE_TIME, () -> parent.hostPrivileges);
        addBooleanGameRuleOption(gameRenderables, gameRules, GameRules.ADVANCE_WEATHER, () -> parent.hostPrivileges);
        addBooleanGameRuleOption(gameRenderables, gameRules, GameRules.KEEP_INVENTORY, () -> parent.hostPrivileges);
        addBooleanGameRuleOption(gameRenderables, gameRules, GameRules.SPAWN_MOBS, () -> parent.hostPrivileges);
        addBooleanGameRuleOption(gameRenderables, gameRules, GameRules.MOB_GRIEFING, () -> parent.hostPrivileges);
        addBooleanGameRuleOption(gameRenderables, gameRules, GameRules.MOB_DROPS);
        addBooleanGameRuleOption(gameRenderables, gameRules, GameRules.BLOCK_DROPS);
        addBooleanGameRuleOption(gameRenderables, gameRules, GameRules.NATURAL_HEALTH_REGENERATION);
        addBooleanGameRuleOption(gameRenderables, gameRules, GameRules.IMMEDIATE_RESPAWN);
    }

    private void addLegacyOnlineOptions(RenderableVList list) {
        list.addRenderable(createDisabledLegacyOnlineOption("invite_only"));
        list.addRenderable(createDisabledLegacyOnlineOption("allow_friends_of_friends"));
    }

    private TickBox createDisabledLegacyOnlineOption(String key) {
        return new TickBox(0, 0, 200, false, b -> Component.translatable("legacy.menu.online." + key), b -> Tooltip.create(Component.translatable("legacy.menu.online." + key + ".description")), b -> {}) {
            @Override
            public void onPress(InputWithModifiers input) {
            }

            @Override
            protected void extractContents(GuiGraphicsExtractor GuiGraphicsExtractor, int i, int j, float f) {
                active = false;
                super.extractContents(GuiGraphicsExtractor, i, j, f);
                active = true;
            }
        };
    }

    protected int getLegacyPanelHeight(int baseHeight, boolean shrinkOnly) {
        if (!LegacyOptions.useLegacyWorldOptions()) return baseHeight;

        int contentHeight = 20;
        int entryCount = 0;
        for (Renderable renderable : getRenderableVList().renderables) {
            if (renderable instanceof LayoutElement element) {
                contentHeight += element.getHeight();
                entryCount++;
            }
        }
        if (entryCount > 1) contentHeight += (entryCount - 1) * 3;
        return shrinkOnly ? Math.min(baseHeight, contentHeight) : Math.max(baseHeight, contentHeight);
    }

    @Override
    public void addControlTooltips(ControlTooltipList list) {
        super.addControlTooltips(list);
        list.add(CommonIcon.CONTROL_TAB::get, () -> tabList.getIndex() == 0 ? LegacyComponents.GAME_OPTIONS : LegacyComponents.WORLD_OPTIONS);
    }

    public void addGameRulesOptions(RenderableVList list, GameRules gameRules, Predicate<GameRule<?>> allowGamerule) {
        Set<GameRule<?>> availableRules = gameRules.availableRules().collect(Collectors.toSet());
        GameRuleTypeVisitor visitor = new GameRuleTypeVisitor() {

            @Override
            public void visitBoolean(GameRule<Boolean> key) {
                if (!allowGamerule.test(key)) return;
                boolean defaultValue = key.defaultValue();
                Component message = Component.translatable(key.getDescriptionId());
                Tooltip tooltip = Tooltip.create(
                        Component.translatable(key.getDescriptionId() + ".description").append("\n").append(
                        Component.translatable("editGamerule.default", key.serialize(defaultValue)).withStyle(ChatFormatting.GRAY)));
                list.addRenderable(new TickBox(0, 0, gameRules.get(key), b -> message, b -> tooltip, b -> gameRules.set(key, b.selected, null)));
            }

            @Override
            public void visitInteger(GameRule<Integer> key) {
                if (!allowGamerule.test(key)) return;
                Integer value = gameRules.get(key);
                Integer defaultValue = key.defaultValue();
                Tooltip tooltip = Tooltip.create(
                        Component.translatable(key.getDescriptionId() + ".description").append("\n").append(
                        Component.translatable("editGamerule.default", key.serialize(defaultValue)).withStyle(ChatFormatting.GRAY)));
                EditBox integerEdit = new EditBox(Minecraft.getInstance().font, 0, 0, 220, 20, Component.translatable(key.getDescriptionId()));
                integerEdit.setTooltip(tooltip);
                integerEdit.setValue(Integer.toString(value));
                integerEdit.setResponder(string -> {
                    DataResult<Integer> result = key.deserialize(string);
                    if (result.isSuccess()) {
                        integerEdit.setTextColor(0xFFE0E0E0);
                        gameRules.set(key, Integer.parseInt(string), null);
                    } else {
                        integerEdit.setTextColor(0xFFFF0000);
                    }
                });
                list.addCategory(Component.translatable(key.getDescriptionId()));
                list.addRenderable(integerEdit);
            }
        };
        BuiltInRegistries.GAME_RULE.stream()
                .filter(availableRules::contains)
                .forEach(key -> key.callVisitor(visitor));
    }

    @Override
    public void initRenderableVListEntry(RenderableVList renderableVList, Renderable renderable) {
        if (renderable instanceof EditBox editBox)
            editBox.setHeight(LegacyOptions.getUIMode().isSD() ? 16 : 20);
    }

    @Override
    public void onClose() {
        super.onClose();
        onClose.run();
    }

    @Override
    public boolean mouseScrolled(double d, double e, double f, double g) {
        if (tooltipBox.isHovered(d, e) && scrollableRenderer.mouseScrolled(g)) return true;
        return super.mouseScrolled(d, e, f, g);
    }

    @Override
    public void renderDefaultBackground(GuiGraphicsExtractor GuiGraphicsExtractor, int i, int j, float f) {
        LegacyRenderUtil.renderDefaultBackground(accessor, GuiGraphicsExtractor, false);
        if (LegacyRenderUtil.hasTooltipBoxes(accessor)) {
            Optional<GuiEventListener> listener;
            Component message = null;
            if (getFocused() instanceof AbstractWidgetAccessor widget && widget.getTooltip() != null && widget.getTooltip().get() != null)
                message = widget.getTooltip().get().message;
            else if ((listener = getChildAt(i, j)).isPresent() && listener.get() instanceof AbstractWidgetAccessor widget && widget.getTooltip() != null && widget.getTooltip().get() != null)
                message = widget.getTooltip().get().message;

            boolean sd = LegacyOptions.getUIMode().isSD();
            boolean compactLegacyTooltip = LegacyOptions.useLegacyWorldOptions() && !sd;
            int tooltipContentPadding = sd ? 20 : compactLegacyTooltip ? 36 : 44;

            MultiLineLabel label = message == null ? null : (sd ? Panel.sdLabelsCache : Panel.labelsCache).apply(message, tooltipBox.getWidth() - 10);

            int lineHeight = sd ? 8 : 12;
            boolean expandedResetDimensionTooltip = !sd && message != null && shouldUseExpandedResetDimensionTooltip(message);
            if (expandedResetDimensionTooltip) {
                tooltipContentPadding = Math.max(24, tooltipContentPadding - lineHeight);
            }

            scrollableRenderer.lineHeight = lineHeight;

            if (label == null)
                scrollableRenderer.resetScrolled();
            else if (expandedResetDimensionTooltip) {
                scrollableRenderer.resetScrolled();
                scrollableRenderer.scrolled.max = 0;
            } else
                scrollableRenderer.scrolled.max = Math.max(0, label.getLineCount() - (tooltipBox.getHeight() - tooltipContentPadding) / lineHeight);

            tooltipBox.extractRenderState(GuiGraphicsExtractor, i, j, f);
            if (label != null) {
                int tooltipX = panel.x + panel.width + 3;
                int tooltipY = panel.y + 13;
                int tooltipWidth = tooltipBox.width - 10;
                scrollableRenderer.extractRenderState(GuiGraphicsExtractor, tooltipX, tooltipY, tooltipWidth, tooltipBox.getHeight() - tooltipContentPadding, () ->                      label.visitLines(TextAlignment.LEFT, panel.x + panel.width + 3, panel.y + 13, lineHeight, GuiGraphicsExtractor.textRenderer()));
            }
        }
    }

    @Override
    public boolean keyPressed(KeyEvent keyEvent) {
        if (keyEvent.key() == InputConstants.KEY_O && LegacyOptions.revealAdvancedWorldOptions()) {
            minecraft.gui.setScreen(advancedOptionsScreen.get());
            return true;
        }
        tabList.controlTab(keyEvent);
        return super.keyPressed(keyEvent);
    }

    @Override
    public RenderableVList getRenderableVList() {
        return renderableVLists.get(tabList.getIndex());
    }

    @Override
    protected void init() {
        addRenderableWidget(tabList);
        super.init();
        addRenderableOnly(tabList::renderSelected);
        tabList.init(panel.x, panel.y - 24, panel.width, 30);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor GuiGraphicsExtractor, int i, int j, float f) {
        hostPrivilegesStateUpdaters.forEach(Runnable::run);
        super.extractRenderState(GuiGraphicsExtractor, i, j, f);
        if (LegacyRenderUtil.hasTooltipBoxes(accessor))
            GuiGraphicsExtractor.deferredTooltip = null;
    }

    @Override
    public void renderableVListInit() {
        if (LegacyRenderUtil.hasTooltipBoxes(accessor)) tooltipBox.init();
        super.renderableVListInit();
    }

    protected void openDataPackSelectionScreen(CreateWorldScreen screen, WorldDataConfiguration worldDataConfiguration) {
        Pair<Path, PackRepository> pair = screen.getDataPackSelectionSettings(worldDataConfiguration);
        if (pair != null) {
            this.minecraft.gui.setScreen(new PackSelectionScreen(pair.getSecond(), packRepository -> screen.tryApplyNewDataPacks(packRepository, true, d -> openDataPackSelectionScreen(screen, d)), pair.getFirst(), Component.translatable("dataPack.title")));
        }
    }

    @Override
    public PackRepository getDatapackRepository() {
        return parent instanceof CreateWorldScreen screen ? screen.getDataPackSelectionSettings(screen.getUiState().getSettings().dataConfiguration()).getSecond() : null;
    }

    @Override
    public void tryApplyNewDataPacks(PackRepository packRepository) {
        if (parent instanceof CreateWorldScreen screen) {
            screen.tryApplyNewDataPacks(packRepository, false, w -> minecraft.gui.setScreen(this));
        }
    }

}
