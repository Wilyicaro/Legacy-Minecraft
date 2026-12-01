package wily.legacy.mixin.client;

import wily.legacy.client.LegacyMusicFader;
import wily.legacy.client.LegacyWater;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.audio.SoundHandler;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.SoundEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(RenderGlobal.class)
public abstract class RenderGlobalMixin {
    @Inject(method = "renderBlockLayer(Lnet/minecraft/util/BlockRenderLayer;)V", at = @At("HEAD"))
    private void legacy$beginWater(BlockRenderLayer layer, CallbackInfo ci) {
        if (layer == BlockRenderLayer.TRANSLUCENT) LegacyWater.begin();
    }

    @Inject(method = "renderBlockLayer(Lnet/minecraft/util/BlockRenderLayer;)V", at = @At("RETURN"))
    private void legacy$endWater(BlockRenderLayer layer, CallbackInfo ci) {
        if (layer == BlockRenderLayer.TRANSLUCENT) LegacyWater.end();
    }

    @Redirect(method = "playEvent", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/audio/PositionedSoundRecord;getMasterRecord(Lnet/minecraft/util/SoundEvent;F)Lnet/minecraft/client/audio/PositionedSoundRecord;"))
    private PositionedSoundRecord legacy$portalTravelSound(SoundEvent sound, float pitch) {
        return PositionedSoundRecord.getRecord(sound, 1.0f, 1.0f);
    }

    @Redirect(method = "playRecord(Lnet/minecraft/util/SoundEvent;Lnet/minecraft/util/math/BlockPos;)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/audio/SoundHandler;stopSound(Lnet/minecraft/client/audio/ISound;)V"))
    private void legacy$fadeRecord(SoundHandler handler, ISound sound) {
        LegacyMusicFader.stopRecord(sound);
    }

    @Redirect(method = "playRecord(Lnet/minecraft/util/SoundEvent;Lnet/minecraft/util/math/BlockPos;)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/audio/SoundHandler;playSound(Lnet/minecraft/client/audio/ISound;)V"))
    private void legacy$playRecord(SoundHandler handler, ISound sound) {
        LegacyMusicFader.playRecord(sound);
    }
}
