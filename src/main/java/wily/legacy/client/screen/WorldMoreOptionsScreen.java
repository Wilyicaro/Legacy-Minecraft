package wily.legacy.client.screen;

import wily.legacy.client.control.ControlTooltips;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.BooleanSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import wily.legacy.client.LegacyOptions;
import wily.legacy.client.LegacyRenderUtil;
import wily.legacy.client.WorldOptions;
import wily.legacy.entity.LegacyStarterMap;
import wily.legacy.client.gui.LegacySlider;
import wily.legacy.client.gui.LegacyTabList;
import wily.legacy.client.gui.LegacyWidget;
import wily.legacy.client.gui.TickBox;
import wily.legacy.client.control.ControllerScreen;

public class WorldMoreOptionsScreen extends GuiScreen implements ControlTooltips.Provider, ControllerScreen {
    private final GuiScreen parent;
    private final WorldOptions options;
    private final boolean creating;
    private final LegacyTabList tabList;
    private final List<List<LegacyWidget>> lists = Arrays.asList(new ArrayList<>(), new ArrayList<>());
    private final int[] scroll = new int[2];
    private GuiTextField seedField;
    private boolean canScrollDown;
    private int panelX;
    private int panelY;
    private int panelWidth;
    private int panelHeight;

    public WorldMoreOptionsScreen(GuiScreen parent, WorldOptions options, boolean creating) {
        this.parent = parent;
        this.options = options;
        this.creating = creating;
        this.tabList = new LegacyTabList().add(I18n.format("legacy.menu.world_options")).add(I18n.format("legacy.menu.game_options"));
    }

    @Override
    public void initGui() {
        Keyboard.enableRepeatEvents(true);
        if (seedField == null) {
            seedField = new GuiTextField(0, fontRenderer, 0, 0, 200, 20);
            seedField.setMaxStringLength(32);
            seedField.setText(options.seed);
            addOptions();
        }
        boolean sd = LegacyOptions.getUIMode().isSD();;
        panelWidth = sd ? 176 : 244;
        panelHeight = sd ? 156 : 199;
        panelX = (width - panelWidth) / 2;
        panelY = (height - panelHeight) / 2;
        tabList.init(panelX, panelY - (sd ? 13 : 24), panelWidth, sd ? 19 : 30);
        layoutList();
    }

    private void addOptions() {
        List<LegacyWidget> world = lists.get(0);
        if (creating) {
            world.add(new Label(I18n.format("selectWorld.enterSeed")));
            world.add(new SeedBox());
            world.add(new Label(I18n.format("selectWorld.seedInfo")));
            world.add(new TickBox(I18n.format("legacy.menu.selectWorld.amplified_world"), () -> options.amplified, () -> {
                options.amplified = !options.amplified;
                if (options.amplified) options.superflat = false;
            }));
            world.add(new Label(""));
            world.add(LegacySlider.ofInt(0, () -> 1, () -> options.largeBiomes ? 1 : 0, value -> options.largeBiomes = value == 1, () -> I18n.format("legacy.menu.selectWorld.biome_scale") + ": " + I18n.format("legacy.menu.selectWorld.biome_scale." + (options.largeBiomes ? "large" : "medium"))).enabledWhen(() -> !options.amplified && !options.superflat));
            world.add(new TickBox(I18n.format("legacy.menu.generate_structures"), () -> options.generateStructures, () -> options.generateStructures = !options.generateStructures));
            world.add(new TickBox(I18n.format("legacy.menu.bonus_chest"), () -> options.bonusChest && !options.hardcore, () -> options.bonusChest = !options.bonusChest).enabledWhen(() -> !options.hardcore));
            world.add(new TickBox(I18n.format("legacy.menu.selectWorld.superflat_world"), () -> options.superflat, () -> {
                options.superflat = !options.superflat;
                if (options.superflat) options.amplified = false;
            }));
        }
        world.add(gameRule("fire_spreads", "doFireTick", () -> true));
        List<LegacyWidget> game = lists.get(1);
        BooleanSupplier cheats = () -> options.allowCheats && !options.hardcore;
        game.add(new TickBox(I18n.format("legacy.gamerule.player_vs_player"), () -> options.pvp, () -> options.pvp = !options.pvp));
        game.add(new TickBox(I18n.format("legacy.menu.hostPrivileges"), cheats, () -> options.setAllowCheats(!options.allowCheats)).enabledWhen(() -> !options.hardcore));
        game.add(gameRule("daylight_cycle", "doDaylightCycle", cheats));
        game.add(gameRule("weather_cycle", "doWeatherCycle", cheats));
        game.add(gameRule("keep_inventory", "keepInventory", cheats));
        game.add(gameRule("mob_spawning", "doMobSpawning", cheats));
        game.add(gameRule("mob_griefing", "mobGriefing", cheats));
        game.add(gameRule("mob_loot", "doMobLoot", () -> true));
        game.add(gameRule("tile_drops", "doTileDrops", () -> true));
        game.add(gameRule("natural_regeneration", "naturalRegeneration", () -> true));
        game.add(gameRule("player_starting_map", LegacyStarterMap.RULE, () -> true));
    }

