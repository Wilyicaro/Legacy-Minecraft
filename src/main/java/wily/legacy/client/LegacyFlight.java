package wily.legacy.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.entity.Entity;

public final class LegacyFlight {
    private LegacyFlight() {
    }

    public static boolean isActive(Entity entity) {
        if (!LegacyOptions.legacyFlight || !(entity instanceof EntityPlayerSP)) return false;
        EntityPlayerSP player = (EntityPlayerSP) entity;
        return player.capabilities.isFlying && !player.isSpectator();
    }

    public static boolean isElytraBoosting(Entity entity) {
        if (!LegacyOptions.legacyFlight || !(entity instanceof EntityPlayerSP)) return false;
        EntityPlayerSP player = (EntityPlayerSP) entity;
        return player.isElytraFlying() && player.capabilities.allowFlying && player.capabilities.disableDamage && player.movementInput.jump && Minecraft.getMinecraft().getRenderViewEntity() == player;
    }
}
