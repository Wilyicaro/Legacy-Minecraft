package wily.legacy.mixin.client;

import java.io.IOException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.network.PacketBuffer;
import net.minecraft.network.play.server.SPacketRespawn;
import net.minecraft.village.MerchantRecipeList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wily.legacy.client.LegacyLoading;
import wily.legacy.client.screen.LegacyMerchantScreen;

@Mixin(NetHandlerPlayClient.class)
public abstract class NetHandlerPlayClientMixin {
    @Shadow
    private Minecraft client;

    @Inject(method = "handleRespawn", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;loadWorld(Lnet/minecraft/client/multiplayer/WorldClient;)V"))
    private void legacy$dimensionChange(SPacketRespawn packet, CallbackInfo ci) {
        LegacyLoading.setDimensionChange(client.player.dimension, packet.getDimensionID());
    }

    @Redirect(method = "handleCustomPayload", at = @At(value = "INVOKE", target = "Lnet/minecraft/village/MerchantRecipeList;readFromBuf(Lnet/minecraft/network/PacketBuffer;)Lnet/minecraft/village/MerchantRecipeList;"))
    private MerchantRecipeList legacy$readNextTier(PacketBuffer buffer) throws IOException {
        MerchantRecipeList recipes = MerchantRecipeList.readFromBuf(buffer);
        if (client.currentScreen instanceof LegacyMerchantScreen) ((LegacyMerchantScreen) client.currentScreen).setLockedRecipes(buffer.isReadable() ? MerchantRecipeList.readFromBuf(buffer) : new MerchantRecipeList());
        return recipes;
    }
}
