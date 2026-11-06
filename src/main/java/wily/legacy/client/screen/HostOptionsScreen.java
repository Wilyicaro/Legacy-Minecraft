package wily.legacy.client.screen;

import java.util.Arrays;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.play.server.SPacketSpawnPosition;
import net.minecraft.server.integrated.IntegratedServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.GameRules;
import net.minecraft.world.GameType;
import net.minecraft.world.WorldServer;
import net.minecraft.world.storage.WorldInfo;
import wily.legacy.client.gui.LegacyPanelButton;
import wily.legacy.client.gui.LegacySlider;
import wily.legacy.client.gui.TickBox;
import wily.legacy.entity.LegacyTrust;

public class HostOptionsScreen extends LegacyOptionsScreen {
    private static final String[] WEATHERS = {"clear", "rain", "thunder"};
    private static final GameType[] GAME_TYPES = {GameType.SURVIVAL, GameType.CREATIVE, GameType.ADVENTURE, GameType.SPECTATOR};
    private int weather;
    private int gameType;

    public HostOptionsScreen(GuiScreen parent) {
        super(parent);
    }

    @Override
    protected void addOptions() {
        IntegratedServer server = mc.getIntegratedServer();
        if (server == null) return;
        WorldInfo info = server.getWorld(0).getWorldInfo();
        weather = mc.world.isThundering() ? 2 : mc.world.isRaining() ? 1 : 0;
        gameType = Math.max(0, Arrays.asList(GAME_TYPES).indexOf(info.getGameType()));
        options.add(new TickBox(I18n.format("legacy.menu.selectWorld.trust_players"), () -> LegacyTrust.isTrustEnabled(server), () -> server.addScheduledTask(() -> LegacyTrust.setTrustEnabled(server, !LegacyTrust.isTrustEnabled(server)))));
        options.add(new TickBox(I18n.format("legacy.gamerule.player_vs_player"), server::isPVPEnabled, () -> server.setAllowPvp(!server.isPVPEnabled())));
        options.add(gameRule(server, "fire_spreads", "doFireTick"));
        options.add(gameRule(server, "daylight_cycle", "doDaylightCycle"));
        options.add(gameRule(server, "keep_inventory", "keepInventory"));
        options.add(gameRule(server, "mob_spawning", "doMobSpawning"));
        options.add(gameRule(server, "mob_griefing", "mobGriefing"));
        options.add(new LegacyPanelButton(I18n.format("legacy.menu.host_options.set_day"), () -> setTime(server, 1000, "legacy.menu.host_options.message.set_day")));
        options.add(new LegacyPanelButton(I18n.format("legacy.menu.host_options.set_night"), () -> setTime(server, 13000, "legacy.menu.host_options.message.set_night")));
        options.add(LegacySlider.ofInt(0, () -> 3, () -> mc.world.getDifficulty().getId(), value -> {
            mc.gameSettings.difficulty = EnumDifficulty.byId(value);
            mc.world.getWorldInfo().setDifficulty(mc.gameSettings.difficulty);
        }, () -> I18n.format("options.difficulty") + ": " + I18n.format(mc.world.getDifficulty().getTranslationKey())).enabledWhen(() -> !info.isHardcoreModeEnabled() && !info.isDifficultyLocked()));
        options.add(LegacySlider.ofInt(0, () -> GAME_TYPES.length - 1, () -> gameType, value -> {
            gameType = value;
            GameType type = GAME_TYPES[value];
            server.addScheduledTask(() -> {
                server.setGameType(type);
                if (server.getForceGamemode()) server.getPlayerList().getPlayers().forEach(player -> player.setGameType(type));
            });
        }, () -> I18n.format("selectWorld.gameMode") + ": " + I18n.format("selectWorld.gameMode." + GAME_TYPES[gameType].getName())));
        options.add(new LegacyPanelButton(I18n.format("legacy.menu.host_options.set_world_spawn"), () -> setWorldSpawn(server)));
        options.add(LegacySlider.ofInt(0, () -> WEATHERS.length - 1, () -> weather, value -> {
            weather = value;
            server.addScheduledTask(() -> {
                setWeather(server.getWorld(0).getWorldInfo(), WEATHERS[value]);
                message(server, "legacy.menu.host_options.message.weather." + WEATHERS[value]);
            });
        }, () -> I18n.format("soundCategory.weather") + ": " + I18n.format("legacy.weather_state." + WEATHERS[weather])));
        options.add(gameRule(server, "weather_cycle", "doWeatherCycle"));
        options.add(gameRule(server, "mob_loot", "doMobLoot"));
        options.add(gameRule(server, "tile_drops", "doTileDrops"));
        options.add(gameRule(server, "natural_regeneration", "naturalRegeneration"));
        options.add(new LegacyPanelButton(I18n.format("legacy.menu.host_options.teleport_player"), () -> pickPlayer(server, true)));
        options.add(new LegacyPanelButton(I18n.format("legacy.menu.host_options.teleport_me"), () -> pickPlayer(server, false)));
    }

