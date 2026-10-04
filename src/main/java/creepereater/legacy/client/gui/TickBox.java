package creepereater.legacy.client.gui;

import creepereater.legacy.client.LegacyRenderUtil;
import java.util.function.BooleanSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.options.GameOptions;
import net.minecraft.client.resource.language.I18n;
import net.minecraft.resource.Identifier;

public class TickBox extends LegacyWidget {
    private static final Identifier TICKBOX = new Identifier("legacy", "textures/gui/widget/tickbox.png");
    private static final Identifier TICKBOX_HOVERED = new Identifier("legacy", "textures/gui/widget/tickbox_hovered.png");
    private static final Identifier TICK = new Identifier("legacy", "textures/gui/widget/tick.png");
    private final BooleanSupplier selected;
    private final Runnable toggle;

    public TickBox(String message, BooleanSupplier selected, Runnable toggle) {
        super(12, message);
        this.selected = selected;
        this.toggle = toggle;
    }

    public static TickBox of(GameOptions options, GameOptions.Option option) {
        return new TickBox(I18n.translate(option.getName()), () -> options.getBoolean(option), () -> options.set(option, 1));
    }

    @Override
    public void render(Minecraft minecraft, int mouseX, int mouseY, float delta) {
        if (!visible) return;
        updateHovered(mouseX, mouseY);
        LegacyRenderUtil.blit(hovered ? TICKBOX_HOVERED : TICKBOX, x, y, 12, 12);
        if (selected.getAsBoolean()) LegacyRenderUtil.blit(TICK, x, y, 14, 12);
        if (hovered) minecraft.textRenderer.drawWithShadow(message, x + 13, y + 2, 0xFFFF00);
        else minecraft.textRenderer.draw(message, x + 13, y + 2, 0x323232);
    }

    @Override
    public boolean mouseClicked(Minecraft minecraft, int mouseX, int mouseY) {
        if (!super.mouseClicked(minecraft, mouseX, mouseY)) return false;
        toggle.run();
        return true;
    }
}
