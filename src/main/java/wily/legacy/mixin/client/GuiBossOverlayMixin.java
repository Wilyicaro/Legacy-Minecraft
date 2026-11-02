package wily.legacy.mixin.client;

import net.minecraft.client.gui.GuiBossOverlay;
import net.minecraft.world.BossInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;
import wily.legacy.client.LegacyOptions;

@Mixin(GuiBossOverlay.class)
public abstract class GuiBossOverlayMixin {
    @Redirect(method = "render(IILnet/minecraft/world/BossInfo;)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/BossInfo;getColor()Lnet/minecraft/world/BossInfo$Color;"))
    private BossInfo.Color legacy$pinkBar(BossInfo info) {
        return LegacyOptions.legacyPinkBossBars ? BossInfo.Color.PINK : info.getColor();
    }

    @ModifyArg(method = "renderBossHealth", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/FontRenderer;drawStringWithShadow(Ljava/lang/String;FFI)I"), index = 3)
    private int legacy$pinkBarName(int color) {
        return LegacyOptions.legacyPinkBossBars ? 0xAA00AA : color;
    }
}
