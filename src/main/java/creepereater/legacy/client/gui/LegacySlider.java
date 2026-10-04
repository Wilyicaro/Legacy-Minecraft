package creepereater.legacy.client.gui;

import creepereater.legacy.client.LegacyRenderUtil;
import java.util.function.DoubleUnaryOperator;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.options.GameOptions;
import net.minecraft.resource.Identifier;
import net.minecraft.util.math.MathHelper;

public class LegacySlider extends LegacyWidget {
    private static final Identifier SLIDER = new Identifier("legacy", "textures/gui/widget/slider.png");
    private static final Identifier SLIDER_HIGHLIGHTED = new Identifier("legacy", "textures/gui/widget/slider_highlighted.png");
    private static final Identifier HANDLE = new Identifier("legacy", "textures/gui/widget/slider_handle.png");
    private static final Identifier HANDLE_HIGHLIGHTED = new Identifier("legacy", "textures/gui/widget/slider_handle_highlighted.png");
    private final DoubleUnaryOperator onChange;
    private final Supplier<String> label;
    private double value;
    private boolean dragging;

    public LegacySlider(double value, DoubleUnaryOperator onChange, Supplier<String> label) {
        super(16, label.get());
        this.value = value;
        this.onChange = onChange;
        this.label = label;
    }

    public static LegacySlider of(GameOptions options, GameOptions.Option option) {
        return new LegacySlider(option.normalize(options.getFloat(option)), value -> {
            options.set(option, option.denormalize((float) value));
            return option.normalize(options.getFloat(option));
        }, () -> options.getAsString(option));
    }

    public static LegacySlider ofCycle(GameOptions options, GameOptions.Option option, int count, IntSupplier current) {
        return new LegacySlider(current.getAsInt() / (count - 1.0), value -> {
            int target = (int) Math.round(value * (count - 1));
            if (target != current.getAsInt()) options.set(option, (target - current.getAsInt() + count) % count);
            return current.getAsInt() / (count - 1.0);
        }, () -> options.getAsString(option));
    }

    public static LegacySlider ofInt(int min, IntSupplier max, IntSupplier getter, IntConsumer setter, Supplier<String> label) {
        return new LegacySlider((getter.getAsInt() - min) / (double) Math.max(1, max.getAsInt() - min), value -> {
            setter.accept(min + (int) Math.round(value * (max.getAsInt() - min)));
            return (getter.getAsInt() - min) / (double) Math.max(1, max.getAsInt() - min);
        }, label);
    }

    private void setFromMouse(int mouseX) {
        double position = MathHelper.clamp((mouseX - (x + 4)) / (double) (width - 8), 0.0, 1.0);
        if (position == value) return;
        value = onChange.applyAsDouble(position);
        message = label.get();
    }

    @Override
    public void render(Minecraft minecraft, int mouseX, int mouseY, float delta) {
        if (!visible) return;
        if (dragging) setFromMouse(mouseX);
        updateHovered(mouseX, mouseY);
        LegacyRenderUtil.blitNineSlice(SLIDER, x, y, width, height, 200, 20, 1, 1, 1, 1, 1);
        if (hovered) LegacyRenderUtil.blitNineSlice(SLIDER_HIGHLIGHTED, x - 1, y - 1, width + 2, height + 2, 202, 22, 2, 2, 2, 2, 1);
        LegacyRenderUtil.blitNineSlice(hovered ? HANDLE_HIGHLIGHTED : HANDLE, x + (int) (value * (width - 8)), y, 8, height, 8, 20, 2, 2, 2, 3, 1);
        drawCenteredString(minecraft.textRenderer, message, x + width / 2, y + (height - 8) / 2, hovered ? 0xFFFF00 : active ? 0xFFFFFF : 0xA0A0A0);
    }

    @Override
    public boolean mouseClicked(Minecraft minecraft, int mouseX, int mouseY) {
        if (!super.mouseClicked(minecraft, mouseX, mouseY)) return false;
        dragging = true;
        setFromMouse(mouseX);
        return true;
    }

    @Override
    public void mouseReleased(int mouseX, int mouseY) {
        dragging = false;
    }
}
