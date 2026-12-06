package wily.legacy.client;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.inventory.Slot;
import net.minecraft.init.SoundEvents;
import net.minecraft.client.audio.PositionedSoundRecord;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.*;
import net.minecraft.client.gui.advancements.GuiScreenAdvancements;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.gui.inventory.GuiContainerCreative;
import net.minecraft.client.gui.inventory.GuiCrafting;
import net.minecraft.client.gui.inventory.GuiInventory;
import net.minecraft.client.gui.GuiRepair;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.ChatType;
import net.minecraftforge.client.event.*;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.GuiModList;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Keyboard;
import wily.legacy.client.control.ControlTooltips;
import wily.legacy.client.control.InGameTooltips;
import net.minecraft.client.resources.I18n;
import wily.legacy.mixin.client.GuiDisconnectedAccessor;
import wily.legacy.client.screen.LegacyAdvancementsScreen;
import wily.legacy.client.screen.LegacyConfirmationScreen;
import wily.legacy.client.screen.LegacyCraftingScreen;
import wily.legacy.client.screen.LegacyCreativeScreen;
import wily.legacy.client.screen.LegacyIntroScreen;
import wily.legacy.client.screen.LegacyLanguageScreen;
import wily.legacy.client.screen.LegacyMerchantScreen;
import wily.legacy.client.screen.LegacyOptionsScreen;
import wily.legacy.client.screen.LegacyPauseScreen;
import wily.legacy.client.screen.ModsScreen;
import wily.legacy.client.screen.PlayGameScreen;
import wily.legacy.client.screen.PlayersScreen;
import wily.legacy.client.screen.SaveInfoScreen;
import wily.legacy.client.control.ControllerManager;

public class LegacyClientEvents {
    public static float hudAlpha = 1.0f;
    private double elytraMotionX;
    private double elytraMotionZ;
    private int lastSelectedSlot = -1;
    private long lastSelectionChange;
    private long lastScreenClose;
    private boolean introShown;
    private static final Set<RenderGameOverlayEvent.ElementType> RAISED = EnumSet.of(RenderGameOverlayEvent.ElementType.HOTBAR, RenderGameOverlayEvent.ElementType.HEALTH, RenderGameOverlayEvent.ElementType.ARMOR, RenderGameOverlayEvent.ElementType.FOOD, RenderGameOverlayEvent.ElementType.AIR, RenderGameOverlayEvent.ElementType.HEALTHMOUNT, RenderGameOverlayEvent.ElementType.EXPERIENCE, RenderGameOverlayEvent.ElementType.JUMPBAR);

