package wily.legacy.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import wily.legacy.mixin.client.KeyBindingAccessor;

public final class LegacyShieldControls {
    private static EntityPlayerSP player;
    private static EnumHand hand;

    private LegacyShieldControls() {
    }

    public static void tick(Minecraft minecraft) {
        if (player != minecraft.player) {
            player = minecraft.player;
            hand = null;
        }
        if (player == null || minecraft.playerController == null) {
            hand = null;
            return;
        }
        if (!isUsingShield(player)) hand = null;
        EnumHand next = getShieldHand(minecraft);
        if (hand != null && hand != next) {
            minecraft.playerController.onStoppedUsingItem(player);
            hand = null;
        }
        if (next == null || player.isHandActive() || minecraft.playerController.getIsHittingBlock() || player.getCooldownTracker().hasCooldown(player.getHeldItem(next).getItem())) return;
        minecraft.playerController.processRightClick(player, minecraft.world, next);
        if (player.isHandActive() && player.getActiveHand() == next && isShield(player.getActiveItemStack())) hand = next;
    }

    public static boolean isUsingShield(EntityPlayer player) {
        return player != null && player == LegacyShieldControls.player && hand != null && player.isHandActive() && player.getActiveHand() == hand && isShield(player.getActiveItemStack());
    }

    public static boolean isLegacyShield(ItemStack stack) {
        return LegacyOptions.legacyShieldControls && isShield(stack);
    }

    private static EnumHand getShieldHand(Minecraft minecraft) {
        if (!LegacyOptions.legacyShieldControls || minecraft.currentScreen != null || !player.isEntityAlive() || player.isPlayerSleeping() || player.isSpectator() || player.capabilities.isFlying) return null;
        GameSettings settings = minecraft.gameSettings;
        if (!settings.keyBindSneak.isKeyDown() && !player.isRiding()) return null;
        if (isPressed(settings.keyBindAttack) || isPressed(settings.keyBindUseItem) || isPressed(settings.keyBindPickBlock)) return null;
        if (isShield(player.getHeldItemOffhand())) return EnumHand.OFF_HAND;
        return isShield(player.getHeldItemMainhand()) ? EnumHand.MAIN_HAND : null;
    }

    private static boolean isShield(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem().isShield(stack, player);
    }

    private static boolean isPressed(KeyBinding key) {
        return key.isKeyDown() || ((KeyBindingAccessor) key).legacy$getPressTime() > 0;
    }
}
