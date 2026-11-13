package wily.legacy.mixin.client;

import net.minecraft.client.settings.KeyBinding;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(KeyBinding.class)
public interface KeyBindingAccessor {
    @Accessor("pressTime")
    int legacy$getPressTime();

    @Accessor("pressTime")
    void legacy$setPressTime(int pressTime);

    @Accessor("pressed")
    void legacy$setPressed(boolean pressed);
}
