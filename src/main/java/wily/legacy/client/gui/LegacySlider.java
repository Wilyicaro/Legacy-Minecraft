package wily.legacy.client.gui;

import wily.legacy.client.LegacyRenderUtil;
import wily.legacy.client.LegacySounds;
import java.util.function.DoubleUnaryOperator;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import wily.legacy.client.control.ControllerAdjustable;

public class LegacySlider extends LegacyWidget implements ControllerAdjustable {
    private static final ResourceLocation SLIDER = new ResourceLocation("legacy", "textures/gui/widget/slider.png");
    private static final ResourceLocation SLIDER_HIGHLIGHTED = new ResourceLocation("legacy", "textures/gui/widget/slider_highlighted.png");
    private static final ResourceLocation HANDLE = new ResourceLocation("legacy", "textures/gui/widget/slider_handle.png");
    private static final ResourceLocation HANDLE_HIGHLIGHTED = new ResourceLocation("legacy", "textures/gui/widget/slider_handle_highlighted.png");
    private final DoubleUnaryOperator onChange;
    private final Supplier<String> label;
    private double value;
    private boolean dragging;
    private int dragScale;
    private int dragX;
    private int dragWidth;

    public LegacySlider(double value, DoubleUnaryOperator onChange, Supplier<String> label) {
        super(16, label.get());
        this.value = value;
        this.onChange = onChange;
        this.label = label;
    }

    public static LegacySlider of(GameSettings options, GameSettings.Options option) {
        return new LegacySlider(option.normalizeValue(options.getOptionFloatValue(option)), value -> {
            options.setOptionFloatValue(option, option.denormalizeValue((float) value));
            return option.normalizeValue(options.getOptionFloatValue(option));
        }, () -> options.getKeyBinding(option));
    }

    public static LegacySlider ofCycle(GameSettings options, GameSettings.Options option, int count, IntSupplier current) {
        return new LegacySlider(current.getAsInt() / (count - 1.0), value -> {
            int target = (int) Math.round(value * (count - 1));
            if (target != current.getAsInt()) options.setOptionValue(option, (target - current.getAsInt() + count) % count);
            return current.getAsInt() / (count - 1.0);
        }, () -> options.getKeyBinding(option));
    }

    public static LegacySlider ofInt(int min, IntSupplier max, IntSupplier getter, IntConsumer setter, Supplier<String> label) {
        return new LegacySlider((getter.getAsInt() - min) / (double) Math.max(1, max.getAsInt() - min), value -> {
            setter.accept(min + (int) Math.round(value * (max.getAsInt() - min)));
            return (getter.getAsInt() - min) / (double) Math.max(1, max.getAsInt() - min);
        }, label);
    }

    private void setFromMouse(int mouseX) {
        double scale = new ScaledResolution(Minecraft.getMinecraft()).getScaleFactor() / (double) dragScale;
        double position = MathHelper.clamp((mouseX * scale - (dragX + 4)) / (dragWidth - 8), 0.0, 1.0);
        if (position == value) return;
        value = onChange.applyAsDouble(position);
        updateLabel();
    }

    private void updateLabel() {
        String previous = displayString;
        displayString = label.get();
        if (!displayString.equals(previous)) LegacySounds.play(LegacySounds.SCROLL);
    }

    @Override
    public void drawButton(Minecraft minecraft, int mouseX, int mouseY, float delta) {
        if (!visible) return;
        if (dragging) setFromMouse(mouseX);
        updateHovered(mouseX, mouseY);
        LegacyRenderUtil.blitNineSlice(SLIDER, x, y, width, height, 200, 20, 1, 1, 1, 1, 1);
        if (hovered) LegacyRenderUtil.blitNineSlice(SLIDER_HIGHLIGHTED, x - 1, y - 1, width + 2, height + 2, 202, 22, 2, 2, 2, 2, 1);
        LegacyRenderUtil.blitNineSlice(hovered ? HANDLE_HIGHLIGHTED : HANDLE, x + (int) (value * (width - 8)), y, 8, height, 8, 20, 2, 2, 2, 3, 1);
        drawCenteredString(minecraft.fontRenderer, displayString, x + width / 2, y + (height - 8) / 2, hovered ? 0xFFFF00 : enabled ? 0xFFFFFF : 0xA0A0A0);
    }

    @Override
    public boolean mousePressed(Minecraft minecraft, int mouseX, int mouseY) {
        if (!super.mousePressed(minecraft, mouseX, mouseY)) return false;
        dragging = true;
        dragScale = new ScaledResolution(minecraft).getScaleFactor();
        dragX = x;
        dragWidth = width;
        setFromMouse(mouseX);
        return true;
    }

    @Override
    public void mouseReleased(int mouseX, int mouseY) {
        dragging = false;
    }

    @Override
    public boolean adjust(int direction) {
        if (!enabled) return false;
        double previous = value;
        for (int step = 1; step <= 100; step++) {
            double target = MathHelper.clamp(previous + direction * step * 0.01, 0.0, 1.0);
            value = onChange.applyAsDouble(target);
            if (value != previous || target <= 0.0 || target >= 1.0) break;
        }
        updateLabel();
        return true;
    }
}