    @SubscribeEvent
    public void onRenderOverlay(RenderGameOverlayEvent.Pre event) {
        if ((event.getType() == RenderGameOverlayEvent.ElementType.ALL && (!LegacyOptions.displayHUD || !canDisplayHUD())) || event.getType() == RenderGameOverlayEvent.ElementType.VIGNETTE) event.setCanceled(true);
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
    public void onRenderCrosshairPre(RenderGameOverlayEvent.Pre event) {
        if (event.getType() != RenderGameOverlayEvent.ElementType.CROSSHAIRS) return;
        float centerX = event.getResolution().getScaledWidth() / 2 + 0.5f;
        float centerY = event.getResolution().getScaledHeight() / 2 + 0.5f;
        float scale = LegacyOptions.getHUDScale();
        GlStateManager.pushMatrix();
        GlStateManager.translate(centerX, centerY, 0.0f);
        GlStateManager.scale(scale, scale, 1.0f);
        GlStateManager.translate(-centerX, -centerY, 0.0f);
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
        if (RAISED.contains(event.getType()) || event.getType() == RenderGameOverlayEvent.ElementType.CROSSHAIRS) GlStateManager.popMatrix();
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
        } else if (event.getGui() instanceof GuiIngameMenu) {
            LegacySaveCache.retakeWorldIcon();
            event.setGui(new LegacyPauseScreen());
        }
        else if (event.getGui() instanceof GuiContainerCreative) event.setGui(new LegacyCreativeScreen());
        else if (event.getGui() instanceof GuiCrafting && !LegacyOptions.classicCrafting) event.setGui(new LegacyCraftingScreen(((GuiCrafting) event.getGui()).inventorySlots));
        else if (event.getGui() instanceof GuiMerchant && !(event.getGui() instanceof LegacyMerchantScreen) && !LegacyOptions.classicTrading) event.setGui(new LegacyMerchantScreen(((GuiMerchant) event.getGui()).getMerchant()));
        else if (event.getGui() instanceof GuiScreenAdvancements && LegacyOptions.legacyAdvancements && minecraft.player != null) event.setGui(new LegacyAdvancementsScreen(minecraft.currentScreen instanceof LegacyPauseScreen ? minecraft.currentScreen : null));
        else if (event.getGui() instanceof GuiLanguage) event.setGui(new LegacyLanguageScreen(minecraft.currentScreen));
        else if (event.getGui() instanceof GuiModList) event.setGui(new ModsScreen(minecraft.currentScreen));
        else if (event.getGui() instanceof GuiWorldSelection) event.setGui(new PlayGameScreen(minecraft.currentScreen instanceof GuiMainMenu ? minecraft.currentScreen : new GuiMainMenu()));
        else if (event.getGui() instanceof GuiDisconnected) {
            GuiDisconnectedAccessor disconnected = (GuiDisconnectedAccessor) event.getGui();
            GuiScreen parent = disconnected.legacy$getParent();
            if (parent instanceof GuiMultiplayer) parent = new PlayGameScreen(new GuiMainMenu(), 2);
            event.setGui(LegacyConfirmationScreen.info(parent, I18n.format(disconnected.legacy$getReason()), disconnected.legacy$getMessage().getFormattedText()));
        }
        else if (event.getGui() == null && minecraft.world != null && minecraft.currentScreen != null && !(minecraft.currentScreen instanceof GuiChat)) {
            lastScreenClose = Minecraft.getSystemTime();
            if ((minecraft.currentScreen instanceof GuiContainer || minecraft.currentScreen instanceof LegacyCreativeScreen || minecraft.currentScreen instanceof LegacyCraftingScreen) && minecraft.player != null && AnimatedCharacterRenderer.hasArmor(minecraft.player)) AnimatedCharacterRenderer.updateTime(1500);
        }
    }

