package wily.legacy.client.ui;

import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ModelBook;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;

public final class UIBook {
    private static final ResourceLocation TEXTURE = new ResourceLocation("textures/entity/enchanting_table_book.png");
    private static final ModelBook MODEL = new ModelBook();
    private final Random random = new Random();
    private boolean started;
    private float open;
    private float oOpen;
    private float flip;
    private float oFlip;
    private float flipT;
    private float flipA;

    public void tick() {
        if (!started) {
            started = true;
            do {
                flipT += random.nextInt(4) - random.nextInt(4);
            } while (flip <= flipT + 1.0f && flip >= flipT - 1.0f);
        }
        oFlip = flip;
        oOpen = open;
        open = MathHelper.clamp(open + 0.2f, 0.0f, 1.0f);
        float step = MathHelper.clamp((flipT - flip) * 0.4f, -0.2f, 0.2f);
        flipA += (step - flipA) * 0.9f;
        flip += flipA;
    }

    public void render(float x, float y, float width, float height, float scale, float partialTicks) {
        float open = oOpen + (this.open - oOpen) * partialTicks;
        float flip = oFlip + (this.flip - oFlip) * partialTicks;
        float left = MathHelper.clamp((flip + 0.25f - MathHelper.floor(flip + 0.25f)) * 1.6f - 0.3f, 0.0f, 1.0f);
        float right = MathHelper.clamp((flip + 0.75f - MathHelper.floor(flip + 0.75f)) * 1.6f - 0.3f, 0.0f, 1.0f);
        GlStateManager.pushMatrix();
        GlStateManager.loadIdentity();
        GlStateManager.scale(1.0f, -1.0f, 1.0f);
        RenderHelper.enableStandardItemLighting();
        GlStateManager.popMatrix();
        GlStateManager.pushMatrix();
        GlStateManager.translate(x + width / 2.0f, y + height / 2.0f, 100.0f);
        GlStateManager.scale(scale, -scale, scale);
        GlStateManager.rotate(180.0f, 0.0f, 0.0f, 1.0f);
        GlStateManager.rotate(20.0f, 1.0f, 0.0f, 0.0f);
        GlStateManager.translate((1.0f - open) * 0.2f, (1.0f - open) * 0.1f, (1.0f - open) * 0.25f);
        GlStateManager.rotate(-(1.0f - open) * 90.0f - 90.0f, 0.0f, 1.0f, 0.0f);
        GlStateManager.rotate(180.0f, 1.0f, 0.0f, 0.0f);
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        GlStateManager.enableRescaleNormal();
        GlStateManager.disableCull();
        GlStateManager.enableDepth();
        GlStateManager.depthMask(true);
        Minecraft.getMinecraft().getTextureManager().bindTexture(TEXTURE);
        MODEL.render(null, 0.0f, left, right, open, 0.0f, 0.0625f);
        GlStateManager.disableRescaleNormal();
        GlStateManager.enableCull();
        GlStateManager.disableDepth();
        GlStateManager.popMatrix();
        RenderHelper.disableStandardItemLighting();
    }
}
