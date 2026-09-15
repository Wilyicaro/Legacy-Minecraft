package wily.legacy;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.*;
import com.mojang.serialization.DataResult;
import net.minecraft.SharedConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.gui.ComponentPath;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.navigation.FocusNavigationEvent;
import net.minecraft.client.gui.navigation.ScreenDirection;
import net.minecraft.client.gui.screens.*;
import net.minecraft.client.gui.screens.inventory.BookEditScreen;
import net.minecraft.client.gui.screens.inventory.BookSignScreen;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.worldselection.PresetEditor;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.*;
//? if <1.21.5 {
/*import net.minecraft.client.resources.model.BakedModel;
 *///?} else {
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
//?}
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.core.*;
import net.minecraft.world.InteractionHand;
//? if >=26.2 {
import net.minecraft.world.entity.EntityTypes;
//?}
import net.minecraft.world.entity.raid.Raid;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
//? if >=1.21.2 {
import net.minecraft.client.renderer.entity.state.*;
import net.minecraft.world.level.gamerules.GameRules;
import wily.factoryapi.base.Stocker;
import wily.factoryapi.base.client.*;
//?}
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.entity.DrownedRenderer;
import net.minecraft.client.renderer.entity.GhastRenderer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
//? if neoforge && >=26.1 {
/*import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackSelectionConfig;
import net.minecraft.server.packs.repository.KnownPack;
import net.minecraft.server.packs.repository.PackSource;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.AddPackFindersEvent;
import net.neoforged.neoforge.resource.JarContentsPackResources;
*///?}
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
//? if >=1.20.5 {
import net.minecraft.client.gui.screens.options.OptionsScreen;
//?} else {
/*import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.client.gui.screens.OptionsScreen;
*///?}
import wily.factoryapi.base.config.FactoryConfig;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.level.levelgen.flat.FlatLevelGeneratorSettings;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.presets.WorldPreset;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import wily.factoryapi.util.DynamicUtil;
import wily.factoryapi.util.ListMap;
import wily.legacy.client.control.*;
import wily.legacy.client.control.tooltip.ControlTooltip;
//? if fabric {
import wily.legacy.client.screen.compat.ModMenuCompat;
//?} else if forge {
/*import net.minecraftforge.client.event.RegisterPresetEditorsEvent;
 *///?} else if neoforge {
/*import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.client.event.RegisterPresetEditorsEvent;
*///?}
import wily.factoryapi.FactoryAPI;
import wily.factoryapi.FactoryAPIClient;
import wily.factoryapi.FactoryAPIPlatform;
import wily.factoryapi.FactoryEvent;
import wily.factoryapi.base.network.CommonNetwork;
import wily.factoryapi.util.FactoryScreenUtil;
import wily.legacy.block.entity.WaterCauldronBlockEntity;
import wily.legacy.client.*;
import wily.legacy.client.screen.*;
import wily.legacy.client.screen.globalleaderboards.GlobalLeaderboardsFeature;
//? if fabric || (>=1.21 && neoforge) {
import wily.legacy.client.screen.compat.IrisCompat;
import wily.legacy.client.screen.compat.SodiumCompat;
//?}
import wily.legacy.config.LegacyCommonOptions;
import wily.legacy.entity.LegacyLocalPlayer;
import wily.legacy.init.LegacyGameRules;
import wily.legacy.init.LegacyRegistries;
import wily.legacy.init.LegacyUIElementTypes;
import wily.legacy.inventory.LegacyPistonMovingBlockEntity;
import wily.legacy.network.ServerOpenClientMenuPayload;
import wily.legacy.entity.LegacyPlayerInfo;
import wily.legacy.network.TopMessage;
import wily.legacy.util.client.LegacyGuiElements;
import wily.legacy.util.client.LegacyRenderUtil;
import wily.legacy.util.client.MCAccount;
import wily.legacy.skins.SkinsClientBootstrap;
import wily.legacy.skins.skin.DownloadedSkinPackStore;


import java.io.File;
import java.util.*;
import java.util.function.Consumer;
import java.util.function.Predicate;

import static wily.legacy.Legacy4J.MOD_ID;
import static wily.legacy.init.LegacyRegistries.SHRUB;


public class Legacy4JClient {

