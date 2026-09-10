package wily.legacy.mixin.base.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.component.MapPostProcessing;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import wily.legacy.Legacy4J;

@Mixin(ItemModelResolver.class)
public class ItemModelResolverMixin {
    @SuppressWarnings("MixinAnnotationTarget")
    @WrapOperation(method = "*", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;get(Lnet/minecraft/core/component/DataComponentType;)Ljava/lang/Object;"))
    private <T> T get(ItemStack stack, DataComponentType<T> dataComponentType, Operation<T> original) {
        if (dataComponentType == DataComponents.ITEM_MODEL && !stack.hasNonDefault(DataComponents.ITEM_MODEL) && stack.getItem() instanceof MapItem && (stack.get(DataComponents.MAP_POST_PROCESSING) == MapPostProcessing.LOCK || (Minecraft.getInstance().level instanceof Level level && MapItem.getSavedData(stack, level) instanceof MapItemSavedData data && data.locked))) {
            return (T) Legacy4J.createModLocation("locked_map");
        }
        return original.call(stack, dataComponentType);
    }
}
