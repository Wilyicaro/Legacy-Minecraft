package wily.legacy.mixin.base.client;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wily.legacy.client.BedrockSnowyLeaves;

@Mixin(SpriteContents.class)
public abstract class SpriteContentsMixin {
    @Shadow
    @Final
    private ResourceLocation name;

    @Shadow
    @Final
    NativeImage originalImage;

    @Unique
    private boolean brightenedSnowyLeaves;

    @Inject(method = "<init>*", at = @At("RETURN"))
    private void brightenSnowyLeaves(CallbackInfo ci) {
        if (brightenedSnowyLeaves) return;
        brightenedSnowyLeaves = true;
        BedrockSnowyLeaves.brighten(name, originalImage);
    }
}