    public static EntityPlayerMP getHost(IntegratedServer server) {
        return server.getPlayerList().getPlayerByUUID(Minecraft.getMinecraft().player.getUniqueID());
    }

    private static void message(IntegratedServer server, String key, Object... args) {
        EntityPlayerMP host = getHost(server);
        if (host != null) host.sendMessage(new TextComponentTranslation(key, args));
    }

    private void pickPlayer(IntegratedServer server, boolean toPlayer) {
        mc.displayGuiScreen(new PlayersScreen(this, name -> server.addScheduledTask(() -> {
            EntityPlayerMP host = getHost(server);
            EntityPlayerMP player = server.getPlayerList().getPlayerByUsername(name);
            if (host == null || player == null || host == player) return;
            if (toPlayer) teleport(host, player);
            else teleport(player, host);
            player.sendMessage(new TextComponentTranslation(toPlayer ? "legacy.menu.host_options.message.teleport.to_you" : "legacy.menu.host_options.message.teleport.to_them", host.getName()));
        })));
    }

    private static void teleport(EntityPlayerMP mover, EntityPlayerMP target) {
        if (mover.dimension != target.dimension) mover.changeDimension(target.dimension, (world, entity, yaw) -> entity.setLocationAndAngles(target.posX, target.posY, target.posZ, entity.rotationYaw, entity.rotationPitch));
        else mover.connection.setPlayerLocation(target.posX, target.posY, target.posZ, mover.rotationYaw, mover.rotationPitch);
    }

    private void setTime(IntegratedServer server, int time, String message) {
        server.addScheduledTask(() -> {
            for (WorldServer world : server.worlds) world.setWorldTime(time);
            message(server, message);
        });
    }

    private void setWorldSpawn(IntegratedServer server) {
        server.addScheduledTask(() -> {
            EntityPlayerMP host = getHost(server);
            if (host == null) return;
            BlockPos pos = host.getPosition();
            host.getEntityWorld().setSpawnPoint(pos);
            server.getPlayerList().sendPacketToAllPlayers(new SPacketSpawnPosition(pos));
            host.sendMessage(new TextComponentTranslation("legacy.menu.host_options.message.world_spawn", pos.getX(), pos.getY(), pos.getZ()));
        });
    }

    private static void setWeather(WorldInfo info, String weather) {
        int time = (300 + new Random().nextInt(600)) * 20;
        boolean clear = weather.equals("clear");
        info.setCleanWeatherTime(clear ? time : 0);
        info.setRainTime(clear ? 0 : time);
        info.setThunderTime(clear ? 0 : time);
        info.setRaining(!clear);
        info.setThundering(weather.equals("thunder"));
    }

    private TickBox gameRule(IntegratedServer server, String name, String rule) {
        GameRules rules = server.getWorld(0).getGameRules();
        return new TickBox(I18n.format("legacy.gamerule." + name), () -> rules.getBoolean(rule), () -> {
            String value = Boolean.toString(!rules.getBoolean(rule));
            server.addScheduledTask(() -> rules.setOrCreateGameRule(rule, value));
        });
    }
}
