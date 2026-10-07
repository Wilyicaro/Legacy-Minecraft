package wily.legacy.mixin.client;

import net.minecraft.client.gui.GuiCustomizeSkin;
import net.minecraft.client.gui.GuiScreen;
import org.spongepowered.asm.mixin.Mixin;
import wily.legacy.client.LegacyRenderUtil;

@Mixin(GuiCustomizeSkin.class)
public abstract class GuiCustomizeSkinMixin extends GuiScreen {
    @Override
    public void drawDefaultBackground() {
        if (mc.world == null) LegacyRenderUtil.renderLegacyPanorama(width, height);
        else super.drawDefaultBackground();
    }
}
