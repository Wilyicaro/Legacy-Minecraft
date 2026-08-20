package wily.legacy.mixin.base.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.util.TimeSource;
import org.lwjgl.sdl.SDLHints;
import org.lwjgl.sdl.SDLInit;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/*
 * Needed to make SDL track controller events
 * - Jab125
 */
@Mixin(RenderSystem.class)
public class RenderSystemMixin {
	@Inject(method = "initBackendSystem", at = @At(value = "INVOKE", target = "Lorg/lwjgl/sdl/SDLHints;SDL_SetHint(Ljava/lang/CharSequence;Ljava/lang/CharSequence;)Z", ordinal = 0))
	private static void rrr(CallbackInfoReturnable<TimeSource.NanoTimeSource> cir) {
		SDLHints.SDL_SetHint("SDL_HINT_JOYSTICK_ALLOW_BACKGROUND_EVENTS", "1");
	}

	@WrapOperation(method = "initBackendSystem", at = @At(value = "INVOKE", target = "Lorg/lwjgl/sdl/SDLInit;SDL_Init(I)Z"))
	private static boolean sdlinit(int flags, Operation<Boolean> original) {
		return original.call(flags | SDLInit.SDL_INIT_JOYSTICK | SDLInit.SDL_INIT_GAMEPAD);
	}
}
