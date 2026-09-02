package wily.legacy.mixin.base.client;

import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(FirstPersonHandsAndItemsRenderer.class)
public class ItemInHandRendererSwayMixin {
    //~ if >=26.2 'renderHandsWithItems' -> 'submitHandsWithItems'
    @ModifyArg(method = "submitHandsWithItems", at = @At(value = "INVOKE", target = "Lcom/mojang/math/Axis;rotationDegrees(F)Lorg/joml/Quaternionf;"))
    public float renderHandsWithItems(float f) {
        return f * 0.5f;
    }
}
