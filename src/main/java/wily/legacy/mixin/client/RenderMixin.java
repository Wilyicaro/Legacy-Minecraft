package wily.legacy.mixin.client;

import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wily.legacy.client.LegacyNameTag;

@Mixin(Render.class)
public abstract class RenderMixin {
    @Inject(method = "renderLivingLabel", at = @At("HEAD"))
    private void legacy$nameTagColor(Entity entity, String text, double x, double y, double z, int maxDistance, CallbackInfo ci) {
        LegacyNameTag.setEntity(entity);
    }

    @Inject(method = "renderLivingLabel", at = @At("RETURN"))
    private void legacy$clearNameTagColor(Entity entity, String text, double x, double y, double z, int maxDistance, CallbackInfo ci) {
        LegacyNameTag.clear();
    }
}
