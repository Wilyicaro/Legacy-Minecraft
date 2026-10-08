package wily.legacy.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.resources.IResource;
import net.minecraft.server.integrated.IntegratedServer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import wily.legacy.Legacy4J;

public class LegacyLoading {
    private static final ResourceLocation LOADING_BACKGROUND = new ResourceLocation("legacy", "textures/gui/widget/loading_background.png");
    private static final ResourceLocation LOADING_BAR = new ResourceLocation("legacy", "textures/gui/widget/loading_bar.png");
    private static final ResourceLocation TIPS = new ResourceLocation("legacy", "texts/tips.json");
    private static final int SPAWN_AREA_CHUNKS = 625;
    private static final List<String> loadingTips = new ArrayList<>();
    private static final List<String> usingLoadingTips = new ArrayList<>();
    private static final Random RANDOM = new Random();
    private static boolean tipsLoaded;
    private static String loadingTip;
    private static long loadingTipEnd;
    private static String dimensionHeader;

    public static void setDimensionChange(int lastDimension, int newDimension) {
        boolean leaving = lastDimension != 0;
        dimensionHeader = I18n.format(leaving ? "legacy.menu.leaving" : "legacy.menu.entering", getDimensionName(leaving ? lastDimension : newDimension));
    }

    public static void clearDimensionChange() {
        dimensionHeader = null;
    }

    private static String getDimensionName(int dimension) {
        String key = DimensionManager.isDimensionRegistered(dimension) ? "dimension.minecraft." + DimensionManager.getProviderType(dimension).getName() : "";
        return I18n.format(I18n.hasKey(key) ? key : "dimension.minecraft");
    }

    public static void renderWorldLoading(int width, int height, String header, String stage, int progress) {
        IntegratedServer server = Minecraft.getMinecraft().getIntegratedServer();
        if (dimensionHeader != null) {
            render(width, height, dimensionHeader, "", -1, true);
        } else if (server != null && !server.serverIsInRunLoop() && !server.isServerStopped()) {
            boolean spawnArea = "menu.generatingTerrain".equals(server.getUserMessage());
            render(width, height, I18n.format("legacy.connect.initializing"), spawnArea ? I18n.format("legacy.loading_spawn_area") : stage, spawnArea ? getSpawnAreaProgress(server) : 0, false);
        } else if (header.isEmpty()) {
            render(width, height, stage, "", progress, false);
        } else render(width, height, header, stage, progress, false);
    }

    private static int getSpawnAreaProgress(IntegratedServer server) {
        WorldServer[] worlds = server.worlds;
        WorldServer world = worlds.length > 0 ? worlds[0] : null;
        if (world == null) return server.percentDone;
        return Math.min(100, Math.max(server.percentDone, world.getChunkProvider().getLoadedChunkCount() * 100 / SPAWN_AREA_CHUNKS));
    }

    public static void renderWorking(int width, int height, String header, String stage, int progress) {
        if (header.isEmpty() && Minecraft.getMinecraft().isIntegratedServerRunning()) render(width, height, I18n.format("legacy.connect.initializing"), I18n.format("legacy.loading_spawn_area"), 100, false);
        else render(width, height, header, stage, progress, false);
    }

    public static void renderTerrain(int width, int height) {
        String terrain = I18n.format("multiplayer.downloadingTerrain");
        if (dimensionHeader != null) render(width, height, dimensionHeader, "", -1, true);
        else if (Minecraft.getMinecraft().isIntegratedServerRunning()) render(width, height, I18n.format("legacy.connect.initializing"), terrain, 100, false);
        else render(width, height, terrain, "", -1, false);
    }