    public static final List<Runnable> whenResetOptions = new ArrayList<>();
    public static final LegacyTipManager legacyTipManager = new LegacyTipManager();
    public static final MapIdValueManager<LegacyCreativeTabListing, ?> legacyCreativeListingManager = MapIdValueManager.create(Legacy4J.createModLocation("creative_tab_listing"), LegacyCreativeTabListing.CODEC);
    public static final MapIdValueManager<LegacyCraftingTabListing, ?> legacyCraftingListingManager = MapIdValueManager.create(Legacy4J.createModLocation("crafting_tab_listing"), LegacyCraftingTabListing.CODEC);
    public static final MapIdValueManager<LegacyBiomeOverride, ?> legacyBiomeOverrides = MapIdValueManager.createWithListCodec(Legacy4J.createModLocation("biome_overrides"), LegacyBiomeOverride.LIST_MAP_CODEC);
    public static final LegacyWorldTemplate.Manager legacyWorldTemplateManager = new LegacyWorldTemplate.Manager();
    public static final ContentManager.CategoryManager categoryManager = new ContentManager.CategoryManager();
    public static final LegacyTipOverride.Manager legacyTipOverridesManager = new LegacyTipOverride.Manager();
    public static final LegacyResourceManager legacyResourceManager = new LegacyResourceManager();
    public static final StoneCuttingGroupManager stoneCuttingGroupManager = new StoneCuttingGroupManager();
    public static final MapIdValueManager<LoomTabListing, ?> loomListingManager = MapIdValueManager.create(Legacy4J.createModLocation("loom_tab_listing"), LoomTabListing.CODEC);
    public static final MapIdValueManager<TypeCraftingTab, ?> typeCraftingTabs = MapIdValueManager.create(Legacy4J.createModLocation("type_crafting_tabs"), TypeCraftingTab.CODEC);
    public static final MapIdValueManager<LegacyTabDisplay, ?> mixedCraftingTabs = MapIdValueManager.create(Legacy4J.createModLocation("mixed_crafting_tabs"), LegacyTabDisplay.CODEC.validate(display -> MixedCraftingScreen.isValidTab(display) ? DataResult.success(display) : DataResult.error(() -> display.id() + " is an invalid tab!")));
    public static final ControlTooltip.GuiManager controlTooltipGuiManager = new ControlTooltip.GuiManager();
    public static final LeaderboardsScreen.Manager leaderBoardListingManager = new LeaderboardsScreen.Manager();
    public static final HowToPlayScreen.Manager howToPlaySectionManager = new HowToPlayScreen.Manager();
    public static final MapIdValueManager<OptionsPreset, ListMap<Identifier, OptionsPreset>> optionPresetsManager = MapIdValueManager.createListMap(Legacy4J.createModLocation("option_presets"), OptionsPreset.CODEC);
    public static final MapIdValueManager<ControlType, ListMap<Identifier, ControlType>> controlTypesManager = MapIdValueManager.createListMap(Legacy4J.createModLocation("control_types"), ControlType.CODEC);
    public static final Map<Block, Identifier> fastLeavesModels = new HashMap<>();
    public static final FactoryConfig.StorageHandler MIXIN_CONFIGS_STORAGE = FactoryConfig.StorageHandler.fromMixin(LegacyMixinOptions.CLIENT_MIXIN_STORAGE, false);
    public static final RenderType GHAST_SHOOTING_GLOW = RenderTypes.eyes(FactoryAPI.createVanillaLocation("textures/entity/ghast/ghast_shooting_glow.png"));
    public static final RenderType DROWNED_GLOW = RenderTypes.eyes(FactoryAPI.createVanillaLocation("textures/entity/zombie/drowned_glow.png"));
    public static final Map<Optional<ResourceKey<WorldPreset>>, PresetEditor> VANILLA_PRESET_EDITORS = new HashMap<>(Map.of(Optional.of(WorldPresets.FLAT), (createWorldScreen, settings) -> {
        ChunkGenerator chunkGenerator = settings.selectedDimensions().overworld();
        RegistryAccess.Frozen registryAccess = settings.worldgenLoadContext();
        HolderLookup.RegistryLookup<Biome> biomeGetter = registryAccess.lookupOrThrow(Registries.BIOME);
        HolderLookup.RegistryLookup<StructureSet> structureGetter = registryAccess.lookupOrThrow(Registries.STRUCTURE_SET);
        HolderLookup.RegistryLookup<PlacedFeature> placeFeatureGetter = registryAccess.lookupOrThrow(Registries.PLACED_FEATURE);
        return new LegacyFlatWorldScreen(createWorldScreen, createWorldScreen.getUiState(), biomeGetter, structureGetter, flatLevelGeneratorSettings -> createWorldScreen.getUiState().updateDimensions(PresetEditor.flatWorldConfigurator(flatLevelGeneratorSettings)), chunkGenerator instanceof FlatLevelSource ? ((FlatLevelSource) chunkGenerator).settings() : FlatLevelGeneratorSettings.getDefault(biomeGetter, structureGetter, placeFeatureGetter));
    }, Optional.of(WorldPresets.SINGLE_BIOME_SURFACE), (createWorldScreen, settings) -> new LegacyBuffetWorldScreen(createWorldScreen, settings.worldgenLoadContext().lookupOrThrow(Registries.BIOME), holder -> createWorldScreen.getUiState().updateDimensions(PresetEditor.fixedBiomeConfigurator(holder)))));
    public static final KeyMapping keyCrafting = new KeyMapping("legacy.key.crafting", InputConstants.KEY_E, KeyMapping.Category.INVENTORY);
    public static final KeyMapping keyToggleCrafting = new KeyMapping("legacy.key.toggleCrafting", InputConstants.UNKNOWN.getValue(), KeyMapping.Category.INVENTORY);
    public static final KeyMapping keyCycleHeldLeft = new KeyMapping("legacy.key.cycleHeldLeft", InputConstants.KEY_PAGEDOWN, KeyMapping.Category.INVENTORY);
    public static final KeyMapping keyCycleHeldRight = new KeyMapping("legacy.key.cycleHeldRight", InputConstants.KEY_PAGEUP, KeyMapping.Category.INVENTORY);
    public static final KeyMapping keyMenuTabLeft = new KeyMapping(MOD_ID + ".key.menuTabLeft", InputConstants.KEY_LBRACKET, KeyMapping.Category.MISC);
    public static final KeyMapping keyMenuTabRight = new KeyMapping(MOD_ID + ".key.menuTabRight", InputConstants.KEY_RBRACKET, KeyMapping.Category.MISC);
    public static final KeyMapping keyMenuPageLeft = new KeyMapping(MOD_ID + ".key.menuPageLeft", InputConstants.KEY_LEFT, KeyMapping.Category.MISC);
    public static final KeyMapping keyMenuPageRight = new KeyMapping(MOD_ID + ".key.menuPageRight", InputConstants.KEY_RIGHT, KeyMapping.Category.MISC);
    public static final KeyMapping keyToggleCursor = new KeyMapping("legacy.key.toggleCursor", InputConstants.UNKNOWN.getValue(), KeyMapping.Category.MISC);
    public static final KeyMapping keyHostOptions = new KeyMapping(MOD_ID + ".key.host_options", InputConstants.KEY_H, KeyMapping.Category.MISC);
    public static final KeyMapping keyLegacy4JSettings = new KeyMapping(MOD_ID + ".key.legacy4JSettings", InputConstants.KEY_Y, KeyMapping.Category.MISC);
    public static final KeyMapping keyFlyUp = new KeyMapping(MOD_ID + ".key.flyUp", InputConstants.KEY_UP, KeyMapping.Category.MOVEMENT);
    public static final KeyMapping keyFlyDown = new KeyMapping(MOD_ID + ".key.flyDown", InputConstants.KEY_DOWN, KeyMapping.Category.MOVEMENT);
    public static final KeyMapping keyFlyLeft = new KeyMapping(MOD_ID + ".key.flyLeft", InputConstants.KEY_LEFT, KeyMapping.Category.MOVEMENT);
    public static final KeyMapping keyFlyRight = new KeyMapping(MOD_ID + ".key.flyRight", InputConstants.KEY_RIGHT, KeyMapping.Category.MOVEMENT);
    public static boolean isNewerVersion = false;
    public static boolean isNewerMinecraftVersion = false;
    private static boolean hideNextExperimentalWorldWarning;
    private static int consumedKeyboardActions;
    private static final int KEYBOARD_CRAFTING = 1, KEYBOARD_INVENTORY = 2, KEYBOARD_ESCAPE = 4, KEYBOARD_WHATS_THIS = 8;
    public static ControlType lastControlType;
    public static boolean canSprint = false;
    public static int sprintTicksLeft = -1;
    public static KnownListing<Block> knownBlocks;
    public static KnownListing<EntityType<?>> knownEntities;
    public static GameType defaultServerGameType;
    public static boolean trustPlayers = true;
    public static boolean allowHostCheats;
    public static GameRules gameRules;
    public static Consumer<ServerPlayer> serverPlayerJoinConsumer;
    public static final ScopedValue<Object> PLAYER_DROPPING_VIA_KEYBOARD = ScopedValue.newInstance();

