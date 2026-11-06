package wily.legacy.mixin;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wily.legacy.entity.LegacyTrust;

@Mixin(EntityPlayer.class)
public abstract class EntityPlayerMixin extends EntityLivingBase {
    protected EntityPlayerMixin(World world) {
        super(world);
    }

    @Inject(method = "addExhaustion", at = @At("HEAD"), cancellable = true)
    private void legacy$disableExhaustion(float exhaustion, CallbackInfo ci) {
        if (!world.isRemote && LegacyTrust.isExhaustionDisabled((EntityPlayer) (Object) this)) ci.cancel();
    }
}
