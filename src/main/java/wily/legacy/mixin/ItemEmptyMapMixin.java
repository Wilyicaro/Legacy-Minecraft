package wily.legacy.mixin;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemEmptyMap;
import net.minecraft.item.ItemMap;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import wily.legacy.entity.LegacyStarterMap;

@Mixin(ItemEmptyMap.class)
public abstract class ItemEmptyMapMixin {
    @Redirect(method = "onItemRightClick", at = @At(value = "INVOKE", target = "Lnet/minecraft/item/ItemMap;setupNewMap(Lnet/minecraft/world/World;DDBZZ)Lnet/minecraft/item/ItemStack;"))
    private ItemStack legacy$useStarterMapScale(World world, double x, double z, byte scale, boolean trackingPosition, boolean unlimitedTracking, World useWorld, EntityPlayer player, EnumHand hand) {
        byte starterScale = LegacyStarterMap.getScale(player.getHeldItem(hand));
        return ItemMap.setupNewMap(world, x, z, starterScale > 0 ? starterScale : scale, trackingPosition, unlimitedTracking);
    }
}
