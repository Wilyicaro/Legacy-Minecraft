package wily.legacy.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import org.lwjgl.opengl.GL11;

public final class AnimatedCharacterRenderer {
    public static long time;
    public static long remainingTime;

    private AnimatedCharacterRenderer() {
    }

    public static void render(float partialTicks) {
        if (!LegacyOptions.animatedCharacter) return;
        Minecraft minecraft = Minecraft.getMinecraft();
        Entity camera = minecraft.getRenderViewEntity();
        if (!(camera instanceof EntityLivingBase)) return;
        EntityLivingBase character = (EntityLivingBase) camera;
        boolean hasRemainingTime = character.isSprinting() || character.isSneaking() || character.isElytraFlying() || !(character instanceof EntityPlayer);
        if ((hasRemainingTime || character instanceof EntityPlayer && ((EntityPlayer) character).capabilities.isFlying) && !character.isPlayerSleeping()) updateTime(450);
        if (Minecraft.getSystemTime() - time > remainingTime) return;
        RenderManager renderManager = minecraft.getRenderManager();
        Render<Entity> render = renderManager.getEntityRenderObject(character);
        if (render == null) return;
        float scale = LegacyOptions.getHUDScale();
        float hudDistance = Math.max(0.0f, LegacyOptions.hudDistance - 0.5f) * 2.0f;
        float hudDiff = 1.0f - hudDistance;
        boolean elytra = character.isElytraFlying();
        float f = LegacyOptions.smoothAnimatedCharacter ? partialTicks : 0.0f;
        float x = 32.0f * hudDistance + 10.0f * scale;
        float y = elytra ? 44.0f - hudDiff * 34.0f - (character.prevRotationPitch + (character.rotationPitch - character.prevRotationPitch) * f) / 180.0f * 40.0f * scale : 18.0f - hudDiff * 8.0f + 36.0f * scale;
        float bodyYaw = character.prevRenderYawOffset + (character.renderYawOffset - character.prevRenderYawOffset) * f;
        float size = Math.round(12.0f * scale);
        float pitch = character.rotationPitch;
        float prevPitch = character.prevRotationPitch;
        float playerViewY = renderManager.playerViewY;
        if (!elytra) character.rotationPitch = character.prevRotationPitch = -2.5f;
        GlStateManager.enableColorMaterial();
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 50.0f);
        GlStateManager.scale(-size, size, size);
        GlStateManager.rotate(180.0f, 0.0f, 0.0f, 1.0f);
        GlStateManager.rotate(135.0f, 0.0f, 1.0f, 0.0f);
        RenderHelper.enableStandardItemLighting();
        GlStateManager.rotate(-135.0f, 0.0f, 1.0f, 0.0f);
        GlStateManager.rotate(-5.0f, 1.0f, 0.0f, 0.0f);
        GlStateManager.rotate(15.0f + bodyYaw, 0.0f, 1.0f, 0.0f);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240.0f, 240.0f);
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        renderManager.setPlayerViewY(180.0f);
        render.setRenderOutlines(false);
        render.doRender(character, 0.0D, 0.0D, 0.0D, 0.0f, 1.0f);
        renderManager.setPlayerViewY(playerViewY);
        GlStateManager.popMatrix();
        character.rotationPitch = pitch;
        character.prevRotationPitch = prevPitch;
        RenderHelper.disableStandardItemLighting();
        GlStateManager.disableRescaleNormal();
        GlStateManager.setActiveTexture(OpenGlHelper.lightmapTexUnit);
        GlStateManager.disableTexture2D();
        GlStateManager.setActiveTexture(OpenGlHelper.defaultTexUnit);
        GlStateManager.clear(GL11.GL_DEPTH_BUFFER_BIT);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
    }

    public static void updateTime(long remainingTime) {
        time = Minecraft.getSystemTime();
        AnimatedCharacterRenderer.remainingTime = remainingTime;
    }

    public static boolean hasArmor(EntityPlayer player) {
        for (ItemStack stack : player.inventory.armorInventory) {
            if (!stack.isEmpty()) return true;
        }
        return false;
    }

    public static boolean isSameItem(ItemStack first, ItemStack second) {
        if (first.isEmpty() || second.isEmpty()) return first.isEmpty() && second.isEmpty();
        return ItemStack.areItemsEqual(first, second) && ItemStack.areItemStackTagsEqual(first, second);
    }
}
