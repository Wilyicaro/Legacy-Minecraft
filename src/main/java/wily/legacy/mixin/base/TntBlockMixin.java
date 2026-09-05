package wily.legacy.mixin.base;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.TntBlock;
import net.minecraft.world.level.block.state.BlockState;
//? if >=1.21.2 {
import net.minecraft.world.level.redstone.Orientation;
//?}
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wily.legacy.init.LegacyGameRules;
import wily.legacy.entity.PlayerTrustOwnedSource;
import wily.legacy.entity.PlayerTrustPolicy;
import wily.legacy.world.PlayerTrustAdmin;

@Mixin(TntBlock.class)
public class TntBlockMixin {
    private static final AABB tntDetectBounding = new AABB(-50, -50, -50, 50, 50, 50);

    //? if <1.21.5 {
    /*@Inject(method = "explode(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/LivingEntity;)V", at = @At("HEAD"), cancellable = true)
    private static void explode(Level level, BlockPos blockPos, LivingEntity livingEntity, CallbackInfo ci) {
        if (level instanceof ServerLevel serverLevel && (!serverLevel.getGameRules().get(LegacyGameRules.TNT_EXPLODES.get()) || serverLevel.getGameRules().get(LegacyGameRules.TNT_LIMIT.get()) > 0 && level.getEntitiesOfClass(PrimedTnt.class,tntDetectBounding.move(blockPos)).size() >= serverLevel.getGameRules().get(LegacyGameRules.TNT_LIMIT.get()))) ci.cancel();
    }
    @Inject(method = "neighborChanged", at = @At("HEAD"), cancellable = true)
    protected void neighborChanged(BlockState blockState, Level level, BlockPos blockPos, Block block,/^? if >=1.21.2 {^/Orientation orientation/^?} else {^//^BlockPos blockPos2^//^?}^/, boolean bl, CallbackInfo ci) {
        if (level instanceof ServerLevel serverLevel && !serverLevel.getGameRules().get(LegacyGameRules.TNT_EXPLODES.get())) ci.cancel();
    }
    *///?} else {
    @ModifyExpressionValue(method = "prime(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/LivingEntity;" /*? if >=26.3 {*/+ "Lnet/minecraft/world/item/ItemStack;"/*?}*/ + ")Z", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/gamerules/GameRules;get(Lnet/minecraft/world/level/gamerules/GameRule;)Ljava/lang/Object;"))
    private static Object explode(Object original, @Local BlockPos pos, @Local ServerLevel serverLevel) {
        return (Boolean) original && (serverLevel.getGameRules().get(LegacyGameRules.TNT_LIMIT.get()) == 0 || serverLevel.getEntitiesOfClass(PrimedTnt.class, tntDetectBounding.move(pos)).size() < serverLevel.getGameRules().get(LegacyGameRules.TNT_LIMIT.get()));
    }

    //?}
    @Inject(method = "wasExploded", at = @At("HEAD"), cancellable = true)
    private void wasExploded(/*? if <1.21.2 {*//*Level*//*?} else {*/ServerLevel/*?}*/ level, BlockPos blockPos, Explosion explosion, CallbackInfo ci) {
        if (/*? if <1.21.5 {*//*!level.getGameRules().getBoolean(LegacyGameRules.TNT_EXPLODES) ||*//*?}*/level.getGameRules().get(LegacyGameRules.TNT_LIMIT.get()) > 0 && level.getEntitiesOfClass(PrimedTnt.class, tntDetectBounding.move(blockPos)).size() >= level.getGameRules().get(LegacyGameRules.TNT_LIMIT.get()))
            ci.cancel();
    }

    @WrapOperation(method = "wasExploded", at = @At(value = "NEW", target = "(Lnet/minecraft/world/level/Level;DDDLnet/minecraft/world/entity/LivingEntity;)Lnet/minecraft/world/entity/item/PrimedTnt;"))
    private PrimedTnt createChainedTnt(Level level, double x, double y, double z, LivingEntity owner, Operation<PrimedTnt> original) {
        return createResponsibleTnt(level, x, y, z, owner, original);
    }

    @WrapOperation(method = "prime(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;)Z", at = @At(value = "NEW", target = "(Lnet/minecraft/world/level/Level;DDDLnet/minecraft/world/entity/LivingEntity;)Lnet/minecraft/world/entity/item/PrimedTnt;"))
    private static PrimedTnt createPrimedTnt(Level level, double x, double y, double z, LivingEntity owner, Operation<PrimedTnt> original) {
        return createResponsibleTnt(level, x, y, z, owner, original);
    }

    @Unique
    private static PrimedTnt createResponsibleTnt(Level level, double x, double y, double z, LivingEntity owner, Operation<PrimedTnt> original) {
        PrimedTnt tnt = original.call(level, x, y, z, owner);
        PlayerTrustPolicy player = PlayerTrustAdmin.getScopedResponsiblePlayer();
        if (player != null) ((PlayerTrustOwnedSource) tnt).setResponsiblePlayer(player.playerId());
        return tnt;
    }
}
