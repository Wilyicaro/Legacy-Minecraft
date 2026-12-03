package wily.legacy.mixin.client;

import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.SoundHandler;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiNewChat;
import net.minecraft.client.multiplayer.PlayerControllerMP;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.server.integrated.IntegratedServer;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.world.World;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.storage.ISaveFormat;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wily.legacy.client.LegacyMusicFader;
import wily.legacy.client.LegacySaveCache;
import wily.legacy.client.LegacyShieldControls;
import wily.legacy.client.LegacyToasts;
import wily.legacy.client.ScreenshotToast;
import wily.legacy.client.screen.SurvivalInventory;
import wily.legacy.entity.LegacyOffhand;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    @Shadow
    private IntegratedServer integratedServer;
    @Shadow
    public WorldClient world;

    @Inject(method = "launchIntegratedServer", at = @At("HEAD"))
    private void legacy$beginSaveCache(String folderName, String worldName, @Nullable WorldSettings settings, CallbackInfo ci) {
        LegacySaveCache.beginLaunch(folderName, settings);
    }

    @Redirect(method = "launchIntegratedServer", at = @At(value = "FIELD", target = "Lnet/minecraft/client/Minecraft;saveLoader:Lnet/minecraft/world/storage/ISaveFormat;", opcode = Opcodes.GETFIELD))
    private ISaveFormat legacy$useSaveCache(Minecraft minecraft) {
        return LegacySaveCache.getLaunchSaveFormat(minecraft.getSaveLoader());
    }

    @Inject(method = "launchIntegratedServer", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/integrated/IntegratedServer;startServerThread()V"))
    private void legacy$startFromSaveCache(String folderName, String worldName, @Nullable WorldSettings settings, CallbackInfo ci) {
        if (LegacySaveCache.isActive()) ((MinecraftServerAccessor) integratedServer).legacy$setSaveFormat(LegacySaveCache.getSaveFormat());
    }

    @Inject(method = "processKeyBinds", at = @At("HEAD"))
    private void legacy$limitOffhandSwap(CallbackInfo ci) {
        Minecraft minecraft = (Minecraft) (Object) this;
        if (minecraft.player == null || !LegacyOffhand.isBlocked(minecraft.player.getHeldItemMainhand(), minecraft.player)) return;
        while (minecraft.gameSettings.keyBindSwapHands.isPressed()) {
        }
    }

    @Inject(method = "processKeyBinds", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/entity/EntityPlayerSP;isHandActive()Z", ordinal = 0))
    private void legacy$tickShieldControls(CallbackInfo ci) {
        LegacyShieldControls.tick((Minecraft) (Object) this);
    }

    @Redirect(method = "rightClickMouse", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/PlayerControllerMP;processRightClick(Lnet/minecraft/entity/player/EntityPlayer;Lnet/minecraft/world/World;Lnet/minecraft/util/EnumHand;)Lnet/minecraft/util/EnumActionResult;"))
    private EnumActionResult legacy$noShieldUseKey(PlayerControllerMP controller, EntityPlayer player, World world, EnumHand hand) {
        if (LegacyShieldControls.isLegacyShield(player.getHeldItem(hand))) return EnumActionResult.PASS;
        return controller.processRightClick(player, world, hand);
    }

    @Redirect(method = "processKeyBinds", slice = @Slice(from = @At(value = "FIELD", target = "Lnet/minecraft/client/settings/GameSettings;keyBindInventory:Lnet/minecraft/client/settings/KeyBinding;"), to = @At(value = "FIELD", target = "Lnet/minecraft/client/settings/GameSettings;keyBindAdvancements:Lnet/minecraft/client/settings/KeyBinding;")), at = @At(value = "INVOKE", target = "Lnet/minecraft/client/settings/KeyBinding;isPressed()Z"))
    private boolean legacy$holdInventoryForToast(KeyBinding key) {
        return LegacyToasts.consumeInventoryKey((Minecraft) (Object) this, key);
    }

    @ModifyArg(method = "processKeyBinds", slice = @Slice(from = @At(value = "FIELD", target = "Lnet/minecraft/client/settings/GameSettings;keyBindInventory:Lnet/minecraft/client/settings/KeyBinding;"), to = @At(value = "FIELD", target = "Lnet/minecraft/client/settings/GameSettings;keyBindAdvancements:Lnet/minecraft/client/settings/KeyBinding;")), at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;displayGuiScreen(Lnet/minecraft/client/gui/GuiScreen;)V"))
    private GuiScreen legacy$openSurvivalInventory(GuiScreen screen) {
        if (screen instanceof SurvivalInventory) ((SurvivalInventory) screen).legacy$keepSurvival();
        return screen;
    }

    @Redirect(method = "processKeyBinds", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/PlayerControllerMP;onStoppedUsingItem(Lnet/minecraft/entity/player/EntityPlayer;)V"))
    private void legacy$keepShieldBlocking(PlayerControllerMP controller, EntityPlayer player) {
        if (!LegacyShieldControls.isUsingShield(player)) controller.onStoppedUsingItem(player);
    }

    @Redirect(method = "dispatchKeypresses", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiNewChat;printChatMessage(Lnet/minecraft/util/text/ITextComponent;)V"))
    private void legacy$screenshotToast(GuiNewChat chat, ITextComponent message) {
        ScreenshotToast.handle(message);
    }

    @Inject(method = "loadWorld(Lnet/minecraft/client/multiplayer/WorldClient;Ljava/lang/String;)V", at = @At("HEAD"))
    private void legacy$fadeWorldMusic(@Nullable WorldClient newWorld, String loadingMessage, CallbackInfo ci) {
        LegacyMusicFader.changeWorld(world, newWorld);
    }

    @Redirect(method = "loadWorld(Lnet/minecraft/client/multiplayer/WorldClient;Ljava/lang/String;)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/audio/SoundHandler;stopSounds()V"))
    private void legacy$keepMusic(SoundHandler handler) {
        LegacyMusicFader.stopAllExceptMusic();
    }
}
