package wily.legacy.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.cauldron.CauldronInteraction;
import net.minecraft.core.cauldron.CauldronInteractions;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DefaultDispenseItemBehavior;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.stats.Stats;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Prediction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import wily.legacy.Legacy4J;
import wily.legacy.block.entity.WaterCauldronBlockEntity;
import wily.legacy.config.LegacyMixinToggles;
import wily.legacy.init.LegacyRegistries;
import wily.legacy.util.LegacyItemUtil;

import java.util.List;
import java.util.function.BiFunction;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;

import static net.minecraft.world.level.block.Blocks.CAULDRON;
import wily.legacy.mixin.base.CauldronInteractionDispatcherAccessor;

public class LegacyBlockBehaviors {
    private static final TagKey<Item> CAULDRON_CAN_REMOVE_DYE = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("minecraft", "cauldron_can_remove_dye"));
    private static final TagKey<Item> DYEABLE_ITEMS = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("minecraft", "dyeable"));

    public static void setup() {
        DispenserBlock.registerProjectileBehavior(Items.TRIDENT);

        DefaultDispenseItemBehavior defaultDispenseItemBehavior = new DefaultDispenseItemBehavior() {
            public ItemStack execute(BlockSource blockSource, ItemStack itemStack) {
                Direction direction = blockSource.state().getValue(DispenserBlock.FACING);
                EntityType<?> entityType = ((SpawnEggItem) itemStack.getItem()).getType(itemStack);

                try {
                    if (entityType.spawn(blockSource.level(), itemStack, null, blockSource./*? if >1.20.1 {*/pos/*?} else {*//*getPos*//*?}*/().relative(direction), /*? if <1.21.3 {*//*MobSpawnType*//*?} else {*/EntitySpawnReason/*?}*/.DISPENSER, direction != Direction.UP, false) != null) {
                        itemStack.shrink(1);
                        blockSource.level().gameEvent(null, GameEvent.ENTITY_PLACE, blockSource./*? if >1.20.1 {*/pos/*?} else {*//*getPos*//*?}*/());
                    }
                } catch (Exception var6) {
                    LOGGER.error("Error while dispensing spawn egg from dispenser at {}", blockSource./*? if >1.20.1 {*/pos/*?} else {*//*getPos*//*?}*/(), var6);
                    return ItemStack.EMPTY;
                }

                return itemStack;
            }
        };

        for (Item item : BuiltInRegistries.ITEM) {
            if (item instanceof SpawnEggItem spawnEggItem) {
                DispenserBlock.registerBehavior(spawnEggItem, defaultDispenseItemBehavior);
            }
        }

        CauldronInteraction.Dispatcher emptyCauldron = CauldronInteractions.EMPTY;
        CauldronInteraction.Dispatcher waterCauldron = CauldronInteractions.WATER;
        CauldronInteraction.Dispatcher powderSnowCauldron = CauldronInteractions.POWDER_SNOW;
        CauldronInteraction.Dispatcher lavaCauldron = CauldronInteractions.LAVA;
        CauldronInteraction emptyCauldronPotion = (blockState, level, blockPos, player, interactionHand, itemStack) -> {
            PotionContents contents;
            if (/*? if <1.20.5 {*//*(p = BuiltInRegistries.POTION.wrapAsHolder(PotionUtils.getPotion(itemStack))).value() == Potions.EMPTY*//*?} else {*/ (contents = LegacyItemUtil.getPotionContents(itemStack)) == null/*?}*/) {
                return defaultPassInteraction();
            }
            level.setBlockAndUpdate(blockPos, Blocks.WATER_CAULDRON.defaultBlockState());
            level.getBlockEntity(blockPos, LegacyRegistries.WATER_CAULDRON_BLOCK_ENTITY.get()).ifPresent(be -> {
                be.setPotion(contents);
                be.lastPotionItemUsed = itemStack.typeHolder();
                be.setChanged();
                if (be.hasWater()) sendCauldronBubblesParticles(level, blockPos);
                else sendCauldronPotionParticles(level, blockPos, contents);
            });
            if (!level.isClientSide()) {
                Item item = itemStack.getItem();
                player.setItemInHand(interactionHand, ItemUtils.createFilledResult(itemStack, player, new ItemStack(Items.GLASS_BOTTLE)));
                player.awardStat(Stats.USE_CAULDRON);
                player.awardStat(Stats.ITEM_USED.get(item));
                level.playSound(null, blockPos, SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 1.0f, 1.0f);
                level.gameEvent(null, GameEvent.FLUID_PLACE, blockPos);
                return consumeInteraction();
            }
            return successInteraction();
        };
        putInteractionOrFallback(emptyCauldron, Items.POTION, emptyCauldronPotion);
        putInteractionOrFallback(emptyCauldron, Items.SPLASH_POTION, emptyCauldronPotion);
        putInteractionOrFallback(emptyCauldron, Items.LINGERING_POTION, emptyCauldronPotion);
        putInteractionOrFallback(waterCauldron, Items.GLASS_BOTTLE, (blockState, level, blockPos, player, interactionHand, itemStack) -> {
            if (!(level.getBlockEntity(blockPos) instanceof WaterCauldronBlockEntity be) || be.waterColor != null)
                return defaultPassInteraction();
            if (!level.isClientSide()) {
                Item item = itemStack.getItem();
                PotionContents potion = be.getPotionContents();
                boolean water = be.hasWater();
                player.setItemInHand(interactionHand, ItemUtils.createFilledResult(itemStack, player, LegacyItemUtil.setItemStackPotion(new ItemStack(be.lastPotionItemUsed), potion)));
                player.awardStat(Stats.USE_CAULDRON);
                player.awardStat(Stats.ITEM_USED.get(item));
                LayeredCauldronBlock.lowerFillLevel(blockState, level, blockPos);
                if (water) sendCauldronSplashParticles(level, blockPos);
                else sendCauldronPotionParticles(level, blockPos, potion);
                level.playSound(null, blockPos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 1.0f, 1.0f);
                level.gameEvent(null, GameEvent.FLUID_PICKUP, blockPos);
                return consumeInteraction();
            }
            return successInteraction();
        });
        CauldronInteraction waterCauldronPotion = (blockState, level, blockPos, player, interactionHand, itemStack) -> {
            PotionContents contents;
            if (!(level.getBlockEntity(blockPos) instanceof WaterCauldronBlockEntity be) || (contents = LegacyItemUtil.getPotionContents(itemStack)) == null || (blockState.getValue(LayeredCauldronBlock.LEVEL) == 3 && be.hasPotion(contents) && be.waterColor == null)) {
                return defaultPassInteraction();
            }
            if (!be.hasPotion(contents)) {
                level.setBlockAndUpdate(blockPos, CAULDRON.defaultBlockState());
                if (!level.isClientSide())
                    level.playSound(null, blockPos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 1.0f, 1.0f);
            } else {
                if (be.waterColor != null) {
                    be.setWaterColor(null);
                }
                BlockState currentState = level.getBlockState(blockPos);
                if (currentState.hasProperty(LayeredCauldronBlock.LEVEL)) {
                    int currentLevel = currentState.getValue(LayeredCauldronBlock.LEVEL);
                    int nextLevel = Math.min(3, currentLevel + 1);
                    level.setBlock(blockPos, currentState.setValue(LayeredCauldronBlock.LEVEL, nextLevel), 3);
                }
                be.lastPotionItemUsed = itemStack.typeHolder();
                be.setChanged();
                if (!level.isClientSide())
                    level.playSound(null, blockPos, SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 1.0f, 1.0f);
            }
            if (!level.isClientSide()) {
                player.setItemInHand(interactionHand, ItemUtils.createFilledResult(itemStack, player, new ItemStack(Items.GLASS_BOTTLE)));
                player.awardStat(Stats.USE_CAULDRON);
                player.awardStat(Stats.ITEM_USED.get(itemStack.getItem()));
                level.gameEvent(null, GameEvent.FLUID_PLACE, blockPos);
                if (!be.isRemoved()) {
                    if (be.hasWater()) sendCauldronBubblesParticles(level, blockPos);
                    else sendCauldronPotionParticles(level, blockPos, contents);
                }
                return consumeInteraction();
            }
            return successInteraction();
        };
        putInteractionOrFallback(waterCauldron, Items.POTION, waterCauldronPotion);
        putInteractionOrFallback(waterCauldron, Items.SPLASH_POTION, waterCauldronPotion);
        putInteractionOrFallback(waterCauldron, Items.LINGERING_POTION, waterCauldronPotion);
        putInteractionOrFallback(waterCauldron, Items.ARROW, (blockState, level, blockPos, player, interactionHand, itemStack) -> {
            if (!(level.getBlockEntity(blockPos) instanceof WaterCauldronBlockEntity be) || be.hasWater()) {
                return defaultPassInteraction();
            }
            if (!level.isClientSide()) {
                int l = blockState.getValue(LayeredCauldronBlock.LEVEL);
                int arrowCount = Math.min(itemStack.getCount(), l < 3 ? l * 16 : 64);
                //? if <1.20.5 {
                /*if(!player.getAbilities().instabuild) itemStack.shrink(arrowCount);
                 *///?} else {
                itemStack.consume(arrowCount, player);
                //?}
                ItemStack tippedArrow = LegacyItemUtil.setItemStackPotion(new ItemStack(Items.TIPPED_ARROW, arrowCount), be.getPotionContents());
                player.getInventory().placeItemBackInInventory(tippedArrow, Prediction.PREDICTED);
                player.awardStat(Stats.USE_CAULDRON);
                player.awardStat(Stats.ITEM_USED.get(itemStack.getItem()));
                int i = (int) Math.min(3, Math.ceil(arrowCount / 16d));
                BlockState blockState2 = l - i == 0 ? Blocks.CAULDRON.defaultBlockState() : blockState.setValue(LayeredCauldronBlock.LEVEL, i);
                level.setBlockAndUpdate(blockPos, blockState2);
                level.gameEvent(GameEvent.BLOCK_CHANGE, blockPos, GameEvent.Context.of(blockState2));
                return consumeInteraction();
            }
            return successInteraction();
        });

        BiFunction<CauldronInteraction, CauldronInteraction, CauldronInteraction> beforeInteraction = (a, b) -> (blockState, level, blockPos, player, interactionHand, itemStack) -> {
            if (LegacyMixinToggles.legacyCauldrons.get())
                b.interact(blockState, level, blockPos, player, interactionHand, itemStack);
            return a.interact(blockState, level, blockPos, player, interactionHand, itemStack);
        };

        CauldronInteraction fillWater = (blockState, level, blockPos, player, interactionHand, itemStack) -> {
            if (level.getBlockEntity(blockPos) instanceof WaterCauldronBlockEntity be) {
                if (be.hasWater()) {
                    sendCauldronBubblesParticles(level, blockPos);
                }
                be.setWaterColor(null);
                if (!be.hasWater()) {
                    be.setPotion(be.getDefaultPotion());
                    if (!level.isClientSide())
                        level.playSound(null, blockPos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 1.0f, 1.0f);
                }
            }
            return successInteraction();
        };

        mergeInteraction(waterCauldron, Items.WATER_BUCKET, fillWater, beforeInteraction);
        mergeInteraction(emptyCauldron, Items.WATER_BUCKET, fillWater, beforeInteraction);
        mergeInteraction(powderSnowCauldron, Items.WATER_BUCKET, fillWater, beforeInteraction);
        mergeInteraction(lavaCauldron, Items.WATER_BUCKET, fillWater, beforeInteraction);

        CauldronInteraction fillLava = (blockState, level, blockPos, player, interactionHand, itemStack) -> {
            if (level instanceof ServerLevel sl) {
                //$ if >=26.2 'Vec3 center = Vec3.atCenterOf(blockPos);' else 'Vec3 center = blockPos.getCenter();'
                Vec3 center = Vec3.atCenterOf(blockPos);
                sl.sendParticles(ParticleTypes.LAVA, center.x, center.y + 0.5F, center.z, 2, 0.2, 0.1, 0.2, 0.02f);
            }
            return successInteraction();
        };

        mergeInteraction(waterCauldron, Items.LAVA_BUCKET, fillLava, beforeInteraction);
        mergeInteraction(emptyCauldron, Items.LAVA_BUCKET, fillLava, beforeInteraction);
        mergeInteraction(powderSnowCauldron, Items.LAVA_BUCKET, fillLava, beforeInteraction);
        mergeInteraction(lavaCauldron, Items.LAVA_BUCKET, fillLava, beforeInteraction);

        putInteractionOrFallback(waterCauldron, Items.BUCKET, (blockState, level, blockPos, player, interactionHand, itemStack) -> {
            if (!LegacyRegistries.isInvalidCauldron(blockState, level, blockPos)) {
                sendCauldronSplashParticles(level, blockPos);
                return LegacyBlockBehaviors.fillBucket(blockState, level, blockPos, player, interactionHand, itemStack, new ItemStack(Items.WATER_BUCKET), (blockStatex) -> blockStatex.getValue(LayeredCauldronBlock.LEVEL) == 3, SoundEvents.BUCKET_FILL);
            }
            return consumeInteraction();
        });

        for (DyeColor color : DyeColor.values()) {
            CauldronInteraction interaction = (blockState, level, blockPos, player, interactionHand, itemStack) -> {
                DyeColor stackColor = LegacyItemUtil.getDyeColorOrNull(itemStack.getItem());
                if (!(level.getBlockEntity(blockPos) instanceof WaterCauldronBlockEntity be) || stackColor == null || !be.hasWater()) {
                    return defaultPassInteraction();
                }
                int dyeColor = LegacyItemUtil.getDyeColor(stackColor);
                if (be.waterColor == null) be.setWaterColor(dyeColor);
                else
                    be.setWaterColor(LegacyItemUtil.mixColors(List.of(be.waterColor, dyeColor).iterator()));
                be.setChanged();
                level.sendBlockUpdated(blockPos, blockState, blockState, 3);

                if (!level.isClientSide()) {
                    level.playSound(null, blockPos, SoundEvents.GENERIC_SPLASH, SoundSource.BLOCKS, 0.25f, 1.0f);
                    sendCauldronBubblesParticles(level, blockPos);
                }

                return level.isClientSide() ? successInteraction() : consumeInteraction();
            };
            putInteractionOrFallback(waterCauldron, LegacyItemUtil.getDyeItem(color), interaction);
            Item legacyDye = LegacyItemUtil.getLegacyDyeItem(color);
            if (legacyDye != null) {
                putInteractionOrFallback(waterCauldron, legacyDye, interaction);
            }
        }
        registerDyedWaterCauldronInteraction(waterCauldron);
    }

    public static void putInteractionOrFallback(CauldronInteraction.Dispatcher dispatcher, Item item, CauldronInteraction cauldronInteraction) {
        putInteractionOrFallback(dispatcher, item, cauldronInteraction, LegacyMixinToggles.legacyCauldrons::get);
    }

    public static void putInteractionOrFallback(CauldronInteraction.Dispatcher dispatcher, Item item, CauldronInteraction cauldronInteraction, BooleanSupplier supplier) {
        mergeInteraction(dispatcher, item, cauldronInteraction, (a, b) -> (blockState, level, blockPos, player, interactionHand, itemStack) -> {
            if (supplier.getAsBoolean()) {
                return b.interact(blockState, level, blockPos, player, interactionHand, itemStack);
            }
            return a.interact(blockState, level, blockPos, player, interactionHand, itemStack);
        });
    }

    public static void mergeInteraction(CauldronInteraction.Dispatcher dispatcher, Item item, CauldronInteraction interaction, BiFunction<CauldronInteraction, CauldronInteraction, CauldronInteraction> merger) {
        putInteraction(dispatcher, item, merger.apply(getInteraction(dispatcher, item), interaction));
    }

    public static void mergeInteraction(CauldronInteraction.Dispatcher dispatcher, TagKey<Item> tag, CauldronInteraction interaction, BiFunction<CauldronInteraction, CauldronInteraction, CauldronInteraction> merger) {
        putInteraction(dispatcher, tag, merger.apply(getInteraction(dispatcher, tag), interaction));
    }

    public static CauldronInteraction getInteraction(CauldronInteraction.Dispatcher dispatcher, Item item) {
        CauldronInteractionDispatcherAccessor accessor = (CauldronInteractionDispatcherAccessor) dispatcher;
        return accessor.legacy$getItems().getOrDefault(item, CauldronInteraction.DEFAULT);
    }

    public static CauldronInteraction getInteraction(CauldronInteraction.Dispatcher dispatcher, TagKey<Item> tag) {
        CauldronInteractionDispatcherAccessor accessor = (CauldronInteractionDispatcherAccessor) dispatcher;
        return accessor.legacy$getTags().getOrDefault(tag, CauldronInteraction.DEFAULT);
    }

    public static void putInteraction(CauldronInteraction.Dispatcher dispatcher, Item item, CauldronInteraction interaction) {
        ((CauldronInteractionDispatcherAccessor) dispatcher).legacy$put(item, interaction);
    }

    public static void putInteraction(CauldronInteraction.Dispatcher dispatcher, TagKey<Item> tag, CauldronInteraction interaction) {
        ((CauldronInteractionDispatcherAccessor) dispatcher).legacy$getTags().put(tag, interaction);
    }

    public static void registerDyedWaterCauldronInteraction(CauldronInteraction.Dispatcher waterCauldron) {
        CauldronInteraction interaction = (blockState, level, blockPos, player, interactionHand, itemStack) -> {
            if (!(level.getBlockEntity(blockPos) instanceof WaterCauldronBlockEntity be) || !be.hasWater() || (be.waterColor == null && !LegacyItemUtil.isDyedItem(itemStack))) {
                return defaultPassInteraction();
            }

            if (!level.isClientSide()) {
                player.awardStat(Stats.USE_CAULDRON);
                player.awardStat(Stats.ITEM_USED.get(itemStack.getItem()));
                if (be.waterColor == null) /*? if <1.20.5 {*//*((DyeableLeatherItem)itemStack.getItem()).clearColor(itemStack)*//*?} else {*/
                    itemStack.remove(DataComponents.DYED_COLOR)/*?}*/;
                else {
                    itemStack.set(DataComponents.DYED_COLOR, new DyedItemColor(be.waterColor & 0xFFFFFF));
                    level.playSound(null, blockPos, SoundEvents.GENERIC_SPLASH, SoundSource.BLOCKS, 0.25f, 1.0f);
                    sendCauldronSplashParticles(level, blockPos);
                }
                ColoredWaterCauldronBlock.lowerFillLevel(be);
                be.setChanged();
                level.sendBlockUpdated(blockPos, level.getBlockState(blockPos), level.getBlockState(blockPos), 3);
            }
            return successInteraction();
        };
        BiFunction<CauldronInteraction, CauldronInteraction, CauldronInteraction> merger = (vanilla, legacy) -> (blockState, level, blockPos, player, interactionHand, itemStack) -> {
            InteractionResult result = legacy.interact(blockState, level, blockPos, player, interactionHand, itemStack);
            return result instanceof InteractionResult.Pass ? vanilla.interact(blockState, level, blockPos, player, interactionHand, itemStack) : result;
        };
        mergeInteraction(waterCauldron, CAULDRON_CAN_REMOVE_DYE, interaction, merger);
        mergeInteraction(waterCauldron, DYEABLE_ITEMS, interaction, merger);
    }

    public static InteractionResult fillBucket(BlockState blockState, Level level, BlockPos blockPos, Player player, InteractionHand interactionHand, ItemStack itemStack, ItemStack filledStack, Predicate<BlockState> predicate, SoundEvent soundEvent) {
        if (!predicate.test(blockState)) return defaultPassInteraction();
        if (!level.isClientSide()) {
            Item item = itemStack.getItem();
            player.setItemInHand(interactionHand, ItemUtils.createFilledResult(itemStack, player, filledStack));
            player.awardStat(Stats.USE_CAULDRON);
            player.awardStat(Stats.ITEM_USED.get(item));
            level.setBlockAndUpdate(blockPos, Blocks.CAULDRON.defaultBlockState());
            level.playSound(null, blockPos, soundEvent, SoundSource.BLOCKS, 1.0f, 1.0f);
            level.gameEvent(null, GameEvent.FLUID_PICKUP, blockPos);
        }
        return successInteraction();
    }

    public static void sendCauldronBubblesParticles(Level level, BlockPos blockPos) {
        if (level instanceof ServerLevel sl) {
            //$ if >=26.2 'Vec3 center = Vec3.atCenterOf(blockPos);' else 'Vec3 center = blockPos.getCenter();'
            Vec3 center = Vec3.atCenterOf(blockPos);
            sl.sendParticles(ParticleTypes.BUBBLE, center.x, center.y + 0.5F, center.z, 2, 0.2, 0.1, 0.2, 0.02f);
        }
    }

    public static void sendCauldronSplashParticles(Level level, BlockPos blockPos) {
        if (level instanceof ServerLevel sl) {
            //$ if >=26.2 'Vec3 center = Vec3.atCenterOf(blockPos);' else 'Vec3 center = blockPos.getCenter();'
            Vec3 center = Vec3.atCenterOf(blockPos);
            sl.sendParticles(ParticleTypes.SPLASH, center.x, center.y + 0.5F, center.z, 2, 0.2, 0.2, 0.2, 1);
        }
    }

    public static void sendCauldronPotionParticles(Level level, BlockPos blockPos, PotionContents potion) {
        if (level instanceof ServerLevel sl) {
            //$ if >=26.2 'Vec3 center = Vec3.atCenterOf(blockPos);' else 'Vec3 center = blockPos.getCenter();'
            Vec3 center = Vec3.atCenterOf(blockPos);
            int color = potion.getColorOr(-13083194);
            sl.sendParticles(ColorParticleOption.create(ParticleTypes.ENTITY_EFFECT, color), center.x, center.y + 0.5F, center.z, 6, 0.2, 0.1, 0.2, 0.02f);
        }
    }

    public static InteractionResult defaultPassInteraction() {
        return InteractionResult.PASS;
    }

    public static InteractionResult successInteraction() {
        return InteractionResult.SUCCESS;
    }

    public static InteractionResult consumeInteraction() {
        return InteractionResult.CONSUME;
    }
}
