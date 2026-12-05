package wily.legacy.mixin.client;

import net.minecraft.client.Minecraft;
import wily.legacy.client.LegacyOptions;
import net.minecraft.util.MovementInput;
import net.minecraft.util.MovementInputFromOptions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wily.legacy.client.control.BindingState;
import wily.legacy.client.control.ControllerBinding;
import wily.legacy.client.control.ControllerManager;

@Mixin(MovementInputFromOptions.class)
public abstract class MovementInputFromOptionsMixin extends MovementInput {
    @Inject(method = "updatePlayerMoveState", at = @At("TAIL"))
    private void legacy$analogMovement(CallbackInfo ci) {
        Minecraft minecraft = Minecraft.getMinecraft();
        if (minecraft.currentScreen != null && minecraft.player != null && ControllerManager.getInstance().keepsCrouch(minecraft.player)) sneak = true;
        BindingState.Axis stick = ControllerBinding.LEFT_STICK.axis();
        if (!LegacyOptions.smoothMovement || !stick.pressed || Minecraft.getMinecraft().currentScreen != null) return;
        float scale = sneak ? 0.3f : 1.0f;
        if (forwardKeyDown != backKeyDown) moveForward = -stick.getSmoothY() * scale;
        if (leftKeyDown != rightKeyDown) moveStrafe = -stick.getSmoothX() * scale;
    }
}
