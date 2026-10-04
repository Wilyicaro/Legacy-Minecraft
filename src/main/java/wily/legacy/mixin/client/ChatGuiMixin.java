package wily.legacy.mixin.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiNewChat;
import net.minecraft.client.gui.ScaledResolution;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import wily.legacy.client.LegacyOptions;

@Mixin(GuiNewChat.class)
public abstract class ChatGuiMixin {
    @ModifyVariable(method = "getChatComponent", at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private int legacy$moveChatClick(int mouseY) {
        return mouseY + Math.round(LegacyOptions.getHUDOffset() * new ScaledResolution(Minecraft.getMinecraft()).getScaleFactor());
    }
}
