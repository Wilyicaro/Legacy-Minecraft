package wily.legacy.mixin.client;

import net.minecraft.client.gui.GuiDisconnected;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.util.text.ITextComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(GuiDisconnected.class)
public interface GuiDisconnectedAccessor {
    @Accessor("reason")
    String legacy$getReason();

    @Accessor("message")
    ITextComponent legacy$getMessage();

    @Accessor("parentScreen")
    GuiScreen legacy$getParent();
}
