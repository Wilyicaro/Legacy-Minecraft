package wily.legacy.client.screen;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.Object2ReferenceLinkedOpenHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.Util;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.*;
import net.minecraft.world.entity.animal.allay.Allay;
import net.minecraft.world.entity.animal.armadillo.Armadillo;
import net.minecraft.world.entity.animal.cow.AbstractCow;
import net.minecraft.world.entity.animal.cow.MushroomCow;
import net.minecraft.world.entity.animal.dolphin.Dolphin;
import net.minecraft.world.entity.animal.equine.AbstractChestedHorse;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.animal.equine.Horse;
import net.minecraft.world.entity.animal.equine.Llama;
import net.minecraft.world.entity.animal.feline.Cat;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.animal.golem.SnowGolem;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
//? if >=1.21.11 {
import net.minecraft.world.entity.animal.nautilus.AbstractNautilus;
//?}
import net.minecraft.world.entity.animal.panda.Panda;
import net.minecraft.world.entity.animal.parrot.Parrot;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.decoration.*;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Shulker;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.entity.monster.zombie.ZombieVillager;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.*;
import net.minecraft.world.entity.vehicle.boat.Boat;
import net.minecraft.world.entity.vehicle.boat.ChestBoat;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.entity.vehicle.minecart.MinecartChest;
import net.minecraft.world.entity.vehicle.minecart.MinecartFurnace;
import net.minecraft.world.entity.vehicle.minecart.MinecartHopper;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.RecipePropertySet;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.entity.vault.VaultState;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.sdl.SDLMouse;
import wily.factoryapi.FactoryAPIClient;
import wily.factoryapi.FactoryEvent;
import wily.factoryapi.base.ArbitrarySupplier;
import wily.factoryapi.base.client.MinecraftAccessor;
import wily.factoryapi.util.ColorUtil;
import wily.factoryapi.util.FactoryItemUtil;
import wily.legacy.Legacy4J;
import wily.legacy.Legacy4JClient;
import wily.legacy.block.entity.WaterCauldronBlockEntity;
import wily.legacy.client.CommonColor;
import wily.legacy.client.ControlType;
import wily.legacy.client.LegacyOptions;
import wily.legacy.client.LegacyTipManager;
import wily.legacy.client.controller.BindingState;
import wily.legacy.client.controller.ControllerBinding;
import wily.legacy.client.controller.LegacyKeyMapping;
import wily.legacy.inventory.LegacySlotDisplay;
import wily.legacy.init.LegacyGameRules;
import wily.legacy.mixin.base.*;
import wily.legacy.mixin.base.client.KeyboardHandlerAccessor;
import wily.legacy.util.IOUtil;
import wily.legacy.util.LegacyComponents;
import wily.legacy.util.LegacyItemUtil;
import wily.legacy.util.client.LegacyFontUtil;
import wily.legacy.util.client.LegacyRenderUtil;

import java.io.BufferedReader;
import java.io.IOException;
import java.util.*;
import java.util.function.*;

import static net.minecraft.world.level.block.JukeboxBlock.HAS_RECORD;

public interface ControlTooltip {
    String CONTROL_TOOLTIPS = "control_tooltips";

    BiFunction<String, Style, ComponentIcon> CONTROL_ICON_FUNCTION = Util.memoize((s, style) -> ComponentIcon.of(Component.literal(s).withStyle(style)));
    Function<Icon[], Icon> COMPOUND_ICON_FUNCTION = Util.memoize(icons -> (CompoundIcon) () -> icons);
    Function<String, MutableComponent> CONTROL_ACTION_CACHE = Util.memoize(s -> Component.translatable(s));

    String MOUSE_BASE_CHAR = "\uC002";
    String MOUSE_BASE_FOCUSED_CHAR = "\uC003";
    String KEY_CHAR = "\uC000";
    String KEY_PRESSED_CHAR = "\uC001";
    Component MORE = Component.literal("...").withStyle(ChatFormatting.GRAY);
    Component SPACE = Component.literal("  ");
    Component PLUS = Component.literal("+");
    ComponentIcon SPACE_ICON = ComponentIcon.of(SPACE);
    ComponentIcon PLUS_ICON = ComponentIcon.of(PLUS);
    Function<ComponentIcon[], ComponentIcon> COMPOUND_COMPONENT_ICON_FUNCTION = Util.memoize(CompoundComponentIcon::new);
    Map<String, ArbitrarySupplier<ComponentIcon>> commonIcons = new HashMap<>();
    ArbitrarySupplier<ComponentIcon> PLAYER_MOVEMENT = registerCommonComponentIcon("player_movement", () -> ControlType.getActiveType().isKbm() ? CompoundComponentIcon.of(getKeyIcon(InputConstants.KEY_W), getKeyIcon(InputConstants.KEY_A), getKeyIcon(InputConstants.KEY_S), getKeyIcon(InputConstants.KEY_D)) : ControllerBinding.LEFT_STICK.getIcon());
    ArbitrarySupplier<ComponentIcon> MENU_QUICK_ACTION = registerCommonComponentIcon("menu_quick_action", () -> ControlType.getActiveType().isKbm() ? CompoundComponentIcon.of(getKeyIcon(InputConstants.MOUSE_BUTTON_LEFT), PLUS_ICON, getKeyIcon(InputConstants.KEY_LSHIFT)) : ControllerBinding.UP_BUTTON.getIcon());
    ArbitrarySupplier<ComponentIcon> NAVIGATION = registerCommonComponentIcon("navigation", () -> ControlType.getActiveType().isKbm() ? CompoundComponentIcon.of(getKeyIcon(InputConstants.KEY_UP), getKeyIcon(InputConstants.KEY_LEFT), getKeyIcon(InputConstants.KEY_DOWN), getKeyIcon(InputConstants.KEY_RIGHT)) : ControllerBinding.LEFT_STICK.getIcon());
    ArbitrarySupplier<ComponentIcon> HORIZONTAL_NAVIGATION = registerCommonComponentIcon("horizontal_navigation", () -> ControlType.getActiveType().isKbm() ? CompoundComponentIcon.of(getKeyIcon(InputConstants.KEY_LEFT), getKeyIcon(InputConstants.KEY_RIGHT)) : ControllerBinding.LEFT_STICK.getIcon());
    ArbitrarySupplier<ComponentIcon> VERTICAL_NAVIGATION = registerCommonComponentIcon("vertical_navigation", () -> ControlType.getActiveType().isKbm() ? CompoundComponentIcon.of(getKeyIcon(InputConstants.KEY_UP), getKeyIcon(InputConstants.KEY_DOWN)) : ControllerBinding.LEFT_STICK.getIcon());
    ArbitrarySupplier<ComponentIcon> CONTROL_PAGE = registerCommonComponentIcon("control_page", () -> ControlType.getActiveType().isKbm() ? CompoundComponentIcon.of(ControlTooltip.getKeyIcon(InputConstants.KEY_LSHIFT), ControlTooltip.PLUS_ICON, CompoundComponentIcon.of(getKeyIcon(LegacyKeyMapping.of(Legacy4JClient.keyMenuPageLeft).getKey().getValue()), ControlTooltip.SPACE_ICON, getKeyIcon(LegacyKeyMapping.of(Legacy4JClient.keyMenuPageRight).getKey().getValue()))) : ControllerBinding.RIGHT_STICK.getIcon());
    ArbitrarySupplier<ComponentIcon> CONTROL_TAB = registerCommonComponentIcon("control_tab", () -> ControlType.getActiveType().isKbm() ? CompoundComponentIcon.of(getKeyIcon(LegacyKeyMapping.of(Legacy4JClient.keyMenuTabLeft).getKey().getValue()), ControlTooltip.SPACE_ICON, getKeyIcon(LegacyKeyMapping.of(Legacy4JClient.keyMenuTabRight).getKey().getValue())) : CompoundComponentIcon.of(ControllerBinding.LEFT_BUMPER.getIcon(), ControlTooltip.SPACE_ICON, ControllerBinding.RIGHT_BUMPER.getIcon()));
    ArbitrarySupplier<ComponentIcon> CONTROL_TYPE = registerCommonComponentIcon("control_type", () -> ControlType.getActiveType().isKbm() ? CompoundComponentIcon.of(ControlTooltip.getKeyIcon(InputConstants.KEY_LSHIFT), ControlTooltip.PLUS_ICON, CompoundComponentIcon.of(getKeyIcon(LegacyKeyMapping.of(Legacy4JClient.keyMenuTabLeft).getKey().getValue()), ControlTooltip.SPACE_ICON, getKeyIcon(LegacyKeyMapping.of(Legacy4JClient.keyMenuTabRight).getKey().getValue()))) : CompoundComponentIcon.of(ControllerBinding.LEFT_TRIGGER.getIcon(), ControlTooltip.SPACE_ICON, ControllerBinding.RIGHT_TRIGGER.getIcon()));
    ArbitrarySupplier<ComponentIcon> LEFT_CRAFTING_TYPE = registerCommonComponentIcon("left_crafting_type", () -> ControlType.getActiveType().isKbm() ? CompoundComponentIcon.of(getKeyIcon(InputConstants.KEY_LSHIFT), PLUS_ICON, getKeyIcon(LegacyKeyMapping.of(Legacy4JClient.keyMenuTabLeft).getKey().getValue())) : ControllerBinding.LEFT_TRIGGER.getIcon());
    ArbitrarySupplier<ComponentIcon> RIGHT_CRAFTING_TYPE = registerCommonComponentIcon("right_crafting_type", () -> ControlType.getActiveType().isKbm() ? CompoundComponentIcon.of(getKeyIcon(InputConstants.KEY_LSHIFT), PLUS_ICON, getKeyIcon(LegacyKeyMapping.of(Legacy4JClient.keyMenuTabRight).getKey().getValue())) : ControllerBinding.RIGHT_TRIGGER.getIcon());
    ArbitrarySupplier<ComponentIcon> BUNDLE_SELECTION = registerCommonComponentIcon("bundle_selection", () -> ControlType.getActiveType().isKbm() ? CompoundComponentIcon.of(getKeyIcon(InputConstants.KEY_1), SPACE_ICON, getKeyIcon(InputConstants.KEY_9), SPACE_ICON, getKbmIcon(MOUSE_BASE_CHAR)) : ControllerBinding.RIGHT_STICK.getIcon());
    ArbitrarySupplier<ComponentIcon> PRESS = registerCommonComponentIcon("press", () -> ControlType.getActiveType().isKbm() ? getKeyIcon(InputConstants.KEY_RETURN) : ControllerBinding.DOWN_BUTTON.getIcon());
    ArbitrarySupplier<ComponentIcon> OPTION = registerCommonComponentIcon("option", () -> ControlType.getActiveType().isKbm() ? getKeyIcon(InputConstants.KEY_O) : ControllerBinding.UP_BUTTON.getIcon());
    ArbitrarySupplier<ComponentIcon> EXTRA = registerCommonComponentIcon("extra", () -> ControlType.getActiveType().isKbm() ? getKeyIcon(InputConstants.KEY_X) : ControllerBinding.LEFT_BUTTON.getIcon());
    ArbitrarySupplier<ComponentIcon> POINTER_MOVEMENT = registerCommonComponentIcon("pointer_movement", () -> ControlType.getActiveType().isKbm() ? getKbmIcon(MOUSE_BASE_CHAR) : ControllerBinding.LEFT_STICK.getIcon());
    ArbitrarySupplier<ComponentIcon> CAMERA_MOVEMENT = registerCommonComponentIcon("camera_movement", () -> ControlType.getActiveType().isKbm() ? getKbmIcon(MOUSE_BASE_CHAR) : ControllerBinding.LEFT_STICK.getIcon());
    ArbitrarySupplier<ComponentIcon> MENU_MAIN_ACTION = registerCommonComponentIcon("menu_main_action", () -> ControlType.getActiveType().isKbm() ? getKeyIcon(InputConstants.MOUSE_BUTTON_LEFT) : ControllerBinding.DOWN_BUTTON.getIcon());
    ArbitrarySupplier<ComponentIcon> MENU_OFF_ACTION = registerCommonComponentIcon("menu_off_action", () -> ControlType.getActiveType().isKbm() ? getKeyIcon(InputConstants.MOUSE_BUTTON_RIGHT) : ControllerBinding.LEFT_BUTTON.getIcon());
    ArbitrarySupplier<ComponentIcon> LEFT_TAB = registerCommonComponentIcon("left_tab", () -> ControlType.getActiveType().isKbm() ? getKeyIcon(LegacyKeyMapping.of(Legacy4JClient.keyMenuTabLeft).getKey().getValue()) : ControllerBinding.LEFT_BUMPER.getIcon());
    ArbitrarySupplier<ComponentIcon> RIGHT_TAB = registerCommonComponentIcon("right_tab", () -> ControlType.getActiveType().isKbm() ? getKeyIcon(LegacyKeyMapping.of(Legacy4JClient.keyMenuTabRight).getKey().getValue()) : ControllerBinding.RIGHT_BUMPER.getIcon());
    ArbitrarySupplier<ComponentIcon> CANCEL_BINDING = registerCommonComponentIcon("cancel_binding", () -> ControlType.getActiveType().isKbm() ? ControlTooltip.getKeyIcon(InputConstants.KEY_ESCAPE) : ControllerBinding.BACK.getIcon());

    static ComponentIcon getControlIcon(String s, ControlType type) {
        return CONTROL_ICON_FUNCTION.apply(s, type.styleOrEmpty());
    }

    static MutableComponent getAction(String key) {
        return CONTROL_ACTION_CACHE.apply(key);
    }

