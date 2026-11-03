package wily.legacy.client.screen;

import wily.legacy.client.LegacySaveCache;
import java.util.List;
import wily.legacy.client.control.ControlTooltips;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiWorldSelection;
import net.minecraft.client.gui.GuiYesNo;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.integrated.IntegratedServer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.storage.WorldInfo;
import net.minecraft.world.storage.WorldSummary;
import net.minecraftforge.fml.client.FMLClientHandler;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import wily.legacy.Legacy4J;
import wily.legacy.client.LegacyAlbums;
import wily.legacy.client.LegacyOptions;
import wily.legacy.client.LegacyRenderUtil;
import wily.legacy.client.WorldOptions;
import wily.legacy.client.gui.AlbumSelector;
import wily.legacy.client.gui.LegacyPanelButton;
import wily.legacy.client.gui.LegacySlider;
import wily.legacy.client.gui.LegacyWidget;

public class LoadSaveScreen extends GuiScreen implements ControlTooltips.Provider {
    private static final ResourceLocation ICON_PANEL = new ResourceLocation("legacy", "textures/gui/tiles/square_entity_panel.png");
    private static final String[] GAME_MODES = {"survival", "creative", "adventure", "spectator"};
    private final GuiScreen parent;
    private final WorldSummary summary;
    private final ResourceLocation icon;
    private final WorldOptions options = new WorldOptions();
    private final long seed;
    private final boolean difficultyLocked;
    private final String createdIn;
    private LegacySlider gameModeSlider;
    private LegacySlider difficultySlider;
    private AlbumSelector albumSelector;
    private LegacyPanelButton moreOptionsButton;
    private LegacyPanelButton loadButton;
    private int gameMode;
    private EnumDifficulty difficulty = EnumDifficulty.NORMAL;
    private int panelX;
    private int panelY;
    private int panelWidth;
    private int panelHeight;

    public LoadSaveScreen(GuiScreen parent, WorldSummary summary, ResourceLocation icon) {
        this.parent = parent;
        this.summary = summary;
        this.icon = icon;
        WorldInfo info = Minecraft.getMinecraft().getSaveLoader().getWorldInfo(summary.getFileName());
        options.hardcore = summary.isHardcoreModeEnabled();
        options.allowCheats = summary.getCheatsEnabled();
        gameMode = Math.max(0, summary.getEnumGameType().getID());
        createdIn = I18n.format("legacy.menu.load_save.created_in", I18n.format("selectWorld.gameMode." + (summary.getCheatsEnabled() ? "creative" : "survival")));
        if (info == null) {
            seed = 0L;
            difficultyLocked = false;
            return;
        }
        seed = info.getSeed();
        difficultyLocked = info.isDifficultyLocked();
        if (info.getDifficulty() != null) difficulty = info.getDifficulty();
        for (String rule : WorldOptions.GAME_RULES) {
            if (info.getGameRulesInstance().hasRule(rule)) options.gameRules.put(rule, info.getGameRulesInstance().getBoolean(rule));
        }
    }

    @Override
    public void initGui() {
        if (gameModeSlider == null) {
            gameModeSlider = LegacySlider.ofInt(0, () -> 3, () -> gameMode, value -> gameMode = value, () -> I18n.format("selectWorld.gameMode") + ": " + I18n.format("selectWorld.gameMode." + (options.hardcore ? "hardcore" : GAME_MODES[gameMode])));
            gameModeSlider.enabledWhen(() -> !options.hardcore);
            difficultySlider = LegacySlider.ofInt(0, () -> 3, () -> difficulty.getId(), value -> difficulty = EnumDifficulty.byId(value), () -> I18n.format("options.difficulty") + ": " + I18n.format(difficulty.getTranslationKey()));
            difficultySlider.enabledWhen(() -> !options.hardcore && !difficultyLocked);
            albumSelector = new AlbumSelector(I18n.format("legacy.menu.albums.texture_packs"));
            albumSelector.select(LegacyAlbums.getForWorld(summary.getFileName()));
            moreOptionsButton = new LegacyPanelButton(I18n.format("legacy.menu.more_options"), () -> mc.displayGuiScreen(new WorldMoreOptionsScreen(this, options, false)));
            loadButton = new LegacyPanelButton(I18n.format("legacy.menu.load_save.load"), this::load);
        }
        boolean sd = LegacyOptions.getUIMode().isSD();;
        panelWidth = sd ? 170 : 245;
        panelHeight = sd ? 193 : 233;
        panelX = (width - panelWidth - AlbumSelector.getTooltipWidth()) / 2;
        panelY = (height - panelHeight) / 2 + (sd ? 0 : 21);
        int layoutX = panelX + (sd ? 9 : 13);
        int layoutWidth = sd ? 152 : 220;
        place(gameModeSlider, layoutX, panelY + (sd ? 43 : 65), layoutWidth, 16);
        place(difficultySlider, layoutX, panelY + (sd ? 64 : 90), layoutWidth, 16);
        place(albumSelector, layoutX, panelY + (sd ? 86 : 112), layoutWidth, 45);
        place(moreOptionsButton, layoutX, panelY + (sd ? 147 : 178), layoutWidth, sd ? 18 : 20);
        place(loadButton, layoutX, panelY + (sd ? 167 : 203), layoutWidth, sd ? 18 : 20);
    }

