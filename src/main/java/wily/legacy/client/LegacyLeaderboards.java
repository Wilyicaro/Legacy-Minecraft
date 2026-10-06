package wily.legacy.client;

import com.google.common.util.concurrent.ThreadFactoryBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.ToIntFunction;
import net.minecraft.block.Block;
import net.minecraft.client.AnvilConverterException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.stats.IStatType;
import net.minecraft.stats.StatBase;
import net.minecraft.stats.StatList;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.storage.ISaveFormat;
import net.minecraft.world.storage.WorldInfo;
import net.minecraft.world.storage.WorldSummary;
import wily.legacy.Legacy4J;

public final class LegacyLeaderboards {
    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor(new ThreadFactoryBuilder().setNameFormat("Legacy Leaderboards").setDaemon(true).build());
    private static final Map<String, Listing> LISTINGS = new HashMap<>();
    private static final int TOP_LIMIT = 100;
    private static final int PAGE_SIZE = 25;
    private static final int AROUND_WINDOW = 5;
    private static final long FETCH_COOLDOWN = 900000L;
    private static final long RETRY_COOLDOWN = 60000L;

    private LegacyLeaderboards() {
    }

    public enum Difficulty {
        PEACEFUL, EASY, NORMAL, HARD, HARDCORE;

        public String getDisplayName() {
            return I18n.format(this == HARDCORE ? "selectWorld.gameMode.hardcore" : EnumDifficulty.byId(ordinal()).getTranslationKey());
        }
    }

    public static final class Column {
        public final String key;
        public final String name;
        public final ItemStack item;
        public final ResourceLocation sprite;
        private final IStatType type;
        private final ToIntFunction<Map<String, Integer>> localValue;

        private Column(String key, String name, ItemStack item, ResourceLocation sprite, IStatType type, ToIntFunction<Map<String, Integer>> localValue) {
            this.key = key;
            this.name = name;
            this.item = item;
            this.sprite = sprite;
            this.type = type;
            this.localValue = localValue;
        }

        public boolean hasIcon() {
            return sprite != null || !item.isEmpty();
        }

        public String format(long value) {
            return type.format((int) Math.max(Integer.MIN_VALUE, Math.min(Integer.MAX_VALUE, value)));
        }
    }

    public static final class Board {
        public final String id;
        public final String name;
        public final List<Column> columns = new ArrayList<>();

        private Board(String id) {
            this.id = id;
            this.name = I18n.format(id);
        }

        public boolean supports(Difficulty difficulty) {
            return difficulty != Difficulty.PEACEFUL || !id.equals("legacy.menu.leaderboard.kills");
        }

        private void add(String key, StatBase stat, IStatType type, String name, ItemStack item, ResourceLocation sprite) {
            columns.add(new Column(key, name, item, sprite, type, stats -> stat == null ? 0 : stats.getOrDefault(stat.statId, 0)));
        }
    }

    public static final class Row {
        public final int rank;
        public final String name;
        private final Map<String, Long> values;

        private Row(int rank, String name, Map<String, Long> values) {
            this.rank = rank;
            this.name = name;
            this.values = values;
        }

        public long getValue(Column column) {
            return values.getOrDefault(column.key, 0L);
        }
    }

    public static final class Listing {
        public final List<Row> rows = new ArrayList<>();
        public int totalEntries;
        public boolean loading;
        private final String boardId;
        private final boolean aroundMe;
        private String nextCursor = "";
        private boolean hasMore;
        private long nextFetch;
        private long nextPage;

        private Listing(String boardId, boolean aroundMe) {
            this.boardId = boardId;
            this.aroundMe = aroundMe;
        }
    }

    private static final class Page {
        private final List<Row> rows = new ArrayList<>();
        private int totalEntries;
        private boolean hasMore;
        private String nextCursor = "";
    }

