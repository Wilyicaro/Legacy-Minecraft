package wily.legacy.client;

import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.event.ClickEvent;
import wily.legacy.Legacy4J;

public class ScreenshotToast {
    private static final int MAX_TOAST_TIME = 150;
    private static final int TOAST_WIDTH = 190;
    private static final int TOAST_HEIGHT = 40;
    private static final ResourceLocation DEFAULT_ICON = new ResourceLocation("textures/misc/unknown_pack.png");
    private static final SoundEvent SOUND = new SoundEvent(new ResourceLocation("legacy", "random.screenshot"));
    private static final List<ScreenshotToast> QUEUE = new ArrayList<>();
    private static float toastTime;
    private static long lastTime = -1;
    private static ResourceLocation image;

    private final String name;
    private final File file;

    private ScreenshotToast(String name, File file) {
        this.name = name;
        this.file = file;
    }

    public static void handle(ITextComponent message) {
        Minecraft minecraft = Minecraft.getMinecraft();
        if (LegacyOptions.screenshotToasts && message instanceof TextComponentTranslation && "screenshot.success".equals(((TextComponentTranslation) message).getKey())) {
            Object[] args = ((TextComponentTranslation) message).getFormatArgs();
            if (args.length > 0) {
                ITextComponent arg = args[0] instanceof ITextComponent ? (ITextComponent) args[0] : null;
                String name = arg != null ? arg.getUnformattedText() : String.valueOf(args[0]);
                ClickEvent click = arg != null ? arg.getStyle().getClickEvent() : null;
                File file = click != null && click.getAction() == ClickEvent.Action.OPEN_FILE ? new File(click.getValue()) : new File(new File(minecraft.gameDir, "screenshots"), name);
                Legacy4J.LOGGER.info("Saved screenshot as " + name);
                minecraft.getSoundHandler().playSound(PositionedSoundRecord.getMasterRecord(SOUND, 1.0f));
                QUEUE.add(new ScreenshotToast(name, file));
                return;
            }
        }
        minecraft.ingameGUI.getChatGUI().printChatMessage(message);
    }

    public static void render(ScaledResolution resolution) {
        long now = Minecraft.getSystemTime();
        float delta = lastTime < 0 ? 0.0f : (now - lastTime) / 50.0f;
        lastTime = now;
        if (QUEUE.isEmpty()) return;
        Minecraft minecraft = Minecraft.getMinecraft();
        ScreenshotToast toast = QUEUE.get(0);
        if (toastTime <= 0) {
            toastTime = MAX_TOAST_TIME + TOAST_HEIGHT * 2;
            image = load(toast.file, 32 * resolution.getScaleFactor());
            lastTime = Minecraft.getSystemTime();
            delta = 0.0f;
        }
        toastTime -= delta * 3;
        int heightOffset = 0;
        if (toastTime > MAX_TOAST_TIME + TOAST_HEIGHT) heightOffset = (int) toastTime - (MAX_TOAST_TIME + TOAST_HEIGHT);
        if (toastTime < TOAST_HEIGHT) heightOffset = TOAST_HEIGHT - (int) toastTime;
        int x = resolution.getScaledWidth() - TOAST_WIDTH;
        int y = resolution.getScaledHeight() - TOAST_HEIGHT + heightOffset;
        GlStateManager.pushMatrix();
        GlStateManager.translate(0.0f, 0.0f, 400.0f);
        GlStateManager.disableLighting();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        LegacyRenderUtil.renderPointerPanel(x, y, TOAST_WIDTH, TOAST_HEIGHT);
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        LegacyRenderUtil.blit(image, x + 4, y + 4, 32, 32);
        FontRenderer font = minecraft.fontRenderer;
        font.drawStringWithShadow(I18n.format("legacy.menu.screenshot"), x + 40, y + 8, 0xFFFFFFFF);
        font.drawStringWithShadow(toast.name, x + 40, y + 24, 0xFFFFFFFF);
        GlStateManager.popMatrix();
        if (toastTime <= 0) {
            QUEUE.remove(0);
            if (image != DEFAULT_ICON) minecraft.getTextureManager().deleteTexture(image);
            image = null;
        }
    }

    private static ResourceLocation load(File file, int size) {
        try {
            BufferedImage screenshot = ImageIO.read(file);
            int side = Math.min(screenshot.getWidth(), screenshot.getHeight());
            BufferedImage square = screenshot.getSubimage((screenshot.getWidth() - side) / 2, (screenshot.getHeight() - side) / 2, side, side);
            BufferedImage thumbnail = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
            Graphics2D graphics = thumbnail.createGraphics();
            graphics.drawImage(square.getScaledInstance(size, size, Image.SCALE_AREA_AVERAGING), 0, 0, null);
            graphics.dispose();
            return Minecraft.getMinecraft().getTextureManager().getDynamicTextureLocation("legacy_screenshot", new DynamicTexture(thumbnail));
        } catch (Exception exception) {
            Legacy4J.LOGGER.warn("Failed to load screenshot", exception);
            return DEFAULT_ICON;
        }
    }
}
