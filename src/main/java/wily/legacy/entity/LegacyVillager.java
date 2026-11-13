package wily.legacy.entity;

import net.minecraft.village.MerchantRecipeList;

public interface LegacyVillager {
    MerchantRecipeList legacy$getNextTier();

    boolean legacy$isTradingSynced();
}