    static Component getSelectAction(GuiEventListener listener, ActionHolder.Context context) {
        return listener.isFocused() && context instanceof ActionHolder.KeyContext c && c.key() == InputConstants.KEY_RETURN ? LegacyComponents.SELECT : null;
    }

    static ArbitrarySupplier<ComponentIcon> registerCommonComponentIcon(String key, ArbitrarySupplier<ComponentIcon> supplier) {
        commonIcons.put(key, supplier);
        return supplier;
    }

    static Component getKeyMessage(int key, Screen screen) {
        for (GuiEventListener child : screen.children()) {
            Component component;
            if (child instanceof ActionHolder accessor && (component = accessor.getAction(new ActionHolder.KeyContext(new KeyEvent(key, 0, 0), screen))) != null)
                return component;
        }
        return null;
    }

    static Component getKeyboardAction(ActionHolder.KeyContext keyContext) {
        return keyContext.key() == InputConstants.KEY_NUMPADENTER && ControlType.getActiveType().isKbm() || keyContext.key() == InputConstants.KEY_RETURN && !ControlType.getActiveType().isKbm() ? LegacyComponents.SHOW_KEYBOARD : null;
    }

    static ControlTooltip.Renderer setupDefaultButtons(Renderer renderer, Screen screen) {
        return renderer.add(() -> ControlType.getActiveType().isKbm() ? getKeyIcon(InputConstants.KEY_NUMPADENTER) : ControllerBinding.DOWN_BUTTON.getIcon(), () -> getKeyMessage(InputConstants.KEY_NUMPADENTER, screen)).add(PRESS::get, () -> getKeyMessage(InputConstants.KEY_RETURN, screen));
    }

    static ControlTooltip.Renderer setupDefaultScreen(Renderer renderer, Screen screen) {
        return setupDefaultButtons(renderer, screen).add(() -> ControlType.getActiveType().isKbm() ? getKeyIcon(InputConstants.KEY_RETURN) : ControllerBinding.DOWN_BUTTON.getIcon(), () -> getKeyMessage(InputConstants.KEY_RETURN, screen)).add(() -> ControlType.getActiveType().isKbm() ? getKeyIcon(InputConstants.KEY_ESCAPE) : ControllerBinding.RIGHT_BUTTON.getIcon(), () -> screen.shouldCloseOnEsc() ? CommonComponents.GUI_BACK : null);
    }

    static ControlTooltip.Renderer setupDefaultContainerScreen(Renderer renderer, LegacyMenuAccess<?> a) {
        return renderer.
                add(MENU_MAIN_ACTION::get, () -> getMenuMainAction(a)).
                add(() -> ControlType.getActiveType().isKbm() ? getKeyIcon(InputConstants.KEY_ESCAPE) : ControllerBinding.RIGHT_BUTTON.getIcon(), () -> LegacyComponents.EXIT).
                add(MENU_OFF_ACTION::get, () -> getMenuOffAction(a)).
                add(MENU_QUICK_ACTION::get, () -> getMenuQuickAction(a)).
                add(() -> ControlType.getActiveType().isKbm() ? getKeyIcon(InputConstants.KEY_W) : ControllerBinding.RIGHT_TRIGGER.getIcon(), () -> a.getHoveredSlot() != null && a.getHoveredSlot().hasItem() && !a.isMouseDragging() && LegacyTipManager.hasTip(a.getHoveredSlot().getItem()) ? LegacyComponents.WHATS_THIS : null).
                add(() -> ControlType.getActiveType().isKbm() ? getKeyIcon(InputConstants.MOUSE_BUTTON_LEFT) : ControllerBinding.LEFT_TRIGGER.getIcon(), () -> a.getMenu().getCarried().getCount() > 1 && !a.isOutsideClick(0) ? LegacyComponents.DISTRIBUTE : null);
    }

    static Component getIconComponentFromKeyMapping(LegacyKeyMapping mapping) {
        ComponentIcon icon = getIconFromKeyMapping(mapping);
        return icon == null ? LegacyComponents.NONE : icon.getComponent();
    }

    static ComponentIcon getIconFromKeyMapping(LegacyKeyMapping mapping) {
        return ControlType.getActiveType().isKbm() ? getKeyIcon(mapping.getKey().getValue()) : mapping.getBinding() == null ? null : mapping.getBinding().getIcon();
    }

    static Component getMenuMainAction(LegacyMenuAccess<?> a) {
        if (a.isOutsideClick(0) && !a.getMenu().getCarried().isEmpty())
            return a.getMenu().getCarried().getCount() > 1 ? LegacyComponents.DROP_ALL : LegacyComponents.DROP;
        if (a.getHoveredSlot() != null && !a.isMouseDragging() && (a.getHoveredSlot().hasItem() || !a.getMenu().getCarried().isEmpty())) {
            if (a.getHoveredSlot().hasItem() && !FactoryItemUtil.equalItems(a.getHoveredSlot().getItem(), a.getMenu().getCarried()) && !isBundleAndAcceptItem(a.getHoveredSlot().getItem(), a.getMenu().getCarried())) {
                return a.getMenu().getCarried().isEmpty() ? LegacyComponents.TAKE : isBundleAndAcceptItem(a.getMenu().getCarried(), a.getHoveredSlot().getItem()) ? LegacyComponents.PICK_UP : LegacyComponents.SWAP;
            } else if (!a.getMenu().getCarried().isEmpty() && a.getHoveredSlot().mayPlace(a.getMenu().getCarried()))
                return a.getHoveredSlot().getMaxStackSize() == 1 ? LegacyComponents.PLACE_ONE : a.getMenu().getCarried().getCount() > 1 ? LegacyComponents.PLACE_ALL : LegacyComponents.PLACE;
        }
        return null;
    }

    static Component getMenuOffAction(LegacyMenuAccess<?> a) {
        if (a.isOutsideClick(1) && !a.getMenu().getCarried().isEmpty() && !a.isMouseDragging())
            return a.getMenu().getCarried().getCount() > 1 ? LegacyComponents.DROP_ONE : LegacyComponents.DROP;
        if (a.getHoveredSlot() != null && !a.isMouseDragging()) {
            if (a.getMenu().getCarried().isEmpty()) {
                if (isBundle(a.getHoveredSlot().getItem()) && BundleItem.getFullnessDisplay(a.getHoveredSlot().getItem()) > 0)
                    return LegacyComponents.PICK_UP;
                else if (a.getHoveredSlot().getItem().getCount() > 1) return LegacyComponents.TAKE_HALF;
            } else {
                if (a.getHoveredSlot().hasItem() && Legacy4JClient.hasModOnServer() && LegacyItemUtil.canRepair(a.getHoveredSlot().getItem(), a.getMenu().getCarried()))
                    return LegacyComponents.REPAIR;
                if (a.getHoveredSlot().hasItem() && Legacy4JClient.hasModOnServer() && LegacyItemUtil.isDyeableItem(a.getHoveredSlot().getItem().typeHolder()) && LegacyItemUtil.getDyeColorOrNull(a.getMenu().getCarried().getItem()) != null)
                    return LegacyComponents.DYE;
                else if (isBundle(a.getMenu().getCarried()) && BundleItem.getFullnessDisplay(a.getMenu().getCarried()) > 0 && !a.getHoveredSlot().hasItem())
                    return LegacyComponents.RELEASE;
                else if (a.getHoveredSlot().hasItem() && !a.getMenu().getCarried().isEmpty() && !FactoryItemUtil.equalItems(a.getMenu().getCarried(), a.getHoveredSlot().getItem()) && a.getHoveredSlot().mayPlace(a.getHoveredSlot().getItem()))
                    return LegacyComponents.SWAP;
                else if (!a.getHoveredSlot().hasItem() && a.getHoveredSlot().mayPlace(a.getHoveredSlot().getItem()))
                    return a.getMenu().getCarried().getCount() > 1 ? LegacyComponents.PLACE_ONE : LegacyComponents.PLACE;
            }
        }
        return null;
    }

    static Component getMenuQuickAction(LegacyMenuAccess<?> a) {
        if (a.getHoveredSlot() != null && a.getHoveredSlot().hasItem()) {
            if (a.getMenu() instanceof InventoryMenu menu) {
                for (int i = 5; i < 9; i++) {
                    if (i == a.getHoveredSlot().index) break;
                    Slot slot = menu.getSlot(i);
                    if (LegacySlotDisplay.isVisibleAndActive(slot) && menu.getSlot(i).mayPlace(a.getHoveredSlot().getItem()))
                        return LegacyComponents.EQUIP;
                }
            }
            return LegacyComponents.QUICK_MOVE;
        }
        return null;
    }

    static boolean isBundle(ItemStack stack) {
        return stack.is(ItemTags.BUNDLES);
    }

    static boolean isBundleAndAcceptItem(ItemStack stack, ItemStack itemToAccept) {
        return isBundle(stack) && BundleItem.getFullnessDisplay(stack) <= (1 - (float) itemToAccept.getCount() / itemToAccept.getMaxStackSize()) && !itemToAccept.isEmpty() && itemToAccept.getItem().canFitInsideContainerItems();
    }

    static boolean isSpear(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().endsWith("_spear");
    }

    static ControlTooltip create(Supplier<Icon> icon, Supplier<Component> action) {
        return new ControlTooltip() {
            public Icon getIcon() {
                return icon.get();
            }

            public Component getAction() {
                return action.get();
            }
        };
    }

    static ControlTooltip create(LegacyKeyMapping mapping, Supplier<Component> action) {
        return create(() -> getIconFromKeyMapping(mapping), action);
    }

    static float getAlpha() {
        return Math.max(FactoryAPIClient.getScreen() == null ? 0.0f : 0.2f, LegacyRenderUtil.getHUDOpacity());
    }

    static ComponentIcon getKbmIcon(String key) {
        return getControlIcon(key, ControlType.getKbmActiveType());
    }

    static LegacyIcon getKeyIcon(int i) {
        InputConstants.Type type = i >= 0 ? i <= 9 ? InputConstants.Type.MOUSE : InputConstants.Type.KEYBOARD : null;
        if (type == null) return null;
        InputConstants.Key key = type.getOrCreate(i);
        return ControlType.getKbmActiveType().icons().computeIfAbsent(key.getName(), i2 -> new KeyIcon(key) {
            @Override
            public Component getComponent(boolean allowPressed) {
                return getControlIcon(key.getType() == InputConstants.Type.MOUSE ? pressed() && allowPressed ? MOUSE_BASE_FOCUSED_CHAR : MOUSE_BASE_CHAR : pressed() && allowPressed ? KEY_PRESSED_CHAR : KEY_CHAR, ControlType.getKbmActiveType()).getComponent();
            }

            @Override
            public Component getOverlayComponent(boolean allowPressed) {
                return key.getDisplayName();
            }
        });
    }

    static Component getPickAction(Minecraft minecraft) {
        ItemStack result;
        BlockState b;
        if ((minecraft.hitResult instanceof EntityHitResult r && (result = r.getEntity().getPickResult()) != null || minecraft.hitResult instanceof BlockHitResult h && h.getType() != HitResult.Type.MISS && !(result = (b = minecraft.level.getBlockState(h.getBlockPos()))/*? if <1.21.4 {*//*.getBlock()*//*?}*/.getCloneItemStack(minecraft.level, h.getBlockPos(),/*? if >=1.21.4 {*/true/*?} else {*//*b*//*?}*/)).isEmpty()) && (Legacy4JClient.playerHasInfiniteMaterials() || minecraft.player.getInventory().findSlotMatchingItem(result) != -1))
            return minecraft.hitResult instanceof EntityHitResult ? LegacyComponents.PICK_ENTITY : ((LegacyKeyMapping) minecraft.options.keyPickItem).getDisplayName();

        return null;
    }

    static Component getUseAction(Minecraft minecraft) {
        if (minecraft.player == null) return null;
        Component action = getActualUse(minecraft);
        if (isSpear(minecraft.player.getMainHandItem()) && action != LegacyComponents.EQUIP)
            return LegacyComponents.CHARGE;
        return action;
    }

    static Component getAttackAction(Minecraft minecraft) {
        return minecraft.player != null && isSpear(minecraft.player.getMainHandItem()) ? LegacyComponents.JAB : getMainAction(minecraft);
    }

    static Component getMainAction(Minecraft minecraft) {
        if (minecraft.hitResult != null && minecraft.hitResult.getType() != HitResult.Type.MISS && !minecraft.level.getWorldBorder().isWithinBounds(minecraft.hitResult.getLocation().x(), minecraft.hitResult.getLocation().z()))
            return null;
        if (minecraft.hitResult instanceof BlockHitResult r && r.getType() != HitResult.Type.MISS) {
            BlockState state = minecraft.level.getBlockState(r.getBlockPos());
            if (minecraft.player.getAbilities().instabuild && minecraft.player.getMainHandItem().is(ItemTags.SWORDS))
                return null;
            if (state.getBlock() instanceof NoteBlock && !minecraft.player.getAbilities().instabuild)
                return LegacyComponents.PLAY;
            else if ((minecraft.player.getAbilities().instabuild || state.getBlock().defaultDestroyTime() >= 0 && !minecraft.player.blockActionRestricted(minecraft.level, r.getBlockPos(), minecraft.gameMode.getPlayerMode())))
                return LegacyComponents.MINE;
        }
        return null;
    }

