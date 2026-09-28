package wily.legacy.mixin.base.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.renderpearl.api.textures.FilterMode;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.extract.LevelExtractor;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.Direction;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;
import wily.factoryapi.base.client.FactoryOptions;
import wily.factoryapi.util.ColorUtil;
import wily.legacy.client.BedrockBridging;
import wily.legacy.client.LegacyOptions;
import wily.legacy.client.LegacyPlayerRenderState;

import java.util.Collections;
import java.util.List;

@Mixin(LevelExtractor.class)
public abstract class LevelExtractorMixin {
    @Shadow
    @Final
    private Minecraft minecraft;


    @Shadow
    public abstract void resetSampler();

    @Inject(method = "onResourceManagerReload", at = @At("TAIL"))
    private void resetTerrainSampler(ResourceManager resourceManager, CallbackInfo ci) {
        resetSampler();
    }

    @Inject(method = "extractPlayerState", at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/state/level/PlayerRenderState;avatarRenderState:Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;", opcode = Opcodes.PUTFIELD))
    private <T extends PlayerRenderState & LegacyPlayerRenderState> void extractPlayerState(Camera camera, DeltaTracker tracker, float deltaPartialTick, T state, CallbackInfo ci, @Local(name = "player") LocalPlayer player) {
        state.legacy$playerUUID(player.getUUID());
        state.legacy$fireResistance(!LegacyOptions.hideFireWithResistance.get() || !player.hasEffect(MobEffects.FIRE_RESISTANCE));;
    }

    @WrapOperation(method = "extractPlayerState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/resources/model/sprite/Material$Baked;sprite()Lnet/minecraft/client/renderer/texture/TextureAtlasSprite;"))
    private <T extends PlayerRenderState & LegacyPlayerRenderState> TextureAtlasSprite extractPlayerState(Material.Baked instance, Operation<TextureAtlasSprite> original, @Local BlockState state, @Local(argsOnly = true) T playerRenderState) {
        int texRenderColor;
        TextureAtlasSprite f = original.call(instance);
        List<BakedQuad> quads = Collections.emptyList();
        List<BlockStateModelPart> parts = new java.util.ArrayList<>();
        minecraft.getModelManager().getBlockStateModelSet().get(state).collectParts(minecraft.player.getRandom(), parts);
        if (!parts.isEmpty()) quads = parts.get(0).getQuads(Direction.UP);
        if (!quads.isEmpty()) {
            BakedQuad quad = quads.get(0);
            f = quad.materialInfo().sprite();
            texRenderColor = quad.materialInfo().isTinted() ? ColorUtil.withAlpha(minecraft.getBlockColors().getTintSource(state, quad.materialInfo().tintIndex()).colorInWorld(state, minecraft.level, minecraft.player.blockPosition()), 1.0f) : 0xFFFFFFFF;
        } else texRenderColor = 0xFFFFFFFF;
        playerRenderState.legacy$legacyBlockOverlay(new LegacyPlayerRenderState.LegacyBlockOverlay(texRenderColor));
        return f;
    }

    @WrapOperation(method = "extractBlockOutline", at = @At(value = "FIELD", target = "Lnet/minecraft/client/Minecraft;hitResult:Lnet/minecraft/world/phys/HitResult;", opcode = Opcodes.GETFIELD))
    private HitResult extractBlockOutline(Minecraft instance, Operation<HitResult> original) {
        return BedrockBridging.findHit(instance, InteractionHand.MAIN_HAND) instanceof HitResult r ? r : original.call(instance);
    }
}
