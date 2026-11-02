package wily.legacy.mixin.client;

import net.minecraft.entity.Entity;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import wily.legacy.client.LegacyFlight;

@Mixin(Entity.class)
public abstract class EntityMixin {
    @Redirect(method = "move", at = @At(value = "FIELD", target = "Lnet/minecraft/entity/Entity;onGround:Z", opcode = Opcodes.GETFIELD, ordinal = 1))
    private boolean legacy$flightStepUp(Entity entity) {
        return entity.onGround || LegacyFlight.isActive(entity);
    }
}
