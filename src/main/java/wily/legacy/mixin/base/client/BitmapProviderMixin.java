package wily.legacy.mixin.base.client;

import com.mojang.blaze3d.font.GlyphInfo;
import com.mojang.blaze3d.font.GlyphProvider;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.gui.font.CodepointMap;
import net.minecraft.client.gui.font.providers.BitmapProvider;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import com.llamalad7.mixinextras.sugar.Local;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import wily.legacy.Legacy4J;
import wily.legacy.client.LegacyGlyphInfo;
import wily.legacy.client.MutableBitmapGlyph;

import java.io.IOException;
import java.io.InputStream;

@Mixin(BitmapProvider.Definition.class)
public abstract class BitmapProviderMixin {
    @Shadow
    @Final
    private int[][] codepointGrid;
    @Shadow
    @Final
    private int ascent;
    @Shadow
    @Final
    private int height;
    @Shadow
    @Final
    private Identifier file;

    @Shadow
    protected abstract int getActualGlyphWidth(NativeImage nativeImage, int i, int j, int k, int l);

    @ModifyArg(method = "load", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/font/CodepointMap;put(ILjava/lang/Object;)Ljava/lang/Object;"), index = 1)
    private Object load(Object glyph, @Local(ordinal = 0) float f, @Local(ordinal = 10) int q) {
        ((MutableBitmapGlyph) glyph).setGlyphInfo(new LegacyGlyphInfo((q + 1) * f, f));
        return glyph;
    }
}
