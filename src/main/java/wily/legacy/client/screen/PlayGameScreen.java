package wily.legacy.client.screen;

import com.google.common.util.concurrent.ThreadFactoryBuilder;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.ThreadPoolExecutor;
import javax.imageio.ImageIO;
import net.minecraft.client.AnvilConverterException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiCreateWorld;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiScreenAddServer;
import net.minecraft.client.gui.GuiScreenServerList;
import net.minecraft.client.gui.GuiWorldSelection;
import net.minecraft.client.gui.GuiYesNo;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerList;
import net.minecraft.client.network.LanServerDetector;
import net.minecraft.client.network.LanServerInfo;
import net.minecraft.client.network.ServerPinger;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.storage.ISaveFormat;
import net.minecraft.world.storage.WorldSummary;
import net.minecraftforge.fml.client.FMLClientHandler;
import org.apache.commons.io.FileUtils;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import wily.legacy.Legacy4J;
import wily.legacy.client.LegacyRenderUtil;
import wily.legacy.client.gui.LegacyListButton;
import wily.legacy.client.gui.LegacyTabList;

public class PlayGameScreen extends GuiScreen {
    private static final ResourceLocation PANEL_RECESS = new ResourceLocation("legacy", "textures/gui/tiles/panel_recess.png");
    private static final ResourceLocation SQUARE_RECESSED_PANEL = new ResourceLocation("legacy", "textures/gui/tiles/square_recessed_panel.png");
    private static final ResourceLocation SCROLL_UP = new ResourceLocation("legacy", "textures/gui/widget/scroll_up.png");
    private static final ResourceLocation SCROLL_DOWN = new ResourceLocation("legacy", "textures/gui/widget/scroll_down.png");
    private static final ResourceLocation CREATE_WORLD = new ResourceLocation("legacy", "textures/gui/creation_list/create_world.png");
    private static final ResourceLocation ADD_SERVER = new ResourceLocation("legacy", "textures/gui/creation_list/add_server.png");
    private static final ResourceLocation WORLD_SELECTION = new ResourceLocation("textures/gui/world_selection.png");
    private static final ResourceLocation SERVER_SELECTION = new ResourceLocation("textures/gui/server_selection.png");
    private static final ResourceLocation UNKNOWN_SERVER = new ResourceLocation("textures/misc/unknown_server.png");
    private static final ThreadPoolExecutor PING_EXECUTOR = new ScheduledThreadPoolExecutor(5, new ThreadFactoryBuilder().setNameFormat("Legacy Server Pinger #%d").setDaemon(true).build());
    private static final int PROTOCOL_VERSION = 340;
    private static final int LOAD = 0;
    private static final int CREATE = 1;
    private static final int JOIN = 2;
    private final GuiScreen parent;
    private final LegacyTabList tabList;
    private final List<List<LegacyListButton>> lists = Arrays.asList(new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
    private final int[] scroll = new int[3];
    private final int[] selectedIndex = {-1, -1, -1};
    private final ServerList servers;
    private final ServerPinger pinger = new ServerPinger();
    private final LanServerDetector.LanServerList lanServerList = new LanServerDetector.LanServerList();
    private LanServerDetector.ThreadLanServerFind lanServerDetector;
    private List<LanServerInfo> lanServers;
    private boolean initialized;
    private boolean canScrollDown;
    private String tooltip;
    private ServerAction serverAction;
    private ServerData editedServer;
    private int editedIndex;
    private int panelX;
    private int panelY;
    private int panelWidth;
    private int panelHeight;

    private enum ServerAction {
        ADD, EDIT, DIRECT
    }

    public PlayGameScreen(GuiScreen parent) {
        this.parent = parent;
        this.tabList = new LegacyTabList().add(I18n.format("legacy.menu.load")).add(I18n.format("legacy.menu.create")).add(I18n.format("legacy.menu.join"));
        this.servers = new ServerList(Minecraft.getMinecraft());
    }

    @Override
    public void initGui() {
        if (!initialized) {
            initialized = true;
            reloadSaves();
            lists.get(CREATE).add(new IconButton(I18n.format("legacy.menu.create_world"), CREATE_WORLD, () -> mc.displayGuiScreen(new GuiCreateWorld(this))));
            servers.loadServerList();
            buildServerList();
        }
        if (lanServerDetector == null && mc.currentScreen == this) {
            try {
                lanServerDetector = new LanServerDetector.ThreadLanServerFind(lanServerList);
                lanServerDetector.start();
            } catch (Exception exception) {
                Legacy4J.LOGGER.warn("Unable to start LAN server detection: {}", exception.getMessage());
            }
        }
        boolean sd = LegacyRenderUtil.isSD();
        panelWidth = sd ? 201 : 300;
        panelHeight = sd ? 153 : Math.min(256, height - 52);
        panelX = (width - panelWidth) / 2;
        panelY = (height - panelHeight) / 2 + (sd ? 0 : 12);
        tabList.init(panelX, panelY - (sd ? 15 : 25), panelWidth, sd ? 21 : 31);
        layoutList();
    }

    public void reloadSaves() {
        List<LegacyListButton> list = lists.get(LOAD);
        list.clear();
        try {
            List<WorldSummary> summaries = mc.getSaveLoader().getSaveList();
            Collections.sort(summaries);
            for (int i = 0; i < summaries.size(); i++) list.add(new SaveButton(summaries.get(i), i));
        } catch (AnvilConverterException exception) {
            Legacy4J.LOGGER.error("Couldn't load level list", exception);
        }
        selectedIndex[LOAD] = Math.min(selectedIndex[LOAD], list.size() - 1);
    }

    private void buildServerList() {
        List<LegacyListButton> list = lists.get(JOIN);
        list.clear();
        list.add(new IconButton(I18n.format("legacy.menu.add_server"), ADD_SERVER, this::addServer));
        for (int i = 0; i < servers.countServers(); i++) list.add(new ServerButton(i));
        if (lanServers == null) list.add(new ScanningButton());
        else for (LanServerInfo lanServer : lanServers) list.add(new LanButton(lanServer));
        selectedIndex[JOIN] = Math.min(selectedIndex[JOIN], list.size() - 1);
    }

    private void layoutList() {
        buttonList.clear();
        int tab = tabList.getSelected();
        List<LegacyListButton> list = lists.get(tab);
        boolean sd = LegacyRenderUtil.isSD();
        int listX = panelX + 15;
        int listY = panelY + 15;
        int listHeight = panelHeight - 30;
        int buttonHeight = sd ? 17 : 30;
        scroll[tab] = Math.max(0, Math.min(scroll[tab], list.size() - 1));
        canScrollDown = false;
        for (int i = 0; i < list.size(); i++) list.get(i).selected = i == selectedIndex[tab];
        int y = 0;
        for (int i = scroll[tab]; i < list.size(); i++) {
            if (y + buttonHeight + (i == list.size() - 1 && scroll[tab] == 0 ? 0 : 12) > listHeight) {
                canScrollDown = true;
                break;
            }
            LegacyListButton button = list.get(i);
            button.x = listX;
            button.y = listY + y;
            button.setWidth(panelWidth - 30);
            button.setHeight(buttonHeight);
            buttonList.add(button);
            y += buttonHeight;
        }
    }

    private void select(LegacyListButton button) {
        int tab = tabList.getSelected();
        selectedIndex[tab] = lists.get(tab).indexOf(button);
        for (LegacyListButton entry : lists.get(tab)) entry.selected = entry == button;
    }

    private void moveSelection(int direction) {
        int tab = tabList.getSelected();
        List<LegacyListButton> list = lists.get(tab);
        if (list.isEmpty()) return;
        int index = selectedIndex[tab];
        for (int attempt = 0; attempt < list.size(); attempt++) {
            index = index < 0 ? direction > 0 ? 0 : list.size() - 1 : Math.floorMod(index + direction, list.size());
            if (list.get(index).enabled) break;
        }
        selectedIndex[tab] = index;
        if (index < scroll[tab]) scroll[tab] = index;
        layoutList();
        while (!buttonList.contains(list.get(index)) && scroll[tab] < index) {
            scroll[tab]++;
            layoutList();
        }
    }

    private void activateSelected() {
        int tab = tabList.getSelected();
        int index = selectedIndex[tab];
        if (index < 0 || index >= lists.get(tab).size()) return;
        LegacyListButton button = lists.get(tab).get(index);
        if (!button.enabled) return;
        button.playPressSound(mc.getSoundHandler());
        button.onPress();
    }

    private LegacyListButton getSelectedButton() {
        int tab = tabList.getSelected();
        int index = selectedIndex[tab];
        return index < 0 || index >= lists.get(tab).size() ? null : lists.get(tab).get(index);
    }

    private void openOptions() {
        LegacyListButton button = getSelectedButton();
        if (button instanceof SaveButton) mc.displayGuiScreen(createSaveOptions(((SaveButton) button).summary));
        else if (button instanceof ServerButton) mc.displayGuiScreen(createServerOptions(((ServerButton) button).index));
    }

    private void refresh() {
        int tab = tabList.getSelected();
        if (tab == LOAD) reloadSaves();
        else if (tab == JOIN) {
            servers.loadServerList();
            buildServerList();
        }
        layoutList();
    }

    private GuiScreen createSaveOptions(WorldSummary summary) {
        LegacyConfirmationScreen screen = new LegacyConfirmationScreen(this, I18n.format("legacy.menu.save_options"), I18n.format("legacy.menu.save_options_message"), 137, 108);
        screen.addButton(I18n.format("gui.cancel"), screen::close);
        screen.addButton(I18n.format("legacy.menu.rename_save"), () -> mc.displayGuiScreen(LegacyConfirmationScreen.textInput(this, I18n.format("legacy.menu.rename_save_title"), I18n.format("legacy.menu.rename_save_message"), summary.getDisplayName(), name -> {
            mc.getSaveLoader().renameWorld(summary.getFileName(), name);
            reloadSaves();
            mc.displayGuiScreen(this);
        })));
        screen.addButton(I18n.format("selectWorld.delete"), () -> mc.displayGuiScreen(LegacyConfirmationScreen.confirm(this, I18n.format("selectWorld.delete"), I18n.format("selectWorld.deleteQuestion"), () -> {
            ISaveFormat saveFormat = mc.getSaveLoader();
            saveFormat.flushCache();
            saveFormat.deleteWorldDirectory(summary.getFileName());
            reloadSaves();
            mc.displayGuiScreen(this);
        })));
        screen.addButton(I18n.format("legacy.menu.copySave"), () -> mc.displayGuiScreen(LegacyConfirmationScreen.confirm(this, I18n.format("legacy.menu.copySave"), I18n.format("legacy.menu.copySaveMessage"), () -> {
            copySave(summary.getFileName());
            reloadSaves();
            mc.displayGuiScreen(this);
        })));
        return screen;
    }

    private void copySave(String fileName) {
        File saves = new File(mc.gameDir, "saves");
        String target = fileName;
        for (int i = 1; new File(saves, target).exists(); i++) target = fileName + " (" + i + ")";
        try {
            FileUtils.copyDirectory(new File(saves, fileName), new File(saves, target), file -> !file.getName().equals("session.lock"));
        } catch (IOException exception) {
            Legacy4J.LOGGER.error("Failed to copy world {}", fileName, exception);
        }
    }

    private GuiScreen createServerOptions(int index) {
        ServerData server = servers.getServerData(index);
        LegacyConfirmationScreen screen = new LegacyConfirmationScreen(this, I18n.format("legacy.menu.server_options"), I18n.format("legacy.menu.server_options_message"), 137, 108);
        screen.addButton(I18n.format("gui.cancel"), screen::close);
        screen.addButton(I18n.format("legacy.menu.join_game"), () -> connect(server));
        screen.addButton(I18n.format("addServer.title"), () -> editServer(index));
        screen.addButton(I18n.format("selectServer.delete"), () -> mc.displayGuiScreen(LegacyConfirmationScreen.confirm(this, I18n.format("selectServer.delete"), I18n.format("selectServer.deleteQuestion"), () -> {
            servers.removeServerData(index);
            servers.saveServerList();
            buildServerList();
            mc.displayGuiScreen(this);
        })));
        return screen;
    }

    private void joinWorld(WorldSummary summary) {
        if (summary.askToOpenWorld()) {
            mc.displayGuiScreen(new GuiYesNo((result, id) -> {
                if (result) loadWorld(summary);
                else mc.displayGuiScreen(this);
            }, I18n.format("selectWorld.versionQuestion"), I18n.format("selectWorld.versionWarning", summary.getVersionName()), I18n.format("selectWorld.versionJoinButton"), I18n.format("gui.cancel"), 0));
        } else loadWorld(summary);
    }

    private void loadWorld(WorldSummary summary) {
        if (mc.getSaveLoader().canLoadWorld(summary.getFileName())) FMLClientHandler.instance().tryLoadExistingWorld(new GuiWorldSelection(this), summary);
    }

    private void addServer() {
        serverAction = ServerAction.ADD;
        editedServer = new ServerData(I18n.format("selectServer.defaultName"), "", false);
        mc.displayGuiScreen(new GuiScreenAddServer(this, editedServer));
    }

    private void editServer(int index) {
        ServerData server = servers.getServerData(index);
        serverAction = ServerAction.EDIT;
        editedIndex = index;
        editedServer = new ServerData(server.serverName, server.serverIP, false);
        editedServer.copyFrom(server);
        mc.displayGuiScreen(new GuiScreenAddServer(this, editedServer));
    }

    private void directConnect() {
        serverAction = ServerAction.DIRECT;
        editedServer = new ServerData(I18n.format("selectServer.defaultName"), "", false);
        mc.displayGuiScreen(new GuiScreenServerList(this, editedServer));
    }

    private void connect(ServerData server) {
        FMLClientHandler.instance().connectToServer(this, server);
    }

    @Override
    public void confirmClicked(boolean result, int id) {
        ServerAction action = serverAction;
        serverAction = null;
        if (result && action == ServerAction.DIRECT) {
            connect(editedServer);
            return;
        }
        if (result && action == ServerAction.ADD) {
            servers.addServerData(editedServer);
            servers.saveServerList();
            buildServerList();
        } else if (result && action == ServerAction.EDIT) {
            ServerData server = servers.getServerData(editedIndex);
            server.serverName = editedServer.serverName;
            server.serverIP = editedServer.serverIP;
            server.copyFrom(editedServer);
            servers.saveServerList();
            buildServerList();
        }
        mc.displayGuiScreen(this);
    }

    @Override
    public void updateScreen() {
        if (lanServerList.getWasUpdated()) {
            lanServers = lanServerList.getLanServers();
            lanServerList.setWasNotUpdated();
            buildServerList();
            if (tabList.getSelected() == JOIN) layoutList();
        }
        pinger.pingPendingNetworks();
    }

    @Override
    public void onGuiClosed() {
        if (lanServerDetector != null) {
            lanServerDetector.interrupt();
            lanServerDetector = null;
        }
        pinger.clearPendingNetworks();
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
        if (mouseButton == 0) {
            if (tabList.mouseClicked(mouseX, mouseY)) {
                layoutList();
                return;
            }
            for (GuiButton button : buttonList) {
                if (button instanceof LegacyListButton && button.mousePressed(mc, mouseX, mouseY)) {
                    button.playPressSound(mc.getSoundHandler());
                    ((LegacyListButton) button).onClick(mouseX, mouseY);
                    return;
                }
            }
        }
        super.mouseClicked(mouseX, mouseY, mouseButton);
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) {
        int tab = tabList.getSelected();
        if (keyCode == Keyboard.KEY_ESCAPE) mc.displayGuiScreen(parent);
        else if (keyCode == Keyboard.KEY_LBRACKET || keyCode == Keyboard.KEY_LEFT) {
            if (tabList.cycle(-1)) layoutList();
        } else if (keyCode == Keyboard.KEY_RBRACKET || keyCode == Keyboard.KEY_RIGHT) {
            if (tabList.cycle(1)) layoutList();
        } else if (keyCode == Keyboard.KEY_UP) moveSelection(-1);
        else if (keyCode == Keyboard.KEY_DOWN) moveSelection(1);
        else if (keyCode == Keyboard.KEY_RETURN || keyCode == Keyboard.KEY_NUMPADENTER || keyCode == Keyboard.KEY_SPACE) activateSelected();
        else if (keyCode == Keyboard.KEY_F5) refresh();
        else if (keyCode == Keyboard.KEY_O) openOptions();
        else if (keyCode == Keyboard.KEY_X && tab == JOIN) directConnect();
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        tooltip = null;
        boolean sd = LegacyRenderUtil.isSD();
        LegacyRenderUtil.renderDefaultBackground(this, false);
        tabList.renderUnselected(fontRenderer);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        LegacyRenderUtil.renderPanel(panelX, panelY, panelWidth, panelHeight, sd);
        tabList.renderSelected(fontRenderer);
        GlStateManager.enableBlend();
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        if (sd) LegacyRenderUtil.blitNineSlice(SQUARE_RECESSED_PANEL, panelX + 9, panelY + 9, panelWidth - 18, panelHeight - 18, 66, 66, 8, 8, 8, 8, 2.75f);
        else LegacyRenderUtil.blitNineSlice(PANEL_RECESS, panelX + 9, panelY + 9, panelWidth - 18, panelHeight - 18, 48, 48, 8, 8, 8, 8, 2.0f);
        super.drawScreen(mouseX, mouseY, partialTicks);
        GlStateManager.enableBlend();
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        int arrowY = panelY + panelHeight - 23;
        if (scroll[tabList.getSelected()] > 0) LegacyRenderUtil.blit(SCROLL_UP, panelX + panelWidth - 44, arrowY, 13, 7);
        if (canScrollDown) LegacyRenderUtil.blit(SCROLL_DOWN, panelX + panelWidth - 28, arrowY, 13, 7);
        String hint = getControlHint();
        if (!hint.isEmpty()) fontRenderer.drawStringWithShadow(hint, 16, height - 20, 0xFFFFFF);
        if (tooltip != null) drawHoveringText(Arrays.asList(tooltip.split("\n")), mouseX, mouseY);
    }

    private String getControlHint() {
        List<String> hints = new ArrayList<>();
        LegacyListButton button = getSelectedButton();
        if (button instanceof SaveButton) hints.add("[O] " + I18n.format("legacy.menu.save_options"));
        else if (button instanceof ServerButton) hints.add("[O] " + I18n.format("legacy.menu.server_options"));
        if (tabList.getSelected() == JOIN) hints.add("[X] " + I18n.format("selectServer.direct"));
        return String.join("   ", hints);
    }

    private static void drawSheetIcon(int x, int y, int size, float u, float v) {
        Gui.drawScaledCustomSizeModalRect(x, y, u, v, 32, 32, size, size, 256.0f, 256.0f);
    }

    private class IconButton extends LegacyListButton {
        private final ResourceLocation icon;
        private final Runnable action;

        private IconButton(String message, ResourceLocation icon, Runnable action) {
            super(message);
            this.icon = icon;
            this.action = action;
        }

        @Override
        protected void renderIcon(Minecraft minecraft, int iconX, int iconY, int size) {
            minecraft.getTextureManager().bindTexture(icon);
            Gui.drawScaledCustomSizeModalRect(iconX, iconY, 0.0f, 0.0f, 16, 16, size, size, 16.0f, 16.0f);
        }

        @Override
        public void onClick(int mouseX, int mouseY) {
            select(this);
            onPress();
        }

        @Override
        public void onPress() {
            action.run();
        }
    }

    private class SaveButton extends LegacyListButton {
        private final WorldSummary summary;
        private final ResourceLocation iconLocation;
        private boolean hasIcon;

        private SaveButton(WorldSummary summary, int index) {
            super(summary.getDisplayName() == null || summary.getDisplayName().isEmpty() ? I18n.format("selectWorld.world") + " " + (index + 1) : summary.getDisplayName());
            this.summary = summary;
            this.iconLocation = new ResourceLocation("worlds/" + summary.getFileName() + "/icon");
            Minecraft minecraft = Minecraft.getMinecraft();
            File file = minecraft.getSaveLoader().getFile(summary.getFileName(), "icon.png");
            minecraft.getTextureManager().deleteTexture(iconLocation);
            if (file == null || !file.isFile()) return;
            try {
                minecraft.getTextureManager().loadTexture(iconLocation, new DynamicTexture(ImageIO.read(file)));
                hasIcon = true;
            } catch (IOException | RuntimeException exception) {
                Legacy4J.LOGGER.error("Invalid icon for world {}", summary.getFileName(), exception);
            }
        }

        @Override
        protected void renderIcon(Minecraft minecraft, int iconX, int iconY, int size) {
            minecraft.getTextureManager().bindTexture(hasIcon ? iconLocation : UNKNOWN_SERVER);
            Gui.drawModalRectWithCustomSizedTexture(iconX, iconY, 0.0f, 0.0f, size, size, size, size);
        }

        @Override
        protected void renderIconHighlight(Minecraft minecraft, int mouseX, int mouseY, int iconX, int iconY, int size) {
            super.renderIconHighlight(minecraft, mouseX, mouseY, iconX, iconY, size);
            boolean hoverIcon = isMouseOverIcon(mouseX, mouseY);
            float v = hoverIcon ? 32.0f : 0.0f;
            minecraft.getTextureManager().bindTexture(WORLD_SELECTION);
            if (!summary.markVersionInList()) {
                drawSheetIcon(iconX, iconY, size, 0.0f, v);
                return;
            }
            drawSheetIcon(iconX, iconY, size, 32.0f, v);
            if (summary.askToOpenWorld()) {
                drawSheetIcon(iconX, iconY, size, 96.0f, v);
                if (hoverIcon) tooltip = TextFormatting.RED + I18n.format("selectWorld.tooltip.fromNewerVersion1") + "\n" + TextFormatting.RED + I18n.format("selectWorld.tooltip.fromNewerVersion2");
            } else {
                drawSheetIcon(iconX, iconY, size, 64.0f, v);
                if (hoverIcon) tooltip = TextFormatting.GOLD + I18n.format("selectWorld.tooltip.snapshot1") + "\n" + TextFormatting.GOLD + I18n.format("selectWorld.tooltip.snapshot2");
            }
        }

        @Override
        public void onClick(int mouseX, int mouseY) {
            if (isMouseOverIcon(mouseX, mouseY) || selected) onPress();
            else select(this);
        }

        @Override
        public void onPress() {
            joinWorld(summary);
        }
    }

    private class ServerButton extends LegacyListButton {
        private final int index;
        private final ServerData server;
        private final ResourceLocation iconLocation;
        private String iconData;
        private boolean hasIcon;

        private ServerButton(int index) {
            super(servers.getServerData(index).serverName);
            this.index = index;
            this.server = servers.getServerData(index);
            this.iconLocation = new ResourceLocation("servers/" + server.serverIP + "/icon");
        }

        @Override
        public void drawButton(Minecraft minecraft, int mouseX, int mouseY, float delta) {
            if (!server.pinged) {
                server.pinged = true;
                server.pingToServer = -2L;
                server.serverMOTD = "";
                server.populationInfo = "";
                PING_EXECUTOR.submit(() -> {
                    try {
                        pinger.ping(server);
                    } catch (UnknownHostException exception) {
                        server.pingToServer = -1L;
                        server.serverMOTD = TextFormatting.DARK_RED + I18n.format("multiplayer.status.cannot_resolve");
                    } catch (Exception exception) {
                        server.pingToServer = -1L;
                        server.serverMOTD = TextFormatting.DARK_RED + I18n.format("multiplayer.status.cannot_connect");
                    }
                });
            }
            super.drawButton(minecraft, mouseX, mouseY, delta);
            boolean incompatible = server.version != PROTOCOL_VERSION;
            String status = incompatible ? TextFormatting.DARK_RED + server.gameVersion : server.populationInfo;
            int statusWidth = fontRenderer.getStringWidth(status);
            fontRenderer.drawString(status, x + width - statusWidth - 15 - 2, y + 3, 0x808080);
            int iconU = 0;
            int level;
            String statusTooltip;
            String players = null;
            if (incompatible) {
                level = 5;
                statusTooltip = I18n.format(server.version > PROTOCOL_VERSION ? "multiplayer.status.client_out_of_date" : "multiplayer.status.server_out_of_date");
                players = server.playerList;
            } else if (server.pingToServer != -2L) {
                level = server.pingToServer < 0L ? 5 : server.pingToServer < 150L ? 0 : server.pingToServer < 300L ? 1 : server.pingToServer < 600L ? 2 : server.pingToServer < 1000L ? 3 : 4;
                if (server.pingToServer < 0L) statusTooltip = I18n.format("multiplayer.status.no_connection");
                else {
                    statusTooltip = server.pingToServer + "ms";
                    players = server.playerList;
                }
            } else {
                iconU = 1;
                level = (int) (Minecraft.getSystemTime() / 100L + index * 2L & 7L);
                if (level > 4) level = 8 - level;
                statusTooltip = I18n.format("multiplayer.status.pinging");
            }
            GlStateManager.enableBlend();
            GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
            minecraft.getTextureManager().bindTexture(Gui.ICONS);
            Gui.drawModalRectWithCustomSizedTexture(x + width - 15, y + 3, iconU * 10, 176 + level * 8, 10, 8, 256.0f, 256.0f);
            int relativeX = mouseX - x;
            int relativeY = mouseY - y;
            if (relativeY < 2 || relativeY > 10) return;
            if (relativeX >= width - 15 && relativeX <= width - 5) tooltip = statusTooltip;
            else if (players != null && relativeX >= width - statusWidth - 17 && relativeX <= width - 17) tooltip = players;
        }

        @Override
        protected void renderMessage(FontRenderer font, int color) {
            font.drawStringWithShadow(displayString, x + getMessageOffset(), y + 3, color);
            if (height < 30) return;
            String motd = FMLClientHandler.instance().fixDescription(server.serverMOTD);
            List<String> lines = font.listFormattedStringToWidth(motd, Math.max(width - 36, font.getStringWidth(motd) / 2 + 20));
            GlStateManager.pushMatrix();
            GlStateManager.translate(x + 35, y + 10, 0.0f);
            GlStateManager.scale(2.0f / 3.0f, 2.0f / 3.0f, 1.0f);
            for (int i = 0; i < Math.min(2, lines.size()); i++) font.drawString(lines.get(i), 0, font.FONT_HEIGHT * i + 2, 0x808080);
            GlStateManager.popMatrix();
        }

        @Override
        protected void renderIcon(Minecraft minecraft, int iconX, int iconY, int size) {
            String data = server.getBase64EncodedIconData();
            if (data != null && !data.equals(iconData)) {
                iconData = data;
                hasIcon = loadIcon(minecraft, data);
                if (!hasIcon) server.setBase64EncodedIconData(null);
                servers.saveServerList();
            }
            minecraft.getTextureManager().bindTexture(hasIcon ? iconLocation : UNKNOWN_SERVER);
            Gui.drawModalRectWithCustomSizedTexture(iconX, iconY, 0.0f, 0.0f, size, size, size, size);
        }

        private boolean loadIcon(Minecraft minecraft, String data) {
            try {
                BufferedImage image = ImageIO.read(new ByteArrayInputStream(Base64.getMimeDecoder().decode(data)));
                minecraft.getTextureManager().deleteTexture(iconLocation);
                minecraft.getTextureManager().loadTexture(iconLocation, new DynamicTexture(image));
                return true;
            } catch (IOException | RuntimeException exception) {
                Legacy4J.LOGGER.error("Invalid icon for server {} ({})", server.serverName, server.serverIP, exception);
                return false;
            }
        }

        @Override
        protected void renderIconHighlight(Minecraft minecraft, int mouseX, int mouseY, int iconX, int iconY, int size) {
            super.renderIconHighlight(minecraft, mouseX, mouseY, iconX, iconY, size);
            int relativeX = mouseX - iconX;
            int relativeY = mouseY - iconY;
            int half = size / 2;
            boolean overIcon = relativeY >= 0 && relativeY < size;
            minecraft.getTextureManager().bindTexture(SERVER_SELECTION);
            drawSheetIcon(iconX, iconY, size, 0.0f, overIcon && relativeX >= half && relativeX < size ? 32.0f : 0.0f);
            if (index > 0) drawSheetIcon(iconX, iconY, size, 96.0f, relativeX >= 0 && relativeX < half && relativeY >= 0 && relativeY < half ? 32.0f : 0.0f);
            if (index < servers.countServers() - 1) drawSheetIcon(iconX, iconY, size, 64.0f, relativeX >= 0 && relativeX < half && relativeY >= half && relativeY < size ? 32.0f : 0.0f);
        }

        @Override
        public void onClick(int mouseX, int mouseY) {
            int relativeX = mouseX - x - getIconPos();
            int relativeY = mouseY - y - getIconPos();
            int half = getIconSize() / 2;
            boolean leftHalf = relativeX >= 0 && relativeX < half;
            if (index > 0 && leftHalf && relativeY >= 0 && relativeY < half) swap(index - 1);
            else if (index < servers.countServers() - 1 && leftHalf && relativeY >= half && relativeY < getIconSize()) swap(index + 1);
            else if (isMouseOverIcon(mouseX, mouseY) || selected) onPress();
            else select(this);
        }

        private void swap(int target) {
            servers.swapServers(index, target);
            buildServerList();
            selectedIndex[JOIN] = target + 1;
            layoutList();
        }

        @Override
        public void onPress() {
            connect(server);
        }
    }

    private class LanButton extends LegacyListButton {
        private final LanServerInfo server;

        private LanButton(LanServerInfo server) {
            super(server.getServerMotd());
            this.server = server;
        }

        @Override
        protected void renderMessage(FontRenderer font, int color) {
            int messageX = x + getMessageOffset();
            int messageY = y + 3;
            font.drawString(I18n.format("lanServer.title"), messageX, messageY, 0xFFFFFF);
            font.drawString(server.getServerMotd(), messageX, messageY + 11, 0x808080);
            font.drawString(mc.gameSettings.hideServerAddress ? I18n.format("selectServer.hiddenAddress") : server.getServerIpPort(), messageX, messageY + 20, 0x303030);
        }

        @Override
        public void onClick(int mouseX, int mouseY) {
            if (selected) onPress();
            else select(this);
        }

        @Override
        public void onPress() {
            connect(new ServerData(server.getServerMotd(), server.getServerIpPort(), true));
        }
    }

    private class ScanningButton extends LegacyListButton {
        private ScanningButton() {
            super(I18n.format("lanServer.scanning"));
            enabledWhen(() -> false);
            enabled = false;
        }

        @Override
        protected void renderIcon(Minecraft minecraft, int iconX, int iconY, int size) {
            LegacyRenderUtil.drawGenericLoading(iconX, iconY, (size - 2) / 3, 1);
        }

        @Override
        protected void renderIconHighlight(Minecraft minecraft, int mouseX, int mouseY, int iconX, int iconY, int size) {
        }

        @Override
        public void onClick(int mouseX, int mouseY) {
        }

        @Override
        public void onPress() {
        }
    }
}