    public static List<Board> createBoards() {
        Board farming = new Board("legacy.menu.leaderboard.farming");
        String[] farmingIds = {"egg", "wheat", "brown_mushroom", "red_mushroom", "sugar_cane", "milk_bucket", "pumpkin"};
        Item[] farmingItems = {Items.EGG, Items.WHEAT, Item.getItemFromBlock(Blocks.BROWN_MUSHROOM), Item.getItemFromBlock(Blocks.RED_MUSHROOM), Items.REEDS, Items.MILK_BUCKET, Item.getItemFromBlock(Blocks.PUMPKIN)};
        for (int i = 0; i < farmingItems.length; i++) {
            ItemStack stack = new ItemStack(farmingItems[i]);
            farming.add("minecraft:picked_up|minecraft:" + farmingIds[i], StatList.getObjectsPickedUpStats(farmingItems[i]), StatBase.simpleStatType, stack.getDisplayName(), stack, null);
        }
        Board mining = new Board("legacy.menu.leaderboard.mining_blocks");
        for (Block block : new Block[]{Blocks.DIRT, Blocks.COBBLESTONE, Blocks.SAND, Blocks.STONE, Blocks.GRAVEL, Blocks.CLAY, Blocks.OBSIDIAN}) {
            ItemStack stack = new ItemStack(block);
            mining.add("minecraft:mined|" + block.getRegistryName(), StatList.getBlockStats(block), StatBase.simpleStatType, stack.getDisplayName(), stack, null);
        }
        Board kills = new Board("legacy.menu.leaderboard.kills");
        for (String entity : new String[]{"zombie", "skeleton", "creeper", "spider", "zombie_pigman", "slime"}) {
            boolean pigman = entity.equals("zombie_pigman");
            ResourceLocation id = new ResourceLocation(entity);
            EntityList.EntityEggInfo egg = EntityList.ENTITY_EGGS.get(id);
            kills.add("minecraft:killed|minecraft:" + (pigman ? "zombified_piglin" : entity), egg == null ? null : egg.killEntityStat, StatBase.simpleStatType, I18n.format("entity." + EntityList.getTranslationName(id) + ".name"), ItemStack.EMPTY, icon("entity/" + (pigman ? "legacy_zombified_piglin" : entity)));
            if (entity.equals("spider")) kills.add("minecraft:custom|legacy:skeleton_jockey", null, StatBase.simpleStatType, I18n.format("legacy.menu.leaderboard.skeleton_jockey"), ItemStack.EMPTY, icon("entity/skeleton_jockey"));
        }
        Board travelling = new Board("legacy.menu.leaderboard.travelling");
        travelling.add("minecraft:custom|minecraft:walk_one_cm", StatList.WALK_ONE_CM, StatBase.distanceStatType, name(StatList.WALK_ONE_CM), ItemStack.EMPTY, icon("lce/travel/walk_one_cm"));
        travelling.add("minecraft:custom|minecraft:fall_one_cm", StatList.FALL_ONE_CM, StatBase.distanceStatType, name(StatList.FALL_ONE_CM), ItemStack.EMPTY, icon("lce/travel/fall_one_cm"));
        travelling.add("minecraft:custom|minecraft:minecart_one_cm", StatList.MINECART_ONE_CM, StatBase.distanceStatType, name(StatList.MINECART_ONE_CM), new ItemStack(Items.MINECART), null);
        travelling.add("minecraft:custom|minecraft:boat_one_cm", StatList.BOAT_ONE_CM, StatBase.distanceStatType, name(StatList.BOAT_ONE_CM), new ItemStack(Items.BOAT), null);
        Board general = new Board("stat.generalButton");
        general.add("minecraft:custom|minecraft:play_time", StatList.PLAY_ONE_MINUTE, StatBase.timeStatType, name(StatList.PLAY_ONE_MINUTE), ItemStack.EMPTY, null);
        general.columns.add(new Column("minecraft:custom|legacy:days_played", I18n.format("stat.legacy.days_played"), ItemStack.EMPTY, null, StatBase.simpleStatType, stats -> stats.getOrDefault(StatList.PLAY_ONE_MINUTE.statId, 0) / 24000));
        general.add("minecraft:custom|minecraft:time_since_death", StatList.TIME_SINCE_DEATH, StatBase.timeStatType, name(StatList.TIME_SINCE_DEATH), ItemStack.EMPTY, null);
        general.add("minecraft:custom|minecraft:time_since_rest", null, StatBase.timeStatType, I18n.format("stat.legacy.time_since_rest"), ItemStack.EMPTY, null);
        return Arrays.asList(farming, mining, kills, travelling, general);
    }

