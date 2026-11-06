package wily.legacy.mixin;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.management.PlayerInteractionManager;
import net.minecraft.world.GameType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wily.legacy.entity.LegacyTrust;

@Mixin(PlayerInteractionManager.class)
public abstract class PlayerInteractionManagerMixin {
    @Shadow
    public EntityPlayerMP player;

    @Inject(method = "setGameType", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/GameType;configurePlayerCapabilities(Lnet/minecraft/entity/player/PlayerCapabilities;)V", shift = At.Shift.AFTER))
    private void legacy$keepMayFly(GameType type, CallbackInfo ci) {
        if (type.isSurvivalOrAdventure() && LegacyTrust.mayFly(player)) player.capabilities.allowFlying = true;
    }
}
