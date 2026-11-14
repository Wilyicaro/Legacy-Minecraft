package wily.legacy.mixin.client;

import java.io.IOException;
import java.util.List;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(GuiScreen.class)
public interface GuiScreenAccessor {
    @Accessor("buttonList")
    List<GuiButton> legacy$getButtonList();

    @Invoker("keyTyped")
    void legacy$keyTyped(char typedChar, int keyCode) throws IOException;

    @Invoker("mouseClicked")
    void legacy$mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException;

    @Invoker("mouseClickMove")
    void legacy$mouseClickMove(int mouseX, int mouseY, int button, long timeSinceLastClick);

    @Invoker("mouseReleased")
    void legacy$mouseReleased(int mouseX, int mouseY, int state);
}
