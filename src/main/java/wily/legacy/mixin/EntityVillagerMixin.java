package wily.legacy.mixin;

import java.util.List;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.IMerchant;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.village.MerchantRecipeList;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.registry.VillagerRegistry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wily.legacy.entity.LegacyVillager;

@Mixin(EntityVillager.class)
public abstract class EntityVillagerMixin extends EntityAgeable implements LegacyVillager {
    @Unique
    private static final DataParameter<Boolean> LEGACY_TRADING = EntityDataManager.createKey(EntityVillager.class, DataSerializers.BOOLEAN);
    @Shadow
    private MerchantRecipeList buyingList;
    @Shadow
    private int careerId;
    @Shadow
    private int careerLevel;
    @Unique
    private MerchantRecipeList legacy$nextTier;

    protected EntityVillagerMixin(World world) {
        super(world);
    }

    @Shadow(remap = false)
    public abstract VillagerRegistry.VillagerProfession getProfessionForge();

    @Override
    public MerchantRecipeList legacy$getNextTier() {
        if (legacy$nextTier == null && careerId != 0 && careerLevel != 0) {
            legacy$nextTier = new MerchantRecipeList();
            List<EntityVillager.ITradeList> trades = getProfessionForge().getCareer(careerId - 1).getTrades(careerLevel);
            if (trades != null) {
                for (EntityVillager.ITradeList trade : trades) trade.addMerchantRecipe((IMerchant) this, legacy$nextTier, rand);
            }
        }
        return legacy$nextTier;
    }

    @Override
    public boolean legacy$isTradingSynced() {
        return dataManager.get(LEGACY_TRADING);
    }

    @Inject(method = "entityInit", at = @At("TAIL"))
    private void legacy$registerTrading(CallbackInfo ci) {
        dataManager.register(LEGACY_TRADING, false);
    }

    @Inject(method = "setCustomer", at = @At("RETURN"))
    private void legacy$syncTrading(EntityPlayer player, CallbackInfo ci) {
        if (!world.isRemote) dataManager.set(LEGACY_TRADING, player != null);
    }

    @Inject(method = "populateBuyingList", at = @At("HEAD"), cancellable = true)
    private void legacy$unlockNextTier(CallbackInfo ci) {
        if (careerId == 0 || careerLevel == 0) {
            legacy$nextTier = null;
            return;
        }
        if (legacy$nextTier == null) return;
        careerLevel++;
        if (buyingList == null) buyingList = new MerchantRecipeList();
        buyingList.addAll(legacy$nextTier);
        legacy$nextTier = null;
        ci.cancel();
    }

    @Inject(method = "writeEntityToNBT", at = @At("TAIL"))
    private void legacy$writeNextTier(NBTTagCompound compound, CallbackInfo ci) {
        if (legacy$nextTier != null) compound.setTag("LegacyNextTier", legacy$nextTier.getRecipiesAsTags());
    }

    @Inject(method = "readEntityFromNBT", at = @At("TAIL"))
    private void legacy$readNextTier(NBTTagCompound compound, CallbackInfo ci) {
        legacy$nextTier = compound.hasKey("LegacyNextTier", 10) ? new MerchantRecipeList(compound.getCompoundTag("LegacyNextTier")) : null;
    }
}
