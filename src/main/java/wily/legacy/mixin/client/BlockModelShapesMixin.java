package wily.legacy.mixin.client;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.BlockModelShapes;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import wily.legacy.client.LegacyPackTextures;

@Mixin(BlockModelShapes.class)
public abstract class BlockModelShapesMixin {
    @Inject(method = "getTexture", at = @At("HEAD"), cancellable = true)
    private void legacy$packParticleTexture(IBlockState state, CallbackInfoReturnable<TextureAtlasSprite> cir) {
        TextureAtlasSprite texture = LegacyPackTextures.getParticleTexture(state);
        if (texture != null) cir.setReturnValue(texture);
    }
}