    public static void render(int width, int height, String header, String stage, int progress, boolean genericLoading) {
        Minecraft minecraft = Minecraft.getMinecraft();
        FontRenderer font = minecraft.fontRenderer;
        boolean sd = LegacyRenderUtil.isSD();
        GlStateManager.disableLighting();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        LegacyRenderUtil.renderLegacyPanorama(width, height);
        LegacyRenderUtil.renderLogo(width);
        int barX = width / 2 - 160;
        int barY = sd ? 85 : height / 2 + 15;
        if (genericLoading) {
            LegacyRenderUtil.drawGenericLoading((width - 75) / 2, height / 2, 21, 6);
        } else if (progress >= 0) {
            if (!stage.isEmpty()) font.drawStringWithShadow(stage, barX + 1, barY - 10, 0xFFFFFF);
            GlStateManager.enableBlend();
            GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
            LegacyRenderUtil.blit(LOADING_BACKGROUND, barX, barY, 320, 10);
            int fillWidth = Math.round(318.0f * Math.min(progress, 100) / 100.0f);
            if (fillWidth > 0) {
                minecraft.getTextureManager().bindTexture(LOADING_BAR);
                Gui.drawModalRectWithCustomSizedTexture(barX + 1, barY + 1, 0.0f, 0.0f, fillWidth, 8, 318.0f, 8.0f);
            }
            renderLoadingTip(font, width, height, sd, barY);
        }
        if (header.isEmpty()) return;
        float scale = sd ? 1.0f : 2.0f;
        GlStateManager.pushMatrix();
        GlStateManager.translate((width - font.getStringWidth(header) * scale) / 2.0f, sd ? 57 : height / 2 - 23, 0.0f);
        GlStateManager.scale(scale, scale, 1.0f);
        for (int x = -1; x <= 1; x++) {
            for (int y = -1; y <= 1; y++) {
                if (x != 0 || y != 0) font.drawString(header, x * 0.5f, y * 0.5f, 0xFF000000, false);
            }
        }
        font.drawString(header, 0.0f, 0.0f, 0xFFFFFFFF, false);
        GlStateManager.popMatrix();
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
    }

    private static void renderLoadingTip(FontRenderer font, int width, int height, boolean sd, int barY) {
        String tip = getLoadingTip();
        if (tip == null) return;
        int tipWidth = sd ? 325 : 400;
        List<String> lines = font.listFormattedStringToWidth(tip, tipWidth - 26);
        int tipHeight = Math.max(55, lines.size() * 12 + 19);
        int x = (width - tipWidth) / 2;
        int y = sd ? barY + 44 : barY + 10 + (height - barY - 10 - tipHeight) / 2;
        GlStateManager.enableBlend();
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        LegacyRenderUtil.renderPointerPanel(x, y, tipWidth, tipHeight);
        for (int i = 0; i < lines.size(); i++) font.drawStringWithShadow(lines.get(i), x + (tipWidth - font.getStringWidth(lines.get(i))) / 2.0f, y + 13 + i * 12, 0xFFFFFF);
    }

    private static String getLoadingTip() {
        long time = Minecraft.getSystemTime();
        if (loadingTip != null && time < loadingTipEnd) return loadingTip;
        if (!tipsLoaded) loadTips();
        if (usingLoadingTips.isEmpty()) usingLoadingTips.addAll(loadingTips);
        if (usingLoadingTips.isEmpty()) return null;
        loadingTip = I18n.format(usingLoadingTips.remove(RANDOM.nextInt(usingLoadingTips.size())));
        loadingTipEnd = time + loadingTip.length() * 80L;
        return loadingTip;
    }

    private static void loadTips() {
        tipsLoaded = true;
        try (IResource resource = Minecraft.getMinecraft().getResourceManager().getResource(TIPS); Reader reader = new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8)) {
            for (JsonElement element : new JsonParser().parse(reader).getAsJsonObject().getAsJsonArray("loadingTips")) {
                String key = element.getAsJsonObject().get("translate").getAsString();
                if (I18n.hasKey(key)) loadingTips.add(key);
            }
        } catch (IOException | RuntimeException exception) {
            Legacy4J.LOGGER.warn("Failed to load {}", TIPS, exception);
        }
    }
}
