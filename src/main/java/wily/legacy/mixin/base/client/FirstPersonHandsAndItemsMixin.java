package wily.legacy.mixin.base.client;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.player.FirstPersonHandsAndItems;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState.HandRenderSelection;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import wily.legacy.util.LegacyItemUtil;

@Mixin(FirstPersonHandsAndItems.class)
public class FirstPersonHandsAndItemsMixin {
    @ModifyReturnValue(method = "evaluateWhichHandsToRender", at = @At("RETURN"))
    private static HandRenderSelection hideShieldWithChargedCrossbow(HandRenderSelection original, LocalPlayer player) {
        if (!player.isUsingItem() || !LegacyItemUtil.isLegacyShield(player, player.getUseItem())) return original;
        InteractionHand hand = player.getUsedItemHand() == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        ItemStack item = player.getItemInHand(hand);
        return item.getItem() instanceof CrossbowItem && CrossbowItem.isCharged(item) ? HandRenderSelection.onlyForHand(hand) : original;
    }
}
