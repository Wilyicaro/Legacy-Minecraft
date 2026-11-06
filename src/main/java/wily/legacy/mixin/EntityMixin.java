package wily.legacy.mixin;

import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import wily.legacy.entity.LegacyPlayerInfo;

@Mixin(Entity.class)
public abstract class EntityMixin {
    @ModifyVariable(method = "setInvisible", at = @At("HEAD"), argsOnly = true)
    private boolean legacy$keepHostInvisible(boolean invisible) {
        return invisible || LegacyPlayerInfo.isHostInvisible((Entity) (Object) this);
    }
}
