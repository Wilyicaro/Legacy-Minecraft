package wily.legacy.mixin.client;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.toasts.GuiToast;
import net.minecraft.client.gui.toasts.IToast;
import net.minecraft.client.gui.toasts.RecipeToast;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import wily.legacy.client.LegacyOptions;
import wily.legacy.client.LegacyRenderUtil;
import wily.legacy.client.LegacyToasts;

@Mixin(RecipeToast.class)
public abstract class RecipeToastMixin implements LegacyToasts.Sized {
    @Unique
    private static final ResourceLocation LEGACY_ICON_HOLDER = new ResourceLocation("legacy", "textures/gui/container/icon_holder.png");
    @Unique
    private static final int LEGACY_HOLDER_SIZE = 27;

    @Shadow
    @Final
    private List<ItemStack> recipesOutputs;
    @Shadow
    private long firstDrawTime;
    @Shadow
    private boolean hasNewOutputs;

    @Inject(method = "addOrUpdate", at = @At("HEAD"), cancellable = true)
    private static void legacy$addOrUpdate(CallbackInfo ci) {
        if (!LegacyOptions.showVanillaRecipeBook) ci.cancel();
    }

    @Inject(method = "draw", at = @At("HEAD"), cancellable = true)
    private void legacy$draw(GuiToast toastGui, long delta, CallbackInfoReturnable<IToast.Visibility> cir) {
        if (hasNewOutputs) {
            firstDrawTime = delta;
            hasNewOutputs = false;
        }
        if (recipesOutputs.isEmpty()) {
            cir.setReturnValue(IToast.Visibility.HIDE);
            return;
        }
        Minecraft minecraft = toastGui.getMinecraft();
        FontRenderer font = minecraft.fontRenderer;
        int width = legacy$getWidth();
        int height = legacy$getHeight();
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        LegacyRenderUtil.renderPointerPanel(0, 0, width, height);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        String title = legacy$getTitle();
        GlStateManager.pushMatrix();
        GlStateManager.translate((width - font.getStringWidth(title) * 1.5f) / 2, 10.0f, 0.0f);
        GlStateManager.scale(1.5f, 1.5f, 1.0f);
        font.drawStringWithShadow(title, 0, 0, 0xFFFFFF);
        GlStateManager.popMatrix();
        String description = I18n.format("recipe.toast.description");
        font.drawStringWithShadow(description, (width - font.getStringWidth(description)) / 2, 27, 0xFFFFFF);
        int holderX = 8;
        int holderY = (height - LEGACY_HOLDER_SIZE) / 2;
        float inset = LEGACY_HOLDER_SIZE / 20.0f;
        float scale = LEGACY_HOLDER_SIZE / 18.0f;
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        GlStateManager.pushMatrix();
        GlStateManager.translate(holderX - inset, holderY - inset, 0.0f);
        LegacyRenderUtil.blit(LEGACY_ICON_HOLDER, 0, 0, LEGACY_HOLDER_SIZE, LEGACY_HOLDER_SIZE);
        GlStateManager.popMatrix();
        LegacyRenderUtil.renderPanel(width - 36, (height - 28) / 2, 28, 28, false);
        ItemStack result = recipesOutputs.get((int) (delta * recipesOutputs.size() / 5000L % recipesOutputs.size()));
        RenderHelper.enableGUIStandardItemLighting();
        GlStateManager.pushMatrix();
        GlStateManager.translate(holderX, holderY, 0.0f);
        GlStateManager.scale(scale, scale, 1.0f);
        LegacyRenderUtil.renderSlotItem(minecraft.getRenderItem(), null, new ItemStack(Blocks.CRAFTING_TABLE), 0, 0);
        GlStateManager.popMatrix();
        minecraft.getRenderItem().renderItemAndEffectIntoGUI(null, result, width - 30, (height - 16) / 2);
        RenderHelper.disableStandardItemLighting();
        cir.setReturnValue(delta - firstDrawTime >= 5000L ? IToast.Visibility.HIDE : IToast.Visibility.SHOW);
    }

    @Unique
    private static String legacy$getTitle() {
        return I18n.format("recipe.toast.title");
    }

    @Override
    public int legacy$getWidth() {
        return 70 + 3 * Minecraft.getMinecraft().fontRenderer.getStringWidth(legacy$getTitle()) / 2;
    }

    @Override
    public int legacy$getHeight() {
        return 40;
    }
}