    private static ResourceLocation icon(String path) {
        return new ResourceLocation("legacy", "textures/gui/icon/leaderboards/" + path + ".png");
    }

    private static String name(StatBase stat) {
        return stat.getStatName().getUnformattedText();
    }

    public static Listing getListing(Board board, Difficulty difficulty, boolean aroundMe) {
        String boardId = board.id + "." + difficulty.name().toLowerCase(Locale.ROOT);
        Listing listing = LISTINGS.computeIfAbsent(boardId + (aroundMe ? "|around" : "|top"), key -> new Listing(boardId, aroundMe));
        if (!listing.loading && System.currentTimeMillis() >= listing.nextFetch) fetch(listing, true);
        return listing;
    }

    public static void requestNextPage(Listing listing) {
        if (!listing.loading && listing.hasMore && !listing.rows.isEmpty() && System.currentTimeMillis() >= listing.nextPage) fetch(listing, false);
    }

    private static void fetch(Listing listing, boolean first) {
        String endpoint = LegacyOptions.globalLeaderboardsEndpoint.trim();
        if (endpoint.isEmpty()) return;
        if (endpoint.endsWith("/")) endpoint = endpoint.substring(0, endpoint.length() - 1);
        StringBuilder address = new StringBuilder(endpoint).append("/leaderboards/board/").append(encode(listing.boardId)).append("?mode=").append(listing.aroundMe ? "around" : "top");
        if (listing.aroundMe) address.append("&playerUuid=").append(encode(EntityPlayer.getUUID(Minecraft.getMinecraft().getSession().getProfile()).toString())).append("&window=").append(AROUND_WINDOW);
        address.append("&limit=").append(first ? TOP_LIMIT : PAGE_SIZE);
        if (!first && !listing.nextCursor.isEmpty()) address.append("&cursor=").append(encode(listing.nextCursor));
        else if (!first) address.append("&afterRank=").append(listing.rows.get(listing.rows.size() - 1).rank);
        listing.loading = true;
        listing.nextFetch = System.currentTimeMillis() + FETCH_COOLDOWN;
        String boardId = listing.boardId;
        int expectedRows = first && listing.aroundMe ? AROUND_WINDOW * 2 + 1 : first ? TOP_LIMIT : PAGE_SIZE;
        EXECUTOR.submit(() -> {
            Page page = request(address.toString(), boardId, expectedRows);
            Minecraft.getMinecraft().addScheduledTask(() -> {
                listing.loading = false;
                if (page == null) {
                    if (first) listing.nextFetch = System.currentTimeMillis() + RETRY_COOLDOWN;
                    else listing.nextPage = System.currentTimeMillis() + RETRY_COOLDOWN;
                    return;
                }
                if (first) listing.rows.clear();
                listing.rows.addAll(page.rows);
                listing.totalEntries = page.totalEntries;
                listing.hasMore = page.hasMore && !page.rows.isEmpty();
                listing.nextCursor = page.nextCursor;
            });
        });
    }

    private static String encode(String value) {
        try {
            return URLEncoder.encode(value, "UTF-8");
        } catch (IOException exception) {
            return value;
        }
    }

