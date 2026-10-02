package wily.legacy.mixin.base.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.component.MapPostProcessing;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import wily.legacy.Legacy4J;
import wily.legacy.client.LegacyOptions;

import java.util.List;

@Mixin(ItemModelResolver.class)
public class ItemModelResolverMixin {
    private static @Unique final List<String> OVERRIDE_MODEL_TYPES = List.of("black_bed", "blue_bed", "brown_bed", "cyan_bed", "gray_bed", "green_bed", "light_blue_bed", "light_gray_bed", "lime_bed", "magenta_bed", "orange_bed", "pink_bed", "purple_bed", "red_bed", "white_bed", "yellow_bed", "straw_bed");
    @SuppressWarnings("MixinAnnotationTarget")
    @WrapOperation(method = "*", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;get(Lnet/minecraft/core/component/DataComponentType;)Ljava/lang/Object;"))
    private <T> T get(ItemStack stack, DataComponentType<T> dataComponentType, Operation<T> original) {
        if (
            dataComponentType == DataComponents.ITEM_MODEL &&
            !stack.hasNonDefault(DataComponents.ITEM_MODEL) &&
            stack.getItem() instanceof MapItem && (
                stack.get(DataComponents.MAP_POST_PROCESSING) == MapPostProcessing.LOCK || (
                    Minecraft.getInstance().level instanceof Level level &&
                    MapItem.getSavedData(stack, level) instanceof MapItemSavedData data && data.locked
                )
            )
        ) {
            return (T) Legacy4J.createModLocation("locked_map");
        }
        T value = original.call(stack, dataComponentType);
        return dataComponentType == DataComponents.ITEM_MODEL && 
            value instanceof Identifier identifier &&
            "minecraft".equals(identifier.getNamespace()) &&
            LegacyOptions.bedrockBedModels.isPresentAnd(Boolean::booleanValue) &&
            OVERRIDE_MODEL_TYPES.contains(identifier.getPath()) ?
                (T) Legacy4J.createModLocation(identifier.getPath()) : value;
    }
}
