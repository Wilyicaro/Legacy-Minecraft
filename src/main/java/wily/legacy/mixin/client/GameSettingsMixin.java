package wily.legacy.mixin.client;

import java.io.File;
import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.GameSettings;
import org.lwjgl.input.Keyboard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wily.legacy.client.LegacyBuiltInPacks;

@Mixin(GameSettings.class)
public abstract class GameSettingsMixin {
    private static final String LEGACY_INVENTORY = "legacy.key.inventory";

    @Shadow
    public int attackIndicator;

    @Inject(method = "<init>(Lnet/minecraft/client/Minecraft;Ljava/io/File;)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/settings/GameSettings;loadOptions()V"))
    private void legacy$defaultAttackIndicator(Minecraft minecraft, File dataDir, CallbackInfo ci) {
        attackIndicator = 0;
    }

    @ModifyArg(method = "<init>", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/settings/KeyBinding;<init>(Ljava/lang/String;ILjava/lang/String;)V"), index = 0)
    private String legacy$inventoryKeyName(String description) {
        return description.equals("key.inventory") ? LEGACY_INVENTORY : description;
    }

    @ModifyArg(method = "<init>", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/settings/KeyBinding;<init>(Ljava/lang/String;ILjava/lang/String;)V"), index = 1)
    private int legacy$inventoryKeyCode(String description, int keyCode, String category) {
        return description.equals("key.inventory") || description.equals(LEGACY_INVENTORY) ? Keyboard.KEY_I : keyCode;
    }

    @Inject(method = "saveOptions", at = @At("TAIL"))
    private void legacy$rememberDefaultPacks(CallbackInfo ci) {
        LegacyBuiltInPacks.onOptionsSaved();
    }
}
