package wily.legacy.mixin.client;

import java.io.IOException;
import net.minecraft.client.gui.GuiScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(GuiScreen.class)
public interface GuiScreenAccessor {
    @Invoker("keyTyped")
    void legacy$keyTyped(char typedChar, int keyCode) throws IOException;
}
