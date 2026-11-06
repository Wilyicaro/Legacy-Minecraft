package wily.legacy.entity;

import net.minecraft.entity.Entity;

public interface LegacyPlayerInfo {
    boolean isHostInvisible();

    static boolean isHostInvisible(Entity entity) {
        return entity instanceof LegacyPlayerInfo && ((LegacyPlayerInfo) entity).isHostInvisible();
    }
}