    static Component getActualUse(Minecraft minecraft) {
        if (minecraft.hitResult != null && minecraft.hitResult.getType() != HitResult.Type.MISS && !minecraft.level.getWorldBorder().isWithinBounds(minecraft.hitResult.getLocation().x(), minecraft.hitResult.getLocation().z()))
            return null;

        BlockHitResult blockHit = minecraft.hitResult instanceof BlockHitResult r && r.getType() != HitResult.Type.MISS ? r : null;
        BlockState blockState = blockHit == null ? null : minecraft.level.getBlockState(blockHit.getBlockPos());
        Entity entity = minecraft.hitResult instanceof EntityHitResult r ? r.getEntity() : null;
        ItemStack mainHand = minecraft.player.getMainHandItem();
        Level world = minecraft.level;

        if (minecraft.player.isSleeping()) return LegacyComponents.WAKE_UP;
        if (minecraft.hitResult instanceof EntityHitResult r && (r.getEntity() instanceof AbstractVillager m && (!(m instanceof Villager v) || /*? if <1.21.5 {*//*v.getVillagerData().getProfession() != VillagerProfession.NONE*//*?} else {*/!v.getVillagerData().profession().is(VillagerProfession.NONE)/*?}*/) && !m.isTrading()))
            return LegacyComponents.TRADE;
        if (entity instanceof ItemFrame itemFrame) {
            if (!itemFrame.getItem().isEmpty())
                return LegacyComponents.ROTATE;
            if (!mainHand.isEmpty() || !minecraft.player.getOffhandItem().isEmpty())
                return LegacyComponents.PLACE;
            return null;
        }
        if (entity instanceof LeashFenceKnotEntity knot) {
            BlockPos fencePos = knot.getPos();
            if (!minecraft.level.getEntities((Entity) null, new AABB(fencePos).inflate(8.0D), e -> (e instanceof Mob mob && mob.getLeashHolder() == minecraft.player) || e instanceof Boat boat && boat.getLeashHolder() == minecraft.player || e instanceof ChestBoat chestBoat && chestBoat.getLeashHolder() == minecraft.player).isEmpty())
                return LegacyComponents.ATTACH;
            return LegacyComponents.DETACH;
        }
        if (minecraft.hitResult instanceof EntityHitResult r && r.getEntity() instanceof ArmorStand stand) {
            if (minecraft.player.isShiftKeyDown())
                return LegacyComponents.CHANGE_POSE;
            double hitY = r.getLocation().y - stand.getY();
            return mainHand.isEmpty() ? switch ((int) (hitY * 10)) {
                case 16, 17, 18, 19 -> !stand.getItemBySlot(EquipmentSlot.HEAD).isEmpty() ? LegacyComponents.TAKE : null;
                case 9, 10, 11, 12, 13, 14, 15 -> (!stand.getItemBySlot(EquipmentSlot.CHEST).isEmpty() || !stand.getItemBySlot(EquipmentSlot.MAINHAND).isEmpty() || !stand.getItemBySlot(EquipmentSlot.OFFHAND).isEmpty()) ? LegacyComponents.TAKE : null;
                case 4, 5, 6, 7, 8 -> !stand.getItemBySlot(EquipmentSlot.LEGS).isEmpty() ? LegacyComponents.TAKE : null;
                default -> !stand.getItemBySlot(EquipmentSlot.FEET).isEmpty() ? LegacyComponents.TAKE : null;
            } : LegacyComponents.EQUIP;
        }
        boolean isLeashedToPlayer = (entity instanceof Mob m && m.getLeashHolder() == minecraft.player) || entity instanceof Boat b && b.getLeashHolder() == minecraft.player || entity instanceof ChestBoat cb && cb.getLeashHolder() == minecraft.player;
        if (isLeashedToPlayer)
            return LegacyComponents.UNLEASH;
        if (blockState != null && blockState.is(BlockTags.FENCES) && blockHit != null)
            if (!minecraft.level.getEntities((Entity) null, new AABB(blockHit.getBlockPos()).inflate(8.0D), e -> (e instanceof Mob mob && mob.getLeashHolder() == minecraft.player) || e instanceof Boat boat && boat.getLeashHolder() == minecraft.player || e instanceof ChestBoat chestBoat && chestBoat.getLeashHolder() == minecraft.player).isEmpty())
                return LegacyComponents.ATTACH;
        if (mainHand.getItem() instanceof LeadItem) {
            boolean isLeashableEntity = (entity instanceof Mob m && m.canBeLeashed(/* ? if <1.20.5 { *//* minecraft.player *//* ?} */)) || entity instanceof AbstractHorse || entity instanceof Llama || entity instanceof Parrot || entity instanceof Boat || entity instanceof ChestBoat;
            if (isLeashableEntity)
                return LegacyComponents.LEASH;
            if (entity != null)
                return null;
        }
        if (entity instanceof Creeper creeper && !creeper.isIgnited())
            for (InteractionHand hand : InteractionHand.values())
                if (minecraft.player.getItemInHand(hand).is(Items.FLINT_AND_STEEL))
                    return LegacyComponents.IGNITE;
        //? if >=1.21.11 {
        if (entity instanceof AbstractNautilus nautilus && canOpenNautilusInventory(minecraft, nautilus))
            return LegacyComponents.OPEN;
        if (entity instanceof AbstractNautilus nautilus) {
            if (canEquipNautilus(nautilus, mainHand, EquipmentSlot.SADDLE))
                return LegacyComponents.SADDLE;
            if (canEquipNautilus(nautilus, mainHand, EquipmentSlot.BODY))
                return LegacyComponents.EQUIP;
        }
        //?}
        if (entity instanceof Wolf wolf && wolf.isTame() && mainHand.has(DataComponents.EQUIPPABLE) && mainHand.get(DataComponents.EQUIPPABLE).slot() == EquipmentSlot.BODY && wolf.getItemBySlot(EquipmentSlot.BODY).isEmpty()) 
            return LegacyComponents.EQUIP;
        if (entity instanceof TamableAnimal a && a.isTame() && a.isOwnedBy(minecraft.player)/*? if >=1.21.11 {*/ && !(a instanceof AbstractNautilus)/*?}*/ && (!canDyeEntity(minecraft, minecraft.player.getMainHandItem()) && !canDyeEntity(minecraft, minecraft.player.getOffhandItem())) && (!(a instanceof Parrot p) || (p.onGround() && !minecraft.player.isPassenger())))
            return a.isInSittingPose() ? LegacyComponents.FOLLOW_ME : LegacyComponents.SIT;
        if (entity instanceof Allay allay) {
            ItemStack allayItem = allay.getItemInHand(InteractionHand.MAIN_HAND);
            ItemStack main = minecraft.player.getMainHandItem();
            if (main.isEmpty() && !allayItem.isEmpty())
                return LegacyComponents.TAKE;
            if (allayItem.isEmpty() && !main.isEmpty() && !main.is(Items.LEAD))
                return LegacyComponents.GIVE;
        }
        if (entity instanceof AbstractChestedHorse horse && mainHand.is(Items.CHEST) && horse.isTamed() && !horse.hasChest() && !horse.isVehicle() && !minecraft.player.isSecondaryUseActive())
            return LegacyComponents.ATTACH_CHEST;
        if (entity != null && entity.getType() == /*? if <26.2 {*//*EntityType*//*?} else {*/EntityTypes/*?}*/.COMMAND_BLOCK_MINECART) {
            if (minecraft.player.canUseGameMasterBlocks())
                return LegacyComponents.EDIT;
        }
        if (entity instanceof AbstractHorse h && h.isTamed() && minecraft.player.isSecondaryUseActive())
            return LegacyComponents.OPEN;
        if (entity instanceof MinecartChest || entity instanceof MinecartHopper)
            return LegacyComponents.OPEN;
        if (entity instanceof ChestBoat && minecraft.player.isSecondaryUseActive())
            return LegacyComponents.OPEN;
        if (entity instanceof HappyGhast ghast && mainHand.is(ItemTags.HARNESSES) && ghast.canUseSlot(EquipmentSlot.BODY) && ghast.getItemBySlot(EquipmentSlot.BODY).isEmpty())
            return LegacyComponents.HARNESS;
        if (/*? if <1.21.5 {*//*MainHand.getItem() instanceof SaddleItem && *//*?}*/minecraft.hitResult instanceof EntityHitResult r && r.getEntity() instanceof /*? if <1.21.5 {*//*Saddleable*//*?} else {*/ Mob/*?}*/ s &&/*? if <1.21.5 {*//*s.isSaddleable()*//*?} else {*/s.isEquippableInSlot(mainHand, EquipmentSlot.SADDLE)/*?}*/ && !s.isSaddled() && (!(s instanceof AbstractHorse h) || h.isTamed())) {
            return LegacyComponents.SADDLE;
        }
        if (entity instanceof LivingEntity living && mainHand.getItem() instanceof ShearsItem) {
            if (canShearEquipment(living, EquipmentSlot.BODY) && living.getItemBySlot(EquipmentSlot.BODY).is(ItemTags.HARNESSES))
                return LegacyComponents.REMOVE_HARNESS;
            //? if >=1.21.11 {
            if (living instanceof AbstractNautilus && canShearEquipment(living, EquipmentSlot.BODY))
                return LegacyComponents.REMOVE_ARMOR;
            //?}
            if (canShearEquipment(living, EquipmentSlot.SADDLE))
                return LegacyComponents.REMOVE_SADDLE;
        }
        if (minecraft.hitResult instanceof EntityHitResult r) {
            if (entity instanceof AbstractHorse h && h.isTamed() && !mainHand.is(Items.SADDLE) && mainHand.has(DataComponents.EQUIPPABLE) && mainHand.get(DataComponents.EQUIPPABLE).slot().equals(EquipmentSlot.BODY) && h.isEquippableInSlot(mainHand, EquipmentSlot.BODY) && h.getItemBySlot(EquipmentSlot.BODY).isEmpty())
                return LegacyComponents.EQUIP;
            if (entity instanceof Llama llama && llama.isTamed() && mainHand.is(ItemTags.WOOL_CARPETS) && llama.getItemBySlot(EquipmentSlot.BODY).isEmpty())
                return LegacyComponents.EQUIP;
        }
        if (entity != null && ((EntityAccessor)entity).canVehicleAddPassenger(minecraft.player) && ((EntityAccessor)entity).canRideVehicle(entity)) {
            boolean holdingLead = minecraft.player.getMainHandItem().getItem() instanceof LeadItem;
            if (!holdingLead) {
                if (entity instanceof Boat || entity instanceof ChestBoat) return LegacyComponents.SAIL;
                else if (entity instanceof AbstractMinecart m && /*? if <1.21.2 {*//*m.getMinecartType() == AbstractMinecart.Type.RIDEABLE*//*?} else {*/m.isRideable()/*?}*/)
                    return LegacyComponents.RIDE;
                else if ((entity instanceof HappyGhast ghast && !entity.isVehicle() && !ghast.getItemBySlot(EquipmentSlot.BODY).isEmpty()) || entity instanceof /*? if <1.21.5 {*//*Saddleable*//*?} else {*/ Mob/*?}*/ s && !entity.isVehicle() && ((!(entity instanceof AbstractHorse) && s.isSaddled()) || entity instanceof AbstractHorse h && !minecraft.player.isSecondaryUseActive() && (h.isTamed() && !h.isFood(minecraft.player.getMainHandItem()) || minecraft.player.getMainHandItem().isEmpty())))
                    return LegacyComponents.MOUNT;
            }
        }
        if (blockState != null && blockState.getBlock() instanceof BedBlock) return LegacyComponents.SLEEP;
        if (blockState != null && blockState.getBlock() instanceof NoteBlock) return LegacyComponents.CHANGE_PITCH;
        if (blockState != null && blockState.getBlock() instanceof RedStoneOreBlock) return LegacyComponents.USE;
        if (blockState != null && (blockState.getBlock() instanceof RepeaterBlock || blockState.getBlock() instanceof ComparatorBlock || blockState.getBlock() instanceof RedstoneWireBlock))
            return LegacyComponents.USE;
        if (blockState != null && blockState.getBlock() instanceof ComposterBlock && blockState.getValue(ComposterBlock.LEVEL) == 8)
            return LegacyComponents.COLLECT;
        if (blockState != null && blockState.getBlock() instanceof JukeboxBlock && blockState.getValue(HAS_RECORD))
            return LegacyComponents.EJECT;
        if (blockState != null && blockState.getBlock() instanceof DaylightDetectorBlock)
            return LegacyComponents.INVERT;
        if (blockState != null && blockState.getBlock() instanceof BellBlock)
            return LegacyComponents.RING;
        if (blockState != null && blockState.getBlock() instanceof LecternBlock) {
            if (blockState.getValue(LecternBlock.HAS_BOOK)) return LegacyComponents.READ;
            for (InteractionHand h : InteractionHand.values())
                if (minecraft.player.getItemInHand(h).is(Items.WRITABLE_BOOK) || minecraft.player.getItemInHand(h).is(Items.WRITTEN_BOOK))
                    return LegacyComponents.PLACE;
            return null;
        }
        if (blockHit != null && blockState != null && blockState.getBlock() instanceof ChiseledBookShelfBlock shelf) {
            OptionalInt slot = shelf.getHitSlot(blockHit, blockHit.getDirection());
            if (slot.isPresent()) { int s = slot.getAsInt();
                if (blockState.getValue(ChiseledBookShelfBlock.SLOT_OCCUPIED_PROPERTIES.get(s)))
                    return LegacyComponents.REMOVE;
                for (InteractionHand h : InteractionHand.values()) { ItemStack item = minecraft.player.getItemInHand(h);
                    if (item.is(Items.BOOK) || item.is(Items.WRITABLE_BOOK) || item.is(Items.WRITTEN_BOOK) || item.is(Items.ENCHANTED_BOOK))
                        return LegacyComponents.PLACE;
                }
            }
        }
        if (blockHit != null && blockState != null && blockState.getBlock() instanceof ShelfBlock shelf && minecraft.level.getBlockEntity(blockHit.getBlockPos()) instanceof ShelfBlockEntity shelfEntity) {
            OptionalInt slot = shelf.getHitSlot(blockHit, blockState.getValue(ShelfBlock.FACING));
            if (slot.isPresent()) {
                ItemStack item = shelfEntity.getItem(slot.getAsInt());
                if (mainHand.isEmpty())
                    return item.isEmpty() ? null : LegacyComponents.TAKE;
                return item.isEmpty() ? LegacyComponents.PLACE : LegacyComponents.SWAP;
            }
        }
        if (blockState != null) {
            for (InteractionHand hand : InteractionHand.values()) {
                ItemStack item = minecraft.player.getItemInHand(hand);
                if (item.is(Items.HONEYCOMB) && HoneycombItem.WAXABLES.get().containsKey(blockState.getBlock()))
                    return LegacyComponents.WAX;
                if (LegacyItemUtil.canScrape(item) && (HoneycombItem.WAX_OFF_BY_BLOCK.get().containsKey(blockState.getBlock()) || WeatheringCopper.getPrevious(blockState).isPresent()))
                    return LegacyComponents.SCRAPE;
            }
            if (blockState.is(BlockTags.COPPER_GOLEM_STATUES) && !mainHand.is(ItemTags.AXES))
                return LegacyComponents.CHANGE_POSE;
        }
        if (blockHit != null && blockState != null && (blockState.getBlock() instanceof SignBlock || blockState.getBlock() instanceof CeilingHangingSignBlock || blockState.getBlock() instanceof WallHangingSignBlock)) {
            if (minecraft.level.getBlockEntity(blockHit.getBlockPos()) instanceof SignBlockEntity sign) {
                for (InteractionHand hand : InteractionHand.values())
                    if (minecraft.player.getItemInHand(hand).is(Items.HONEYCOMB) && !sign.isWaxed())
                        return LegacyComponents.WAX;
                SignText text = sign.getText(sign.getSlotPlayerIsFacing(minecraft.player));
                boolean empty = true;
                for (int i = 0; i < 4; i++)
                    if (!text.hasMessage(false)) {
                        empty = false;
                        break;
                    }
                if (empty)
                    return LegacyComponents.EDIT;
                for (InteractionHand hand : InteractionHand.values()) { ItemStack item = minecraft.player.getItemInHand(hand);
                    if (item.is(Items.GLOW_INK_SAC) && !text.hasGlowingText())
                        return LegacyComponents.GLOW;
                    if (item.is(Items.INK_SAC) && text.hasGlowingText())
                        return LegacyComponents.REMOVE_GLOW;
                    if (LegacyItemUtil.getDyeColorOrNull(item.getItem()) != null && text.getColor() != LegacyItemUtil.getDyeColor(item.getItem()))
                        return LegacyComponents.DYE;
                }
            }
            return LegacyComponents.EDIT;
        }
        if (blockState != null && blockState.getBlock() instanceof CandleCakeBlock && CandleCakeBlock.canLight(blockState)) {
            for (InteractionHand hand : InteractionHand.values()) {
                ItemStack item = minecraft.player.getItemInHand(hand);
                if (item.getItem() instanceof FlintAndSteelItem || item.getItem() instanceof FireChargeItem)
                    return LegacyComponents.IGNITE;
            }
        }
        if (blockHit != null && blockState != null && (blockState.getBlock() instanceof CakeBlock || blockState.getBlock() instanceof CandleCakeBlock) && (minecraft.player.getAbilities().instabuild || minecraft.player.getFoodData().getFoodLevel() < 20))
            return LegacyComponents.EAT;
        if (blockState != null && canHarvestSweetBerries(blockState, minecraft.player))
            return LegacyComponents.HARVEST;
        if (blockState != null && canHarvestGlowBerries(blockState))
            return LegacyComponents.HARVEST;
        if (blockHit != null && blockState != null && minecraft.player.canUseGameMasterBlocks()) {
            if (blockState.getBlock() instanceof CommandBlock)
                return LegacyComponents.EDIT;
            if (blockState.getBlock() instanceof StructureBlock)
                return LegacyComponents.CONFIGURE;
            if (blockState.getBlock() instanceof JigsawBlock)
                return LegacyComponents.CONFIGURE;
        }
        if (blockState != null && blockState.getBlock() instanceof FlowerPotBlock pot) { Block planted = /*? if <1.20.2 {*//*pot.getContent()*//*?} else {*/pot.getPotted()/*?}*/;
            if (planted != Blocks.AIR && minecraft.player.getMainHandItem().isEmpty() && minecraft.player.getOffhandItem().isEmpty())
            return LegacyComponents.COLLECT;
        }
        Component potAction = getDecoratedPotAction(minecraft, blockHit, blockState);
        if (potAction != null)
            return potAction;
        if (blockState != null && (DoorBlock.isWoodenDoor(blockState) || blockState.getBlock() instanceof TrapDoorBlock && blockState.getBlock() != Blocks.IRON_TRAPDOOR || blockState.getBlock() instanceof FenceGateBlock))
            return blockState.getValue(BlockStateProperties.OPEN) ? LegacyComponents.CLOSE : LegacyComponents.OPEN;
        if (blockState != null && (blockState.getBlock() instanceof ButtonBlock || blockState.getBlock() instanceof LeverBlock || blockState.getBlock() instanceof EnderChestBlock || blockState.getMenuProvider(minecraft.level, blockHit.getBlockPos()) != null || minecraft.level.getBlockEntity(blockHit.getBlockPos()) instanceof MenuProvider))
            return (blockState.getBlock() instanceof AbstractChestBlock || blockState.getBlock() instanceof ShulkerBoxBlock || blockState.getBlock() instanceof BarrelBlock || blockState.getBlock() instanceof HopperBlock || blockState.getBlock() instanceof DropperBlock) ? LegacyComponents.OPEN : LegacyComponents.USE;

        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack actualItem = minecraft.player.getItemInHand(hand);

            if (actualItem.isEmpty()) continue;

            // 1-Critical interactions with specific blocks (End Portal Frame, Respawn Anchor)
            if (blockState != null && blockState.getBlock() instanceof EndPortalFrameBlock) {
                if (!blockState.getValue(EndPortalFrameBlock.HAS_EYE) && actualItem.is(Items.ENDER_EYE))
                    return LegacyComponents.INSERT;
                return null;
            }
            if (blockState != null && blockState.getBlock() instanceof RespawnAnchorBlock && actualItem.is(Items.GLOWSTONE) && blockState.getValue(RespawnAnchorBlock.CHARGE) < 4)
                return LegacyComponents.CHARGE;
            // 2-Special block-item interactions (Jukebox, Beehive, Cauldron, Lodestone, Flower Pot)
            if (canUnlockVault(blockState, actualItem))
                return LegacyComponents.UNLOCK;
            if (blockState != null && blockState.getBlock() instanceof JukeboxBlock && actualItem.has(DataComponents.JUKEBOX_PLAYABLE))
                return LegacyComponents.PLAY;
            if (blockState != null && blockState.getBlock() instanceof BeehiveBlock && actualItem.is(Items.GLASS_BOTTLE) && blockState.getValue(BeehiveBlock.HONEY_LEVEL) >= 5)
                return LegacyComponents.COLLECT;
            if (blockState != null && blockState.getBlock() instanceof BeehiveBlock && actualItem.is(Items.SHEARS) && blockState.getValue(BeehiveBlock.HONEY_LEVEL) >= 5)
                return LegacyComponents.SHEAR;
            if (actualItem.is(Items.GLASS_BOTTLE)) {
                BlockHitResult hit = Item.getPlayerPOVHitResult( minecraft.level, minecraft.player, ClipContext.Fluid.SOURCE_ONLY);
                if (hit.getType() == HitResult.Type.BLOCK && minecraft.level.getFluidState(hit.getBlockPos()).is(FluidTags.WATER))
                    return LegacyComponents.COLLECT;
            }
            if (blockState != null && blockState.getBlock() instanceof ComposterBlock && blockState.getValue(ComposterBlock.LEVEL) < 7 && LegacyItemUtil.canCompost(actualItem))
                return LegacyComponents.FILL;
            if (blockHit != null && !actualItem.isEmpty() && minecraft.level.getBlockEntity(blockHit.getBlockPos()) instanceof CampfireBlockEntity e && /*? if <1.21.2 {*//*e.getCookableRecipe(actualItem).isPresent()*//*?} else {*/minecraft.level.recipeAccess().propertySet(RecipePropertySet.FURNACE_INPUT).test(actualItem)/*?}*/)
                return LegacyComponents.COOK;
                   if (actualItem.is(Items.POTION) && blockState != null && LegacyItemUtil.getPotionContent(actualItem) != null && "minecraft:water".equals(LegacyItemUtil.getPotionContent(actualItem).getRegisteredName())) {
                if (blockState.is(Blocks.DIRT) || blockState.is(Blocks.COARSE_DIRT) || blockState.is(Blocks.ROOTED_DIRT))
                    return LegacyComponents.MOISTEN;
            }
            if (blockState != null && blockState.getBlock() instanceof AbstractCauldronBlock) {
                Block block = blockState.getBlock();
                boolean isEmptyBottle = actualItem.is(Items.GLASS_BOTTLE);
                boolean isWaterBottle = actualItem.is(Items.POTION) && LegacyItemUtil.getPotionContent(actualItem) != null && "minecraft:water".equals(LegacyItemUtil.getPotionContent(actualItem).getRegisteredName());
                boolean isEmptyBucket = actualItem.is(Items.BUCKET);
                boolean isWaterBucket = actualItem.is(Items.WATER_BUCKET);
                boolean isPowderBucket = actualItem.is(Items.POWDER_SNOW_BUCKET);
                boolean isLavaBucket = actualItem.is(Items.LAVA_BUCKET);
                boolean isOtherPotion = (actualItem.is(Items.POTION) || actualItem.is(Items.SPLASH_POTION) || actualItem.is(Items.LINGERING_POTION)) && !isWaterBottle;
                boolean isArrow = actualItem.is(Items.ARROW);
                WaterCauldronBlockEntity be = null;
                if (blockHit != null && minecraft.level.getBlockEntity(blockHit.getBlockPos()) instanceof WaterCauldronBlockEntity wbe) be = wbe;
                int level = blockState.hasProperty(LayeredCauldronBlock.LEVEL) ? blockState.getValue(LayeredCauldronBlock.LEVEL) : 0;
                boolean isDyed = be != null && be.waterColor != null;
                if (isDyed && (isWaterBottle || isWaterBucket))
                    return LegacyComponents.FLUSH;
                if (isArrow && be != null && !be.hasWater() && level > 0)
                    return actualItem.getCount() > 1 ? LegacyComponents.TIP_ARROWS : LegacyComponents.TIP_ARROW;
                if (isEmptyBottle && block == Blocks.WATER_CAULDRON && !isDyed && level > 0)
                    return LegacyComponents.COLLECT;
                if (isEmptyBucket) {
                    if (block == Blocks.WATER_CAULDRON && level == 3)
                        return LegacyComponents.COLLECT;
                    if (block == Blocks.LAVA_CAULDRON || block == Blocks.POWDER_SNOW_CAULDRON)
                        return LegacyComponents.COLLECT;
                }
                if (isWaterBottle && block == Blocks.CAULDRON)
                    return LegacyComponents.FILL;
                if (isWaterBottle && block == Blocks.WATER_CAULDRON && !isDyed && level < 3)
                    return LegacyComponents.FILL;
                if (isWaterBucket) {
                    if (block == Blocks.CAULDRON || block == Blocks.LAVA_CAULDRON || block == Blocks.POWDER_SNOW_CAULDRON)
                        return LegacyComponents.FILL;
                    if (block == Blocks.WATER_CAULDRON && level < 3)
                        return LegacyComponents.FILL;
                }
                if (isPowderBucket && (block == Blocks.CAULDRON || block == Blocks.WATER_CAULDRON || block == Blocks.LAVA_CAULDRON))
                    return LegacyComponents.FILL;
                if (isLavaBucket && (block == Blocks.CAULDRON || block == Blocks.WATER_CAULDRON || block == Blocks.POWDER_SNOW_CAULDRON))
                    return LegacyComponents.FILL;
                if (isOtherPotion && block == Blocks.CAULDRON)
                    return LegacyComponents.FILL;
            }
            if (blockHit != null && minecraft.level.getBlockEntity(blockHit.getBlockPos()) instanceof WaterCauldronBlockEntity be) {
                boolean dyedItem = LegacyItemUtil.isDyedItem(actualItem);
                boolean isDyeable = LegacyItemUtil.isDyeableItem(actualItem.typeHolder());
                if (isDyeable) {
                    if (be.waterColor == null && dyedItem)
                        return LegacyComponents.CLEAN;
                    if (be.waterColor != null)
                        return LegacyComponents.DYE;
                }
                if (LegacyItemUtil.getDyeColorOrNull(actualItem.getItem()) != null)
                    return LegacyComponents.MIX;
            }
            if (blockState != null && blockState.getBlock() == Blocks.LODESTONE && actualItem.is(Items.COMPASS))
                return LegacyComponents.DIRECT;
            if (blockHit != null && actualItem.is(Items.LIGHT) && minecraft.level.getBlockState(blockHit.getBlockPos()).is(Blocks.LIGHT))
                return LegacyComponents.ADJUST;
            
            if (blockState != null && blockState.getBlock() instanceof FlowerPotBlock pot) { Block planted = /*? if <1.20.2 {*//*pot.getContent()*//*?} else {*/pot.getPotted()/*?}*/;
                if (planted == Blocks.AIR && actualItem.getItem() instanceof BlockItem b && FlowerPotBlockAccessor.getPottedByContent().containsKey(b.getBlock()))
                    return LegacyComponents.PLANT;
                if (planted != Blocks.AIR && actualItem.getItem() instanceof BlockItem b && !FlowerPotBlockAccessor.getPottedByContent().containsKey(b.getBlock()))
                    return LegacyComponents.COLLECT;
                return null;
            }
            // 3-Interactions with specific entities (Piglin barter, bucket, bucketable mobs, cow for milk)
            if (entity instanceof ZombieVillager zombieVillager && actualItem.is(Items.GOLDEN_APPLE) && !zombieVillager.isConverting())
                return LegacyComponents.CURE;
            if (entity instanceof Piglin piglin && actualItem.is(Items.GOLD_INGOT) && !piglin.isBaby() && piglin.getOffhandItem().isEmpty())
                return LegacyComponents.BARTER;
            Set<EntityType<?>> bucketable = Set.of(/*? if <26.2 {*//*EntityType*//*?} else {*/EntityTypes/*?}*/.AXOLOTL, /*? if <26.2 {*//*EntityType*//*?} else {*/EntityTypes/*?}*/.COD, /*? if <26.2 {*//*EntityType*//*?} else {*/EntityTypes/*?}*/.SALMON, /*? if <26.2 {*//*EntityType*//*?} else {*/EntityTypes/*?}*/.TROPICAL_FISH, /*? if <26.2 {*//*EntityType*//*?} else {*/EntityTypes/*?}*/.PUFFERFISH, /*? if <26.2 {*//*EntityType*//*?} else {*/EntityTypes/*?}*/.TADPOLE);
            if (actualItem.is(Items.WATER_BUCKET) && entity != null && bucketable.contains(entity.getType()))
                return LegacyComponents.COLLECT;
            BlockHitResult bucketHitResult;
            if (actualItem.getItem() instanceof BucketItem i  && !(blockState != null && blockState.getBlock() instanceof AbstractCauldronBlock)&& (bucketHitResult = mayInteractItemAt(minecraft, actualItem, Item.getPlayerPOVHitResult(minecraft.level, minecraft.player, LegacyItemUtil.getBucketFluid(i) == Fluids.EMPTY ? ClipContext.Fluid.SOURCE_ONLY : ClipContext.Fluid.NONE))) != null) {
                BlockState state = minecraft.level.getBlockState(bucketHitResult.getBlockPos());
                if (LegacyItemUtil.getBucketFluid(i) != Fluids.EMPTY) {
                    BlockState resultState = state.getBlock() instanceof LiquidBlockContainer && LegacyItemUtil.getBucketFluid(i) == Fluids.WATER ? state : minecraft.level.getBlockState(bucketHitResult.getBlockPos().relative(bucketHitResult.getDirection()));
                    if (resultState.canBeReplaced(LegacyItemUtil.getBucketFluid(i)) || resultState.isAir() || resultState.getBlock() instanceof LiquidBlockContainer container && container.canPlaceLiquid(/*? if >=1.20.2 {*/minecraft.player, /*?}*/minecraft.level, bucketHitResult.getBlockPos(), resultState, LegacyItemUtil.getBucketFluid(i)))
                        return LegacyComponents.EMPTY;
                } else if (state.getBlock() instanceof BucketPickup && !state.getFluidState().isEmpty()) return LegacyComponents.COLLECT;
            }
            if (actualItem.is(Items.BOWL) && entity instanceof MushroomCow mushroomCow && !mushroomCow.isBaby())
                return LegacyComponents.MILK;
            if (actualItem.is(Items.BUCKET) && entity instanceof AbstractCow cow && !cow.isBaby())
                return LegacyComponents.MILK;
            if (entity instanceof MinecartFurnace && actualItem.is(ItemTags.COALS)) return LegacyComponents.FUEL;
            // 4-Placement/Terrain modification (canPlace, canHang, canTill, strip bark, dig path)
            if (canPlace(minecraft, actualItem, hand) || actualItem.getItem() instanceof BoatItem && canPlaceBoat(minecraft)) {
                if (actualItem.getItem() instanceof BlockItem b && b.getBlock() instanceof LanternBlock && isHangingLanternPlacement(minecraft, actualItem, hand))
                    return LegacyComponents.HANG;
                return actualItem.getItem() instanceof BlockItem b && isPlant(b.getBlock()) ? LegacyComponents.PLANT : LegacyComponents.PLACE;
            }
            if (canHang(minecraft, blockHit, blockState, actualItem)) return LegacyComponents.HANG;
            if (canTill(minecraft, hand, actualItem)) return LegacyComponents.TILL;
            if (blockHit != null && LegacyItemUtil.blockTransformerAffectsLocation(actualItem, world, blockHit.getBlockPos(), LegacyItemUtil.Type.PEEL) && !(hand.equals(InteractionHand.MAIN_HAND) && minecraft.player.getOffhandItem().is(Items.SHIELD) && !minecraft.player.isSecondaryUseActive()))
                return LegacyComponents.PEEL_BARK;
            if (blockHit != null && LegacyItemUtil.blockTransformerAffectsLocation(actualItem, world, blockHit.getBlockPos(), LegacyItemUtil.Type.DIG))
                return LegacyComponents.DIG_PATH;
            if (actualItem.is(Items.LILY_PAD) || actualItem.is(Items.FROGSPAWN))
                return canPlaceOnWater(minecraft, actualItem) ? LegacyComponents.PLACE : null;
            // 5-Feeding/healing interactions (canFeed, canSetLoveMode, heal, tame)
            if (canTame(minecraft, hand, actualItem)) return LegacyComponents.TAME;
            if (canDyeCollar(minecraft, actualItem)) return LegacyComponents.DYE_COLLAR;
            if (canDyeEntity(minecraft, actualItem)) return LegacyComponents.DYE;
            if (canFeed(minecraft, entity, actualItem) || canFeedWithGoldenDandelion(entity, actualItem)) return LegacyComponents.FEED;
            if (canSetLoveMode(entity, actualItem)) return LegacyComponents.LOVE_MODE;
            if (entity instanceof TamableAnimal a && a.isTame() && a.isFood(actualItem) && a.getHealth() < a.getMaxHealth())
                return LegacyComponents.HEAL;
            if (actualItem.is(Items.IRON_INGOT) && entity instanceof IronGolem g && g.getHealth() < g.getMaxHealth())
                return LegacyComponents.REPAIR;
            // 6-Tool use (shears, brush, bone meal)
            if (actualItem.getItem() instanceof ShearsItem) {
                if (entity instanceof Shearable shearable && shearable.readyForShearing() || entity instanceof SnowGolem snowGolem && snowGolem.hasPumpkin())
                    return LegacyComponents.SHEAR;
                else if (blockState != null && blockState.getBlock() instanceof PumpkinBlock)
                    return LegacyComponents.CARVE;
                else if (canShearPlant(blockState))
                    return LegacyComponents.SHEAR;
            }
            if (actualItem.getItem() instanceof BrushItem) {
                if (entity instanceof Armadillo armadillo && !armadillo.isBaby())
                    return LegacyComponents.BRUSH;
                if (blockState != null && blockState.getBlock() instanceof BrushableBlock)
                    return LegacyComponents.BRUSH;
            }
            if (blockHit != null && actualItem.getItem() instanceof BoneMealItem && blockState.getBlock() instanceof BonemealableBlock b && b.isValidBonemealTarget(minecraft.level, blockHit.getBlockPos(), blockState/*? if <=1.20.2 {*//*,true*//*?}*/, BonemealSource.INTERACTION))
                return LegacyComponents.GROW;
            // 7-Equipable items (armor, saddle, lead)
            if (actualItem.getUseAnimation().equals(/*? if <1.21.2 {*//*UseAnim*//*?} else {*/ItemUseAnimation/*?}*/.BLOCK))
                return actualItem.getItem() instanceof ShieldItem && LegacyGameRules.getSidedBooleanGamerule(minecraft.player, LegacyGameRules.LEGACY_SHIELD_CONTROLS.get()) ? null : LegacyComponents.BLOCK;
            boolean lookingAtEntity = minecraft.hitResult instanceof EntityHitResult;
            if (!lookingAtEntity && /* ? if <1.21.2 { *//* actualItem.getItem() instanceof Equipable e *//* ?} else { */ actualItem.has(DataComponents.EQUIPPABLE)/* ?} */ && !actualItem.is(Items.SADDLE) && !actualItem.is(Items.LEATHER_HORSE_ARMOR) && !actualItem.is(Items.IRON_HORSE_ARMOR) && !actualItem.is(Items.GOLDEN_HORSE_ARMOR) && !actualItem.is(Items.COPPER_HORSE_ARMOR) && !actualItem.is(Items.DIAMOND_HORSE_ARMOR)) {
                EquipmentSlot slot = /* ? if <1.21.2 { *//* e.getEquipmentSlot() *//* ?} else { */ actualItem.get(DataComponents.EQUIPPABLE).slot();/* ?} */
                if ((slot == EquipmentSlot.HEAD || slot == EquipmentSlot.CHEST || slot == EquipmentSlot.LEGS || slot == EquipmentSlot.FEET) && !FactoryItemUtil.equalItems(actualItem, minecraft.player.getItemBySlot(slot)))
                    return LegacyComponents.EQUIP;
            }
            Entity vehicle = minecraft.player.getControlledVehicle();
            if (actualItem.getItem() instanceof FoodOnAStickItem<?> i && vehicle instanceof ItemSteerable && vehicle.getType() == i.canInteractWith) {
                return vehicle instanceof Pig pig ? !((ItemBasedSteeringAccessor)((PigAccessor)pig).getSteering()).getBoosting() ? LegacyComponents.BOOST : null : LegacyComponents.BOOST;
            }
            if (((actualItem.getItem() instanceof FlintAndSteelItem || actualItem.getItem() instanceof FireChargeItem) && minecraft.hitResult instanceof BlockHitResult r && blockState != null) && (BaseFireBlock.canBePlacedAt(minecraft.level, r.getBlockPos().relative(r.getDirection()), minecraft.player.getDirection()) || CampfireBlock.canLight(blockState) || CandleBlock.canLight(blockState) || CandleCakeBlock.canLight(blockState)))
                return LegacyComponents.IGNITE;
            if (LegacyItemUtil.dousesCampfires(actualItem) && blockState != null && blockState.getBlock() instanceof CampfireBlock && blockState.getValue(CampfireBlock.LIT))
                return LegacyComponents.DOUSE;
            if (actualItem.getItem() instanceof NameTagItem && FactoryItemUtil.hasCustomName(actualItem) && minecraft.hitResult instanceof EntityHitResult r && r.getEntity() instanceof LivingEntity e && !(e instanceof Player) && e.isAlive())
                return LegacyComponents.NAME;
            // 8-Projection items (bow, crossbow, trident, snowball, egg)
            if (actualItem.getItem() instanceof TridentItem) {
                float riptide = EnchantmentHelper./*? if <1.20.5 {*//*getRiptide(actualItem)*//*?} else {*/getTridentSpinAttackStrength(actualItem, minecraft.player)/*?}*/;
                if (minecraft.player.getUseItem() == actualItem) {
                    if (riptide > 0.0F)
                        return minecraft.player.getTicksUsingItem() >= 10 ? LegacyComponents.DASH : LegacyComponents.CHARGE;
                    return LegacyComponents.THROW;
                } else if (riptide <= 0.0F || minecraft.player.isInWaterOrRain())
                    return LegacyComponents.CHARGE;
            }
            if (actualItem.getItem() instanceof EggItem || actualItem.getItem() instanceof SnowballItem || actualItem.getItem() instanceof EnderpearlItem || actualItem.getItem() instanceof EnderEyeItem || actualItem.getItem() instanceof ThrowablePotionItem || actualItem.getItem() instanceof ExperienceBottleItem || actualItem.getItem() instanceof WindChargeItem)
                return LegacyComponents.THROW;
            if (actualItem.getItem() instanceof FireworkRocketItem && (minecraft.player.isFallFlying() || minecraft.hitResult instanceof BlockHitResult && minecraft.hitResult.getType() != HitResult.Type.MISS))
                return LegacyComponents.LAUNCH;
            if (actualItem.getItem() instanceof BowItem)
                return (minecraft.player.isUsingItem() && minecraft.player.getUseItem() == actualItem) ? LegacyComponents.RELEASE : (!minecraft.player.getProjectile(actualItem).isEmpty() ? LegacyComponents.DRAW : null);
            if (actualItem.getItem() instanceof CrossbowItem)
                return (CrossbowItem.isCharged(actualItem)) ? LegacyComponents.RELEASE : (!minecraft.player.getProjectile(actualItem).isEmpty() ? LegacyComponents.DRAW : null);
            // 9-Usable items (spyglass, fishing rod, goat horn)
            if (actualItem.getItem() instanceof SpyglassItem) return LegacyComponents.ZOOM;
            if ((actualItem.is(Items.WRITABLE_BOOK) || actualItem.is(Items.WRITTEN_BOOK)) && (blockState == null || !(blockState.getBlock() instanceof LecternBlock)))
                return actualItem.is(Items.WRITABLE_BOOK) ? LegacyComponents.OPEN : LegacyComponents.READ;
            if (actualItem.getItem() instanceof FishingRodItem)
                return minecraft.player.fishing != null ? LegacyComponents.REEL : LegacyComponents.CAST;
            if (actualItem.is(Items.GOAT_HORN)) {
                if (!minecraft.player.isUsingItem() && !minecraft.player.getCooldowns().isOnCooldown(actualItem))
                    return LegacyComponents.BLOW;
                return null;
            }
            if (isBundle(actualItem) && BundleItem.getFullnessDisplay(actualItem) > 0) return LegacyComponents.RELEASE;
            // 10-Consumables (food, potions) - at the very end
            if ((isEdible(actualItem) && minecraft.player.canEat(false)) || actualItem.getItem() instanceof PotionItem || actualItem.is(Items.MILK_BUCKET) || actualItem.is(Items.HONEY_BOTTLE) || actualItem.is(Items.OMINOUS_BOTTLE))
                return actualItem.getUseAnimation() == /*? if <1.21.2 {*//*UseAnim*//*?} else {*/ItemUseAnimation/*?}*/.DRINK || actualItem.is(Items.MILK_BUCKET) ? LegacyComponents.DRINK : LegacyComponents.EAT;
        }
       return null;
    }

    static BlockHitResult mayInteractItemAt(Minecraft minecraft, ItemStack usedItem, HitResult result) {
        if (result instanceof BlockHitResult r && r.getType() != HitResult.Type.MISS && minecraft.level.mayInteract(minecraft.player, r.getBlockPos()) && minecraft.player.mayUseItemAt(r.getBlockPos().relative(r.getDirection()), r.getDirection(), usedItem)) {
            return r;
        }
        return null;
    }

    static boolean isHoldingBoneMeal(Player player) {
        return player.getMainHandItem().is(Items.BONE_MEAL) || player.getOffhandItem().is(Items.BONE_MEAL);
    }

    static boolean canHarvestSweetBerries(BlockState state, Player player) {
        if (!(state.getBlock() instanceof SweetBerryBushBlock)) return false;
        int age = state.getValue(SweetBerryBushBlock.AGE);
        return age > 1 && (age < 3 || !isHoldingBoneMeal(player));
    }

    static boolean canHarvestGlowBerries(BlockState state) {
        return CaveVines.hasGlowBerries(state);
    }

    static boolean canSetLoveMode(Entity entity, ItemStack usedItem) {
        return (entity instanceof Animal a && !a.isBaby() && a.isFood(usedItem) && a.canFallInLove() && !a.isInLove() && (!(a instanceof AbstractHorse) || isLoveFood(a, usedItem)));
    }

    static boolean canUnlockVault(BlockState state, ItemStack item) {
        if (!(state != null && state.getBlock() instanceof VaultBlock) || state.getValue(VaultBlock.STATE) != VaultState.ACTIVE)
            return false;
        return state.getValue(VaultBlock.OMINOUS) ? item.is(Items.OMINOUS_TRIAL_KEY) : item.is(Items.TRIAL_KEY);
    }

    static boolean canFeed(Minecraft minecraft, Entity entity, ItemStack usedItem) {
        return (entity instanceof Animal a && a.isFood(usedItem) && (!(a instanceof AbstractHorse) && a.isBaby() || a instanceof AbstractHorse h && (a instanceof Llama || (a.isBaby() || !usedItem.is(Items.HAY_BLOCK))) && (!h.isTamed() || !isLoveFood(a, usedItem) && a.getHealth() < a.getMaxHealth() && !minecraft.player.isSecondaryUseActive()))) || (entity instanceof Panda panda && usedItem.is(Items.BAMBOO) && panda.isFood(usedItem) && !panda.isEating() && !panda.canFallInLove()) || entity instanceof Dolphin && usedItem.is(ItemTags.FISHES);
    }

    static boolean canFeedWithGoldenDandelion(Entity entity, ItemStack usedItem) {
        return entity instanceof AgeableMob mob && AgeableMob.canUseGoldenDandelion(usedItem, mob.isBaby(), 0, mob);
    }

    static boolean isLoveFood(Animal a, ItemStack stack) {
        return (a instanceof Llama && stack.is(Items.HAY_BLOCK)) || a instanceof Horse && ((stack.is(Items.GOLDEN_CARROT) || stack.is(Items.GOLDEN_APPLE) || stack.is(Items.ENCHANTED_GOLDEN_APPLE)));
    }

    static boolean canShearEquipment(LivingEntity entity, EquipmentSlot slot) {
        ItemStack item = entity.getItemBySlot(slot);
        return item.has(DataComponents.EQUIPPABLE) && item.get(DataComponents.EQUIPPABLE).canBeSheared();
    }

    //? if >=1.21.11 {
    static boolean canOpenNautilusInventory(Minecraft minecraft, AbstractNautilus nautilus) {
        return !nautilus.isBaby() && nautilus.isTame() && minecraft.player.isSecondaryUseActive() && (!nautilus.isVehicle() || nautilus.hasPassenger(minecraft.player));
    }

    static boolean canEquipNautilus(AbstractNautilus nautilus, ItemStack item, EquipmentSlot slot) {
        return nautilus.canUseSlot(slot) && nautilus.isEquippableInSlot(item, slot) && nautilus.getItemBySlot(slot).isEmpty();
    }
    //?}

    static boolean canPlace(Minecraft minecraft, ItemStack usedItem, InteractionHand hand) {
        if (minecraft.hitResult == null || minecraft.hitResult.getType() == HitResult.Type.MISS || usedItem.isEmpty())
            return false;
        if (usedItem.getItem() instanceof SpawnEggItem e)
            return !(minecraft.hitResult instanceof EntityHitResult r) || r.getEntity().getType() == e.getType(usedItem);
        if (!(minecraft.hitResult instanceof BlockHitResult r))
            return false;
        if (usedItem.getItem() instanceof BlockItem b) {
            BlockPlaceContext c = new BlockPlaceContext(minecraft.player, hand, usedItem, r);
            return c.canPlace() && ((BlockItemAccessor) b).getPlacementBlockState(c) != null;
        }
        return canPlaceArmorStand(minecraft, usedItem, hand, r) || canPlaceMinecart(minecraft, usedItem, r) || canPlaceEndCrystal(minecraft, usedItem, r);
    }

    static boolean canPlaceArmorStand(Minecraft minecraft, ItemStack usedItem, InteractionHand hand, BlockHitResult hitResult) {
        if (!(usedItem.getItem() instanceof ArmorStandItem) || hitResult.getDirection() == Direction.DOWN)
            return false;
        BlockPlaceContext context = new BlockPlaceContext(minecraft.player, hand, usedItem, hitResult);
        //~ if >=26.2 'EntityType.' -> 'EntityTypes.'
        AABB box = EntityTypes.ARMOR_STAND.getDimensions().makeBoundingBox(Vec3.atBottomCenterOf(context.getClickedPos()));
        return minecraft.level.noCollision(null, box) && minecraft.level.getEntities(null, box).isEmpty();
    }

    static boolean canPlaceMinecart(Minecraft minecraft, ItemStack usedItem, BlockHitResult hitResult) {
        return usedItem.getItem() instanceof MinecartItem && minecraft.level.getBlockState(hitResult.getBlockPos()).is(BlockTags.RAILS);
    }

    static boolean canPlaceEndCrystal(Minecraft minecraft, ItemStack usedItem, BlockHitResult hitResult) {
        if (!(usedItem.getItem() instanceof EndCrystalItem))
            return false;
        BlockPos pos = hitResult.getBlockPos();
        BlockState state = minecraft.level.getBlockState(pos);
        BlockPos above = pos.above();
        return (state.is(Blocks.OBSIDIAN) || state.is(Blocks.BEDROCK)) && minecraft.level.isEmptyBlock(above) && minecraft.level.getEntities(null, new AABB(above)).isEmpty();
    }

    static boolean canPlaceBoat(Minecraft minecraft) {
        BlockHitResult hitResult = Item.getPlayerPOVHitResult(minecraft.level, minecraft.player, ClipContext.Fluid.ANY);
        return hitResult.getType() == HitResult.Type.BLOCK && minecraft.level.mayInteract(minecraft.player, hitResult.getBlockPos());
    }

    static boolean canPlaceOnWater(Minecraft minecraft, ItemStack usedItem) {
        BlockHitResult hitResult = mayInteractItemAt(minecraft, usedItem, Item.getPlayerPOVHitResult(minecraft.level, minecraft.player, ClipContext.Fluid.SOURCE_ONLY));
        return hitResult != null && minecraft.level.getFluidState(hitResult.getBlockPos()).is(FluidTags.WATER);
    }

    static boolean isHangingLanternPlacement(Minecraft minecraft, ItemStack usedItem, InteractionHand hand) {
        if (!(minecraft.hitResult instanceof BlockHitResult hitResult) || !(usedItem.getItem() instanceof BlockItem blockItem))
            return false;
        BlockPlaceContext context = new BlockPlaceContext(minecraft.player, hand, usedItem, hitResult);
        if (!context.canPlace())
            return false;
        BlockState state = ((BlockItemAccessor) blockItem).getPlacementBlockState(context);
        return state != null && state.hasProperty(BlockStateProperties.HANGING) && state.getValue(BlockStateProperties.HANGING);
    }

    static Component getDecoratedPotAction(Minecraft minecraft, BlockHitResult hitResult, BlockState blockState) {
        if (hitResult == null || blockState == null || !(blockState.getBlock() instanceof DecoratedPotBlock) || !(minecraft.level.getBlockEntity(hitResult.getBlockPos()) instanceof DecoratedPotBlockEntity pot))
            return null;
        ItemStack stored = pot.getTheItem();
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack item = minecraft.player.getItemInHand(hand);
            if (!item.isEmpty() && (stored.isEmpty() || ItemStack.isSameItemSameComponents(stored, item) && stored.getCount() < stored.getMaxStackSize()))
                return LegacyComponents.PLACE;
        }
        return null;
    }

    static boolean canHang(Minecraft minecraft, BlockHitResult hitResult, BlockState blockState, ItemStack usedItem) {
        if (!(hitResult != null && usedItem.getItem() instanceof HangingEntityItemAccessor hanging && (Block.canSupportCenter(minecraft.level, hitResult.getBlockPos(), hitResult.getDirection()) || blockState.isSolid() || DiodeBlock.isDiode(blockState))))
            return false;

        if (hanging.getType() == /*? if <26.2 {*//*EntityType*//*?} else {*/EntityTypes/*?}*/.PAINTING) {
            return Direction.Plane.HORIZONTAL.test(hitResult.getDirection());
        } else return hanging.getType() == /*? if <26.2 {*//*EntityType*//*?} else {*/EntityTypes/*?}*/.ITEM_FRAME || hanging.getType() == /*? if <26.2 {*//*EntityType*//*?} else {*/EntityTypes/*?}*/.GLOW_ITEM_FRAME;
    }

    static boolean canTill(Minecraft minecraft, InteractionHand hand, ItemStack usedItem) {
        return minecraft.hitResult instanceof BlockHitResult b && LegacyItemUtil.blockTransformerAffectsLocation(usedItem, minecraft.level, b.getBlockPos(), LegacyItemUtil.Type.TILL);
//        if (!(usedItem.getItem() instanceof HoeItem && minecraft.hitResult instanceof BlockHitResult r)) return false;
//        Pair<Predicate<UseOnContext>, Consumer<UseOnContext>> use = HoeItem.TILLABLES.get(minecraft.level.getBlockState(r.getBlockPos()).getBlock());
//        return use != null && use.getFirst().test(new UseOnContext(minecraft.player, hand, r));
    }

    static boolean canShearPlant(BlockState state) {
        return state != null && state.getBlock() instanceof GrowingPlantHeadBlock plant && !plant.isMaxAge(state);
    }

    static boolean canTame(Minecraft minecraft, InteractionHand hand, ItemStack usedItem) {
        return minecraft.hitResult instanceof EntityHitResult e && ((e.getEntity() instanceof TamableAnimal t && !t.isTame() && ((t instanceof Wolf && usedItem.is(Items.BONE)) || (!(t instanceof Wolf) && t.isFood(usedItem)))) || (e.getEntity() instanceof Parrot && (usedItem.is(Items.WHEAT_SEEDS) || usedItem.is(Items.MELON_SEEDS) || usedItem.is(Items.PUMPKIN_SEEDS) || usedItem.is(Items.BEETROOT_SEEDS))) || (hand == InteractionHand.MAIN_HAND && e.getEntity() instanceof AbstractHorse h && !h.isTamed() && !minecraft.player.isSecondaryUseActive() && usedItem.isEmpty()));
    }

    static boolean isPlant(Block block) {
        return block instanceof BushBlock || block instanceof SugarCaneBlock || block instanceof GrowingPlantBlock || block instanceof BambooStalkBlock || block instanceof CactusBlock || block instanceof SaplingBlock || block instanceof FlowerBlock || block instanceof DoublePlantBlock || block instanceof MushroomBlock || block instanceof CropBlock || block instanceof KelpPlantBlock || block instanceof SeagrassBlock || block instanceof StemBlock || block instanceof CocoaBlock;
    }

    static boolean isEdible(ItemStack stack) {
        return stack.getUseAnimation() == /*? if <1.21.2 {*//*UseAnim*//*?} else {*/ItemUseAnimation/*?}*/.EAT;
    }

    static boolean canDyeEntity(Minecraft minecraft, ItemStack usedItem) {
        DyeColor color = LegacyItemUtil.getDyeColorOrNull(usedItem.getItem());
        if (color == null || !(minecraft.hitResult instanceof EntityHitResult result) || minecraft.player == null)
            return false;
        Entity entity = result.getEntity();
        return entity instanceof Sheep sheep && sheep.getColor() != color || entity instanceof Shulker shulker && shulker.getColor() != color || canDyeCollar(entity, minecraft.player, color);
    }

    static boolean canDyeCollar(Minecraft minecraft, ItemStack usedItem) {
        DyeColor color = LegacyItemUtil.getDyeColorOrNull(usedItem.getItem());
        return color != null && minecraft.hitResult instanceof EntityHitResult result && minecraft.player != null && canDyeCollar(result.getEntity(), minecraft.player, color);
    }

    static boolean canDyeCollar(Entity entity, Player player, DyeColor color) {
        return entity instanceof Wolf w && w.isTame() && w.isOwnedBy(player) && w.getCollarColor() != color || entity instanceof Cat c && c.isTame() && c.isOwnedBy(player) && c.getCollarColor() != color;
    }

    Icon getIcon();

    @Nullable
    Component getAction();

    interface Icon {
        int render(GuiGraphicsExtractor graphics, int x, int y, boolean allowPressed, int color, boolean simulate);

        default void clickIfInside(double tooltipX, MouseButtonEvent event) {
            click(event);
        }

        default void click(MouseButtonEvent event) {

        }

        default void release(MouseButtonEvent event) {

        }

        default int render(GuiGraphicsExtractor graphics, int x, int y, boolean allowPressed, int color) {
            return render(graphics, x, y, allowPressed, color, false);
        }

        default int render(GuiGraphicsExtractor graphics, int x, int y, boolean allowPressed) {
            return render(graphics, x, y, allowPressed, 0xFFFFFFFF);
        }

        default int getWidth() {
            return render(null, 0, 0, false, 0xFFFFFFFF, true);
        }

    }

    interface CompoundIcon extends Icon {
        static Icon of(Icon... icons) {
            return COMPOUND_ICON_FUNCTION.apply(icons);
        }

        Icon[] getIcons();

        @Override
        default void clickIfInside(double tooltipX, MouseButtonEvent event) {
            Icon[] icons = getIcons();
            for (int i = 0; i < icons.length; i++) {
                Icon icon = icons[i];
                double diffX = event.x() - tooltipX;
                if (isAdditive() || (diffX >= 0 && diffX < icon.getWidth() || i == icons.length - 1)) {
                    icon.clickIfInside(tooltipX, event);
                    if (!isAdditive()) break;
                }
                tooltipX += icon.getWidth();
            }
            if (Legacy4JClient.controllerManager.simulateShift) Legacy4JClient.controllerManager.simulateShift = false;
        }

        default boolean isAdditive() {
            return false;
        }

        @Override
        default void release(MouseButtonEvent event) {
            for (Icon icon : getIcons()) icon.release(event);
        }

        @Override
        default int render(GuiGraphicsExtractor graphics, int x, int y, boolean allowPressed, int color, boolean simulate) {
            int totalWidth = 0;
            for (Icon icon : getIcons())
                totalWidth += icon.render(graphics, x + totalWidth, y, allowPressed, color, simulate);
            return totalWidth;
        }
    }

    interface ComponentIcon extends Icon {
        static ComponentIcon of(Component component) {
            return new ComponentIcon() {
                @Override
                public Component getComponent() {
                    return component;
                }

                @Override
                public int render(GuiGraphicsExtractor graphics, int x, int y, boolean allowPressed, int color, boolean simulate) {
                    Font font = Minecraft.getInstance().font;
                    if (!simulate) graphics.text(font, getComponent(), x, y, color, false);
                    return font.width(getComponent());
                }
            };
        }

        Component getComponent();
    }

    interface Event {
        Event EMPTY = new Event() {};

        static Event of(Object o) {
            return o instanceof Event e ? e : EMPTY;
        }

        default ControlTooltip.Renderer getControlTooltips() {
            return ControlTooltip.Renderer.getInstance();
        }

        default void setupControlTooltips() {
            addControlTooltips(getControlTooltips().clear());
        }

        default void addControlTooltips(ControlTooltip.Renderer renderer) {
            if (this instanceof Gui) GuiManager.applyGUIControlTooltips(renderer, Minecraft.getInstance());
            if (this instanceof Screen s) {
                if (this instanceof LegacyMenuAccess<?> a) setupDefaultContainerScreen(renderer, a);
                else setupDefaultScreen(renderer, s);
            }
        }
    }

    interface ActionHolder {
        @Nullable
        Component getAction(Context context);

        @Nullable
        default Component getAction(Screen screen) {
            return getAction((ScreenContext) (() -> screen));
        }

        interface Context {
            default <C extends Context> Component actionOfContext(Class<C> contextClass, Function<C, Component> toAction) {
                if (contextClass.isInstance(this)) {
                    return toAction.apply(contextClass.cast(this));
                }
                return null;
            }
        }

        interface ScreenContext extends Context {
            Screen screen();
        }

        record KeyContext(KeyEvent keyEvent, Screen screen) implements ScreenContext {

            public int key() {
                return keyEvent.key();
            }

        }
    }

    class CompoundComponentIcon implements ComponentIcon, CompoundIcon {

        private final ComponentIcon[] componentIcons;
        private final MutableComponent component = Component.empty();
        private boolean isAdditive = false;

        public CompoundComponentIcon(ComponentIcon[] componentIcons) {
            this.componentIcons = Arrays.stream(componentIcons).filter(Objects::nonNull).toArray(ComponentIcon[]::new);
            for (ComponentIcon componentIcon : this.componentIcons) {
                component.append(componentIcon.getComponent());
                if (componentIcon == PLUS_ICON) isAdditive = true;
            }
        }

        public static ComponentIcon of(ComponentIcon... componentIcons) {
            return COMPOUND_COMPONENT_ICON_FUNCTION.apply(componentIcons);
        }

        @Override
        public Component getComponent() {
            return component;
        }

        @Override
        public Icon[] getIcons() {
            return componentIcons;
        }

        @Override
        public boolean isAdditive() {
            return isAdditive;
        }
    }

    abstract class LegacyIcon implements ComponentIcon {
        boolean lastPressed = false;
        long startPressTime = 0L;

        public abstract Component getComponent(boolean allowPressed);

        public abstract Component getOverlayComponent(boolean allowPressed);

        public Component getComponent() {
            return getComponent(false);
        }

        public abstract boolean pressed();

        public abstract boolean canLoop();

        public float getPressInterval() {
            return (Util.getMillis() - startPressTime) / 280f;
        }

        @Override
        public void click(MouseButtonEvent event) {
            startPressTime = Util.getMillis();
        }

        public Component getActualIcon(char[] chars, boolean allowPressed, ControlType type) {
            return chars == null ? null : ControlTooltip.getControlIcon(String.valueOf(chars[chars.length > 1 && allowPressed && startPressTime != 0 && (canLoop() || getPressInterval() <= 1) ? 1 + Math.round(((getPressInterval() / 2) <= 1.4f ? (getPressInterval() / 2f) % 1f : 0.4f) * (chars.length - 2)) : 0]), type).getComponent();
        }

        @Override
        public int render(GuiGraphicsExtractor graphics, int x, int y, boolean allowPressed, int color, boolean simulate) {
            Component c = getComponent(allowPressed);
            Component co = getOverlayComponent(allowPressed);
            Font font = Minecraft.getInstance().font;
            int cw = c == null ? 0 : font.width(c);
            int cow = co == null ? 0 : font.width(co);
            if (!simulate) {
                if (!pressed() && getPressInterval() % 1 < 0.1 && getPressInterval() >= 1) startPressTime = 0;
                if (allowPressed && pressed() && !lastPressed && startPressTime == 0) startPressTime = Util.getMillis();
                lastPressed = pressed();

                if (c != null) {
                    graphics.text(font, c, x + (co == null || cw > cow ? 0 : (cow - cw) / 2), y, color, false);
                }
                if (co != null) {
                    float rel = startPressTime == 0 ? 0 : canLoop() ? getPressInterval() % 1 : Math.min(getPressInterval(), 1);
                    float d = 1 - Math.max(0, (rel >= 0.5f ? 1 - rel : rel) * 2 / 5);

                    graphics.pose().pushMatrix();
                    graphics.pose().translate(x + (c == null || cow > cw ? (cow - cow * d) / 2 : (cw - cow * d) / 2f), y + (9 - 9 * d) / 2);
                    graphics.pose().scale(d, d);
                    graphics.text(font, co, 0, 0, ColorUtil.withAlpha(color, ColorUtil.getAlpha(color) * (0.8f + (rel >= 0.5f ? 0.2f : 0))), false);
                    graphics.pose().popMatrix();
                }
            }
            return Math.max(cw, cow);
        }
    }

    abstract class CharsIcon extends LegacyIcon {
        public static final Codec<char[]> CHARS_CODEC = Codec.STRING.xmap(String::toCharArray, String::new);
        private final Optional<char[]> iconChars;
        private final Optional<char[]> iconOverlayChars;
        private final Optional<String> tipIcon;

        protected CharsIcon(Optional<char[]> iconChars, Optional<char[]> iconOverlayChars, Optional<String> tipIcon) {
            this.iconChars = iconChars;
            this.iconOverlayChars = iconOverlayChars;
            this.tipIcon = tipIcon;
        }

        @Override
        public Component getComponent(boolean allowPressed) {
            return iconChars.isPresent() ? getActualIcon(iconChars.get(), allowPressed, getControlType()) : null;
        }

        @Override
        public Component getOverlayComponent(boolean allowPressed) {
            return iconOverlayChars.isPresent() ? getActualIcon(iconOverlayChars.get(), allowPressed, getControlType()) : null;
        }

        @Override
        public Component getComponent() {
            return tipIcon.isEmpty() ? super.getComponent() == null ? getOverlayComponent(false) : super.getComponent() : getControlIcon(tipIcon.get(), ControlType.getActiveControllerType()).getComponent();
        }

        public abstract ControlType getControlType();

        public Optional<char[]> iconChars() {
            return iconChars;
        }

        public Optional<char[]> iconOverlayChars() {
            return iconOverlayChars;
        }

        public Optional<String> tipIcon() {
            return tipIcon;
        }

        public abstract String name();
    }

    class ControllerIcon extends CharsIcon {
        public static final Codec<ControllerIcon> CODEC = RecordCodecBuilder.create(i -> i.group(ControllerBinding.CODEC.fieldOf("binding").forGetter(ControllerIcon::binding), CharsIcon.CHARS_CODEC.optionalFieldOf("icon").forGetter(ControllerIcon::iconChars), CharsIcon.CHARS_CODEC.optionalFieldOf("iconOverlay").forGetter(ControllerIcon::iconOverlayChars), Codec.STRING.optionalFieldOf("tipIcon").forGetter(ControllerIcon::tipIcon)).apply(i, ControllerIcon::new));
        public static final Codec<List<ControllerIcon>> LIST_CODEC = IOUtil.createListIdMapCodec(CODEC, "binding");

        private final ControllerBinding<?> binding;

        public ControllerIcon(ControllerBinding<?> binding, Optional<char[]> iconChars, Optional<char[]> iconOverlayChars, Optional<String> tipIcon) {
            super(iconChars, iconOverlayChars, tipIcon);
            this.binding = binding;
        }

        @Override
        public boolean pressed() {
            return state().pressed;
        }

        @Override
        public boolean canLoop() {
            return !state().isBlocked();
        }

        @Override
        public void click(MouseButtonEvent event) {
            if (Legacy4JClient.controllerManager.connectedController != null) {
                super.click(event);
                state().nextUpdatePress();
            }
        }

        @Override
        public ControlType getControlType() {
            return ControlType.getActiveControllerType();
        }

        public ControllerBinding<?> binding() {
            return binding;
        }

        public BindingState state() {
            return binding().getMapped().state();
        }

        @Override
        public String name() {
            return binding().getKey();
        }
    }

    class KeyIcon extends CharsIcon {
        public static final Codec<KeyIcon> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.xmap(InputConstants::getKey, InputConstants.Key::getName).fieldOf("key").forGetter(KeyIcon::key), CharsIcon.CHARS_CODEC.optionalFieldOf("icon").forGetter(KeyIcon::iconChars), CharsIcon.CHARS_CODEC.optionalFieldOf("iconOverlay").forGetter(KeyIcon::iconOverlayChars), Codec.STRING.optionalFieldOf("tipIcon").forGetter(KeyIcon::tipIcon)).apply(i, KeyIcon::new));
        public static final Codec<List<KeyIcon>> LIST_CODEC = IOUtil.createListIdMapCodec(CODEC, "key");

        private final InputConstants.Key key;

        public KeyIcon(InputConstants.Key key, Optional<char[]> iconChars, Optional<char[]> iconOverlayChars, Optional<String> tipIcon) {
            super(iconChars, iconOverlayChars, tipIcon);
            this.key = key;
        }

        public KeyIcon(InputConstants.Key key) {
            this(key, Optional.empty(), Optional.empty(), Optional.empty());
        }

        @Override
        public ControlType getControlType() {
            return ControlType.getKbmActiveType();
        }

        @Override
        public String name() {
            return key.getName();
        }

        @Override
        public void click(MouseButtonEvent event) {
            super.click(event);

            if (key.getValue() == InputConstants.KEY_LSHIFT || key.getValue() == InputConstants.KEY_RSHIFT) {
                Legacy4JClient.controllerManager.simulateShift = true;
            }

            if (key.getType() == InputConstants.Type.KEYBOARD)
                ((KeyboardHandlerAccessor) Minecraft.getInstance().keyboardHandler).invokeKeyPress(Minecraft.getInstance().getWindow().handle(), 1, new KeyEvent(key.getValue(), 0, 0));
        }

        @Override
        public void release(MouseButtonEvent event) {
            if (key.getType() == InputConstants.Type.KEYBOARD)
                ((KeyboardHandlerAccessor) Minecraft.getInstance().keyboardHandler).invokeKeyPress(Minecraft.getInstance().getWindow().handle(), 0, new KeyEvent(key.getValue(), 0, 0));
        }

        @Override
        public boolean pressed() {
            Window window = Minecraft.getInstance().getWindow();
            return (key.getType() == InputConstants.Type.KEYBOARD ? InputConstants.isKeyDown(key.getValue()) : (SDLMouse.SDL_GetMouseState(null, null) & (1 << (SDLMouse.SDL_BUTTON_RIGHT - 1))) != 0);
        }

        @Override
        public boolean canLoop() {
            return key.getType() != InputConstants.Type.MOUSE;
        }

        public InputConstants.Key key() {
            return key;
        }
    }

    class Renderer implements Renderable {
        public static final FactoryEvent<BiConsumer<Screen, ControlTooltip.Renderer>> SCREEN_EVENT = new FactoryEvent<>(e -> (screen, event) -> e.invokeAll(c -> c.accept(screen, event)));
        public static final FactoryEvent<BiConsumer<Gui, ControlTooltip.Renderer>> GUI_EVENT = new FactoryEvent<>(e -> (screen, event) -> e.invokeAll(c -> c.accept(screen, event)));

        static final Renderer INSTANCE = new Renderer();
        public final List<ControlTooltip> tooltips = new ArrayList<>();
        protected final Map<Component, Icon> renderTooltips = new Object2ReferenceLinkedOpenHashMap<>();
        private final Minecraft minecraft = Minecraft.getInstance();

        public static Renderer getInstance() {
            return INSTANCE;
        }

        public static Renderer of(Object o) {
            return o instanceof Event e ? e.getControlTooltips() : getInstance();
        }

        public Renderer clear() {
            tooltips.clear();
            return this;
        }

        public Renderer set(int ordinal, Supplier<Icon> control, Supplier<Component> action) {
            return set(ordinal, create(control, action));
        }

        public Renderer set(int ordinal, ControlTooltip tooltip) {
            tooltips.set(ordinal, tooltip);
            return this;
        }

        public Renderer replace(int ordinal, Function<Icon, Icon> control, Function<Component, Component> action) {
            ControlTooltip old = tooltips.get(ordinal);
            return set(ordinal, ControlTooltip.create(() -> control.apply(old.getIcon()), () -> action.apply(old.getAction())));
        }

        public Renderer add(KeyMapping mapping) {
            return add(LegacyKeyMapping.of(mapping));
        }

        public Renderer add(KeyMapping mapping, Supplier<Component> action) {
            return add(create(LegacyKeyMapping.of(mapping), action));
        }

        public Renderer add(KeyMapping mapping, BooleanSupplier extraCondition) {
            return add(create(LegacyKeyMapping.of(mapping), () -> extraCondition.getAsBoolean() ? LegacyKeyMapping.of(mapping).getDisplayName() : null));
        }

        public Renderer add(LegacyKeyMapping mapping) {
            return add(mapping, mapping::getDisplayName);
        }

        public Renderer add(LegacyKeyMapping mapping, Supplier<Component> action) {
            return add(create(mapping, action));
        }

        public Renderer add(LegacyKeyMapping mapping, BooleanSupplier extraCondition) {
            return add(create(mapping, () -> extraCondition.getAsBoolean() ? mapping.getDisplayName() : null));
        }

        public Renderer addCompound(Supplier<Icon[]> control, Supplier<Component> action) {
            return add(create(() -> COMPOUND_ICON_FUNCTION.apply(control.get()), action));
        }

        public Renderer add(Supplier<Icon> control, Supplier<Component> action) {
            return add(create(control, action));
        }

        public Renderer add(ControlTooltip tooltip) {
            tooltips.add(tooltip);
            return this;
        }

        public boolean allowPressed() {
            return FactoryAPIClient.getScreen() != null;
        }

        @Override
        public void extractRenderState(GuiGraphicsExtractor GuiGraphicsExtractor, int i, int j, float f) {
            boolean inGame = FactoryAPIClient.getScreen() == null;
            if (!LegacyOptions.displayControlTooltips.get() || inGame && (!LegacyOptions.displayHUD.get() ||
                                                                          //$ if <26.2 'minecraft.options.hideGui' else 'minecraft.gui.hud.isHidden()'
                                                                          minecraft.gui.hud.isHidden()
                                                                          || !LegacyOptions.inGameTooltips.get()))
                return;
            renderTooltips.clear();
            for (ControlTooltip tooltip : tooltips) {
                Component action;
                Icon icon;
                if ((action = tooltip.getAction()) == null || (icon = tooltip.getIcon()) == null) continue;

                if (LegacyOptions.getUIMode().isSD())
                    action = action.copy().withStyle(action.getStyle().withFont(LegacyFontUtil.MOJANGLES_11_FONT));
                renderTooltips.compute(action, (k, existingIcon) -> existingIcon == null ? icon : existingIcon.equals(icon) || !LegacyOptions.displayMultipleControlsFromAction.get() ? existingIcon : CompoundIcon.of(existingIcon, SPACE_ICON, icon));
            }
            GuiGraphicsExtractor.pose().pushMatrix();
            boolean left = LegacyOptions.controlTooltipDisplay.get().isLeft();
            float hudDistance = Math.max(0.0f, LegacyOptions.hudDistance.get().floatValue() - 0.5f) * 2;
            float hudDiff = 1.0f - hudDistance;
            float xDiff = 32 - 30 * hudDiff;
            GuiGraphicsExtractor.pose().translate(left ? xDiff : GuiGraphicsExtractor.guiWidth() - xDiff, GuiGraphicsExtractor.guiHeight() - (29 - (15 - ControlType.getActiveType().iconHeight()) / 2 - 16 * hudDiff));

            renderTooltips.forEach((action, icon) -> {
                if (left) {
                    int controlWidth = icon.render(GuiGraphicsExtractor, 0, 0, allowPressed(), ColorUtil.withAlpha(0xFFFFFF, getAlpha()), false);
                    if (controlWidth > 0) {
                        GuiGraphicsExtractor.pose().translate(LegacyOptions.getUIMode().isSD() ? 0 : 2, 0.0f);
                        GuiGraphicsExtractor.text(minecraft.font, action, controlWidth, 0, ColorUtil.withAlpha(CommonColor.ACTION_TEXT.get(), getAlpha()));
                        GuiGraphicsExtractor.pose().translate(controlWidth + minecraft.font.width(action) + 10, 0);
                    }
                } else {
                    int controlWidth = icon.getWidth();
                    if (controlWidth > 0) {
                        GuiGraphicsExtractor.pose().translate(-controlWidth - minecraft.font.width(action), 0);
                        icon.render(GuiGraphicsExtractor, 0, 0, allowPressed(), ColorUtil.withAlpha(0xFFFFFF, getAlpha()), false);
                        GuiGraphicsExtractor.pose().translate(LegacyOptions.getUIMode().isSD() ? 0 : 2, 0.0f);
                        GuiGraphicsExtractor.text(minecraft.font, action, controlWidth, 0, ColorUtil.withAlpha(CommonColor.ACTION_TEXT.get(), getAlpha()));
                        GuiGraphicsExtractor.pose().translate(-12, 0);
                    }
                }
            });
            GuiGraphicsExtractor.pose().popMatrix();
        }


        public void press(MouseButtonEvent event, boolean clicked) {
            if (!MinecraftAccessor.getInstance().hasGameLoaded()) return;
            boolean left = LegacyOptions.controlTooltipDisplay.get().isLeft();
            float hudDistance = Math.max(0.0f, LegacyOptions.hudDistance.get().floatValue() - 0.5f) * 2;
            float hudDiff = 1.0f - hudDistance;
            float xDiff = 32 - 30 * hudDiff;
            float tooltipX = left ? xDiff : minecraft.getWindow().getGuiScaledWidth() - xDiff;
            float tooltipY = minecraft.getWindow().getGuiScaledHeight() - (29 - (15 - ControlType.getActiveType().iconHeight()) / 2 - 16 * hudDiff);
            for (Map.Entry<Component, Icon> e : renderTooltips.entrySet()) {
                int tooltipWidth = e.getValue().getWidth() + minecraft.font.width(e.getKey());
                if (!left) tooltipX -= tooltipWidth;
                if (LegacyRenderUtil.isMouseOver(event.x(), event.y(), tooltipX, tooltipY - 1, tooltipWidth, 9)) {
                    if (clicked)
                        e.getValue().clickIfInside(tooltipX, event);
                    else
                        e.getValue().release(event);
                    return;
                }
                tooltipX += left ? tooltipWidth + 12 : -12;
            }
        }
    }

    class GuiManager implements ResourceManagerReloadListener {
        public static final List<ControlTooltip> controlTooltips = new ArrayList<>();

        public static void applyGUIControlTooltips(Renderer renderer, Minecraft minecraft) {
            renderer.add(minecraft.options.keyJump, () -> minecraft.player.isUnderWater() ? LegacyComponents.SWIM_UP : null).add(minecraft.options.keyInventory, () -> !minecraft.gameMode.isServerControlledInventory() || !(minecraft.player.getVehicle() instanceof AbstractHorse h) || h.isTamed()).add(Legacy4JClient.keyCrafting).add(minecraft.options.keyUse, () -> getUseAction(minecraft)).add(minecraft.options.keyAttack, () -> getAttackAction(minecraft));
            renderer.tooltips.addAll(controlTooltips);
            renderer.add(minecraft.options.keyShift, () -> {
                if (minecraft.player.isPassenger()) {
                    return minecraft.player.getVehicle() instanceof LivingEntity ? LegacyComponents.DISMOUNT : LegacyComponents.EXIT;
                }
                BlockPos playerPos = minecraft.player.blockPosition();
                boolean inOrOnScaffolding = minecraft.level.getBlockState(playerPos).is(Blocks.SCAFFOLDING) || minecraft.level.getBlockState(playerPos.below()).is(Blocks.SCAFFOLDING);
                boolean scaffoldBelow = minecraft.level.getBlockState(playerPos.below()).is(Blocks.SCAFFOLDING);
                boolean notOnGroundFloor = !minecraft.player.onGround() || scaffoldBelow;
                    return (inOrOnScaffolding && notOnGroundFloor) ? LegacyComponents.HOLD_TO_DESCEND : null;
                }).add(minecraft.options.keyPickItem, () -> getPickAction(minecraft));
        }

        public static <T> Predicate<T> staticPredicate(boolean b) {
            return o -> b;
        }

        protected ControlTooltip guiControlTooltipFromJson(JsonObject o) {
            LegacyKeyMapping mapping = LegacyKeyMapping.of(KeyMapping.ALL.get(GsonHelper.getAsString(o, "keyMapping")));
            BiPredicate<Item, DataComponentPatch> itemPredicate = o.has("heldItem") ? o.get("heldItem") instanceof JsonObject obj ? IOUtil.registryMatchesItem(obj) : o.get("heldItem").getAsBoolean() ? (i, t) -> i != null && i != Items.AIR : (i, t) -> false : (i, t) -> true;
            Predicate<Block> blockPredicate = o.has("hitBlock") ? o.get("hitBlock") instanceof JsonObject obj ? IOUtil.registryMatches(BuiltInRegistries.BLOCK, obj) : o.get("hitBlock").getAsBoolean() ? b -> !b.defaultBlockState().isAir() : b -> false : b -> true;
            Predicate<EntityType<?>> entityPredicate = o.has("hitEntity") ? o.get("hitEntity") instanceof JsonObject obj ? IOUtil.registryMatches(BuiltInRegistries.ENTITY_TYPE, obj) : staticPredicate(o.get("hitEntity").getAsBoolean()) : e -> true;
            Minecraft minecraft = Minecraft.getInstance();
            String actionKey = o.get("action") instanceof JsonPrimitive p ? p.getAsString() : null;
            Component c = actionKey == null ? mapping.getDisplayName() : Component.translatable(actionKey);
            return create(mapping, () -> minecraft.player != null && (!"legacy.action.hit".equals(actionKey) || !isSpear(minecraft.player.getMainHandItem())) && itemPredicate.test(minecraft.player.getMainHandItem().getItem(), minecraft.player.getMainHandItem()./*? if <1.20.5 {*//*getTag*//*?} else {*/getComponentsPatch/*?}*/()) && ((minecraft.hitResult instanceof BlockHitResult r && blockPredicate.test(minecraft.level.getBlockState(r.getBlockPos()).getBlock())) || (minecraft.hitResult instanceof EntityHitResult er && entityPredicate.test(er.getEntity().getType()))) ? c : null);
        }

        @Override
        public void onResourceManagerReload(ResourceManager manager) {
            controlTooltips.clear();
            manager.listResources(CONTROL_TOOLTIPS + "/gui", (string) -> string.getPath().endsWith(".json")).forEach((location, resource) -> {
                try {
                    BufferedReader bufferedReader = resource.openAsReader();
                    JsonObject obj = GsonHelper.parse(bufferedReader);
                    JsonElement ioElement = obj.get("tooltips");
                    if (ioElement instanceof JsonArray array)
                        array.forEach(e -> {
                            if (e instanceof JsonObject o) controlTooltips.add(guiControlTooltipFromJson(o));
                        });
                    else if (ioElement instanceof JsonObject o) controlTooltips.add(guiControlTooltipFromJson(o));
                    bufferedReader.close();
                } catch (IOException exception) {
                    Legacy4J.LOGGER.warn(exception.getMessage());
                }
            });
        }

        @Override
        public String getName() {
            return "legacy:control_tooltip_gui";
        }
    }

}
