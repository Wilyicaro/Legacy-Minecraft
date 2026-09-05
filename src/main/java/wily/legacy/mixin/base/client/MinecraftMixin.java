package wily.legacy.mixin.base.client;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
import net.minecraft.util.Util;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
//? if >=26.2 {
import net.minecraft.client.Camera;
//?}
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.components.toasts.AdvancementToast;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.screens.*;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.sounds.MusicManager;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
//? if >=26.2 {
import net.minecraft.world.entity.EntityTypes;
//?}
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.feline.Cat;
import net.minecraft.world.entity.animal.parrot.Parrot;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.monster.Shulker;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.PiercingWeapon;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.RedStoneOreBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import wily.factoryapi.FactoryAPIClient;
import wily.factoryapi.base.client.MinecraftAccessor;
import wily.factoryapi.base.network.CommonNetwork;
import wily.legacy.Legacy4JClient;
import wily.legacy.client.*;
import wily.legacy.client.SoundManagerAccessor;
import wily.legacy.client.control.tooltip.ControlTooltip;
import wily.legacy.client.control.tooltip.ControlTooltipRenderer;
import wily.legacy.client.control.tooltip.UsePrediction;
import wily.legacy.client.screen.*;
import wily.legacy.entity.LegacyShieldPlayer;
import wily.legacy.entity.LegacyPlayerInfo;
import wily.legacy.entity.PlayerTrustPolicy;
import wily.legacy.init.LegacyGameRules;
import wily.legacy.mixin.base.HangingEntityItemAccessor;
import wily.legacy.network.ServerPlayerMissHitPayload;
import wily.legacy.network.ServerPlayerShieldPausePayload;
import wily.legacy.util.LegacyBlockProtection;
import wily.legacy.util.LegacyItemUtil;