    public static float[] getVisualPlayerColor(LegacyPlayerInfo info) {
        return getVisualPlayerColor(info.getIdentifierIndex() >= 0 ? info.getIdentifierIndex() : info.legacyMinecraft$getProfile().id().hashCode());
    }

    public static float[] getVisualPlayerColor(int i) {
        PlayerIdentifier playerIdentifier = PlayerIdentifier.of(i);
        if (PlayerIdentifier.list.containsKey(i))
            return new float[]{(playerIdentifier.color() >> 16 & 255) / 255f, (playerIdentifier.color() >> 8 & 255) / 255f, (playerIdentifier.color() & 255) / 255f};
        float r = ((playerIdentifier.color() >> 16 & 255) * (0.8f + (i % 15) / 30f)) / 255f;
        float g = ((playerIdentifier.color() >> 8 & 255) * (1.2f - (i % 16) / 32f)) / 255f;
        float b = ((playerIdentifier.color() & 255) * (0.8f + (i % 17) / 34f)) / 255f;
        return new float[]{r, g, b};
    }

    public static void updateLegacyPlayerInfos(Map<UUID, LegacyPlayerInfo> map) {
        Minecraft minecraft = Minecraft.getInstance();
        map.forEach((s, i) -> {
            if (minecraft.getConnection() != null && minecraft.getConnection().getPlayerInfo(s) instanceof LegacyPlayerInfo info)
                info.copyFrom(i);
        });
        if (minecraft.gui.screen() instanceof HostOptionsScreen screen) screen.refreshHostOptionsButton();
        LeaderboardsScreen.refreshStatsBoards(minecraft);
        if (minecraft.gui.screen() instanceof LeaderboardsScreen s && LeaderboardsScreen.statsBoards.get(s.selectedStatBoard).statsList.isEmpty())
            minecraft.executeIfPossible(() -> s.changeStatBoard(false));
        if (minecraft.player != null) {
            LegacyOptions.classicCrafting.set(LegacyOptions.classicCrafting.get());
            LegacyOptions.classicTrading.set(LegacyOptions.classicTrading.get());
            LegacyOptions.classicStonecutting.set(LegacyOptions.classicStonecutting.get());
            LegacyOptions.classicLoom.set(LegacyOptions.classicLoom.get());
        }
    }

    public static boolean isHostInvisible(PlayerRenderState playerState) {
        return playerState != null && isHostInvisible(LegacyPlayerRenderState.of(playerState).legacy$playerUUID());
    }

    public static boolean isHostInvisible(Player player) {
        return player != null && isHostInvisible(player.getUUID());
    }

    public static boolean isHostInvisible(UUID playerId) {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.getConnection() != null && minecraft.getConnection().getPlayerInfo(playerId) instanceof LegacyPlayerInfo info && !info.isVisible();
    }

    public static boolean playerHasInfiniteMaterials() {
        return Minecraft.getInstance().player.hasInfiniteMaterials();
    }

    public static Screen getReplacementScreen(Screen screen) {
        if (!LegacyMixinOptions.legacyTitleScreen.get()) return screen;
        if (screen instanceof JoinMultiplayerScreen)
            return new PlayGameScreen(new TitleScreen(), 2);
        else if (screen instanceof DisconnectedScreen s)
            return ConfirmationScreen.createInfoScreen(getReplacementScreen(DisconnectedScreenAccessor.of(s).getParent()), s.getTitle(), DisconnectedScreenAccessor.of(s).getReason());
        else if (screen instanceof AlertScreen s) {
            return new ConfirmationScreen(Minecraft.getInstance().gui.screen(), ConfirmationScreen::getPanelWidth, () -> LegacyOptions.getUIMode().isSD() ? 50 : 75, s.getTitle(), s.messageText, LegacyScreen::onClose) {
                protected void addButtons() {
                    renderableVList.addRenderable(okButton = Button.builder(Component.translatable("gui.ok"), b -> s.callback.run()).bounds(panel.x + 15, panel.y + panel.height - 30, 200, 20).build());
                }

                public boolean shouldCloseOnEsc() {
                    return s.shouldCloseOnEsc();
                }
            };
        } else if (screen instanceof BackupConfirmScreen s) {
            if ((LegacyOptions.hideExperimentalWorldWarning.get() || hideNextExperimentalWorldWarning) && isExperimentalWorldWarning(s.getTitle(), BackupConfirmScreenAccessor.of(s).getDescription())) {
                hideNextExperimentalWorldWarning = false;
                Minecraft minecraft = Minecraft.getInstance();
                minecraft.execute(() -> BackupConfirmScreenAccessor.of(s).proceed(false, false));
                return minecraft.gui.screen();
            }
            return new ConfirmationScreen(Minecraft.getInstance().gui.screen(), ConfirmationScreen::getPanelWidth, () -> (LegacyOptions.getUIMode().isSD() ? 94 : 141) + (BackupConfirmScreenAccessor.of(s).hasCacheErase() ? LegacyOptions.getUIMode().isSD() ? 11 : 14 : 0), s.getTitle(), BackupConfirmScreenAccessor.of(s).getDescription(), LegacyScreen::onClose) {
                boolean eraseCache = false;

                protected void addButtons() {
                    if (BackupConfirmScreenAccessor.of(s).hasCacheErase())
                        renderableVList.addRenderable(new TickBox(panel.x + 15, panel.y + panel.height - 88, eraseCache, b -> Component.translatable("selectWorld.backupEraseCache"), b -> null, b -> eraseCache = b.selected));
                    renderableVList.addRenderable(okButton = Button.builder(Component.translatable("selectWorld.backupJoinConfirmButton"), b -> BackupConfirmScreenAccessor.of(s).proceed(true, eraseCache)).build());
                    renderableVList.addRenderable(Button.builder(Component.translatable("selectWorld.backupJoinSkipButton"), b -> BackupConfirmScreenAccessor.of(s).proceed(false, eraseCache)).build());
                    renderableVList.addRenderable(Button.builder(CommonComponents.GUI_CANCEL, b -> onClose()).build());
                }

                @Override
                public void onClose() {
                    BackupConfirmScreenAccessor.of(s).cancel();
                }
            };
        }
        return screen;
    }

