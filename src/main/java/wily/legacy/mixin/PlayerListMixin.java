package wily.legacy.mixin;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.management.PlayerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import wily.legacy.entity.LegacyStarterMap;

@Mixin(PlayerList.class)
public abstract class PlayerListMixin {
    @Inject(method = "readPlayerDataFromFile", at = @At("RETURN"))
    private void legacy$giveStarterMap(EntityPlayerMP player, CallbackInfoReturnable<NBTTagCompound> cir) {
        if (cir.getReturnValue() == null) LegacyStarterMap.giveToNewPlayer(player);
    }
}
