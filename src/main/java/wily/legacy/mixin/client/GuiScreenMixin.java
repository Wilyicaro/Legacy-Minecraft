package wily.legacy.mixin.client;

import net.minecraft.client.gui.GuiScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.lwjgl.input.Keyboard;
import wily.legacy.client.LegacySounds;
import wily.legacy.client.LegacyTips;
import wily.legacy.client.control.ControllerManager;

@Mixin(GuiScreen.class)
public abstract class GuiScreenMixin {
    @ModifyVariable(method = "handleMouseInput", at = @At(value = "STORE", ordinal = 0), ordinal = 0)
    private int legacy$slideMouseForTip(int mouseX) {
        return mouseX - LegacyTips.getSlideShift((GuiScreen) (Object) this);
    }

    @Inject(method = "isShiftKeyDown", at = @At("HEAD"), cancellable = true)
    private static void legacy$controllerQuickMove(CallbackInfoReturnable<Boolean> cir) {
        if (ControllerManager.isQuickMoving()) cir.setReturnValue(true);
    }

    @Inject(method = "handleKeyboardInput", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiScreen;keyTyped(CI)V", shift = At.Shift.AFTER))
    private void legacy$playBackSound(CallbackInfo ci) {
        LegacySounds.afterKey((GuiScreen) (Object) this, Keyboard.getEventKey());
    }
}