import java.util.Optional;
import java.util.List;
import java.util.concurrent.CompletableFuture;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    @Shadow
    @Nullable
    public ClientLevel level;
    @Shadow
    public Options options;
    @Shadow
    @Nullable
    public LocalPlayer player;
    @Shadow
    @Final
    public Font font;
    //? if <26.2 {
    /*@Shadow
    @Nullable
    public Screen screen;
    *///?}
    @Shadow
    @Nullable
    public HitResult hitResult;
    @Shadow
    @Nullable
    public MultiPlayerGameMode gameMode;
    @Shadow
    @Final
    public Gui gui;
    @Unique
    public float realtimeDeltaTickResidual;
    @Unique
    public long lastMillis;
    Vec3 lastPlayerBlockUsePos = null;
    //? if <26.2 {
    /*@Unique
    Screen oldScreen;
    *///?}
    private boolean inventoryKeyLastPressed = false;
    private int inventoryKeyHold = 0;
    private int legacy$shieldPauseSyncCooldown = 0;
    private boolean legacy$dropKeyDown = false;
    @Unique
    private InteractionHand legacy$suppressedUseAnimationHand;
    @Unique
    private InteractionHand legacy$quickUseAnimationHand;
    @Unique
    private boolean legacy$resourceReloadMusic;
    @Shadow
    private int rightClickDelay;
    @Shadow
    @Final
    private SoundManager soundManager;


    @Shadow
    public abstract Window getWindow();

    @Shadow
    @Nullable
    public abstract ClientPacketListener getConnection();

    @Shadow
    public abstract boolean isPaused();

    @Shadow
    public abstract boolean hasControlDown();

    @Unique
    private void legacy$pauseShield() {
        if (player != null && LegacyGameRules.getSidedBooleanGamerule(player, LegacyGameRules.LEGACY_SHIELD_CONTROLS)) {
            boolean usingShield = player.isUsingItem() && player.getUseItem().getItem() instanceof ShieldItem;
            if (usingShield && Legacy4JClient.hasModOnServer() && legacy$shieldPauseSyncCooldown == 0) {
                CommonNetwork.sendToServer(new ServerPlayerShieldPausePayload());
                legacy$shieldPauseSyncCooldown = 1;
            }
            ((LegacyShieldPlayer) player).pauseShield(LegacyShieldPlayer.SHIELD_PAUSE_TICKS);
            if (usingShield && gameMode != null) gameMode.releaseUsingItem(player);
        }
    }

    private Minecraft self() {
        return (Minecraft) (Object) this;
    }

    @Inject(method = "reloadResourcePacks()Ljava/util/concurrent/CompletableFuture;", at = @At("HEAD"))
    private void beginResourceReloadMusic(CallbackInfoReturnable<CompletableFuture<Void>> cir) {
        legacy$resourceReloadMusic = MinecraftAccessor.getInstance().hasGameLoaded() && LegacyMusicFader.beginResourceReload();
    }

    @Inject(method = "reloadResourcePacks()Ljava/util/concurrent/CompletableFuture;", at = @At("RETURN"))
    private void finishResourceReloadMusic(CallbackInfoReturnable<CompletableFuture<Void>> cir) {
        if (legacy$resourceReloadMusic) {
            legacy$resourceReloadMusic = false;
            cir.getReturnValue().whenComplete((unused, throwable) -> self().execute(() -> LegacyMusicFader.finishResourceReload(throwable == null)));
        }
    }

    @Inject(method = "rollbackResourcePacks", at = @At("HEAD"))
    private void failResourceReloadMusic(CallbackInfo ci) {
        LegacyMusicFader.finishResourceReload(false);
    }

    //? if forge {
    /*@Redirect(method = "<init>", at = @At(value = "INVOKE", target = "Lnet/minecraftforge/fml/loading/ImmediateWindowHandler;loadingOverlay(Ljava/util/function/Supplier;Ljava/util/function/Supplier;Ljava/util/function/Consumer;Z)Ljava/util/function/Supplier;", remap = false))
    private Supplier<Overlay> init(Supplier<Minecraft> mc, Supplier<ReloadInstance> ri, Consumer<Optional<Throwable>> ex, boolean fade) {
        return ()-> new LoadingOverlay(mc.get(),ri.get(),ex,fade);
    }
    *///?} elif neoforge && <1.21.5 {
    /*@Redirect(method = "<init>", at = @At(value = "INVOKE", target = "Lnet/neoforged/fml/loading/ImmediateWindowHandler;loadingOverlay(Ljava/util/function/Supplier;Ljava/util/function/Supplier;Ljava/util/function/Consumer;Z)Ljava/util/function/Supplier;", remap = false))
    private Supplier<Overlay> init(Supplier<Minecraft> mc, Supplier<ReloadInstance> ri, Consumer<Optional<Throwable>> ex, boolean fade) {
        return ()-> new LoadingOverlay(mc.get(),ri.get(),ex,fade);
    }
    *///?} elif neoforge && <26.1 {
    /*@Redirect(method = "<init>", at = @At(value = "INVOKE", target = "Lnet/neoforged/neoforge/client/ClientHooks;createLoadingOverlay(Lnet/minecraft/client/Minecraft;Lnet/minecraft/server/packs/resources/ReloadInstance;Ljava/util/function/Consumer;Z)Lnet/minecraft/client/gui/screens/Overlay;", remap = false))
    private Overlay init(Minecraft minecraft, ReloadInstance reloadInstance, Consumer consumer, boolean b) {
        return new LoadingOverlay(minecraft, reloadInstance, consumer, b);
    }
    *///?}

    @Inject(method = "handleKeybinds", at = @At("HEAD"))
    private void handleKeybinds(CallbackInfo ci) {
        if (legacy$shieldPauseSyncCooldown > 0) legacy$shieldPauseSyncCooldown--;
        legacy$handleDropKey();
        if (player != null && FactoryAPIClient.getScreen() == null && player.isUsingItem() && player.getUseItem().getItem() instanceof ShieldItem && LegacyGameRules.getSidedBooleanGamerule(player, LegacyGameRules.LEGACY_SHIELD_CONTROLS) && (options.keyAttack.isDown() || options.keyUse.isDown())) {
            legacy$pauseShield();
        }
        if (!options.keyUse.isDown()) lastPlayerBlockUsePos = null;
        if (player != null && LegacyGameRules.getSidedBooleanGamerule(player, LegacyGameRules.LEGACY_OFFHAND_LIMITS) && !LegacyItemUtil.canGoInLceOffhand(player.getMainHandItem())) {
            while (options.keySwapOffhand.consumeClick()) {
            }
        }
    }

    @WrapWithCondition(method = "handleKeybinds", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;releaseUsingItem(Lnet/minecraft/world/entity/player/Player;)V"))
    private boolean releaseUsingItem(MultiPlayerGameMode instance, Player player) {
        return !((LegacyShieldPlayer) player).isAutoShielding();
    }

    @WrapOperation(method = "handleKeybinds", slice = @Slice(from = @At(value = "FIELD", target = "Lnet/minecraft/client/Options;keyDrop:Lnet/minecraft/client/KeyMapping;"), to = @At(value = "FIELD", target = "Lnet/minecraft/client/Options;keyUse:Lnet/minecraft/client/KeyMapping;")), at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;dropItem(Lnet/minecraft/client/player/LocalPlayer;Z)V"))
    private void handleDropSwing(MultiPlayerGameMode mode, LocalPlayer instance, boolean all, Operation<Void> original) {
        ScopedValue.where(Legacy4JClient.PLAYER_DROPPING_VIA_KEYBOARD, true).run(() -> original.call(mode, instance, all));
    }

    @WrapOperation(method = "startUseItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;swing(Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/item/component/SwingAnimation;Z)Z"))
    private boolean startUseItemSwing(LocalPlayer instance, InteractionHand hand, SwingAnimation animation, boolean sendToSwingingEntity, Operation<Boolean> original) {
        if (legacy$quickUseAnimationHand != hand && !legacy$suppressedUseAnimation(hand)) return original.call(instance, hand, animation, sendToSwingingEntity);
        return false; // the return value is never used
    }

    @WrapWithCondition(method = "startUseItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;itemUsed(Lnet/minecraft/world/InteractionHand;)V"))
    private boolean startUseItemItemUsed(LocalPlayer instance, InteractionHand hand) {
        return legacy$quickUseAnimationHand == hand || !legacy$suppressedUseAnimation(hand);
    }

    @WrapOperation(method = "startUseItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;interact(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/EntityHitResult;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResult;"))
    private InteractionResult startUseItemInteract(MultiPlayerGameMode gameMode, Player player, Entity entity, EntityHitResult hit, InteractionHand hand, Operation<InteractionResult> original) {
        boolean itemFrame = entity instanceof ItemFrame;
        ItemStack item = itemFrame ? player.getItemInHand(hand).copy() : ItemStack.EMPTY;
        boolean suppress = itemFrame || legacy$suppressesUseAnimation(hand);
        if (suppress) legacy$suppressedUseAnimationHand = hand;
        InteractionResult result = original.call(gameMode, player, entity, hit, hand);
        if (itemFrame && result instanceof InteractionResult.Success && !ItemStack.matches(item, player.getItemInHand(hand))) {
            ((LegacyItemInHandRenderer) self().gameRenderer.gameRenderState().levelRenderState.playerRenderState.firstPersonHandsAndItems).legacy$setRenderedItem(hand, item);
        }
        legacy$rememberServerUseAnimation(hand, suppress, result);
        return result;
    }

    @WrapOperation(method = "startUseItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;useItemOn(Lnet/minecraft/client/player/LocalPlayer;Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/phys/BlockHitResult;)Lnet/minecraft/world/InteractionResult;"))
    private InteractionResult startUseItemUseOn(MultiPlayerGameMode gameMode, LocalPlayer player, InteractionHand hand, BlockHitResult hit, Operation<InteractionResult> original) {
        boolean suppress = legacy$suppressesUseAnimation(hand);
        BlockState state = level == null ? null : level.getBlockState(hit.getBlockPos());
        ItemStack item = player.getItemInHand(hand).copy();
        if (suppress) legacy$suppressedUseAnimationHand = hand;
        InteractionResult result = original.call(gameMode, player, hand, hit);
        legacy$rememberServerUseAnimation(hand, suppress, result);
        legacy$playMissingUseAnimation(player, hand, item, state, result, suppress);
        return result;
    }

    @WrapOperation(method = "startUseItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;useItem(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResult;"))
    private InteractionResult startUseItemUseItem(MultiPlayerGameMode gameMode, Player player, InteractionHand hand, Operation<InteractionResult> original) {
        InteractionResult result = original.call(gameMode, player, hand);
        if (result instanceof InteractionResult.Success) {
            legacy$quickUseAnimationHand = hand;
            legacy$rememberServerUseAnimation(hand, true, result);
        }
        return result;
    }

    @Unique
    private void legacy$playMissingUseAnimation(LocalPlayer player, InteractionHand hand, ItemStack item, BlockState state, InteractionResult result, boolean suppress) {
        if (suppress || state == null || legacy$resultSwingsClient(result)) return;
        if (legacy$triesInvalidPainting(item, result) || legacy$triesActiveButton(state, result) || legacy$triesInvalidBell(state, result)) player.swing(hand, SwingAnimation.DEFAULT, true);
    }

    @Unique
    private boolean legacy$resultSwingsClient(InteractionResult result) {
        return result instanceof InteractionResult.Success success && success.swingSource() == InteractionResult.SwingSource.PREDICTED;
    }

    @Unique
    private boolean legacy$triesInvalidPainting(ItemStack item, InteractionResult result) {
        return item.getItem() instanceof HangingEntityItemAccessor hanging && hanging.getType() == /*? if <26.2 {*//*EntityType*//*?} else {*/EntityTypes/*?}*/.PAINTING && (result instanceof InteractionResult.Fail || result instanceof InteractionResult.Success);
    }

    @Unique
    private boolean legacy$triesActiveButton(BlockState state, InteractionResult result) {
        return state.getBlock() instanceof ButtonBlock && state.getValue(ButtonBlock.POWERED) && result instanceof InteractionResult.Success;
    }

    @Unique
    private boolean legacy$triesInvalidBell(BlockState state, InteractionResult result) {
        return state.getBlock() instanceof BellBlock && result instanceof InteractionResult.Pass;
    }

    @Unique
    private void legacy$rememberServerUseAnimation(InteractionHand hand, boolean suppress, InteractionResult result) {
        if (suppress && !(result instanceof InteractionResult.Fail)) LegacyInteractionAnimations.suppressServerSwing(hand);
    }

    @Unique
    private boolean legacy$suppressedUseAnimation(InteractionHand hand) {
        return legacy$suppressedUseAnimationHand == hand || legacy$suppressesUseAnimation(hand);
    }

    @Unique
    private boolean legacy$suppressesUseAnimation(InteractionHand hand) {
        if (player == null || level == null || hitResult == null) return false;
        ItemStack item = player.getItemInHand(hand);
        if (hitResult.getType() == HitResult.Type.ENTITY && hitResult instanceof EntityHitResult entityHit) return legacy$suppressesEntityUseAnimation(entityHit.getEntity(), item);
        return hitResult.getType() == HitResult.Type.BLOCK && hitResult instanceof BlockHitResult blockHit && legacy$suppressesRedstoneUseAnimation(hand, item, blockHit);
    }

    @Unique
    private boolean legacy$suppressesRedstoneUseAnimation(InteractionHand hand, ItemStack item, BlockHitResult hit) {
        if (!(level.getBlockState(hit.getBlockPos()).getBlock() instanceof RedStoneOreBlock)) return false;
        return !(item.getItem() instanceof BlockItem);
    }

    @Unique
    private boolean legacy$suppressesEntityUseAnimation(Entity entity, ItemStack item) {
        DyeColor color = LegacyItemUtil.getDyeColorOrNull(item.getItem());
        if (item.getItem() instanceof SpawnEggItem && entity instanceof Mob && entity.getType() == SpawnEggItem.getType(item)) return true;
        if (entity instanceof Wolf wolf && !wolf.isTame() && item.is(Items.BONE)) return true;
        if (entity instanceof Sheep sheep) {
            if (item.getItem() instanceof ShearsItem && sheep.readyForShearing()) return true;
            if (color != null && sheep.getColor() != color) return true;
        }
        if (entity instanceof Shulker shulker && color != null && shulker.getColor() != color) return true;
        if (legacy$canToggleTamedSitting(entity, item)) return true;
        return entity instanceof Animal animal && animal.isFood(item);
    }

    @Unique
    private boolean legacy$canToggleTamedSitting(Entity entity, ItemStack item) {
        if (!(entity instanceof TamableAnimal animal) || !animal.isTame() || !animal.isOwnedBy(player)) return false;
        if (!(entity instanceof Wolf || entity instanceof Cat || entity instanceof Parrot)) return false;
        if (legacy$canDyeCollar(entity, player.getMainHandItem()) || legacy$canDyeCollar(entity, player.getOffhandItem())) return false;
        if (legacy$canEquipWolfArmor(entity, item)) return false;
        return !(entity instanceof Parrot parrot) || parrot.onGround() && !player.isPassenger();
    }

    @Unique
    private boolean legacy$canDyeCollar(Entity entity, ItemStack item) {
        if (LegacyItemUtil.getDyeColorOrNull(item.getItem()) == null) return false;
        if (entity instanceof Wolf wolf) return wolf.getCollarColor() != LegacyItemUtil.getDyeColor(item.getItem());
        return entity instanceof Cat cat && cat.getCollarColor() != LegacyItemUtil.getDyeColor(item.getItem());
    }

    @Unique
    private boolean legacy$canEquipWolfArmor(Entity entity, ItemStack item) {
        return entity instanceof Wolf wolf && item.has(DataComponents.EQUIPPABLE) && item.get(DataComponents.EQUIPPABLE).slot() == EquipmentSlot.BODY && wolf.getItemBySlot(EquipmentSlot.BODY).isEmpty();
    }

    @Unique
    private void legacy$handleDropKey() {
        if (player == null) {
            legacy$dropKeyDown = false;
            return;
        }

        boolean clicked = false;
        boolean down = options.keyDrop.isDown();
        while (options.keyDrop.consumeClick()) {
            clicked = true;
        }
        if (FactoryAPIClient.getScreen() == null && !player.isSpectator() && !down && (legacy$dropKeyDown || clicked)) {
            gameMode.dropItem(player, hasControlDown());
        }
        legacy$dropKeyDown = down;
    }

    @Inject(method = "continueAttack", at = @At("HEAD"))
    private void continueAttack(boolean bl, CallbackInfo ci) {
        if (bl) legacy$pauseShield();
    }

    @Inject(method = "pick", at = @At("RETURN"))
    private void pick(float tickDelta, CallbackInfo ci) {
        if (level == null || player == null || !(hitResult instanceof BlockHitResult blockHit)) return;
        if (LegacyBlockProtection.blocksNetherPortalBreak(level.getBlockState(blockHit.getBlockPos()))) {
            hitResult = legacy$pickThroughNetherPortal(tickDelta);
        }
    }

    @Unique
    private HitResult legacy$pickThroughNetherPortal(float tickDelta) {
        Vec3 from = player.getEyePosition(tickDelta);
        Vec3 to = from.add(player.getViewVector(tickDelta).scale(player.blockInteractionRange()));
        return level.clip(new ClipContext(from, to, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player) {
            @Override
            public VoxelShape getBlockShape(BlockState state, BlockGetter level, BlockPos pos) {
                if (LegacyBlockProtection.blocksNetherPortalBreak(state)) return Shapes.empty();
                return super.getBlockShape(state, level, pos);
            }
        });
    }

    @Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
    private void startAttackHead(CallbackInfoReturnable<Boolean> cir) {
        legacy$pauseShield();
        if (player != null && player.isSwinging() && player.getCurrentSwing().hand() == InteractionHand.MAIN_HAND && player.getMainHandItem().has(DataComponents.PIERCING_WEAPON))
            cir.setReturnValue(false);
    }

    @Inject(method = "startAttack", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;piercingAttack(Lnet/minecraft/world/item/component/SwingAnimation;Lnet/minecraft/world/item/component/PiercingWeapon;)V"), cancellable = true)
    private void startPiercingAttack(CallbackInfoReturnable<Boolean> cir) {
        if (player == null || getConnection() == null || !Legacy4JClient.hasModOnServer()) return;
        var playerInfo = getConnection().getPlayerInfo(player.getUUID());
        if (playerInfo == null) return;
        PlayerTrustPolicy trust = PlayerTrustPolicy.of(player, LegacyPlayerInfo.of(playerInfo), Legacy4JClient.trustPlayers);
        var targets = ProjectileUtil.getHitEntitiesAlong(player, player.getAttackRangeWith(player.getMainHandItem()), target -> PiercingWeapon.canHitEntity(player, target), ClipContext.Block.COLLIDER).map(hit -> List.<EntityHitResult>of(), hits -> hits);
        if (targets.stream().map(EntityHitResult::getEntity).anyMatch(target -> !trust.canDamage(target))) cir.setReturnValue(false);
    }

    @Inject(method = "startAttack", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;resetAttackStrengthTicker()V"))
    private void startAttack(CallbackInfoReturnable<Boolean> cir) {
        if (Legacy4JClient.hasModOnServer()) CommonNetwork.sendToServer(new ServerPlayerMissHitPayload());
    }

    @Inject(method = "startUseItem", at = @At("HEAD"), cancellable = true)
    private void startUseItem(CallbackInfo ci) {
        legacy$suppressedUseAnimationHand = null;
        legacy$quickUseAnimationHand = null;
        legacy$pauseShield();
        if (player != null && player.isSleeping()) {
            ClientPacketListener clientPacketListener = player.connection;
            clientPacketListener.send(new ServerboundPlayerCommandPacket(player, ServerboundPlayerCommandPacket.Action.STOP_SLEEPING));
            ci.cancel();
        }
        if (lastPlayerBlockUsePos != null) {
            if ((Math.abs(lastPlayerBlockUsePos.x - player.position().x) >= 1 || Math.abs(lastPlayerBlockUsePos.y - player.position().y) >= 1 || Math.abs(lastPlayerBlockUsePos.z - player.position().z) >= 1))
                lastPlayerBlockUsePos = lastPlayerBlockUsePos.subtract(Mth.clamp(lastPlayerBlockUsePos.x - player.position().x, -1, 1), Mth.clamp(lastPlayerBlockUsePos.y - player.position().y, -1, 1), Mth.clamp(lastPlayerBlockUsePos.z - player.position().z, -1, 1));
            else ci.cancel();
        }
    }

    @Inject(method = "startUseItem", at = @At("RETURN"))
    private void startUseItemReturn(CallbackInfo ci) {
        if (player.getAbilities().flying && player.isSprinting()) rightClickDelay = -1;
        legacy$suppressedUseAnimationHand = null;
        legacy$quickUseAnimationHand = null;
    }

    @WrapOperation(method = "startUseItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;useItemOn(Lnet/minecraft/client/player/LocalPlayer;Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/phys/BlockHitResult;)Lnet/minecraft/world/InteractionResult;"))
    private InteractionResult startUseItemCreativeBlockPlacing(MultiPlayerGameMode instance, LocalPlayer player, InteractionHand hand, BlockHitResult hit, Operation<InteractionResult> original) {
        InteractionResult toReturn = original.call(instance, player, hand, hit);
        if (LegacyOptions.legacyCreativeBlockPlacing.get() && rightClickDelay == 4 && player.getAbilities().instabuild && UsePrediction.canPlace(new UsePrediction.BlockUseItemOn(player, hand, hit))) {
            if (lastPlayerBlockUsePos == null) lastPlayerBlockUsePos = player.position();
            rightClickDelay = 0;
        }
        if (level.getBlockState(hit.getBlockPos()).getBlock() instanceof BedBlock || player.getAbilities().flying && player.isSprinting())
            rightClickDelay = -1;
        return toReturn;
    }

    @WrapOperation(method = "startUseItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;useItemOn(Lnet/minecraft/client/player/LocalPlayer;Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/phys/BlockHitResult;)Lnet/minecraft/world/InteractionResult;"))
    private InteractionResult rememberConduitRotation(MultiPlayerGameMode instance, LocalPlayer player, InteractionHand hand, BlockHitResult hit, Operation<InteractionResult> original) {
        InteractionResult toReturn = original.call(instance, player, hand, hit);
        if (!(player.getItemInHand(hand).getItem() instanceof BlockItem blockItem) || blockItem.getBlock() != Blocks.CONDUIT)
            return toReturn;
        BlockPlaceContext context = new BlockPlaceContext(player, hand, player.getItemInHand(hand), hit);
        if (level.getBlockState(context.getClickedPos()).is(Blocks.CONDUIT)) ConduitRotationCache.remember(level, context.getClickedPos(), player.getYRot());
        return toReturn;
    }

    //? if <26.2 {
    /*@ModifyExpressionValue(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;isSleeping()Z"))
    private boolean tick(boolean original) {
        return false;
    }
    *///?}

    @ModifyReturnValue(method = "isWindowActive", at = @At("RETURN"))
    private boolean isWindowActive(boolean original) {
        return original || LegacyOptions.unfocusedInputs.get();
    }

    @WrapOperation(method = "runTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/sounds/SoundManager;updateSource(Lnet/minecraft/client/Camera;)V"))
            //? if <26.2 {
    /*public void runSoundTick(boolean bl, CallbackInfo ci) {
     *///?} else {
    public void runSoundTick(SoundManager instance, Camera camera, Operation<Void> original) {
        original.call(instance, camera);
        //?}
        float deltaTicks = FactoryAPIClient.getPartialTick();
        realtimeDeltaTickResidual += deltaTicks;
        int i = (int) realtimeDeltaTickResidual;
        realtimeDeltaTickResidual -= i;
        if (Util.getMillis() - lastMillis > 50 || i > 0) lastMillis = Util.getMillis();
        if (Util.getMillis() - lastMillis > 60 && i == 0) i = 1;
        for (int j = 0; j < Math.min(10, i); ++j) {
            soundManager.tick(this.isPaused());
            LegacyMusicFader.tick();
        }
    }

    @Redirect(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/sounds/SoundManager;tick(Z)V"))
    private void noSoundTick(SoundManager instance, boolean bl) {
    }

    @WrapWithCondition(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/sounds/MusicManager;tick()V"))
    private boolean tickMusicManager(MusicManager instance) {
        return LegacyMusicFader.musicManagerShouldTick;
    }

    //~ if >=26.2 'Gui;onDisconnected()' -> 'Hud;onDisconnected()'
    @Inject(method = /*? if <1.20.3 {*//*"clearLevel(Lnet/minecraft/client/gui/screens/Screen;)V"*//*?} else if <1.21 {*//*"clearClientLevel"*//*?} else {*/"disconnect(Lnet/minecraft/client/gui/screens/Screen;ZZ)V"/*?}*/, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Hud;onDisconnected()V"))
    private void disconnectFadeMusic(Screen disconnectScreen, boolean retainDownloadedResourcePacks, boolean updateLevelInEngines, CallbackInfo ci) {
        ConduitRotationCache.clear();
        SoundManagerAccessor.of(this.soundManager).fadeAllMusic();
    }

    //~ if >=26.2 'keyAdvancements' -> 'keyQuickActions'
    @Redirect(method = "handleKeybinds", slice = @Slice(from = @At(value = "FIELD", target = "Lnet/minecraft/client/Options;keyInventory:Lnet/minecraft/client/KeyMapping;"), to = @At(value = "FIELD", target = "Lnet/minecraft/client/Options;keyQuickActions:Lnet/minecraft/client/KeyMapping;")), at = @At(value = "INVOKE", target = "Lnet/minecraft/client/KeyMapping;consumeClick()Z"))
    private boolean handleKeybindsInventoryKey(KeyMapping instance) {
        boolean clicked = instance.consumeClick();
        if (clicked && !Legacy4JClient.consumeKeyboardToggleKeyPress(instance)) clicked = false;
        AdvancementToast toast = FactoryAPIClient.getToasts().getToast(AdvancementToast.class, Toast.NO_TOKEN);
        if (toast == null) {
            if (inventoryKeyLastPressed && !instance.isDown()) {
                inventoryKeyHold = 0;
                inventoryKeyLastPressed = false;
                return true;
            }
            inventoryKeyHold = 0;
            inventoryKeyLastPressed = false;
            return clicked;
        }

        if (instance.isDown() && (clicked || inventoryKeyLastPressed)) {
            inventoryKeyLastPressed = true;
            if (++inventoryKeyHold >= 10) {
                openToastAdvancement(toast);
                inventoryKeyLastPressed = false;
                inventoryKeyHold = 0;
            }
            return false;
        }

        if (inventoryKeyLastPressed) {
            inventoryKeyHold = 0;
            inventoryKeyLastPressed = false;
            return true;
        }

        return clicked;
    }

    @Unique
    private void openToastAdvancement(AdvancementToast toast) {
        FactoryAPIClient.getToasts().clear();
        LegacyAdvancementsScreen screen = new LegacyAdvancementsScreen(null);
        FactoryAPIClient.setScreen(screen);
        screen.focusRenderable(r -> r instanceof LegacyAdvancementsScreen.AdvancementButton b && b.id.equals(AdvancementToastAccessor.of(toast).getAdvancementId()), i -> screen.getTabList().tabButtons.get(i).onPress(new KeyEvent(InputConstants.KEY_RETURN, 0, 0)));
    }

    //? if <26.2 {
    /*@WrapWithCondition(method = "handleKeybinds", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;setScreen(Lnet/minecraft/client/gui/screens/Screen;)V", ordinal = 1))
     *///?} else {
    @WrapWithCondition(method = "handleKeybinds", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Gui;setScreen(Lnet/minecraft/client/gui/screens/Screen;)V"))
            //?}
            //~ if >=26.2 'Minecraft instance' -> 'Gui instance'
    private boolean handleKeybinds(Gui instance, Screen screen) {
        if (screen instanceof ReplaceableScreen s) s.setCanReplace(false);
        return true;
    }

    //? if <26.2 {
    /*@ModifyArg(method = "handleKeybinds", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;setScreen(Lnet/minecraft/client/gui/screens/Screen;)V", ordinal = 2))
    private Screen handleKeybinds(Screen arg) {
        return LegacyOptions.legacyAdvancements.get() ? new LegacyAdvancementsScreen(null) : arg;
    }

    @WrapWithCondition(method = "setScreen", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;removed()V"))
    private boolean removedScreen(Screen instance, Screen newScreen) {
        return !(newScreen instanceof OverlayPanelScreen s) || s.parent != instance;
    }

    @Inject(method = "setScreen", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;added()V"))
    private void addedScreen(Screen screen, CallbackInfo ci) {
        ControlTooltip.Listener.of(screen).setupControlTooltips();
        ControlTooltipRenderer.SCREEN_EVENT.invoker.accept(screen, ControlTooltip.Listener.of(screen).getControlTooltips());
        LegacyTipManager.resetTipOffset(true);
    }

    @WrapWithCondition(method = "setScreen", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;init(II)V"))
    private boolean initScreen(Screen instance, int i, int j) {
        if (oldScreen instanceof OverlayPanelScreen s && s.parent == instance) {
            instance.resize(i, j);
            return false;
        }
        return true;
    }
    *///?}

    @Inject(method = "resizeGui", at = @At("RETURN"))
    private void resizeDisplay(CallbackInfo ci) {
        LegacyTipManager.rebuildActual();
        LegacyTipManager.rebuildActualLoading();
        //~ if >=26.2 'gui.getChat()' -> 'gui.hud.getChat()'
        gui.hud.getChat().rescaleChat();
    }

    @ModifyArg(method = "disconnect(Lnet/minecraft/client/gui/screens/Screen;ZZ)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;setScreenAndShow(Lnet/minecraft/client/gui/screens/Screen;)V"))
    private Screen changeGenericScreen(Screen arg, @Local(argsOnly = true) Screen disconnectScreen) {
        return disconnectScreen instanceof LegacyLoadingScreen ? disconnectScreen : arg;
    }

    //~ if >=26.2 'Minecraft;setScreen' -> 'Gui;setScreen'
    @ModifyArg(method = "disconnect(Lnet/minecraft/client/gui/screens/Screen;ZZ)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Gui;setScreen(Lnet/minecraft/client/gui/screens/Screen;)V"))
    private Screen changeSavingScreen(Screen arg, @Local(argsOnly = true) Screen disconnectScreen) {
        return disconnectScreen instanceof LegacyLoadingScreen ? disconnectScreen : arg;
    }

    // TODO 26.2
    //? if <26.2 {
    /*@Inject(method = "setScreen", at = @At("HEAD"), cancellable = true)
    public void setScreen(Screen screen, CallbackInfo ci) {
        oldScreen = this.screen;
        if (screen instanceof PauseScreen && player != null && player.isUsingItem()) {
            if (gameMode != null) gameMode.releaseUsingItem(player);
            else player.stopUsingItem();
        }
        Screen replacement = Legacy4JClient.getReplacementScreen(screen);
        if (replacement != screen) {
            ci.cancel();
            FactoryAPIClient.setScreen(replacement);
            return;
        }
        if (FactoryAPIClient.getScreen() == null && Minecraft.getInstance().level != null && screen != null && !(screen instanceof LegacyLoading) && (screen instanceof PauseScreen || !screen.isPauseScreen()))
            LegacySoundUtil.playSimpleUISound(SoundEvents.UI_BUTTON_CLICK.value(), 1.0f);
        if (screen == null && level != null) {
            LegacyGuiElements.lastGui = Util.getMillis();
            ControlTooltip.Listener.of(gui).setupControlTooltips();
            ControlTooltipRenderer.GUI_EVENT.invoker.accept(gui, ControlTooltip.Listener.of(gui).getControlTooltips());
        }
    }
    *///?}

    @WrapWithCondition(method = "runTick(Z)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/sounds/SoundManager;pauseAllExcept([Lnet/minecraft/sounds/SoundSource;)V"))
    public boolean pauseGame(SoundManager instance, SoundSource[] soundSources) {
        return false;
    }

    @WrapWithCondition(method = "updateLevelInEngines(Lnet/minecraft/client/multiplayer/ClientLevel;Z)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/sounds/SoundManager;stop()V"))
    public boolean updateScreenAndTick(SoundManager instance) {
        SoundManagerAccessor.of(instance).stopAllSound();
        return false;
    }

    // TODO 26.2
    //? if <26.2 {
    /*@ModifyVariable(method = "buildInitialScreens", at = @At(value = "STORE"))
    private Runnable addInitialScreens(Runnable run) {
        return () -> {
            run.run();
            if (screen != null) FactoryAPIClient.setScreen(LegacyRenderUtil.getInitialScreen());
        };
    }
    *///?}
}
