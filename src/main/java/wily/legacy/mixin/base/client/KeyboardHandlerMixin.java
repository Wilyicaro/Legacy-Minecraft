package wily.legacy.mixin.base.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wily.legacy.Legacy4JClient;
import wily.legacy.client.control.ControllerManager;

@Mixin(KeyboardHandler.class)
public class KeyboardHandlerMixin {
    @Shadow @Final private Minecraft minecraft;

    @Inject(method = "keyPress", at = @At("HEAD"), cancellable = true)
    public void keyPress(long l, int i, KeyEvent keyEvent, CallbackInfo ci) {
        if (l == minecraft.getWindow().handle() && !ControllerManager.getInstance().isControllerSimulatingInput) {
            ControllerManager.getInstance().setControllerTheLastInput(false);
            Legacy4JClient.updateKeyboardToggleKeyPress(keyEvent, i);
            if (i != 0 && keyEvent.isEscape() && !Legacy4JClient.consumeKeyboardActionKeyPress(keyEvent.key())) {
                ci.cancel();
            }
        }
    }

    //? if forge {
    /*@WrapOperation(method = "keyPress", at = @At(value = "INVOKE", target = "Lnet/minecraftforge/client/ForgeHooksClient;onScreenKeyPressed(Lnet/minecraft/client/gui/screens/Screen;Lnet/minecraft/client/input/KeyEvent;)Z", remap = false))
    public boolean screenKeyPress(Screen instance, KeyEvent keyEvent, Operation<Boolean> original) {
        return minecraft.getOverlay() == null && original.call(instance, keyEvent);
    }

    @WrapOperation(method = "keyPress", at = @At(value = "INVOKE", target = "Lnet/minecraftforge/client/ForgeHooksClient;onScreenKeyReleased(Lnet/minecraft/client/gui/screens/Screen;Lnet/minecraft/client/input/KeyEvent;)Z", remap = false))
    public boolean screenKeyRelease(Screen instance, KeyEvent keyEvent, Operation<Boolean> original) {
        return minecraft.getOverlay() == null && original.call(instance, keyEvent);
    }

    @WrapOperation(method = "charTyped", at = @At(value = "INVOKE", target = "Lnet/minecraftforge/client/ForgeHooksClient;onScreenCharTyped(Lnet/minecraft/client/gui/screens/Screen;Lnet/minecraft/client/input/CharacterEvent;)Z", remap = false))
    public boolean charTyped(Screen instance, CharacterEvent characterEvent, Operation<Boolean> original) {
        if (Legacy4JClient.controllerManager.blockNextCharType) {
            return Legacy4JClient.controllerManager.blockNextCharType = false;
        }
        return original.call(instance, characterEvent);
    }
    *///?} else {
    @WrapOperation(method = "keyPress", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;keyPressed(Lnet/minecraft/client/input/KeyEvent;)Z"))
    public boolean screenKeyPress(Screen instance, KeyEvent keyEvent, Operation<Boolean> original) {
        ControllerManager.getInstance().blockNextCharType = false;
        //~ if >=26.2 'minecraft.getOverlay()' -> 'minecraft.gui.overlay()'
        if (minecraft.gui.overlay() == null && original.call(instance, keyEvent)) {
            if (minecraft.gui.screen() != instance)
                ControllerManager.getInstance().blockNextCharType = true;
            return true;
        }
        return false;
    }

    @WrapOperation(method = "keyPress", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;keyReleased(Lnet/minecraft/client/input/KeyEvent;)Z"))
    public boolean screenKeyRelease(Screen instance, KeyEvent keyEvent, Operation<Boolean> original) {
        //~ if >=26.2 'minecraft.getOverlay()' -> 'minecraft.gui.overlay()'
        return minecraft.gui.overlay() == null && original.call(instance, keyEvent);
    }

    @WrapOperation(method = "charTyped", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;charTyped(Lnet/minecraft/client/input/CharacterEvent;)Z"))
    public boolean charTyped(Screen instance, CharacterEvent characterEvent, Operation<Boolean> original) {
        if (ControllerManager.getInstance().blockNextCharType) {
            return ControllerManager.getInstance().blockNextCharType = false;
        }
        return original.call(instance, characterEvent);
    }
    //?}
}
