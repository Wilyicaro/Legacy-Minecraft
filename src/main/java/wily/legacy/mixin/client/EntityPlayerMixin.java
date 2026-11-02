package wily.legacy.mixin.client;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.PlayerCapabilities;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wily.legacy.client.AnimatedCharacterRenderer;
import wily.legacy.client.LegacyFlight;

@Mixin(EntityPlayer.class)
public abstract class EntityPlayerMixin extends EntityLivingBase {
    protected EntityPlayerMixin(World world) {
        super(world);
    }

    @Inject(method = "setItemStackToSlot", at = @At("HEAD"))
    private void legacy$showAnimatedCharacter(EntityEquipmentSlot slot, ItemStack stack, CallbackInfo ci) {
        if ((Object) this == Minecraft.getMinecraft().player && !firstUpdate && !AnimatedCharacterRenderer.isSameItem(getItemStackFromSlot(slot), stack)) AnimatedCharacterRenderer.updateTime(1500);
    }

    @Redirect(method = "travel", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/PlayerCapabilities;getFlySpeed()F"))
    private float legacy$flightSpeed(PlayerCapabilities capabilities) {
        float speed = capabilities.getFlySpeed();
        if (!LegacyFlight.isActive(this)) return speed;
        return speed * (isSprinting() ? 1.3f : 2.0f);
    }
}
