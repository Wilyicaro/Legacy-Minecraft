package wily.legacy.mixin.client;

import java.util.List;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiUtilRenderComponents;
import net.minecraft.client.gui.inventory.GuiEditSign;
import net.minecraft.client.model.ModelSign;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.init.Blocks;
import net.minecraft.tileentity.TileEntitySign;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.ITextComponent;
import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wily.legacy.client.LegacyOptions;
import wily.legacy.client.control.ControlTooltips;
import wily.legacy.client.control.ControllerBinding;
import wily.legacy.client.control.ControllerManager;

@Mixin(GuiEditSign.class)
public abstract class GuiEditSignMixin extends GuiScreen implements ControlTooltips.Provider {
    @Unique
    private static final ResourceLocation SIGN_TEXTURE = new ResourceLocation("textures/entity/sign.png");
    @Unique
    private static final ModelSign SIGN_MODEL = new ModelSign();
    @Shadow
    @Final
    private TileEntitySign tileSign;
    @Shadow
    private int updateCounter;
    @Shadow
    private int editLine;
    @Shadow
    private GuiButton doneBtn;

    @Inject(method = "initGui", at = @At("TAIL"))
    private void legacy$initGui(CallbackInfo ci) {
        doneBtn.y = height / 2 + (LegacyOptions.getUIMode().isSD() ? 20 : 80);
    }

    @Inject(method = "keyTyped", at = @At("HEAD"), cancellable = true)
    private void legacy$keyTyped(char typedChar, int keyCode, CallbackInfo ci) {
        if (keyCode == Keyboard.KEY_UP) {
            ci.cancel();
            if (editLine > 0) editLine--;
        } else if (keyCode == Keyboard.KEY_DOWN || keyCode == Keyboard.KEY_RETURN || keyCode == Keyboard.KEY_NUMPADENTER) {
            ci.cancel();
            if (editLine < 3) editLine++;
        }
    }

    @Inject(method = "drawScreen", at = @At("HEAD"), cancellable = true)
    private void legacy$drawScreen(int mouseX, int mouseY, float partialTicks, CallbackInfo ci) {
        ci.cancel();
        boolean sd = LegacyOptions.getUIMode().isSD();
        String title = I18n.format("sign.edit");
        float titleScale = sd ? 1.0f : 1.5f;
        GlStateManager.pushMatrix();
        GlStateManager.translate((width - fontRenderer.getStringWidth(title) * titleScale) / 2, height / 2 - (sd ? 100 : 96), 0.0f);
        GlStateManager.scale(titleScale, titleScale, 1.0f);
        fontRenderer.drawStringWithShadow(title, 0, 0, 0xFFFFFF);
        GlStateManager.popMatrix();
        float scale = sd ? 64.5f : 96.77f;
        int boardTop = height / 2 - (sd ? 88 : 81);
        GlStateManager.pushMatrix();
        GlStateManager.translate(width / 2.0f, boardTop + scale * 0.875f, 50.0f);
        GlStateManager.scale(scale, scale, -scale);
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        GlStateManager.enableDepth();
        GlStateManager.enableRescaleNormal();
        mc.getTextureManager().bindTexture(SIGN_TEXTURE);
        SIGN_MODEL.signBoard.render(0.0625f);
        if (tileSign.getBlockType() == Blocks.STANDING_SIGN) SIGN_MODEL.signStick.render(0.0625f);
        GlStateManager.disableRescaleNormal();
        GlStateManager.popMatrix();
        GlStateManager.clear(GL11.GL_DEPTH_BUFFER_BIT);
        int spacing = sd ? 10 : 15;
        int textTop = boardTop + (sd ? 5 : 10);
        boolean cursor = updateCounter / 6 % 2 == 0;
        for (int line = 0; line < tileSign.signText.length; line++) {
            String text = legacy$line(line);
            int x = width / 2 - fontRenderer.getStringWidth(text) / 2;
            int y = textTop + line * spacing;
            fontRenderer.drawString(text, x, y, 0);
            if (line == editLine && cursor) fontRenderer.drawString("_", x + fontRenderer.getStringWidth(text), y, 0);
        }
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    @Unique
    private String legacy$line(int line) {
        ITextComponent component = tileSign.signText[line];
        if (component == null) return "";
        List<ITextComponent> parts = GuiUtilRenderComponents.splitText(component, 90, fontRenderer, false, true);
        return parts.isEmpty() ? "" : parts.get(0).getFormattedText();
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    @Override
    public void addControlTooltips(List<ControlTooltips.Entry> tooltips) {
        ControlTooltips.addSelect(tooltips, buttonList);
        tooltips.add(ControlTooltips.of(Keyboard.KEY_ESCAPE, "gui.back"));
        ControllerManager controllers = ControllerManager.getInstance();
        if (controllers.isControllerTheLastInput() && !controllers.getKeyboard().isOpen(this)) tooltips.add(ControlTooltips.of(Keyboard.KEY_O, "legacy.action.show_keyboard").pad(ControllerBinding.UP_BUTTON));
    }
}
