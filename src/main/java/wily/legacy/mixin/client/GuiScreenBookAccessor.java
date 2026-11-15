package wily.legacy.mixin.client;

import net.minecraft.client.gui.GuiScreenBook;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(GuiScreenBook.class)
public interface GuiScreenBookAccessor {
    @Accessor("bookIsUnsigned")
    boolean legacy$isUnsigned();
}
