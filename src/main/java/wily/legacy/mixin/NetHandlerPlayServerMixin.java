package wily.legacy.mixin;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.network.play.client.CPacketClickWindow;
import net.minecraft.network.play.client.CPacketPlayerDigging;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wily.legacy.entity.LegacyOffhand;

@Mixin(NetHandlerPlayServer.class)
public abstract class NetHandlerPlayServerMixin {
    @Shadow
    public EntityPlayerMP player;

    @Inject(method = "processPlayerDigging", at = @At(value = "INVOKE", target = "Lnet/minecraft/network/PacketThreadUtil;checkThreadAndEnqueue(Lnet/minecraft/network/Packet;Lnet/minecraft/network/INetHandler;Lnet/minecraft/util/IThreadListener;)V", shift = At.Shift.AFTER), cancellable = true)
    private void legacy$limitOffhandSwap(CPacketPlayerDigging packet, CallbackInfo ci) {
        if (packet.getAction() == CPacketPlayerDigging.Action.SWAP_HELD_ITEMS && LegacyOffhand.isBlocked(player.getHeldItemMainhand(), player)) ci.cancel();
    }

    @Inject(method = "processClickWindow", at = @At(value = "INVOKE", target = "Lnet/minecraft/network/PacketThreadUtil;checkThreadAndEnqueue(Lnet/minecraft/network/Packet;Lnet/minecraft/network/INetHandler;Lnet/minecraft/util/IThreadListener;)V", shift = At.Shift.AFTER))
    private void legacy$startOffhandCheck(CPacketClickWindow packet, CallbackInfo ci) {
        LegacyOffhand.consumeRejection();
    }

    @Inject(method = "processClickWindow", at = @At("RETURN"))
    private void legacy$resyncRejectedOffhand(CPacketClickWindow packet, CallbackInfo ci) {
        if (LegacyOffhand.consumeRejection()) player.sendAllContents(player.openContainer, player.openContainer.getInventory());
    }
}
