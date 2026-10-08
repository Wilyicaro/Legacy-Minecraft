package wily.legacy.client;

import java.util.EnumSet;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiChat;
import net.minecraft.client.gui.GuiDownloadTerrain;
import net.minecraft.client.gui.GuiIngameMenu;
import net.minecraft.client.gui.GuiLanguage;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiWorldSelection;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.gui.inventory.GuiContainerCreative;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.text.ChatType;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.fml.client.GuiModList;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import wily.legacy.client.screen.LegacyCreativeScreen;
import wily.legacy.client.screen.LegacyIntroScreen;
import wily.legacy.client.screen.LegacyLanguageScreen;
import wily.legacy.client.screen.LegacyPauseScreen;
import wily.legacy.client.screen.ModsScreen;
import wily.legacy.client.screen.PlayGameScreen;
import wily.legacy.client.screen.SaveInfoScreen;

public class LegacyClientEvents {
    public static float hudAlpha = 1.0f;
    private int lastSelectedSlot = -1;
    private long lastSelectionChange;
    private long lastScreenClose;
    private boolean introShown;
    private static final Set<RenderGameOverlayEvent.ElementType> RAISED = EnumSet.of(RenderGameOverlayEvent.ElementType.HOTBAR, RenderGameOverlayEvent.ElementType.HEALTH, RenderGameOverlayEvent.ElementType.ARMOR, RenderGameOverlayEvent.ElementType.FOOD, RenderGameOverlayEvent.ElementType.AIR, RenderGameOverlayEvent.ElementType.HEALTHMOUNT, RenderGameOverlayEvent.ElementType.EXPERIENCE, RenderGameOverlayEvent.ElementType.JUMPBAR);

    @SubscribeEvent
    public void onRenderOverlay(RenderGameOverlayEvent.Pre event) {
        if (event.getType() == RenderGameOverlayEvent.ElementType.ALL && (!LegacyOptions.displayHUD || !canDisplayHUD())) event.setCanceled(true);
        else if (event.getType() == RenderGameOverlayEvent.ElementType.HOTBAR) AnimatedCharacterRenderer.render(event.getPartialTicks());
    }

    private boolean canDisplayHUD() {
        GuiScreen screen = Minecraft.getMinecraft().currentScreen;
        return (screen == null || screen instanceof GuiChat) && Minecraft.getSystemTime() - lastScreenClose > 100;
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

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onRenderFadedPre(RenderGameOverlayEvent.Pre event) {
        if (!isFaded(event.getType())) return;
        float opacity = getHUDOpacity();
        if (opacity >= 1.0f) return;
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        hudAlpha = opacity;
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onRenderFadedPost(RenderGameOverlayEvent.Post event) {
        if (!isFaded(event.getType()) || hudAlpha >= 1.0f) return;
        hudAlpha = 1.0f;
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        if (event.getType() != RenderGameOverlayEvent.ElementType.EXPERIENCE && event.getType() != RenderGameOverlayEvent.ElementType.JUMPBAR) GlStateManager.disableBlend();
    }

    @SubscribeEvent
    public void onRenderElementPost(RenderGameOverlayEvent.Post event) {
        if (RAISED.contains(event.getType())) GlStateManager.popMatrix();
    }

    private static boolean isFaded(RenderGameOverlayEvent.ElementType type) {
        return RAISED.contains(type) || type == RenderGameOverlayEvent.ElementType.BOSSHEALTH;
    }

    private float getHUDOpacity() {
        Minecraft minecraft = Minecraft.getMinecraft();
        float opacity = LegacyOptions.hudOpacity;
        if (minecraft.player == null || opacity > 0.8f) return opacity;
        int slot = minecraft.player.inventory.currentItem;
        if (slot != lastSelectedSlot) {
            lastSelectedSlot = slot;
            lastSelectionChange = Minecraft.getSystemTime();
        }
        float time = (Minecraft.getSystemTime() - lastSelectionChange) / 1200.0f;
        return Math.min(0.8f, opacity + (1.0f - opacity) * (time >= 3.0f ? Math.max(4.0f - time, 0.0f) : 1.0f));
    }

    @SubscribeEvent
    public void onRenderChat(RenderGameOverlayEvent.Chat event) {
        event.setPosY(event.getPosY() + Math.round(LegacyOptions.getHUDOffset()));
    }

    @SubscribeEvent
    public void onGuiOpen(GuiOpenEvent event) {
        Minecraft minecraft = Minecraft.getMinecraft();
        if (!(event.getGui() instanceof GuiDownloadTerrain)) LegacyLoading.clearDimensionChange();
        if (event.getGui() instanceof GuiMainMenu && !introShown) {
            introShown = true;
            GuiScreen first = LegacyOptions.skipInitialSaveWarning ? event.getGui() : new SaveInfoScreen(event.getGui());
            if (LegacyIntro.isFinished()) LegacyIntro.release();
            else first = new LegacyIntroScreen(first);
            event.setGui(first);
        } else if (event.getGui() instanceof GuiIngameMenu) event.setGui(new LegacyPauseScreen());
        else if (event.getGui() instanceof GuiContainerCreative) event.setGui(new LegacyCreativeScreen());
        else if (event.getGui() instanceof GuiLanguage) event.setGui(new LegacyLanguageScreen(minecraft.currentScreen));
        else if (event.getGui() instanceof GuiModList) event.setGui(new ModsScreen(minecraft.currentScreen));
        else if (event.getGui() instanceof GuiWorldSelection) event.setGui(new PlayGameScreen(minecraft.currentScreen instanceof GuiMainMenu ? minecraft.currentScreen : new GuiMainMenu()));
        else if (event.getGui() == null && minecraft.world != null && minecraft.currentScreen != null && !(minecraft.currentScreen instanceof GuiChat)) {
            lastScreenClose = Minecraft.getSystemTime();
            if ((minecraft.currentScreen instanceof GuiContainer || minecraft.currentScreen instanceof LegacyCreativeScreen) && minecraft.player != null && AnimatedCharacterRenderer.hasArmor(minecraft.player)) AnimatedCharacterRenderer.updateTime(1500);
        }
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