    private static boolean isExperimentalWorldWarning(Component... components) {
        for (Component component : components) {
            if (component == null) continue;
            if (component.getContents() instanceof TranslatableContents contents) {
                String key = contents.getKey().toLowerCase(Locale.ROOT);
                if (key.contains("experimental") || key.contains("datapack") || key.contains("data_pack") || key.contains("dataPack")) return true;
            }
            String text = component.getString().toLowerCase(Locale.ROOT);
            if (text.contains("experimental") || text.contains("data pack")) return true;
        }
        return false;
    }

    public static void hideNextExperimentalWorldWarning(Runnable runnable) {
        boolean previous = hideNextExperimentalWorldWarning;
        hideNextExperimentalWorldWarning = true;
        try {
            runnable.run();
        } finally {
            hideNextExperimentalWorldWarning = previous;
        }
    }

    public static void updateKeyboardToggleKeyPress(KeyEvent keyEvent, int action) {
        if (action != 0 /*thanks mojang: GLFW_RELEASE*/) return; // NOTE: uses LWJGL id not SDL id for some reason as of 26.3 snapshot 4
        if (keyCrafting.matches(keyEvent)) consumedKeyboardActions &= ~KEYBOARD_CRAFTING;
        if (Minecraft.getInstance().options.keyInventory.matches(keyEvent)) consumedKeyboardActions &= ~KEYBOARD_INVENTORY;
        consumedKeyboardActions &= ~keyboardActionForKey(keyEvent.key());
    }

    public static boolean consumeKeyboardToggleKeyPress(KeyMapping keyMapping) {
        return consumeKeyboardPress(keyMapping == keyCrafting ? KEYBOARD_CRAFTING : keyMapping == Minecraft.getInstance().options.keyInventory ? KEYBOARD_INVENTORY : 0);
    }

    public static boolean consumeKeyboardActionKeyPress(int key) {
        return consumeKeyboardPress(keyboardActionForKey(key));
    }

    private static int keyboardActionForKey(int key) {
        return key == InputConstants.KEY_ESCAPE ? KEYBOARD_ESCAPE : key == InputConstants.KEY_W ? KEYBOARD_WHATS_THIS : 0;
    }

    private static boolean consumeKeyboardPress(int action) {
        if (ControllerManager.getInstance().isControllerTheLastInput() || action == 0) return true;
        if ((consumedKeyboardActions & action) != 0) return false;
        consumedKeyboardActions |= action;
        return true;
    }

    public static void preTick(Minecraft minecraft) {
        if (minecraft.isGameLoadFinished()) {
            ControlType activeControlType = ControlType.getActiveType();
            if (lastControlType != activeControlType) {
                if (lastControlType != null)
                    ControlType.UpdateEvent.EVENT.invoker.change(lastControlType, activeControlType);
                lastControlType = activeControlType;
            }
        }

        if (minecraft.gui.screen() instanceof ReplaceableScreen r && r.canReplace()) minecraft.gui.setScreen(r.getReplacement());

        while (keyToggleCrafting.consumeClick()) {
            if (minecraft.player != null && minecraft.gui.screen() == null)
                FactoryConfig.saveOptionAndConsume(LegacyOptions.classicCrafting, !LegacyOptions.classicCrafting.get(), v -> {});
        }
        while (keyCrafting.consumeClick()) {
            if (!consumeKeyboardToggleKeyPress(keyCrafting)) continue;
            if (minecraft.player != null && (minecraft.player.isCreative() || minecraft.player.isSpectator())) {
                if (minecraft.player.isSpectator()) FactoryAPIClient.getGuiOrHud(minecraft).getSpectatorGui().onHotbarActionKeyPressed();
                else minecraft.gui.setScreen(CreativeModeScreen.getActualCreativeScreenInstance(minecraft));
                continue;
            }
            if (minecraft.hitResult instanceof BlockHitResult r && minecraft.level.getBlockState(r.getBlockPos()).getBlock() instanceof CraftingTableBlock) {
                minecraft.gameMode.useItemOn(minecraft.player, InteractionHand.MAIN_HAND, r);
            } else if (LegacyOptions.hasClassicCrafting()) {
                minecraft.getTutorial().onOpenInventory();
                minecraft.gui.setScreen(new InventoryScreen(minecraft.player));
            } else if (LegacyOptions.hasMixedCrafting()) {
                minecraft.gui.setScreen(MixedCraftingScreen.playerCraftingScreen(minecraft.player));
            } else if (hasModOnServer()) {
                CommonNetwork.sendToServer(ServerOpenClientMenuPayload.playerCrafting());
            } else {
                minecraft.getTutorial().onOpenInventory();
                minecraft.gui.setScreen(new InventoryScreen(minecraft.player));
            }
        }
        while (keyHostOptions.consumeClick()) {
            minecraft.gui.setScreen(new HostOptionsScreen());
        }
        while (keyLegacy4JSettings.consumeClick()) {
            minecraft.gui.setScreen(new Legacy4JSettingsScreen(minecraft.gui.screen()));
        }
        boolean left;
        while ((left = keyCycleHeldLeft.consumeClick()) || keyCycleHeldRight.consumeClick()) {
            if (minecraft.player != null) {
                if (minecraft.player.isSpectator()) {
                    if (FactoryAPIClient.getGuiOrHud(minecraft).getSpectatorGui().isMenuActive())
                        FactoryAPIClient.getGuiOrHud(minecraft).getSpectatorGui().onMouseScrolled(left ? -1 : 1);
                } else {
                    minecraft.player.getInventory().setSelectedSlot(Stocker.cyclic(0, minecraft.player.getInventory().getSelectedSlot() + (left ? -1 : 1), 9));
                }
            }
        }

        if (sprintTicksLeft > 0) --sprintTicksLeft;
        if (minecraft.player != null && ControllerManager.getInstance().isControllerTheLastInput()) {
            BindingState.Axis stick = ControllerManager.getInstance().getButtonState(ControllerBinding.LEFT_STICK);
            float y = Math.abs(stick.y) > stick.getDeadZone() ? stick.y : 0;
            if (((LegacyLocalPlayer) minecraft.player).canSprintController()) {
                if (y < -0.85) {
                    if (!canSprint && sprintTicksLeft == -1) sprintTicksLeft = 9;
                    else if (canSprint && sprintTicksLeft > 0) minecraft.player.setSprinting(true);
                    else canSprint = false;
                } else if (y > -0.85 && sprintTicksLeft == 0) {
                    canSprint = false;
                    sprintTicksLeft = -1;
                } else if (y > -0.5 && !canSprint && sprintTicksLeft > 0) canSprint = true;
            } else {
                if (y > -0.85) minecraft.player.setSprinting(false);
                canSprint = false;
                sprintTicksLeft = -1;
            }
        }

        if (!Minecraft.getInstance().isPaused()) {
            TopMessage.tick();
        }

        LegacyTipManager.updateTipTicks();
    }

