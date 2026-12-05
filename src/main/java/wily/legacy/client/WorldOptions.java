package wily.legacy.client;

import java.util.LinkedHashMap;
import java.util.Map;

public class WorldOptions {
    public static final String[] GAME_RULES = {"doFireTick", "doDaylightCycle", "doWeatherCycle", "keepInventory", "doMobSpawning", "mobGriefing", "doMobLoot", "doTileDrops", "naturalRegeneration", "legacyStarterMap"};
    public final Map<String, Boolean> gameRules = new LinkedHashMap<>();
    public String seed = "";
    public boolean amplified;
    public boolean superflat;
    public boolean largeBiomes;
    public boolean generateStructures = true;
    public boolean bonusChest;
    public boolean allowCheats;
    public boolean cheatsChanged;
    public boolean pvp = true;
    public boolean hardcore;

    public void setAllowCheats(boolean allowCheats) {
        this.allowCheats = allowCheats;
        cheatsChanged = true;
    }

    public boolean getGameRule(String rule) {
        return gameRules.getOrDefault(rule, !rule.equals("keepInventory"));
    }

    public void toggleGameRule(String rule) {
        gameRules.put(rule, !getGameRule(rule));
    }
}