	@SubscribeEvent
	public void preRenderTooltip(RenderTooltipEvent.Pre event) {
		if (!LegacyOptions.legacyTooltips) return;
		event.setCanceled(true);

		int mouseX = event.getX();
		int mouseY = event.getY();
		int screenWidth = event.getScreenWidth();
		int screenHeight = event.getScreenHeight();
		int maxTextWidth = event.getMaxWidth();
		FontRenderer font = event.getFontRenderer();
		List<String> textLines = event.getLines();
		ItemStack stack = event.getStack();

		GlStateManager.disableRescaleNormal();
		RenderHelper.disableStandardItemLighting();
		GlStateManager.disableLighting();
		GlStateManager.disableDepth();
		int tooltipTextWidth = 0;

		for (String textLine : textLines)
		{
			int textLineWidth = font.getStringWidth(textLine);

			if (textLineWidth > tooltipTextWidth)
			{
				tooltipTextWidth = textLineWidth;
			}
		}

		boolean needsWrap = false;

		int titleLinesCount = 1;
		int tooltipX = mouseX + 12;
		if (tooltipX + tooltipTextWidth + 4 > screenWidth)
		{
			tooltipX = mouseX - 16 - tooltipTextWidth;
			if (tooltipX < 4) // if the tooltip doesn't fit on the screen
			{
				if (mouseX > screenWidth / 2)
				{
					tooltipTextWidth = mouseX - 12 - 8;
				}
				else
				{
					tooltipTextWidth = screenWidth - 16 - mouseX;
				}
				needsWrap = true;
			}
		}

		if (maxTextWidth > 0 && tooltipTextWidth > maxTextWidth)
		{
			tooltipTextWidth = maxTextWidth;
			needsWrap = true;
		}

		if (needsWrap)
		{
			int wrappedTooltipWidth = 0;
			List<String> wrappedTextLines = new ArrayList<String>();
			for (int i = 0; i < textLines.size(); i++)
			{
				String textLine = textLines.get(i);
				List<String> wrappedLine = font.listFormattedStringToWidth(textLine, tooltipTextWidth);
				if (i == 0)
				{
					titleLinesCount = wrappedLine.size();
				}

				for (String line : wrappedLine)
				{
					int lineWidth = font.getStringWidth(line);
					if (lineWidth > wrappedTooltipWidth)
					{
						wrappedTooltipWidth = lineWidth;
					}
					wrappedTextLines.add(line);
				}
			}
			tooltipTextWidth = wrappedTooltipWidth;
			textLines = wrappedTextLines;

			if (mouseX > screenWidth / 2)
			{
				tooltipX = mouseX - 16 - tooltipTextWidth;
			}
			else
			{
				tooltipX = mouseX + 12;
			}
		}

		int tooltipY = mouseY - 12;
		int tooltipHeight = 8;

		if (textLines.size() > 1)
		{
			tooltipHeight += (textLines.size() - 1) * 12;
		}

		if (tooltipY < 4)
		{
			tooltipY = 4;
		}
		else if (tooltipY + tooltipHeight + 4 > screenHeight)
		{
			tooltipY = screenHeight - tooltipHeight - 4;
		}

		float scale = LegacyRenderUtil.getTextScale();
		int scaledWidth = Math.round(tooltipTextWidth * scale);
		int scaledHeight = Math.round(tooltipHeight * scale);
		switch (LegacyOptions.getUIMode()) {
			case FHD:
				LegacyRenderUtil.renderPointerPanel(tooltipX - 3, tooltipY - 4, scaledWidth + 7, scaledHeight + 9);
				break;
			case SD:
				LegacyRenderUtil.renderPointerPanel(tooltipX - 3, tooltipY - 4, scaledWidth + 7, scaledHeight + 6);
				break;
			default:
				LegacyRenderUtil.renderPointerPanel(tooltipX - 5, tooltipY - 7, scaledWidth + 11, scaledHeight + 13);
		}

		MinecraftForge.EVENT_BUS.post(new RenderTooltipEvent.PostBackground(stack, textLines, tooltipX, tooltipY, font, tooltipTextWidth, tooltipHeight));

		GlStateManager.pushMatrix();
		GlStateManager.translate(tooltipX, tooltipY, 0);
		GlStateManager.scale(scale, scale, 1.0f);

		int tooltipTop = tooltipY;

		for (String line : textLines) {
			font.drawString(line, 0, 0, -1);

			GlStateManager.translate(0, 12, 0);
		}
		GlStateManager.popMatrix();

		MinecraftForge.EVENT_BUS.post(new RenderTooltipEvent.PostText(stack, textLines, tooltipX, tooltipTop, font, tooltipTextWidth, tooltipHeight));

		GlStateManager.enableLighting();
		GlStateManager.enableDepth();
		RenderHelper.enableStandardItemLighting();
		GlStateManager.enableRescaleNormal();
	}

    @SubscribeEvent
    public void onKeyInput(InputEvent.KeyInputEvent event) {
        handleLegacyKeys(Minecraft.getMinecraft());
    }

