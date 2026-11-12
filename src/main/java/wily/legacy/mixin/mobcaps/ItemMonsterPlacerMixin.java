package wily.legacy.mixin.mobcaps;

import net.minecraft.entity.EntityList;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemMonsterPlacer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import wily.legacy.mobcaps.ConsoleMobCaps;

@Mixin(ItemMonsterPlacer.class)
public abstract class ItemMonsterPlacerMixin {
    @Inject(method = "onItemUse", at = @At(value = "INVOKE", target = "Lnet/minecraft/item/ItemMonsterPlacer;spawnCreature(Lnet/minecraft/world/World;Lnet/minecraft/util/ResourceLocation;DDD)Lnet/minecraft/entity/Entity;"), cancellable = true)
    private void legacy$capSpawnEgg(EntityPlayer player, World world, BlockPos pos, EnumHand hand, EnumFacing facing, float hitX, float hitY, float hitZ, CallbackInfoReturnable<EnumActionResult> cir) {
        if (legacy$blocked(world, player, player.getHeldItem(hand))) cir.setReturnValue(EnumActionResult.FAIL);
    }

    @Inject(method = "onItemRightClick", at = @At(value = "INVOKE", target = "Lnet/minecraft/item/ItemMonsterPlacer;spawnCreature(Lnet/minecraft/world/World;Lnet/minecraft/util/ResourceLocation;DDD)Lnet/minecraft/entity/Entity;"), cancellable = true)
    private void legacy$capSpawnEggInWater(World world, EntityPlayer player, EnumHand hand, CallbackInfoReturnable<ActionResult<ItemStack>> cir) {
        ItemStack stack = player.getHeldItem(hand);
        if (legacy$blocked(world, player, stack)) cir.setReturnValue(new ActionResult<>(EnumActionResult.FAIL, stack));
    }

    @Unique
    private static boolean legacy$blocked(World world, EntityPlayer player, ItemStack stack) {
        ResourceLocation id = ItemMonsterPlacer.getNamedIdFrom(stack);
        String failure = id == null ? null : ConsoleMobCaps.spawnEggFailure(world, EntityList.getClass(id));
        if (failure == null) return false;
        ConsoleMobCaps.sendFailure(player, failure);
        return true;
    }
}
