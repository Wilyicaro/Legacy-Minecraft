package wily.legacy.mixin.base.client;

import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import wily.legacy.client.LegacyItemInHandRenderer;

@Mixin(FirstPersonHandsAndItemsRenderState.class)
public class FirstPersonHandsAndItemsRenderStateMixin implements LegacyItemInHandRenderer {
    @Shadow
    public ItemStack mainHandItem;
    @Shadow
    public ItemStack offHandItem;

    @Override
    public void legacy$setRenderedItem(InteractionHand hand, ItemStack item) {
        if (hand == InteractionHand.MAIN_HAND) mainHandItem = item;
        else offHandItem = item;
    }
}
