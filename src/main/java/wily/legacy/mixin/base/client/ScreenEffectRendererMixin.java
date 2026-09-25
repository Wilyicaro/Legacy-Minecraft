package wily.legacy.mixin.base.client;

import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.ref.LocalIntRef;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wily.factoryapi.util.ColorUtil;
import wily.legacy.client.LegacyActivationAnim;
import wily.legacy.client.LegacyPlayerRenderState;

import java.util.Collections;
import java.util.List;

@Mixin(ScreenEffectRenderer.class)
public abstract class ScreenEffectRendererMixin {

    @Unique
    private static int texRenderColor = 0xFFFFFFFF;

    @Inject(method = "submitBlockSprite", at = @At("HEAD"))
    private static void renderTex(CallbackInfo ci, @Local(argsOnly = true, name = "color") LocalIntRef i) {
        i.set(ColorUtil.mergeColors(texRenderColor, i.get()));
    }

    // TODO 26.3 NEOFORGE it used a Pair<BlockState, BlockPos> before does it still do that now?
    @ModifyArg(method = "submit", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/ScreenEffectRenderer;submitBlockSprite(Lnet/minecraft/resources/Identifier;FFFFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;I)V"))
    private <T extends PlayerRenderState & LegacyPlayerRenderState> Identifier renderScreenEffect(Identifier par1, @Local(argsOnly = true) T state) {
        //? if neoforge {
        /*BlockState state = pair.getLeft();
         *///?}
        texRenderColor = state.legacy$legacyBlockOverlay().texRenderColor();
        return par1;
    }

    @Redirect(method = "submit", at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/state/level/PlayerRenderState;isOnFire:Z", opcode = Opcodes.GETFIELD))
    private <T extends PlayerRenderState & LegacyPlayerRenderState> boolean renderScreenEffect(T instance) {
        return instance.isOnFire && !instance.legacy$fireResistance();
    }

    @Inject(method = "renderItemActivationAnimation", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState;submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;III)V"), cancellable = true)
    private void renderItemActivationAnimation(PlayerRenderState playerRenderState, PoseStack poseStack, float partialTicks, SubmitNodeCollector submitNodeCollector, CallbackInfo ci) {
        if (LegacyActivationAnim.itemActivationRenderReplacement != null) {
            ci.cancel();
            LegacyActivationAnim.itemActivationRenderReplacement.render(poseStack, partialTicks, submitNodeCollector);
            poseStack.popPose();
        }
    }

}
