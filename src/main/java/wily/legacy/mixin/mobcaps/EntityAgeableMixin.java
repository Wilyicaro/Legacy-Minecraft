package wily.legacy.mixin.mobcaps;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumHand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import wily.legacy.mobcaps.ConsoleMobCaps;

@Mixin(EntityAgeable.class)
public abstract class EntityAgeableMixin {
    @Inject(method = "processInteract", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/EntityAgeable;createChild(Lnet/minecraft/entity/EntityAgeable;)Lnet/minecraft/entity/EntityAgeable;"), cancellable = true)
    private void legacy$capSpawnEggChild(EntityPlayer player, EnumHand hand, CallbackInfoReturnable<Boolean> cir) {
        Entity self = (Entity) (Object) this;
        String failure = ConsoleMobCaps.spawnEggFailure(self.world, self.getClass());
        if (failure == null) return;
        ConsoleMobCaps.sendFailure(player, failure);
        cir.setReturnValue(true);
    }
}
