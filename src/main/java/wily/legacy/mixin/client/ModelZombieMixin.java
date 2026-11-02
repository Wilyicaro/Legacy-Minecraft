package wily.legacy.mixin.client;

import net.minecraft.client.model.ModelZombie;
import net.minecraft.client.model.ModelZombieVillager;
import net.minecraft.entity.monster.EntityZombie;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import wily.legacy.client.LegacyOptions;

@Mixin({ModelZombie.class, ModelZombieVillager.class})
public abstract class ModelZombieMixin {
    @Redirect(method = "setRotationAngles", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/monster/EntityZombie;isArmsRaised()Z"))
    private boolean legacy$keepArmsLowered(EntityZombie zombie) {
        return !LegacyOptions.legacyZombieAggressionAnimation && zombie.isArmsRaised();
    }
}