    private void place(LegacyWidget widget, int x, int y, int widgetWidth, int widgetHeight) {
        widget.x = x;
        widget.y = y;
        widget.setWidth(widgetWidth);
        widget.setHeight(widgetHeight);
        buttonList.add(widget);
    }

    private void load() {
        if (!summary.askToOpenWorld()) {
            loadWorld();
            return;
        }
        mc.displayGuiScreen(new GuiYesNo((result, id) -> {
            if (result) loadWorld();
            else mc.displayGuiScreen(this);
        }, I18n.format("selectWorld.versionQuestion"), I18n.format("selectWorld.versionWarning", summary.getVersionName()), I18n.format("selectWorld.versionJoinButton"), I18n.format("gui.cancel"), 0));
    }

    private void loadWorld() {
        String folder = summary.getFileName();
        if (!mc.getSaveLoader().canLoadWorld(folder)) return;
        String album = albumSelector.getSelected().id;
        LegacyAlbums.saveForWorld(folder, album);
        saveLevelData(new File(LegacySaveCache.prepareExistingWorld(folder), "level.dat"));
        LegacyAlbums.apply(album);
        FMLClientHandler.instance().tryLoadExistingWorld(new GuiWorldSelection(parent), summary);
        IntegratedServer server = mc.getIntegratedServer();
        boolean allowPvp = options.pvp;
        if (server != null) server.addScheduledTask(() -> server.setAllowPvp(allowPvp));
    }

    private void saveLevelData(File file) {
        try {
            NBTTagCompound root;
            try (InputStream input = new FileInputStream(file)) {
                root = CompressedStreamTools.readCompressed(input);
            }
            NBTTagCompound data = root.getCompoundTag("Data");
            if (!options.hardcore) {
                data.setInteger("GameType", gameMode);
                data.setByte("Difficulty", (byte) difficulty.getId());
                data.setBoolean("allowCommands", options.allowCheats);
                if (data.hasKey("Player", 10)) data.getCompoundTag("Player").setInteger("playerGameType", gameMode);
            }
            NBTTagCompound rules = data.getCompoundTag("GameRules");
            for (Map.Entry<String, Boolean> rule : options.gameRules.entrySet()) rules.setString(rule.getKey(), rule.getValue().toString());
            data.setTag("GameRules", rules);
            root.setTag("Data", data);
            try (OutputStream output = new FileOutputStream(file)) {
                CompressedStreamTools.writeCompressed(root, output);
            }
        } catch (IOException | RuntimeException exception) {
            Legacy4J.LOGGER.error("Failed to save the options of world {}", summary.getFileName(), exception);
        }
    }

    private void drawLine(String text, int x, int y, int maxX) {
        LegacyRenderUtil.renderScrollingString(fontRenderer, text, x, y - 1, maxX, y + 8, LegacyRenderUtil.GRAY_TEXT, false);
    }

    @Override
    public void addControlTooltips(List<ControlTooltips.Entry> tooltips) {
        ControlTooltips.addSelect(tooltips, buttonList);
        tooltips.add(ControlTooltips.of(Keyboard.KEY_RETURN, "legacy.menu.load_save.load"));
        tooltips.add(ControlTooltips.of(Keyboard.KEY_ESCAPE, "gui.back"));
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) {
        if (keyCode == Keyboard.KEY_ESCAPE) mc.displayGuiScreen(parent);
        else if (keyCode == Keyboard.KEY_RETURN || keyCode == Keyboard.KEY_NUMPADENTER) load();
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0 && albumSelector.isMouseOver(Mouse.getEventX() * width / mc.displayWidth, height - Mouse.getEventY() * height / mc.displayHeight - 1)) albumSelector.scroll(wheel < 0 ? 1 : -1);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        boolean sd = LegacyOptions.getUIMode().isSD();;
        LegacyRenderUtil.renderDefaultBackground(this, !sd);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        albumSelector.renderTooltipBox(fontRenderer, panelX + panelWidth - 2, panelY + 5, AlbumSelector.getTooltipWidth(), panelHeight - 10);
        GlStateManager.enableBlend();
        LegacyRenderUtil.renderPanel(panelX, panelY, panelWidth, panelHeight, false);
        int iconSize = sd ? 19 : 29;
        int iconX = panelX + (sd ? 10 : 14);
        int iconY = panelY + (sd ? 9 : 10);
        int textX = panelX + (sd ? 32 : 48);
        LegacyRenderUtil.blitNineSlice(ICON_PANEL, iconX - 2, iconY - 1, iconSize + 3, iconSize + 3, 66, 66, 8, 8, 8, 8, 2.75f);
        mc.getTextureManager().bindTexture(icon);
        Gui.drawModalRectWithCustomSizedTexture(iconX, iconY, 0.0f, 0.0f, iconSize, iconSize, iconSize, iconSize);
        int textEnd = panelX + panelWidth - (sd ? 9 : 13);
        drawLine(summary.getDisplayName(), textX, panelY + (sd ? 8 : 12), textEnd);
        drawLine(createdIn, textX, panelY + (sd ? 20 : 29), textEnd);
        drawLine(I18n.format("commands.seed.success", seed), panelX + (sd ? 9 : 13), panelY + (sd ? 33 : 49), textEnd);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }
}
