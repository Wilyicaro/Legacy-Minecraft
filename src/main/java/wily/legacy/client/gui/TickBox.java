package wily.legacy.client.gui;

import wily.legacy.client.LegacyRenderUtil;
import java.util.function.BooleanSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.util.ResourceLocation;

public class TickBox extends LegacyWidget {
    private static final ResourceLocation TICKBOX = new ResourceLocation("legacy", "textures/gui/widget/tickbox.png");
    private static final ResourceLocation TICKBOX_HOVERED = new ResourceLocation("legacy", "textures/gui/widget/tickbox_hovered.png");
    private static final ResourceLocation TICK = new ResourceLocation("legacy", "textures/gui/widget/tick.png");
    private final BooleanSupplier selected;
    private final Runnable toggle;

    public TickBox(String message, BooleanSupplier selected, Runnable toggle) {
        super(12, message);
        this.selected = selected;
        this.toggle = toggle;
    }

    public static TickBox of(GameSettings options, GameSettings.Options option) {
        return new TickBox(I18n.format(option.getTranslation()), () -> options.getOptionOrdinalValue(option), () -> options.setOptionValue(option, 1));
    }

    @Override
    public void drawButton(Minecraft minecraft, int mouseX, int mouseY, float delta) {
        if (!visible) return;
        updateHovered(mouseX, mouseY);
        LegacyRenderUtil.blit(hovered ? TICKBOX_HOVERED : TICKBOX, x, y, 12, 12);
        if (selected.getAsBoolean()) LegacyRenderUtil.blit(TICK, x, y, 14, 12);
        if (hovered) minecraft.fontRenderer.drawStringWithShadow(displayString, x + 13, y + 2, 0xFFFF00);
        else minecraft.fontRenderer.drawString(displayString, x + 13, y + 2, 0x323232);
    }

    @Override
    public boolean mousePressed(Minecraft minecraft, int mouseX, int mouseY) {
        if (!super.mousePressed(minecraft, mouseX, mouseY)) return false;
        toggle.run();
        return true;
    }
}
