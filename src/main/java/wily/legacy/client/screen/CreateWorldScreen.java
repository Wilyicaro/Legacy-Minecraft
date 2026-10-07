package wily.legacy.client.screen;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;
import net.minecraft.client.gui.GuiCreateWorld;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.server.integrated.IntegratedServer;
import net.minecraft.util.ChatAllowedCharacters;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.GameType;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import wily.legacy.client.LegacyAlbums;
import wily.legacy.client.LegacyRenderUtil;
import wily.legacy.client.gui.AlbumSelector;
import wily.legacy.client.gui.LegacyPanelButton;
import wily.legacy.client.gui.LegacySlider;
import wily.legacy.client.gui.LegacyWidget;

public class CreateWorldScreen extends GuiScreen {
    private static final String[] GAME_MODES = {"survival", "hardcore", "creative"};
    private final GuiScreen parent;
    final Map<String, Boolean> gameRules = new LinkedHashMap<>();
    private GuiTextField nameField;
    private LegacySlider gameModeSlider;
    private LegacySlider difficultySlider;
    private AlbumSelector albumSelector;
    private LegacyPanelButton moreOptionsButton;
    private LegacyPanelButton createButton;
    private String name;
    private int gameMode;
    private EnumDifficulty difficulty;
    private boolean cheatsChanged;
    private boolean created;
    String seed = "";
    boolean amplified;
    boolean superflat;
    boolean largeBiomes;
    boolean pvp = true;
    boolean generateStructures = true;
    boolean bonusChest;
    boolean allowCheats;
    private int panelX;
    private int panelY;
    private int panelWidth;
    private int panelHeight;

    public CreateWorldScreen(GuiScreen parent) {
        this.parent = parent;
        this.name = I18n.format("selectWorld.newWorld");
    }

    boolean isHardcore() {
        return gameMode == 1;
    }

    void setAllowCheats(boolean allowCheats) {
        this.allowCheats = allowCheats;
        cheatsChanged = true;
    }

    @Override
    public void initGui() {
        Keyboard.enableRepeatEvents(true);
        if (difficulty == null) difficulty = mc.gameSettings.difficulty;
        if (gameModeSlider == null) {
            gameModeSlider = LegacySlider.ofInt(0, () -> 2, () -> gameMode, value -> {
                gameMode = value;
                if (!cheatsChanged) allowCheats = value == 2;
            }, () -> I18n.format("selectWorld.gameMode") + ": " + I18n.format("selectWorld.gameMode." + GAME_MODES[gameMode]));
            difficultySlider = LegacySlider.ofInt(0, () -> 3, () -> isHardcore() ? 3 : difficulty.getId(), value -> difficulty = EnumDifficulty.byId(value), () -> I18n.format("options.difficulty") + ": " + I18n.format((isHardcore() ? EnumDifficulty.HARD : difficulty).getTranslationKey()));
            difficultySlider.enabledWhen(() -> !isHardcore());
            albumSelector = new AlbumSelector(I18n.format("legacy.menu.albums.texture_packs"));
            moreOptionsButton = new LegacyPanelButton(I18n.format("legacy.menu.more_options"), () -> mc.displayGuiScreen(new WorldMoreOptionsScreen(this)));
            createButton = new LegacyPanelButton(I18n.format("selectWorld.create"), this::createWorld);
            createButton.enabledWhen(() -> !nameField.getText().trim().isEmpty());
        }
        boolean sd = LegacyRenderUtil.isSD();
        panelWidth = sd ? 180 : 245;
        panelHeight = sd ? 184 : 228;
        panelX = (width - panelWidth - AlbumSelector.getTooltipWidth()) / 2;
        panelY = (height - panelHeight) / 2;
        int layoutX = panelX + (sd ? 9 : 13);
        int layoutWidth = sd ? 162 : 220;
        if (nameField != null) name = nameField.getText();
        nameField = new GuiTextField(0, fontRenderer, layoutX, panelY + (sd ? 14 : 25), layoutWidth, sd ? 16 : 20);
        nameField.setMaxStringLength(64);
        nameField.setText(name);
        nameField.setFocused(true);
        place(gameModeSlider, layoutX, panelY + (sd ? 34 : 51), layoutWidth, 16);
        place(difficultySlider, layoutX, panelY + (sd ? 55 : 77), layoutWidth, 16);
        place(albumSelector, layoutX, panelY + (sd ? 79 : 106), layoutWidth, 45);
        place(moreOptionsButton, layoutX, panelY + (sd ? 138 : 172), layoutWidth, sd ? 18 : 20);
        place(createButton, layoutX, panelY + (sd ? 158 : 197), layoutWidth, sd ? 18 : 20);
    }