    private static Page request(String address, String boardId, int expectedRows) {
        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) new URL(address).openConnection();
            connection.setConnectTimeout(10000);
            connection.setReadTimeout(20000);
            connection.setRequestProperty("User-Agent", "Legacy4J");
            connection.setRequestProperty("Accept", "application/json");
            int status = connection.getResponseCode();
            if (status < 200 || status >= 300) {
                Legacy4J.LOGGER.warn("Global leaderboard fetch for board {} failed with status {}", boardId, status);
                return null;
            }
            try (Reader reader = new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8)) {
                JsonObject root = new JsonParser().parse(reader).getAsJsonObject();
                Page page = new Page();
                if (root.has("entries") && root.get("entries").isJsonArray()) {
                    for (JsonElement element : root.getAsJsonArray("entries")) {
                        if (!element.isJsonObject()) continue;
                        JsonObject entry = element.getAsJsonObject();
                        Map<String, Long> values = new HashMap<>();
                        if (entry.has("statValues") && entry.get("statValues").isJsonObject()) {
                            for (Map.Entry<String, JsonElement> value : entry.getAsJsonObject("statValues").entrySet()) values.put(value.getKey(), number(value.getValue()));
                        }
                        page.rows.add(new Row((int) number(entry.get("rank")), entry.has("playerName") && entry.get("playerName").isJsonPrimitive() ? entry.get("playerName").getAsString() : "", values));
                    }
                }
                page.totalEntries = (int) number(root.get("totalEntries"));
                page.hasMore = root.has("hasMore") && root.get("hasMore").isJsonPrimitive() ? root.get("hasMore").getAsBoolean() : page.rows.size() >= expectedRows;
                page.nextCursor = root.has("nextCursor") && root.get("nextCursor").isJsonPrimitive() ? root.get("nextCursor").getAsString() : "";
                return page;
            }
        } catch (IOException | RuntimeException exception) {
            Legacy4J.LOGGER.warn("Failed to fetch global leaderboard board {}: {}", boardId, exception.toString());
            return null;
        } finally {
            if (connection != null) connection.disconnect();
        }
    }

    private static long number(JsonElement element) {
        if (element == null) return 0L;
        if (element.isJsonObject()) return number(element.getAsJsonObject().get("number"));
        return element.isJsonPrimitive() && element.getAsJsonPrimitive().isNumber() ? element.getAsLong() : 0L;
    }

    public static Row createLocalRow(Board board, Map<String, Integer> stats) {
        Map<String, Long> values = new HashMap<>();
        long total = 0L;
        for (Column column : board.columns) {
            int value = column.localValue.applyAsInt(stats);
            values.put(column.key, (long) value);
            total += value;
        }
        return total > 0L ? new Row(1, Minecraft.getMinecraft().getSession().getUsername(), values) : null;
    }

    public static Map<Difficulty, Map<String, Integer>> loadLocalStats() {
        Minecraft minecraft = Minecraft.getMinecraft();
        Map<Difficulty, Map<String, Integer>> totals = new EnumMap<>(Difficulty.class);
        for (Difficulty difficulty : Difficulty.values()) totals.put(difficulty, new HashMap<>());
        ISaveFormat saves = minecraft.getSaveLoader();
        String statsFile = "stats/" + EntityPlayer.getUUID(minecraft.getSession().getProfile()) + ".json";
        try {
            for (WorldSummary summary : saves.getSaveList()) {
                WorldInfo info = saves.getWorldInfo(summary.getFileName());
                File file = saves.getFile(summary.getFileName(), statsFile);
                if (info == null || !file.isFile()) continue;
                addStats(file, totals.get(info.isHardcoreModeEnabled() ? Difficulty.HARDCORE : Difficulty.values()[info.getDifficulty().getId()]));
            }
        } catch (AnvilConverterException exception) {
            Legacy4J.LOGGER.warn("Failed to scan save stats for leaderboards", exception);
        }
        return totals;
    }

    private static void addStats(File file, Map<String, Integer> totals) {
        try (Reader reader = Files.newBufferedReader(file.toPath())) {
            JsonObject root = new JsonParser().parse(reader).getAsJsonObject();
            for (Map.Entry<String, JsonElement> entry : root.entrySet()) {
                JsonElement value = entry.getValue();
                if (value.isJsonPrimitive() && value.getAsJsonPrimitive().isNumber()) totals.merge(entry.getKey(), value.getAsInt(), Integer::sum);
            }
        } catch (IOException | RuntimeException exception) {
            Legacy4J.LOGGER.warn("Failed to load stats from {}", file, exception);
        }
    }
}
