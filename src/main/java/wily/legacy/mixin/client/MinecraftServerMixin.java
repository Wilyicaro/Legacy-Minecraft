package wily.legacy.mixin.client;

import net.minecraft.server.MinecraftServer;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wily.legacy.client.LegacyAutosave;

@Mixin(MinecraftServer.class)
public abstract class MinecraftServerMixin {
    @Shadow
    private int tickCounter;

    @Redirect(method = "tick", at = @At(value = "FIELD", target = "Lnet/minecraft/server/MinecraftServer;tickCounter:I", opcode = Opcodes.GETFIELD, ordinal = 1))
    private int legacy$skipVanillaAutosave(MinecraftServer server) {
        return 1;
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void legacy$autosave(CallbackInfo ci) {
        LegacyAutosave.tick((MinecraftServer) (Object) this, tickCounter);
    }
}