    public static void postTick(Minecraft minecraft) {
        if (minecraft.level != null && minecraft.gui.screen() == null && LegacyOptions.hints.get() && LegacyTipManager.getActualTip() == null) {
            HitResult hit = minecraft.hitResult;
            if (hit instanceof BlockHitResult blockHitResult) {
                BlockState state = minecraft.level.getBlockState(blockHitResult.getBlockPos());
                if (!state.isAir() && !(state.getBlock() instanceof LiquidBlock) && state.getBlock().asItem() instanceof BlockItem) {
                    if (!knownBlocks.contains(state.getBlock()) && LegacyTipManager.setTip(LegacyTipManager.getTip(state.getBlock().asItem().getDefaultInstance())))
                        knownBlocks.add(state.getBlock());
                }
            } else if (hit instanceof EntityHitResult r) {
                Entity e = r.getEntity();
                if (!knownEntities.contains(e.getType()) && LegacyTipManager.setTip(LegacyTipManager.getTip(e)))
                    knownEntities.add(r.getEntity().getType());
            }
        }
        SkinsClientBootstrap.postTick(minecraft);
    }

    public static void postScreenInit(Screen screen) {
        if (screen.getFocused() != null && !screen.children().contains(screen.getFocused())) {
            screen.clearFocus();
        }
        if ((Minecraft.getInstance().getLastInputType().isKeyboard() || ControllerManager.getInstance().isControllerTheLastInput() || ControllerManager.getInstance().getCursorMode().isNever()) && !ControllerManager.getInstance().getCursorMode().isAlways()) {
            ControllerListener e = ControllerListener.of(screen);
            if (e.disableCursorOnInit() && !ControllerManager.getInstance().getCursorMode().isAlways())
                ControllerManager.getInstance().tryDisableCursor();
            if (ControllerManager.getInstance().isCursorDisabled && (!e.disableCursorOnInit() || ControllerManager.getInstance().getCursorMode().isAlways()))
                ControllerManager.getInstance().enableCursorAndScheduleReset();
            if (ControllerManager.getInstance().isCursorDisabled && (screen.getFocused() == null || !screen.getFocused().isFocused())) {
                ComponentPath path = screen.nextFocusPath(new FocusNavigationEvent.ArrowNavigation(ScreenDirection.DOWN));
                if (path != null) {
                    path.applyFocus(true);
                    LegacyRenderUtil.autoFocusedWidget = true;
                }
            }
        }
        ControllerManager.getInstance().resetCursor();
    }

    public static void clientPlayerJoin(LocalPlayer p) {
        gameRules = new GameRules(/*? if >=1.21.2 {*/p.connection.enabledFeatures()/*?}*/);
        LegacyCreativeTabListing.rebuildVanillaCreativeTabsItems(Minecraft.getInstance());
    }

    public static void serverPlayerJoin(ServerPlayer player) {
        if (serverPlayerJoinConsumer != null) {
            serverPlayerJoinConsumer.accept(player);
            serverPlayerJoinConsumer = null;
        }
    }

