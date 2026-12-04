package wily.legacy.mixin.client;

import java.util.List;
import wily.legacy.client.control.ControlTooltips;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiGameOver;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.text.ITextComponent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wily.legacy.client.LegacyRenderUtil;
import wily.legacy.client.screen.ExitConfirmationScreen;

@Mixin(GuiGameOver.class)
public abstract class GuiGameOverMixin extends GuiScreen implements ControlTooltips.Provider {
    @Shadow
    private int enableButtonsTimer;
    @Shadow
    @Final
    private ITextComponent causeOfDeath;
    @Unique
    private final long legacy$screenInit = Minecraft.getSystemTime();

    @Shadow
    public abstract ITextComponent getClickedComponentAt(int mouseX);

    @Inject(method = "initGui", at = @At("HEAD"), cancellable = true)
    private void legacy$init(CallbackInfo ci) {
        ci.cancel();
        buttonList.clear();
        enableButtonsTimer = 0;
        buttonList.add(new GuiButton(0, width / 2 - 100, height / 2 + 20, I18n.format(mc.world.getWorldInfo().isHardcoreModeEnabled() ? "deathScreen.spectate" : "deathScreen.respawn")));
        buttonList.add(new GuiButton(1, width / 2 - 100, height / 2 + 45, I18n.format("legacy.menu.exit_game")));
        for (GuiButton button : buttonList) button.enabled = false;
    }

    @Inject(method = "actionPerformed", at = @At("HEAD"), cancellable = true)
    private void legacy$exit(GuiButton button, CallbackInfo ci) {
        if (button.id != 1) return;
        ci.cancel();
        if (mc.world.getWorldInfo().isHardcoreModeEnabled()) ExitConfirmationScreen.exit(mc, false);
        else mc.displayGuiScreen(new ExitConfirmationScreen(this));
    }

    @Inject(method = "drawScreen", at = @At("HEAD"), cancellable = true)
    private void legacy$render(int mouseX, int mouseY, float partialTicks, CallbackInfo ci) {
        ci.cancel();
        float alpha = Math.min((Minecraft.getSystemTime() - legacy$screenInit) / 1200.0f, 1.0f);
        drawRect(0, 0, width, height, 0x38080C | MathHelper.ceil(alpha * 160.0f) << 24);
        String title = I18n.format(mc.world.getWorldInfo().isHardcoreModeEnabled() ? "deathScreen.title.hardcore" : "deathScreen.title");
        GlStateManager.pushMatrix();
        GlStateManager.translate(width / 2 - fontRenderer.getStringWidth(title), height / 4 + 20, 0.0f);
        GlStateManager.scale(2.0f, 2.0f, 1.0f);
        LegacyRenderUtil.drawOutlinedString(fontRenderer, title, 0.5f);
        GlStateManager.popMatrix();
        if (causeOfDeath != null) {
            int y = height / 2 - 24;
            drawCenteredString(fontRenderer, causeOfDeath.getFormattedText(), width / 2, y, 0xFFFFFF);
            if (mouseY > y && mouseY < y + fontRenderer.FONT_HEIGHT) {
                ITextComponent component = getClickedComponentAt(mouseX);
                if (component != null && component.getStyle().getHoverEvent() != null) handleComponentHover(component, mouseX, mouseY);
            }
        }
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    @Override
    public void addControlTooltips(List<ControlTooltips.Entry> tooltips) {
        ControlTooltips.addSelect(tooltips, buttonList);
    }
}
