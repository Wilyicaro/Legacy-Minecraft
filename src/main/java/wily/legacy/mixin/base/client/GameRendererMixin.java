package wily.legacy.mixin.base.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.state.GameRenderState;
import net.minecraft.client.TextureFilteringMethod;
import net.minecraft.client.renderer.state.OptionsRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.world.item.ItemStack;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import wily.factoryapi.FactoryAPI;
import wily.legacy.client.LegacyActivationAnim;
import wily.factoryapi.base.client.FactoryOptions;
import wily.legacy.client.LegacyGamma;
import wily.legacy.client.LegacyOptions;
import wily.legacy.client.LegacySaveCache;
import wily.legacy.entity.PlayerYBobbing;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.function.Consumer;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @Unique
    private LegacyGamma legacy$gamma;

    @Shadow
    @Final
    private Minecraft minecraft;

    @Shadow
    private boolean hasWorldScreenshot;

    @Shadow
    protected abstract void takeAutoScreenshot(Path path);

    @Shadow
    @Final
    private GameRenderState gameRenderState;

    @Inject(method = "extractOptions", at = @At("TAIL"))
    private void extractTextureFiltering(CallbackInfo ci, @Local OptionsRenderState options) {
        if (FactoryOptions.NEAREST_MIPMAP_SCALING.get()) options.textureFiltering = TextureFilteringMethod.NONE;
    }

    @Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/render/GuiRenderer;render()V", shift = At.Shift.AFTER))
    private void render(CallbackInfo ci) {
        if (!legacy$canRenderGamma()) return;
        if (legacy$gamma == null) legacy$gamma = new LegacyGamma();
        legacy$gamma.render();
    }

    @Unique
    private boolean legacy$canRenderGamma() {
        return minecraft.isGameLoadFinished() && LegacyOptions.displayLegacyGamma.get() && !FactoryAPI.isModLoaded("vulkanmod");
    }

    @Inject(method = "close", at = @At("HEAD"))
    private void legacy$closeGamma(CallbackInfo ci) {
        if (legacy$gamma == null) return;
        legacy$gamma.close();
        legacy$gamma = null;
    }

    @Inject(method = "bobView", at = @At("RETURN"))
    private void bobView(CameraRenderState cameraRenderState, PoseStack poseStack, CallbackInfo ci) {
        float xAngle = PlayerYBobbing.getAngle(minecraft, minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false));
        if (xAngle != 0) poseStack.rotate(Axis.XP.rotationDegrees(xAngle));
    }

    @Inject(method = "shouldRenderBlockOutline", at = @At("HEAD"), cancellable = true)
    private void renderLevel(CallbackInfoReturnable<Boolean> cir) {
        if (!LegacyOptions.displayHUD.get()) cir.setReturnValue(false);
    }

    @WrapWithCondition(method = "render3dHud", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GameRenderer;renderItemInHand(Lnet/minecraft/client/renderer/state/level/CameraRenderState;Lnet/minecraft/client/renderer/state/level/PlayerRenderState;Lcom/mojang/renderpearl/api/textures/GpuTextureView;)V"))
    private boolean renderLevel(GameRenderer instance, CameraRenderState cameraRenderState, PlayerRenderState playerRenderState, GpuTextureView gpuTextureView) {
        return LegacyOptions.displayHand.get();
    }

    @ModifyExpressionValue(method = "tryTakeScreenshotIfNeeded", at = @At(value = "FIELD", opcode = Opcodes.GETFIELD, target = "Lnet/minecraft/client/renderer/GameRenderer;hasWorldScreenshot:Z"))
    private boolean canTakeWorldIcon(boolean original) {
        return original && !LegacySaveCache.retakeWorldIcon;
    }

    @Redirect(method = "tryTakeScreenshotIfNeeded", at = @At(value = "INVOKE", target = "Ljava/util/Optional;ifPresent(Ljava/util/function/Consumer;)V"))
    private void tryTakeScreenshotIfNeeded(Optional<Path> instance, Consumer<? super Path> action) {
        instance.ifPresent(path -> {
                    if (!LegacySaveCache.retakeWorldIcon && Files.isRegularFile(path)) {
                        this.hasWorldScreenshot = true;
                    } else {
                        this.takeAutoScreenshot(path);
                        LegacySaveCache.retakeWorldIcon = false;
                    }
                }
        );
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void tick(CallbackInfo ci) {
        if (!(this.gameRenderState.levelRenderState.playerRenderState.itemActivation instanceof PlayerRenderState.ItemActivationRenderState state && state.item instanceof ItemStack stack && stack.isEmpty()) && LegacyActivationAnim.itemActivationRenderReplacement != null)
            LegacyActivationAnim.itemActivationRenderReplacement = null;
    }
}
