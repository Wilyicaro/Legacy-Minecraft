package wily.legacy.mixin.base.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.advancements.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.toasts.AdvancementToast;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wily.factoryapi.base.client.FactoryGuiGraphics;
import wily.legacy.client.AdvancementToastAccessor;
import wily.legacy.client.control.ControlType;
import wily.legacy.client.control.ControllerBinding;
import wily.legacy.client.control.LegacyKeyMapping;
import wily.legacy.client.control.tooltip.ControlTooltip;
import wily.legacy.util.LegacySprites;
import wily.legacy.util.client.LegacyRenderUtil;

@Mixin(AdvancementToast.class)
public abstract class AdvancementToastMixin implements Toast, AdvancementToastAccessor {
    @Unique
    int width = 82;

    @Shadow
    @Final
    private AdvancementHolder advancement;

    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    public void extractRenderState(GuiGraphicsExtractor GuiGraphicsExtractor, Font font, long l, CallbackInfo ci) {
        ci.cancel();
        Component holdToView = Component.translatable("legacy.menu.advancements.toast", (LegacyKeyMapping.of(Minecraft.getInstance().options.keyInventory)).getIconComponent());
        DisplayInfo displayInfo = this.advancement.value().display().orElse(null);
        width = 82 + (displayInfo == null ? 0 : Math.max(font.width(holdToView), Math.max(font.width(displayInfo.title()) * 3 / 2, font.width(displayInfo.type().getDisplayName()))));
        LegacyRenderUtil.renderPointerPanel(GuiGraphicsExtractor, 0, 0, width(), height());
        if (displayInfo != null) {
            int i = displayInfo.type() == AdvancementType.CHALLENGE ? 0xFF88FF : 0xFFFF00;

            if (l < 1500L)
                GuiGraphicsExtractor.text(font, displayInfo.type().getDisplayName(), (width() - font.width(displayInfo.type().getDisplayName())) / 2, height() - 18, i | Mth.floor(Mth.clamp((float) (1500L - l) / 300.0f, 0.0f, 1.0f) * 255.0f) << 24 | 0x4000000);
            else
                GuiGraphicsExtractor.text(font, holdToView, (width() - font.width(holdToView)) / 2, height() - 18, 0xFFFFFFFF | Mth.floor(Mth.clamp((float) (l - 1500L) / 300.0f, 0.0f, 1.0f) * 252.0f) << 24 | 0x4000000);
            GuiGraphicsExtractor.pose().pushMatrix();
            GuiGraphicsExtractor.pose().translate((width() - font.width(displayInfo.title()) * 1.5f) / 2, 10);
            GuiGraphicsExtractor.pose().scale(1.5f, 1.5f);
            GuiGraphicsExtractor.text(font, displayInfo.title(), 0, 0, -1);
            GuiGraphicsExtractor.pose().popMatrix();
            LegacyRenderUtil.renderLocalPlayerAdvancementFace(GuiGraphicsExtractor, 7, (height() - 32) / 2, 32);
            FactoryGuiGraphics.of(GuiGraphicsExtractor).blitSprite(LegacySprites.SMALL_PANEL, width() - 38, (height() - 28) / 2, 28, 28);
            GuiGraphicsExtractor.item(displayInfo.icon().create(), width() - 32, (height() - 16) / 2);
        }
    }

    @Override
    public Identifier getAdvancementId() {
        return advancement.id();
    }

    @Override
    public int width() {
        return width;
    }

    @Override
    public int height() {
        return 46;
    }

    @Override
    public int occcupiedSlotCount() {
        return 5;
    }
}
