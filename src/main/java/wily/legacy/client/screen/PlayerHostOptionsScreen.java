package wily.legacy.client.screen;

import java.util.Arrays;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.integrated.IntegratedServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.GameType;
import wily.legacy.client.LegacyRenderUtil;
import wily.legacy.client.gui.LegacyPanelButton;
import wily.legacy.client.gui.LegacySlider;
import wily.legacy.client.gui.TickBox;
import wily.legacy.entity.LegacyTrust;

public class PlayerHostOptionsScreen extends LegacyOptionsScreen {
    private static final GameType[] GAME_TYPES = {GameType.SURVIVAL, GameType.CREATIVE, GameType.ADVENTURE, GameType.SPECTATOR};
    private final String name;
    private final int color;
    private int gameType;

    public PlayerHostOptionsScreen(GuiScreen parent, String name, int color) {
        super(parent);
        this.name = name;
        this.color = color;
    }

    private EntityPlayerMP getTarget() {
        IntegratedServer server = mc.getIntegratedServer();
        return server == null ? null : server.getPlayerList().getPlayerByUsername(name);
    }

    @Override
    protected void addOptions() {
        IntegratedServer server = mc.getIntegratedServer();
        EntityPlayerMP target = getTarget();
        if (server == null || target == null) return;
        boolean self = name.equals(mc.player.getName());
        gameType = Math.max(0, Arrays.asList(GAME_TYPES).indexOf(target.interactionManager.getGameType()));
        if (!LegacyTrust.isTrustEnabled(server) && !LegacyTrust.isFullAuthority(target)) {
            for (LegacyTrust.Permission permission : LegacyTrust.Permission.values()) {
                options.add(new TickBox(I18n.format("legacy.menu.host_options.player." + permission.option), () -> LegacyTrust.get(target, permission), () -> server.addScheduledTask(() -> LegacyTrust.set(target, permission, !LegacyTrust.get(target, permission)))));
            }
        }
        if (!self) options.add(new LegacyPanelButton(I18n.format("legacy.menu.host_options.player.kick"), () -> mc.displayGuiScreen(LegacyConfirmationScreen.confirm(this, I18n.format("legacy.menu.host_options.player.kick"), I18n.format("legacy.menu.host_options.player.kick.confirmation"), () -> {
            server.addScheduledTask(() -> {
                target.connection.disconnect(new TextComponentTranslation("multiplayer.disconnect.kicked"));
                EntityPlayerMP host = HostOptionsScreen.getHost(server);
                if (host != null) host.sendMessage(new TextComponentTranslation("legacy.menu.host_options.message.player_kicked", name));
            });
            mc.displayGuiScreen(parent);
        }))));
        options.add(new TickBox(I18n.format("legacy.menu.host_options.player.invisible"), () -> LegacyTrust.isHostInvisible(target), () -> server.addScheduledTask(() -> {
            boolean invisible = !LegacyTrust.isHostInvisible(target);
            LegacyTrust.setHostInvisible(target, invisible);
            notify(target, "invisible", invisible);
            notify(target, "invulnerable", invisible);
        })));
        if (target.interactionManager.getGameType().isSurvivalOrAdventure()) options.add(new TickBox(I18n.format("legacy.menu.host_options.player.mayFly"), () -> target.capabilities.allowFlying, () -> server.addScheduledTask(() -> {
            target.capabilities.allowFlying = !target.capabilities.allowFlying;
            if (!target.capabilities.allowFlying) target.capabilities.isFlying = false;
            target.sendPlayerAbilities();
            notify(target, "mayFly", target.capabilities.allowFlying);
        })));
        if (target.interactionManager.getGameType().isSurvivalOrAdventure()) options.add(new TickBox(I18n.format("legacy.menu.host_options.player.disableExhaustion"), () -> LegacyTrust.isExhaustionDisabled(target), () -> server.addScheduledTask(() -> {
            boolean disabled = !LegacyTrust.isExhaustionDisabled(target);
            LegacyTrust.setExhaustionDisabled(target, disabled);
            notify(target, "disableExhaustion", disabled);
        })));
        options.add(LegacySlider.ofInt(0, () -> GAME_TYPES.length - 1, () -> gameType, value -> {
            gameType = value;
            GameType type = GAME_TYPES[value];
            server.addScheduledTask(() -> {
                if (target.interactionManager.getGameType() == type) return;
                target.setGameType(type);
                if (!self) target.sendMessage(new TextComponentTranslation("legacy.menu.host_options.message.game_mode_changed"));
            });
        }, () -> I18n.format("selectWorld.gameMode") + ": " + I18n.format("selectWorld.gameMode." + GAME_TYPES[gameType].getName())));
        options.add(new LegacyPanelButton(I18n.format("legacy.menu.host_options.set_player_spawn"), () -> server.addScheduledTask(() -> {
            EntityPlayerMP host = HostOptionsScreen.getHost(server);
            if (host == null || host.dimension != target.dimension) return;
            BlockPos pos = host.getPosition();
            target.setSpawnPoint(pos, true);
            host.sendMessage(new TextComponentTranslation("legacy.menu.host_options.message.player_spawn", name, pos.getX(), pos.getY(), pos.getZ()));
        })).enabledWhen(() -> target.dimension == mc.player.dimension));
    }

    private static void notify(EntityPlayerMP target, String option, boolean enabled) {
        target.sendMessage(new TextComponentTranslation("legacy.menu.host_options.player." + option + (enabled ? ".enabled" : ".disabled")));
    }

    @Override
    protected boolean fitsContent() {
        return options.size() <= 7;
    }

    @Override
    protected int getHeaderHeight() {
        return 18;
    }

    @Override
    public void updateScreen() {
        if (getTarget() == null) mc.displayGuiScreen(parent);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float delta) {
        super.drawScreen(mouseX, mouseY, delta);
        PlayersScreen.drawPlayerIcon(getPanelX() + 7, getPanelY() + 5, 20, color);
        fontRenderer.drawString(name, getPanelX() + 31, getPanelY() + 12, LegacyRenderUtil.GRAY_TEXT);
    }
}
