package wily.legacy.mixin.client;

import net.minecraft.client.settings.GameSettings;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(GameSettings.class)
public interface GameSettingsAccessor {
    @Accessor(value = "needsBlockModelRefresh", remap = false)
    void legacy$setNeedsBlockModelRefresh(boolean needsBlockModelRefresh);
}
