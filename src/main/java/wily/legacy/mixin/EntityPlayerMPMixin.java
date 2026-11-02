package wily.legacy.mixin;

import net.minecraft.entity.IMerchant;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.PacketBuffer;
import net.minecraft.village.MerchantRecipeList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wily.legacy.entity.LegacyVillager;

@Mixin(EntityPlayerMP.class)
public abstract class EntityPlayerMPMixin {
    @Unique
    private IMerchant legacy$tradingMerchant;

    @Inject(method = "displayVillagerTradeGui", at = @At("HEAD"))
    private void legacy$captureMerchant(IMerchant villager, CallbackInfo ci) {
        legacy$tradingMerchant = villager;
    }

    @Inject(method = "displayVillagerTradeGui", at = @At("RETURN"))
    private void legacy$releaseMerchant(IMerchant villager, CallbackInfo ci) {
        legacy$tradingMerchant = null;
    }

    @Redirect(method = "displayVillagerTradeGui", at = @At(value = "INVOKE", target = "Lnet/minecraft/village/MerchantRecipeList;writeToBuf(Lnet/minecraft/network/PacketBuffer;)V"))
    private void legacy$appendNextTier(MerchantRecipeList recipes, PacketBuffer buffer) {
        recipes.writeToBuf(buffer);
        if (!(legacy$tradingMerchant instanceof LegacyVillager)) return;
        MerchantRecipeList nextTier = ((LegacyVillager) legacy$tradingMerchant).legacy$getNextTier();
        if (nextTier != null && !nextTier.isEmpty()) nextTier.writeToBuf(buffer);
    }
}
