package wily.legacy.mixin;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.MobEffects;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wily.legacy.entity.LegacyPlayerInfo;
import wily.legacy.entity.LegacyTrust;

@Mixin(EntityPlayer.class)
public abstract class EntityPlayerMixin extends EntityLivingBase implements LegacyPlayerInfo {
    @Unique
    private static final DataParameter<Boolean> LEGACY_HOST_INVISIBLE = EntityDataManager.createKey(EntityPlayer.class, DataSerializers.BOOLEAN);

    protected EntityPlayerMixin(World world) {
        super(world);
    }

    @Inject(method = "entityInit", at = @At("TAIL"))
    private void legacy$registerHostInvisible(CallbackInfo ci) {
        dataManager.register(LEGACY_HOST_INVISIBLE, false);
    }

    @Inject(method = "onUpdate", at = @At("HEAD"))
    private void legacy$syncHostInvisible(CallbackInfo ci) {
        if (world.isRemote) return;
        boolean invisible = LegacyTrust.isHostInvisible((EntityPlayer) (Object) this);
        if (invisible == isHostInvisible()) return;
        dataManager.set(LEGACY_HOST_INVISIBLE, invisible);
        setInvisible(invisible || isPotionActive(MobEffects.INVISIBILITY));
    }

    @Inject(method = "addExhaustion", at = @At("HEAD"), cancellable = true)
    private void legacy$disableExhaustion(float exhaustion, CallbackInfo ci) {
        if (!world.isRemote && LegacyTrust.isExhaustionDisabled((EntityPlayer) (Object) this)) ci.cancel();
    }

    @Override
    public boolean isHostInvisible() {
        return dataManager.get(LEGACY_HOST_INVISIBLE);
    }
}