    @SubscribeEvent
    public void onRenderTick(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.START) return;
        ControllerManager.getInstance().update();
        GuiScreen screen = Minecraft.getMinecraft().currentScreen;
        if (screen instanceof LegacyOptionsScreen) ((LegacyOptionsScreen) screen).refreshIfResized();
    }

    public static void handleLegacyKeys(Minecraft minecraft) {
        while (Legacy4JClient.keyCycleHeldLeft.isPressed()) {
            if (minecraft.player != null && minecraft.currentScreen == null && !minecraft.player.isSpectator()) minecraft.player.inventory.changeCurrentItem(1);
        }
        while (Legacy4JClient.keyCycleHeldRight.isPressed()) {
            if (minecraft.player != null && minecraft.currentScreen == null && !minecraft.player.isSpectator()) minecraft.player.inventory.changeCurrentItem(-1);
        }
        while (Legacy4JClient.keyCrafting.isPressed()) {
            if (minecraft.player == null || minecraft.currentScreen != null || minecraft.player.isSpectator()) continue;
            RayTraceResult hit = minecraft.objectMouseOver;
            if (minecraft.playerController.isInCreativeMode()) {
                minecraft.displayGuiScreen(new GuiContainerCreative(minecraft.player));
            } else if (hit != null && hit.typeOfHit == RayTraceResult.Type.BLOCK && minecraft.world.getBlockState(hit.getBlockPos()).getBlock() == Blocks.CRAFTING_TABLE) {
                if (minecraft.playerController.processRightClickBlock(minecraft.player, minecraft.world, hit.getBlockPos(), hit.sideHit, hit.hitVec, EnumHand.MAIN_HAND) == EnumActionResult.SUCCESS) minecraft.player.swingArm(EnumHand.MAIN_HAND);
            } else if (LegacyOptions.classicCrafting) {
                minecraft.getTutorial().openInventory();
                minecraft.displayGuiScreen(new GuiInventory(minecraft.player));
            } else {
                minecraft.displayGuiScreen(LegacyCraftingScreen.playerCrafting(minecraft.player));
            }
        }
        while (Legacy4JClient.keyHostOptions.isPressed()) {
            if (minecraft.player != null && minecraft.currentScreen == null) minecraft.displayGuiScreen(new PlayersScreen());
        }
    }

    @SubscribeEvent
    public void onGuiKeyInput(GuiScreenEvent.KeyboardInputEvent.Pre event) {
        if (ControllerManager.getInstance().getKeyboard().handleKeyboard(event.getGui())) {
            event.setCanceled(true);
            return;
        }
        if (event.getGui() instanceof GuiRepair || !Keyboard.getEventKeyState()) return;
        int key = Keyboard.getEventKey();
        if (key == Keyboard.KEY_W) showWhatsThis(event.getGui());
        if (!(event.getGui() instanceof GuiContainer) || key == 0 || key != Legacy4JClient.keyCrafting.getKeyCode()) return;
        Minecraft.getMinecraft().player.closeScreen();
        event.setCanceled(true);
    }

    @SubscribeEvent
    public void onTextureStitch(TextureStitchEvent.Pre event) {
        LegacyLeaves.registerSprites(event.getMap());
    }

    @SubscribeEvent
    public void onModelBake(ModelBakeEvent event) {
        LegacyLeaves.bakeModels();
    }

    @SubscribeEvent
    public void onRenderGameTooltips(RenderGameOverlayEvent.Post event) {
        if (event.getType() != RenderGameOverlayEvent.ElementType.ALL || Minecraft.getMinecraft().currentScreen != null) return;
        LegacyAutosave.renderCountdown(event.getResolution().getScaledWidth());
        LegacyAutosave.renderIndicator(event.getResolution().getScaledWidth());
        LegacyTips.render(event.getResolution().getScaledWidth());
        if (!LegacyOptions.inGameTooltips) return;
        List<ControlTooltips.Entry> tooltips = new ArrayList<>();
        InGameTooltips.addControlTooltips(tooltips);
        ControlTooltips.render(tooltips, event.getResolution().getScaledHeight());
    }

    public static void showWhatsThis(GuiScreen gui) {
        if (LegacyTips.show(LegacyTips.getTip(getHoveredItem(gui)))) Minecraft.getMinecraft().getSoundHandler().playSound(PositionedSoundRecord.getMasterRecord(SoundEvents.UI_BUTTON_CLICK, 1.0f));
    }

    private static ItemStack getHoveredItem(GuiScreen gui) {
        if (gui instanceof LegacyTips.HoveredItem) return ((LegacyTips.HoveredItem) gui).getHoveredItem().copy();
        Slot slot = gui instanceof GuiContainer ? ((GuiContainer) gui).getSlotUnderMouse() : null;
        return slot != null && slot.getHasStack() ? slot.getStack().copy() : ItemStack.EMPTY;
    }

    @SubscribeEvent
    public void onDrawScreen(GuiScreenEvent.DrawScreenEvent.Post event) {
        LegacySounds.updateHover(event.getGui());
        float slide = LegacyTips.getSlideOffset(event.getGui());
        GlStateManager.pushMatrix();
        GlStateManager.translate(-slide, 0.0f, 0.0f);
        if (event.getGui() instanceof ControlTooltips.Provider) {
            List<ControlTooltips.Entry> tooltips = new ArrayList<>();
            ((ControlTooltips.Provider) event.getGui()).addControlTooltips(tooltips);
            ControlTooltips.render(tooltips, event.getGui().height);
        }
        if (Minecraft.getMinecraft().world != null) LegacyAutosave.renderIndicator(event.getGui().width);
        LegacyTips.render(event.getGui().width);
        GlStateManager.popMatrix();
        float[] pointer = ControllerManager.getInstance().getPointer(event.getGui());
        if (pointer != null) LegacyRenderUtil.renderControllerPointer(pointer[0], pointer[1]);
        GlStateManager.pushMatrix();
        GlStateManager.translate(-slide, 0.0f, 0.0f);
        ControllerManager.getInstance().getKeyboard().render(event.getGui());
        GlStateManager.popMatrix();
    }

    @SubscribeEvent
    public void onGuiMouseInput(GuiScreenEvent.MouseInputEvent.Pre event) {
        if (ControllerManager.getInstance().getKeyboard().handleMouse(event.getGui())) event.setCanceled(true);
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        EntityPlayerSP player = Minecraft.getMinecraft().player;
        if (event.phase == TickEvent.Phase.END) LegacyTips.tick();
        if (event.phase == TickEvent.Phase.END && Minecraft.getMinecraft().currentScreen != null) LegacyShieldControls.tick(Minecraft.getMinecraft());
        if (event.phase != TickEvent.Phase.START || player == null) return;
        elytraMotionX = player.motionX;
        elytraMotionZ = player.motionZ;
    }

    @SubscribeEvent
    public void onCameraSetup(EntityViewRenderEvent.CameraSetup event) {
        EntityPlayerSP player = Minecraft.getMinecraft().player;
        if (!LegacyOptions.flyingViewRolling || player == null || event.getEntity() != player || !player.isElytraFlying()) return;
        float partialTicks = (float) event.getRenderPartialTicks();
        Vec3d look = player.getLook(partialTicks);
        double motionX = elytraMotionX + (player.motionX - elytraMotionX) * partialTicks;
        double motionZ = elytraMotionZ + (player.motionZ - elytraMotionZ) * partialTicks;
        double motion = motionX * motionX + motionZ * motionZ;
        double view = look.x * look.x + look.z * look.z;
        if (motion <= 0.0 || view <= 0.0) return;
        double dot = (motionX * look.x + motionZ * look.z) / Math.sqrt(motion * view);
        double angle = Math.acos(MathHelper.clamp(dot, -1.0, 1.0));
        double direction = -Math.signum(motionX * look.z - motionZ * look.x);
        event.setRoll(event.getRoll() - (float) Math.toDegrees(direction * Math.min(Math.PI / 8, angle / 2.5)));
        if (motion > 0.01 && view > 0.01 && dot > 0.0) event.setYaw(event.getYaw() - (float) Math.toDegrees(direction * angle * Math.min(dot, 1.0) * 0.25));
    }

    @SubscribeEvent
    public void onBlockColors(ColorHandlerEvent.Block event) {
        event.getBlockColors().registerBlockColorHandler((state, world, pos, tintIndex) -> -1, Blocks.REEDS);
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
