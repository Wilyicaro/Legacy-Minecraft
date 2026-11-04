package wily.legacy.mixin.client;

import net.minecraft.client.gui.GuiScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import wily.legacy.client.LegacyTips;

@Mixin(GuiScreen.class)
public abstract class GuiScreenMixin {
    @ModifyVariable(method = "handleMouseInput", at = @At(value = "STORE", ordinal = 0), ordinal = 0)
    private int legacy$slideMouseForTip(int mouseX) {
        return mouseX - LegacyTips.getSlideShift((GuiScreen) (Object) this);
    }
}