    private void place(LegacyWidget widget, int x, int y, int widgetWidth, int widgetHeight) {
        widget.x = x;
        widget.y = y;
        widget.setWidth(widgetWidth);
        widget.setHeight(widgetHeight);
        buttonList.add(widget);
    }

    private void createWorld() {
        if (created) return;
        created = true;
        String worldName = nameField.getText().trim();
        String folder = worldName;
        for (char character : ChatAllowedCharacters.ILLEGAL_FILE_CHARACTERS) folder = folder.replace(character, '_');
        if (folder.isEmpty()) folder = "World";
        folder = GuiCreateWorld.getUncollidingSaveDirName(mc.getSaveLoader(), folder);
        long worldSeed = new Random().nextLong();
        if (!seed.isEmpty()) {
            try {
                long parsed = Long.parseLong(seed);
                if (parsed != 0L) worldSeed = parsed;
            } catch (NumberFormatException exception) {
                worldSeed = seed.hashCode();
            }
        }
        WorldType type = superflat ? WorldType.FLAT : amplified ? WorldType.AMPLIFIED : largeBiomes ? WorldType.LARGE_BIOMES : WorldType.DEFAULT;
        type.onGUICreateWorldPress();
        boolean hardcore = isHardcore();
        WorldSettings settings = new WorldSettings(worldSeed, gameMode == 2 ? GameType.CREATIVE : GameType.SURVIVAL, generateStructures, hardcore, type);
        if (bonusChest && !hardcore) settings.enableBonusChest();
        if (allowCheats && !hardcore) settings.enableCommands();
        mc.gameSettings.difficulty = hardcore ? EnumDifficulty.HARD : difficulty;
        mc.gameSettings.saveOptions();
        String album = albumSelector.getSelected().id;
        LegacyAlbums.apply(album);
        mc.displayGuiScreen(null);
        mc.launchIntegratedServer(folder, worldName, settings);
        LegacyAlbums.saveForWorld(folder, album);
        IntegratedServer server = mc.getIntegratedServer();
        if (server == null) return;
        Map<String, Boolean> rules = new LinkedHashMap<>(gameRules);
        boolean allowPvp = pvp;
        server.addScheduledTask(() -> {
            server.setAllowPvp(allowPvp);
            rules.forEach((rule, value) -> server.getWorld(0).getGameRules().setOrCreateGameRule(rule, value.toString()));
        });
    }

    @Override
    public void updateScreen() {
        nameField.updateCursorCounter();
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) {
        if (keyCode == Keyboard.KEY_ESCAPE) mc.displayGuiScreen(parent);
        else if ((keyCode == Keyboard.KEY_RETURN || keyCode == Keyboard.KEY_NUMPADENTER) && createButton.enabled) createWorld();
        else nameField.textboxKeyTyped(typedChar, keyCode);
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0 && albumSelector.isMouseOver(Mouse.getEventX() * width / mc.displayWidth, height - Mouse.getEventY() * height / mc.displayHeight - 1)) albumSelector.scroll(wheel < 0 ? 1 : -1);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        nameField.mouseClicked(mouseX, mouseY, mouseButton);
        super.mouseClicked(mouseX, mouseY, mouseButton);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        boolean sd = LegacyRenderUtil.isSD();
        LegacyRenderUtil.renderDefaultBackground(this, false);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        albumSelector.renderTooltipBox(fontRenderer, panelX + panelWidth - 2, panelY + 5, AlbumSelector.getTooltipWidth(), panelHeight - 10);
        GlStateManager.enableBlend();
        LegacyRenderUtil.renderPanel(panelX, panelY, panelWidth, panelHeight, sd);
        GlStateManager.pushMatrix();
        GlStateManager.translate(panelX + (sd ? 10 : 14), panelY + (sd ? 8 : 15), 0.0f);
        if (sd) GlStateManager.scale(0.5f, 0.5f, 1.0f);
        fontRenderer.drawString(I18n.format("selectWorld.enterName"), 0, 0, LegacyRenderUtil.GRAY_TEXT);
        GlStateManager.popMatrix();
        nameField.drawTextBox();
        super.drawScreen(mouseX, mouseY, partialTicks);
    }
}
