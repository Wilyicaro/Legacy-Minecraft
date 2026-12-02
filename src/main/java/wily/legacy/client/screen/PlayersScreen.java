package wily.legacy.client.screen;

import com.mojang.authlib.GameProfile;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.integrated.IntegratedServer;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import wily.legacy.client.Legacy4JClient;
import wily.legacy.client.LegacyRenderUtil;
import wily.legacy.client.control.ControlTooltips;
import wily.legacy.client.gui.LegacyListButton;
import wily.legacy.client.control.ControllerScreen;
import wily.legacy.entity.PlayerIdentifiers;

public class PlayersScreen extends GuiScreen implements ControlTooltips.Provider, ControllerScreen {
    private static final ResourceLocation PLAYER_ICON = new ResourceLocation("legacy", "textures/gui/icon/map_player.png");
    private static final int PANEL_WIDTH = 250;
    private static final int PANEL_HEIGHT = 190;
    private static final int ROW_HEIGHT = 30;
    private static final int VISIBLE_ROWS = (PANEL_HEIGHT - 26) / ROW_HEIGHT;
    private final List<PlayerButton> players = new ArrayList<>();
    private final GuiScreen parent;
    private final Consumer<String> onPick;
    private GuiButton hostOptions;
    private int panelX;
    private int panelY;
    private int scroll;
    private float alpha = 0.5f;

    public PlayersScreen() {
        this(null, null);
    }

    public PlayersScreen(GuiScreen parent, Consumer<String> onPick) {
        this.parent = parent;
        this.onPick = onPick;
    }

    public static void drawPlayerIcon(int x, int y, int size, int color) {
        GlStateManager.color((color >> 16 & 255) / 255.0f, (color >> 8 & 255) / 255.0f, (color & 255) / 255.0f, 1.0f);
        LegacyRenderUtil.blit(PLAYER_ICON, x, y, size, size);
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
    }

    private List<GameProfile> playerProfiles() {
        List<GameProfile> profiles = new ArrayList<>();
        IntegratedServer server = mc.getIntegratedServer();
        if (server != null) {
            for (EntityPlayerMP player : server.getPlayerList().getPlayers()) {
                if (onPick == null || !player.getName().equals(mc.player.getName())) profiles.add(player.getGameProfile());
            }
        } else {
            for (NetworkPlayerInfo info : mc.getConnection().getPlayerInfoMap()) profiles.add(info.getGameProfile());
        }
        profiles.sort(Comparator.comparingInt(PlayersScreen::sortIndex).thenComparing(profile -> !profile.getName().equals(mc.player.getName())).thenComparing(GameProfile::getName, String.CASE_INSENSITIVE_ORDER));
        return profiles;
    }

    private static int sortIndex(GameProfile profile) {
        int index = PlayerIdentifiers.getIndex(profile.getId());
        return index >= 0 ? index : Integer.MAX_VALUE;
    }

    private boolean isHost() {
        return mc.isIntegratedServerRunning();
    }

    private void layout() {
        buttonList.clear();
        scroll = Math.max(0, Math.min(scroll, players.size() - VISIBLE_ROWS));
        for (int i = 0; i < players.size(); i++) {
            PlayerButton button = players.get(i);
            button.visible = i >= scroll && i < scroll + VISIBLE_ROWS;
            button.x = panelX + 10;
            button.y = panelY + 22 + (i - scroll) * ROW_HEIGHT;
            button.width = PANEL_WIDTH - 20;
            if (button.visible) buttonList.add(button);
        }
        if (isHost() && onPick == null) buttonList.add(hostOptions = new GuiButton(0, panelX, panelY - 36, PANEL_WIDTH, 20, I18n.format("legacy.menu.host_options")));
    }

    @Override
    public void initGui() {
        panelX = (width - PANEL_WIDTH) / 2;
        panelY = (height - PANEL_HEIGHT) / 2 + 20;
        players.clear();
        for (GameProfile profile : playerProfiles()) players.add(new PlayerButton(profile));
        layout();
    }

    @Override
    public void updateScreen() {
        if (playerProfiles().size() != players.size()) initGui();
    }

    @Override
    public void addControlTooltips(List<ControlTooltips.Entry> tooltips) {
        ControlTooltips.addSelect(tooltips, buttonList);
        tooltips.add(ControlTooltips.of(Keyboard.KEY_ESCAPE, "gui.back"));
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (keyCode == Keyboard.KEY_ESCAPE || parent == null && keyCode != 0 && keyCode == Legacy4JClient.keyHostOptions.getKeyCode()) mc.displayGuiScreen(parent);
        else super.keyTyped(typedChar, keyCode);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        if (mouseButton == 0) {
            for (PlayerButton button : players) {
                if (!button.visible || !button.mousePressed(mc, mouseX, mouseY)) continue;
                button.onClick(mouseX, mouseY);
                return;
            }
        }
        super.mouseClicked(mouseX, mouseY, mouseButton);
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button == hostOptions) mc.displayGuiScreen(new HostOptionsScreen(this));
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel == 0) return;
        scroll += wheel > 0 ? -1 : 1;
        layout();
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        boolean fade = false;
        for (PlayerButton button : players) fade |= button.visible && button.isMouseOver(mouseX, mouseY);
        alpha += ((fade ? 1.0f : 0.5f) - alpha) * Math.min(1.0f, partialTicks * 0.18f);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.color(1.0f, 1.0f, 1.0f, alpha);
        LegacyRenderUtil.renderPanel(panelX, panelY, PANEL_WIDTH, PANEL_HEIGHT, true);
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        fontRenderer.drawString(I18n.format("legacy.menu.players_invite"), panelX + 11, panelY + 8, LegacyRenderUtil.GRAY_TEXT);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    private class PlayerButton extends LegacyListButton {
        private final UUID id;

        private PlayerButton(GameProfile profile) {
            super(profile.getName());
            this.id = profile.getId();
        }

        private boolean isMouseOver(int mouseX, int mouseY) {
            return mouseX >= x && mouseY >= y && mouseX < x + width && mouseY < y + height;
        }

        @Override
        protected void renderIcon(Minecraft minecraft, int iconX, int iconY, int size) {
            drawPlayerIcon(iconX, iconY, size, PlayerIdentifiers.getVisualColor(id));
        }

        @Override
        protected void renderIconHighlight(Minecraft minecraft, int mouseX, int mouseY, int iconX, int iconY, int size) {
        }

        @Override
        public void onClick(int mouseX, int mouseY) {
            for (PlayerButton button : players) button.selected = button == this;
            if (onPick != null) {
                onPick.accept(displayString);
                mc.displayGuiScreen(parent);
            } else if (isHost()) {
                mc.displayGuiScreen(new PlayerHostOptionsScreen(PlayersScreen.this, displayString, PlayerIdentifiers.getVisualColor(id)));
            }
        }

        @Override
        public void onPress() {
        }
    }

    @Override
    public boolean scrollList(int direction) {
        int previous = scroll;
        scroll += direction;
        layout();
        return scroll != previous;
    }
}