    private LegacyWidget gameRule(String name, String rule, BooleanSupplier enabled) {
        return new TickBox(I18n.format("legacy.gamerule." + name), () -> options.getGameRule(rule), () -> options.toggleGameRule(rule)).enabledWhen(enabled);
    }

    private void layoutList() {
        buttonList.clear();
        int tab = tabList.getSelected();
        List<LegacyWidget> list = lists.get(tab);
        int listHeight = panelHeight - 20;
        int spacing = LegacyOptions.getUIMode().isSD() ? 2 : 3;
        scroll[tab] = Math.max(0, Math.min(scroll[tab], list.size() - 1));
        canScrollDown = false;
        boolean seedShown = false;
        int y = 0;
        for (int i = scroll[tab]; i < list.size(); i++) {
            LegacyWidget widget = list.get(i);
            if (y + widget.getHeight() + (i == list.size() - 1 && scroll[tab] == 0 ? 0 : 12) > listHeight) {
                canScrollDown = true;
                break;
            }
            widget.x = panelX + 10;
            widget.y = panelY + 10 + y;
            widget.setWidth(panelWidth - 20);
            buttonList.add(widget);
            if (widget instanceof SeedBox) seedShown = true;
            y += widget.getHeight() + spacing;
        }
        seedField.setVisible(seedShown);
        if (!seedShown) seedField.setFocused(false);
    }

    @Override
    public void updateScreen() {
        seedField.updateCursorCounter();
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
        options.seed = seedField.getText().trim();
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        int tab = tabList.getSelected();
        if (wheel < 0 && canScrollDown) scroll[tab]++;
        else if (wheel > 0 && scroll[tab] > 0) scroll[tab]--;
        else return;
        layoutList();
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        seedField.setFocused(false);
        if (mouseButton == 0 && tabList.mouseClicked(mouseX, mouseY)) {
            layoutList();
            return;
        }
        super.mouseClicked(mouseX, mouseY, mouseButton);
    }

    @Override
    public void addControlTooltips(List<ControlTooltips.Entry> tooltips) {
        ControlTooltips.addSelect(tooltips, buttonList);
        tooltips.add(ControlTooltips.of(Keyboard.KEY_ESCAPE, "gui.back"));
        tooltips.add(ControlTooltips.either(Keyboard.KEY_LBRACKET, Keyboard.KEY_RBRACKET, tabList.getSelected() == 0 ? "legacy.menu.game_options" : "legacy.menu.world_options"));
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) {
        if (keyCode == Keyboard.KEY_ESCAPE) mc.displayGuiScreen(parent);
        else if (seedField.isFocused()) seedField.textboxKeyTyped(typedChar, keyCode);
        else if (keyCode == Keyboard.KEY_LBRACKET || keyCode == Keyboard.KEY_LEFT || keyCode == Keyboard.KEY_RBRACKET || keyCode == Keyboard.KEY_RIGHT) {
            if (tabList.cycle(1)) layoutList();
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        boolean sd = LegacyOptions.getUIMode().isSD();;
        LegacyRenderUtil.renderDefaultBackground(this, false);
        tabList.renderUnselected(fontRenderer);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        LegacyRenderUtil.renderPanel(panelX, panelY, panelWidth, panelHeight, sd);
        tabList.renderSelected(fontRenderer);
        super.drawScreen(mouseX, mouseY, partialTicks);
        LegacyRenderUtil.renderScrollArrows(panelX + 10, panelY + 10, panelWidth - 20, panelHeight - 20, scroll[tabList.getSelected()] > 0, canScrollDown);
    }

    private static class Label extends LegacyWidget {
        private Label(String message) {
            super(message.isEmpty() ? 9 : LegacyOptions.getUIMode().isSD() ? 9 : 13, message);
            enabled = false;
        }

        @Override
        public void drawButton(Minecraft minecraft, int mouseX, int mouseY, float delta) {
            minecraft.fontRenderer.drawString(displayString, x + 1, y + (height == 13 ? 4 : 2), LegacyRenderUtil.GRAY_TEXT);
        }

        @Override
        public boolean mousePressed(Minecraft minecraft, int mouseX, int mouseY) {
            return false;
        }
    }

    private class SeedBox extends LegacyWidget {
        private SeedBox() {
            super(20, "");
            enabled = false;
        }

        @Override
        public void drawButton(Minecraft minecraft, int mouseX, int mouseY, float delta) {
            seedField.x = x + 1;
            seedField.y = y + 1;
            seedField.width = width - 2;
            seedField.height = height - 2;
            seedField.drawTextBox();
        }

        @Override
        public boolean mousePressed(Minecraft minecraft, int mouseX, int mouseY) {
            boolean inside = mouseX >= x && mouseY >= y && mouseX < x + width && mouseY < y + height;
            if (inside) {
                seedField.setFocused(true);
                seedField.mouseClicked(mouseX, mouseY, 0);
            }
            return false;
        }
    }

    @Override
    public boolean scrollList(int direction) {
        int tab = tabList.getSelected();
        if (direction > 0 ? !canScrollDown : scroll[tab] <= 0) return false;
        scroll[tab] += direction;
        layoutList();
        return true;
    }
}
