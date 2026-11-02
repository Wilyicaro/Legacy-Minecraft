package wily.legacy.mixin.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wily.legacy.client.LegacyOptions;

@Mixin(ItemRenderer.class)
public abstract class ItemRendererMixin {
    @Inject(method = "renderMapFirstPerson(Lnet/minecraft/item/ItemStack;)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/MapItemRenderer;renderMap(Lnet/minecraft/world/storage/MapData;Z)V", shift = At.Shift.AFTER))
    private void legacy$renderMapCoords(ItemStack stack, CallbackInfo ci) {
        if (!LegacyOptions.mapsWithCoords) return;
        Minecraft minecraft = Minecraft.getMinecraft();
        EntityPlayerSP player = minecraft.player;
        GlStateManager.pushMatrix();
        GlStateManager.translate(-0.2f, 0.4f, -0.1f);
        GlStateManager.scale(1.0f, 0.95f, 1.0f);
        minecraft.fontRenderer.drawString(I18n.format("legacy.map.coords", (int) player.posX, (int) (player.posY + player.getEyeHeight()), (int) player.posZ), 0, 0, 0xFF000000);
        GlStateManager.popMatrix();
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
    }
}