    public static void init() {
        SkinsClientBootstrap.init();
        GlobalLeaderboardsFeature.init();
        UIDefinitionManager.registerNamedUITarget("book_edit_screen", BookEditScreen.class);
        UIDefinitionManager.registerNamedUITarget("book_sign_screen", BookSignScreen.class);
        UIDefinitionManager.registerNamedUITarget("book_view_screen", BookViewScreen.class);
        LegacyGameRules.setClientRuleResolver(key -> {
            if (key == LegacyGameRules.LEGACY_FLIGHT.get() && LegacyOptions.forceLegacyFlight.get()) return true;
            if (key == LegacyGameRules.LEGACY_SWIMMING.get() && LegacyOptions.forceLegacySwimming.get()) return true;
            if (key == LegacyGameRules.LEGACY_SHIELD_CONTROLS.get() && LegacyOptions.forceLegacyShieldControls.get()) return true;
            if (key == LegacyGameRules.LEGACY_OFFHAND_LIMITS.get() && LegacyOptions.forceLegacyOffhandLimits.get()) return true;
            return hasModOnServer() && gameRules != null && gameRules.get(key);
        });
        ControlType.UpdateEvent.EVENT.register((last, actual) -> {
            UIAccessor uiAccessor = Minecraft.getInstance().gui.screen() == null ? FactoryScreenUtil.getGuiAccessor() : FactoryScreenUtil.getScreenAccessor();
            uiAccessor.reloadUI();
            LegacyTipManager.rebuildActual();
        });
        FactoryAPIClient.registerKeyMapping(registry -> {
            registry.accept(keyCrafting);
            registry.accept(keyToggleCrafting);
            registry.accept(keyHostOptions);
            registry.accept(keyLegacy4JSettings);
            registry.accept(keyCycleHeldLeft);
            registry.accept(keyCycleHeldRight);
            registry.accept(keyMenuTabLeft);
            registry.accept(keyMenuTabRight);
            registry.accept(keyMenuPageLeft);
            registry.accept(keyMenuPageRight);
            registry.accept(keyToggleCursor);
            registry.accept(keyFlyUp);
            registry.accept(keyFlyDown);
            registry.accept(keyFlyLeft);
            registry.accept(keyFlyRight);
        });
        DynamicUtil.COMMON_ITEMS.put(FactoryAPI.createVanillaLocation("ominous_banner"), () -> {
            if (Minecraft.getInstance().getConnection() == null) return ItemStack.EMPTY;
            return Raid.getOminousBannerInstance(Minecraft.getInstance().getConnection().registryAccess().lookupOrThrow(Registries.BANNER_PATTERN));
        });
        FactoryEvent.registerReloadListener(PackType.CLIENT_RESOURCES, legacyTipManager);
        FactoryEvent.registerReloadListener(PackType.CLIENT_RESOURCES, legacyCreativeListingManager);
        FactoryEvent.registerReloadListener(PackType.CLIENT_RESOURCES, legacyCraftingListingManager);
        FactoryEvent.registerReloadListener(PackType.CLIENT_RESOURCES, legacyWorldTemplateManager);
        FactoryEvent.registerReloadListener(PackType.CLIENT_RESOURCES, categoryManager);
        FactoryEvent.registerReloadListener(PackType.CLIENT_RESOURCES, legacyTipOverridesManager);
        FactoryEvent.registerReloadListener(PackType.CLIENT_RESOURCES, legacyBiomeOverrides);
        FactoryEvent.registerReloadListener(PackType.CLIENT_RESOURCES, optionPresetsManager);
        FactoryEvent.registerReloadListener(PackType.CLIENT_RESOURCES, controlTypesManager);
        FactoryEvent.registerReloadListener(PackType.CLIENT_RESOURCES, legacyResourceManager);
        FactoryEvent.registerReloadListener(PackType.CLIENT_RESOURCES, stoneCuttingGroupManager);
        FactoryEvent.registerReloadListener(PackType.CLIENT_RESOURCES, loomListingManager);
        FactoryEvent.registerReloadListener(PackType.CLIENT_RESOURCES, typeCraftingTabs);
        FactoryEvent.registerReloadListener(PackType.CLIENT_RESOURCES, mixedCraftingTabs);
        FactoryEvent.registerReloadListener(PackType.CLIENT_RESOURCES, controlTooltipGuiManager);
        FactoryEvent.registerReloadListener(PackType.CLIENT_RESOURCES, leaderBoardListingManager);
        FactoryEvent.registerReloadListener(PackType.CLIENT_RESOURCES, howToPlaySectionManager);
        FactoryOptions.NEAREST_MIPMAP_SCALING.setDefault(true);
        FactoryOptions.RANDOM_BLOCK_ROTATIONS.setDefault(false);
        LegacyControlsOptions.STORAGE.preLoad.register(LegacyOptions::loadDeprecatedConfigs);
        FactoryAPIClient.setup(m -> {
            LegacyControls.setup(m);
            MCAccount.loadAll();
            knownBlocks = new KnownListing<>(BuiltInRegistries.BLOCK, m.gameDirectory.toPath());
            knownEntities = new KnownListing<>(BuiltInRegistries.ENTITY_TYPE, m.gameDirectory.toPath());
            LegacySaveCache.setup(m);
            LegacyOptions.CLIENT_STORAGE.load();
            DownloadedSkinPackStore.resetOutdatedPacks(m);
            LegacyRenderDistance.initDefault();
            //? if fabric
            if (FactoryAPI.isModLoaded("modmenu")) ModMenuCompat.init();
            //? if fabric || (>=1.21 && neoforge) {
            if (FactoryAPI.isModLoaded("sodium")) SodiumCompat.init();
            if (FactoryAPI.isModLoaded("iris")) IrisCompat.init();
            //?}
            LegacyGuiElements.setup(m);

            HelpAndOptionsScreen.CHANGE_SKIN = new ScreenSection<>() {
                @Override
                public net.minecraft.network.chat.Component title() {
                    return HelpAndOptionsScreen.CHANGE_SKIN_OPTIONS.title();
                }

                @Override
                public Screen build(Screen parent) {
                    return SkinsClientBootstrap.createChangeSkinScreen(parent);
                }
            };
        });

        FactoryAPIClient.registerBlockColor(registry -> {
            registry.accept(List.of(new BlockTintSource() {
                @Override
                public int color(BlockState blockState) {
                    return GrassColor.getDefaultColor();
                }

                @Override
                public int colorInWorld(BlockState blockState, net.minecraft.client.renderer.block.BlockAndTintGetter blockAndTintGetter, BlockPos blockPos) {
                    return blockAndTintGetter == null || blockPos == null ? GrassColor.getDefaultColor() : BiomeColors.getAverageGrassColor(blockAndTintGetter, blockPos);
                }
            }), SHRUB.get());
            BlockTintSource blockColor = new BlockTintSource() {
                @Override
                public int color(BlockState blockState) {
                    return -1;
                }

                @Override
                public int colorInWorld(BlockState blockState, net.minecraft.client.renderer.block.BlockAndTintGetter blockAndTintGetter, BlockPos blockPos) {
                    if (blockAndTintGetter != null && blockPos != null) {
                        BlockEntity blockEntity = blockAndTintGetter.getBlockEntity(blockPos);
                        if (blockEntity instanceof LegacyPistonMovingBlockEntity e && e.getRenderingBlockEntity() != null && LegacyOptions.enhancedPistonMovingRenderer.get()) {
                            blockEntity = e.getRenderingBlockEntity();
                        }
                        if (blockEntity instanceof WaterCauldronBlockEntity be) {
                            if (!be.hasWater())
                                return be.getPotionColor();
                            else if (be.waterColor != null) return WaterCauldronBlockEntity.getOpaqueColor(be.waterColor);
                        }
                        return BiomeColors.getAverageWaterColor(blockAndTintGetter, blockPos);
                    }
                    return -1;
                }
            };
            registry.accept(List.of(blockColor), Blocks.WATER_CAULDRON);
            registry.accept(List.of(blockColor), LegacyRegistries.COLORED_WATER_CAULDRON.get());
            registry.accept(List.of(new BlockTintSource() {
                @Override
                public int color(BlockState blockState) {
                    return LegacyBiomeOverride.getOrDefault(FactoryAPI.createVanillaLocation("birch_forest")).foliageColor().orElse(FoliageColor.FOLIAGE_BIRCH);
                }

                @Override
                public int colorInWorld(BlockState blockState, net.minecraft.client.renderer.block.BlockAndTintGetter blockAndTintGetter, BlockPos blockPos) {
                    return LegacyBiomeOverride.getOrDefault(FactoryAPI.createVanillaLocation("birch_forest")).foliageColor().orElse(FoliageColor.FOLIAGE_BIRCH);
                }
            }), Blocks.BIRCH_LEAVES);
        });
        fastLeavesModels.put(Blocks.OAK_LEAVES, FactoryAPI.createVanillaLocation("fast_oak_leaves"));
        fastLeavesModels.put(Blocks.SPRUCE_LEAVES, FactoryAPI.createVanillaLocation("fast_spruce_leaves"));
        fastLeavesModels.put(Blocks.BIRCH_LEAVES, FactoryAPI.createVanillaLocation("fast_birch_leaves"));
        fastLeavesModels.put(Blocks.JUNGLE_LEAVES, FactoryAPI.createVanillaLocation("fast_jungle_leaves"));
        fastLeavesModels.put(Blocks.ACACIA_LEAVES, FactoryAPI.createVanillaLocation("fast_acacia_leaves"));
        fastLeavesModels.put(Blocks.CHERRY_LEAVES, FactoryAPI.createVanillaLocation("fast_cherry_leaves"));
        fastLeavesModels.put(Blocks.DARK_OAK_LEAVES, FactoryAPI.createVanillaLocation("fast_dark_oak_leaves"));
        fastLeavesModels.put(Blocks.MANGROVE_LEAVES, FactoryAPI.createVanillaLocation("fast_mangrove_leaves"));
        fastLeavesModels.put(Blocks.PALE_OAK_LEAVES, FactoryAPI.createVanillaLocation("fast_pale_oak_leaves"));
        fastLeavesModels.put(Blocks.AZALEA_LEAVES, FactoryAPI.createVanillaLocation("fast_azalea_leaves"));
        fastLeavesModels.put(Blocks.FLOWERING_AZALEA_LEAVES, FactoryAPI.createVanillaLocation("fast_flowering_azalea_leaves"));

        FactoryAPIClient.registerExtraModels(register -> fastLeavesModels.values().forEach(register));
        FactoryAPIClient.registerMenuScreen(registry -> {
            registry.register(LegacyRegistries.CRAFTING_PANEL_MENU.get(), LegacyCraftingScreen::craftingScreen);
            registry.register(LegacyRegistries.PLAYER_CRAFTING_PANEL_MENU.get(), LegacyCraftingScreen::playerCraftingScreen);
            registry.register(LegacyRegistries.LOOM_PANEL_MENU.get(), LegacyLoomScreen::new);
            registry.register(LegacyRegistries.STONECUTTER_PANEL_MENU.get(), LegacyStonecutterScreen::new);
            registry.register(LegacyRegistries.MERCHANT_MENU.get(), LegacyMerchantScreen::new);
        });
        FactoryAPIClient.preTick(Legacy4JClient::preTick);
        FactoryAPIClient.postTick(Legacy4JClient::postTick);
        FactoryAPIClient.PlayerEvent.JOIN_EVENT.register(Legacy4JClient::clientPlayerJoin);
        FactoryAPIClient.STOPPING.register(m -> {
            knownBlocks.save();
            knownEntities.save();
            PackAlbum.applyDefaultResourceAlbum();
            LegacyOptions.lastLoadedVersion.set(Legacy4J.VERSION.get());
            LegacyOptions.lastLoadedMinecraftVersion.set(SharedConstants.getCurrentVersion().name());
            LegacyOptions.CLIENT_STORAGE.save();
        });
        FactoryEvent.ServerSave.EVENT.register((server, log, flush, force) -> {
            LegacySaveCache.retakeWorldIcon = true;
            knownBlocks.save();
            knownEntities.save();
        });
        registerBuiltInPacks();
        LegacyUIElementTypes.init();
        FactoryRenderStateExtension.types.add(new FactoryRenderStateExtension.Type<>(ThrownTridentRenderState.class, LoyaltyLinesRenderState::new));
        FactoryRenderStateExtension.types.add(new FactoryRenderStateExtension.Type<>(FireworkRocketRenderState.class, LegacyFireworkRenderState::new));
        FactoryRenderStateExtension.types.add(new FactoryRenderStateExtension.Type<>(LivingEntityRenderState.class, LegacyLivingEntityRenderState::new));
        FactoryRenderStateExtension.types.add(new FactoryRenderStateExtension.Type<>(VillagerRenderState.class, LegacyVillagerRenderState::new));

        FactoryAPIClient.registerRenderLayer(r -> {
            if (r.getEntityRenderer(
                    //$ if >=26.2 'EntityTypes' else 'EntityType'
                    EntityTypes
                            .GHAST) instanceof GhastRenderer renderer) {
                r.register(renderer, new EyesLayer<>(renderer) {
                    @Override
                    public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int i, GhastRenderState entityRenderState, float f, float g) {
                        if (!entityRenderState.isCharging) return;
                        super.submit(poseStack, submitNodeCollector, i, entityRenderState, f, g);
                    }

                    @Override
                    public RenderType renderType() {
                        return GHAST_SHOOTING_GLOW;
                    }
                });
            }
            if (r.getEntityRenderer(
                    //$ if >=26.2 'EntityTypes' else 'EntityType'
                    EntityTypes
                            .DROWNED) instanceof DrownedRenderer renderer) {
                r.register(renderer, new EyesLayer<>(renderer) {
                    @Override
                    public RenderType renderType() {
                        return DROWNED_GLOW;
                    }
                });
            }
        });
        //? if neoforge {
        /*FactoryAPIPlatform.getModEventBus().addListener(EventPriority.NORMAL,false, RegisterPresetEditorsEvent.class, e->Legacy4JClient.VANILLA_PRESET_EDITORS.forEach(((o, presetEditor) -> o.ifPresent(worldPresetResourceKey -> e.register(worldPresetResourceKey, presetEditor)))));
         *///?}
        //? if forge {
        /*RegisterPresetEditorsEvent.getBus(FactoryAPIPlatform.getModEventBus()).addListener(e-> Legacy4JClient.VANILLA_PRESET_EDITORS.forEach(((o, presetEditor) -> o.ifPresent(worldPresetResourceKey -> e.register(worldPresetResourceKey, presetEditor)))));
         *///?}
        FactoryAPIClient.PlayerEvent.DISCONNECTED_EVENT.register(p -> {
            PackAlbum.applyDefaultResourceAlbum();
            TopMessage.setSmall(null);
            TopMessage.setMedium(null);
        });
        FactoryAPIClient.registerConfigScreen(FactoryAPIPlatform.getModInfo(MOD_ID), Legacy4JSettingsScreen::new);
        FactoryAPIClient.registerDefaultConfigScreen("minecraft", s -> new OptionsScreen(s, Minecraft.getInstance().options));
    }

    private static void registerBuiltInPacks() {
        FactoryEvent.registerBuiltInPacks(registry -> {
            registry.registerResourcePack(Legacy4J.createModLocation("legacy_resources"), true);
            registry.registerResourcePack(Legacy4J.createModLocation("legacy_waters"), true);
            registry.registerResourcePack(Legacy4J.createModLocation("console_aspects"), false);
            registry.registerResourcePack(Legacy4J.createModLocation("rosenfeld_patch"), false);
            if (FactoryAPI.getLoader().isForgeLike()) {
                registry.register("programmer_art", Legacy4J.createModLocation("programmer_art"), Component.translatable("legacy.builtin.console_programmer"), Pack.Position.TOP, false);
                registry.register("high_contrast", Legacy4J.createModLocation("high_contrast"), Component.translatable("legacy.builtin.high_contrast"), Pack.Position.TOP, false);
            }
        });
    }

    public static void updateChunks() {
        FactoryAPIClient.SECURE_EXECUTOR.execute(() -> Minecraft.getInstance().
                //$ if >=26.2 'levelExtractor' else 'levelRenderer'
                levelExtractor
                .allChanged());
    }

    public static void updateSkyShape() {
        Minecraft.getInstance().execute(() -> ((LevelRendererAccessor) Minecraft.getInstance().levelRenderer).updateSkyBuffers());
    }

    public static void buildLegacySkyDisc(VertexConsumer consumer, float f) {
        for (int k = -384; k <= 384; k += 64) {
            for (int l = -256; l <= 384; l += 64) {
                float g = (float) k;
                float f1 = (float) (k + 64);
                consumer.addVertex(g, f, l);
                consumer.addVertex(f1, f, l);
                consumer.addVertex(f1, f, l + 64);
                consumer.addVertex(g, f, l + 64);
            }
        }
    }

    public static BlockStateModel getBlockModelReplacement(BlockGetter blockGetter, BlockPos pos, BlockState blockState, /*? if <1.21.5 {*//*BakedModel*//*?} else {*/BlockStateModel/*?}*/ model) {
        BlockStateModel featureModel = LegacyChunkLoading.getFeatureModel(pos, blockState, model);
        if (featureModel != model) return featureModel;

        BlockStateModel torchModel = LegacyOptions.legacyTorchModel.get() ? LegacyTorchModel.get(blockState, model) : model;
        if (torchModel != model) return torchModel;

        boolean fastGraphics = !Minecraft.getInstance().options.cutoutLeaves().get();
        if (LegacyOptions.fastLeavesCustomModels.get() && blockState.getBlock() instanceof LeavesBlock && fastLeavesModels.containsKey(blockState.getBlock()) && (fastGraphics || LegacyOptions.fastLeavesWhenBlocked.get())) {
            if (!fastGraphics && blockGetter != null) {
                for (Direction value : Direction.values()) {
                    BlockPos relative = pos.relative(value);
                    BlockState relativeBlockState = blockGetter.getBlockState(relative);
                    if (!(relativeBlockState.getBlock() instanceof LeavesBlock) && !relativeBlockState.isSolidRender(/*? if <1.21.2 {*//*blockGetter, relative*//*?}*/)) {
                        return model;
                    }
                }
            }
            return FactoryAPIClient.getExtraModel(fastLeavesModels.get(blockState.getBlock()));
        }
        return model;
    }

    public static boolean hasModOnServer() {
        return FactoryAPIClient.hasModOnServer(MOD_ID);
    }

    public static int getEffectiveRenderDistance() {
        return Minecraft.getInstance().options.getEffectiveRenderDistance();
    }

    public static void onClientPlayerInfoChange() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.gui.screen() instanceof PlayerHostOptionsScreen s) s.closeIfPlayerLeft();
        else if (minecraft.gui.screen() instanceof ConfirmationScreen s && s.parent instanceof PlayerHostOptionsScreen playerOptions) playerOptions.closeIfPlayerLeft();
        else if (minecraft.gui.screen() instanceof HostOptionsScreen s) s.reloadPlayerButtons();
        else if (minecraft.gui.screen() instanceof LeaderboardsScreen s) {
            s.rebuildRenderableVList(minecraft);
            UIAccessor.of(s).reloadUI();
        }
    }

    public static void resetOptions(Minecraft minecraft) {
        whenResetOptions.forEach(Runnable::run);
        for (KeyMapping keyMapping : minecraft.options.keyMappings) {
            keyMapping.setKey(keyMapping.getDefaultKey());
            LegacyKeyMapping.of(keyMapping).setBinding(LegacyKeyMapping.of(keyMapping).getDefaultBinding());
            KeyMapping.resetMapping();
        }
        LegacyOptions.CLIENT_STORAGE.configMap.values().forEach(FactoryConfig::reset);
        LegacyOptions.CLIENT_STORAGE.save();
        LegacyControlsOptions.STORAGE.configMap.values().forEach(FactoryConfig::reset);
        LegacyControlsOptions.STORAGE.save();
        LegacyCommonOptions.COMMON_STORAGE.configMap.values().forEach(FactoryConfig::reset);
        LegacyCommonOptions.COMMON_STORAGE.save();
        minecraft.options.save();
    }

    public static boolean isMenuNavigationKey(KeyMapping keyMapping) {
        return keyMapping == keyMenuTabLeft || keyMapping == keyMenuTabRight || keyMapping == keyMenuPageLeft || keyMapping == keyMenuPageRight;
    }

    public static String manageAvailableSaveDirName(Consumer<File> copy, Predicate<String> exists, LevelStorageSource source, String levelId) {
        String destId = manageAvailableName(exists, levelId);
        copy.accept(source.getBaseDir().resolve(destId).toFile());
        return destId;
    }

    public static String manageAvailableName(Predicate<String> exists, String saveDirName) {
        StringBuilder builder = new StringBuilder(saveDirName);
        int repeat = 0;
        while (exists.test(builder + (repeat > 0 ? String.format(" (%s)", repeat) : "")))
            repeat++;
        if (repeat > 0)
            builder.append(String.format(" (%s)", repeat));
        return builder.toString();
    }

}

