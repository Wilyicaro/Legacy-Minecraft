package wily.legacy.client;

import java.util.EnumSet;
import java.util.Set;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.text.ChatType;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

public class LegacyClientEvents {
    private static final Set<RenderGameOverlayEvent.ElementType> RAISED = EnumSet.of(RenderGameOverlayEvent.ElementType.HOTBAR, RenderGameOverlayEvent.ElementType.HEALTH, RenderGameOverlayEvent.ElementType.ARMOR, RenderGameOverlayEvent.ElementType.FOOD, RenderGameOverlayEvent.ElementType.AIR, RenderGameOverlayEvent.ElementType.HEALTHMOUNT, RenderGameOverlayEvent.ElementType.EXPERIENCE, RenderGameOverlayEvent.ElementType.JUMPBAR);

    @SubscribeEvent
    public void onRenderOverlay(RenderGameOverlayEvent.Pre event) {
        if (event.getType() == RenderGameOverlayEvent.ElementType.ALL && !LegacyOptions.displayHUD) event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onRenderElementPre(RenderGameOverlayEvent.Pre event) {
        if (!RAISED.contains(event.getType())) return;
        float width = event.getResolution().getScaledWidth();
        float height = event.getResolution().getScaledHeight();
        float scale = LegacyOptions.getHUDScale();
        GlStateManager.pushMatrix();
        GlStateManager.translate(width / 2.0f, height + LegacyOptions.getHUDDistance(), 0.0f);
        GlStateManager.scale(scale, scale, 1.0f);
        GlStateManager.translate(-width / 2.0f, -height, 0.0f);
    }

    @SubscribeEvent
    public void onRenderElementPost(RenderGameOverlayEvent.Post event) {
        if (RAISED.contains(event.getType())) GlStateManager.popMatrix();
    }

    @SubscribeEvent
    public void onRenderChat(RenderGameOverlayEvent.Chat event) {
        event.setPosY(event.getPosY() + Math.round(LegacyOptions.getHUDOffset()));
    }

    @SubscribeEvent
    public void onRenderHand(RenderHandEvent event) {
        if (!LegacyOptions.displayHand) event.setCanceled(true);
    }

    @SubscribeEvent
    public void onChatReceived(ClientChatReceivedEvent event) {
        if (event.getType() == ChatType.SYSTEM && !LegacyOptions.displayGameMessages) event.setCanceled(true);
    }
}
