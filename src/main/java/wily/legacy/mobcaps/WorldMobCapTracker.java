package wily.legacy.mobcaps;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.entity.Entity;
import net.minecraft.world.World;

public final class WorldMobCapTracker {
    private final EnumMap<TrackedMobCap, Integer> bucketCounts = new EnumMap<>(TrackedMobCap.class);
    private final Map<Class<? extends Entity>, Integer> typeCounts = new HashMap<>();

    private WorldMobCapTracker() {
        for (TrackedMobCap cap : TrackedMobCap.values()) bucketCounts.put(cap, 0);
    }

    static WorldMobCapTracker scan(World world) {
        WorldMobCapTracker tracker = new WorldMobCapTracker();
        for (Entity entity : new ArrayList<>(world.loadedEntityList)) tracker.track(entity, 1);
        return tracker;
    }

    void track(Entity entity, int delta) {
        TrackedMobCap bucket = ConsoleMobCaps.bucketFor(entity.getClass());
        if (bucket == null) return;
        updateTypeCount(entity.getClass(), delta);
        updateBucketCount(bucket, delta);
        TrackedMobCap parentBucket = ConsoleMobCaps.parentBucketFor(entity.getClass());
        if (parentBucket != null) updateBucketCount(parentBucket, delta);
    }

    int count(TrackedMobCap cap) {
        return bucketCounts.getOrDefault(cap, 0);
    }

    int count(Class<? extends Entity> type) {
        return typeCounts.getOrDefault(type, 0);
    }

    private void updateTypeCount(Class<? extends Entity> type, int delta) {
        int updated = typeCounts.getOrDefault(type, 0) + delta;
        if (updated <= 0) typeCounts.remove(type);
        else typeCounts.put(type, updated);
    }

    private void updateBucketCount(TrackedMobCap cap, int delta) {
        bucketCounts.put(cap, Math.max(bucketCounts.getOrDefault(cap, 0) + delta, 0));
    }
}
