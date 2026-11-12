package wily.legacy.mobcaps;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.entity.Entity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.GameRules;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

public final class LegacyMobCaps {
    public static final String RULE = "legacyMobcapLimits";
    private static final int REFRESH_INTERVAL_TICKS = 20;
    private static final Map<World, WorldMobCapTracker> TRACKERS = new HashMap<>();
    private static int refreshTicks;

    private LegacyMobCaps() {
    }

    public static boolean isEnabled(World world) {
        GameRules rules = world.getGameRules();
        return !rules.hasRule(RULE) || rules.getBoolean(RULE);
    }

    static WorldMobCapTracker tracker(World world) {
        return TRACKERS.computeIfAbsent(world, WorldMobCapTracker::scan);
    }

    public static void handleEntityAdded(World world, Entity entity) {
        WorldMobCapTracker tracker = TRACKERS.get(world);
        if (tracker != null) tracker.track(entity, 1);
    }

    public static void handleEntityRemoved(World world, Entity entity) {
        WorldMobCapTracker tracker = TRACKERS.get(world);
        if (tracker != null) tracker.track(entity, -1);
    }

    @SubscribeEvent
    public static void onWorldLoad(WorldEvent.Load event) {
        World world = event.getWorld();
        if (world.isRemote || world.provider.getDimension() != 0) return;
        GameRules rules = world.getGameRules();
        if (!rules.hasRule(RULE)) rules.addGameRule(RULE, "true", GameRules.ValueType.BOOLEAN_VALUE);
    }

    @SubscribeEvent
    public static void onWorldUnload(WorldEvent.Unload event) {
        TRACKERS.remove(event.getWorld());
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || ++refreshTicks < REFRESH_INTERVAL_TICKS) return;
        refreshTicks = 0;
        MinecraftServer server = FMLCommonHandler.instance().getMinecraftServerInstance();
        if (server == null) return;
        for (WorldServer world : server.worlds) {
            if (isEnabled(world)) tracker(world);
            else TRACKERS.remove(world);
        }
    }
}
