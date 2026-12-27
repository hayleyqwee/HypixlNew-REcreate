package net.swofty.type.skyblockgeneric.market;

import net.kyori.adventure.nbt.BinaryTagIO;
import net.kyori.adventure.nbt.CompoundBinaryTag;
import net.minestom.server.MinecraftServer;
import net.swofty.commons.skyblock.auctions.AuctionCategories;
import net.swofty.commons.skyblock.item.ItemType;
import net.swofty.commons.skyblock.item.Rarity;
import net.swofty.commons.skyblock.item.attribute.attributes.ItemAttributePetData;
import net.swofty.type.skyblockgeneric.enchantment.EnchantmentType;
import net.swofty.type.skyblockgeneric.enchantment.SkyBlockEnchantment;
import net.swofty.type.skyblockgeneric.item.ConfigurableSkyBlockItem;
import net.swofty.type.skyblockgeneric.item.SkyBlockItem;
import net.swofty.type.skyblockgeneric.item.components.PetComponent;
import net.swofty.type.skyblockgeneric.item.components.HotPotatoableComponent;
import net.swofty.type.skyblockgeneric.SkyBlockGenericLoader;
import org.json.JSONArray;
import org.json.JSONObject;
import org.tinylog.Logger;
import org.yaml.snakeyaml.Yaml;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;

public final class SoloMarketData {
    private static final Path DIRECTORY = Path.of("configuration/skyblock/market-cache");
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    private static final AtomicBoolean REFRESHING = new AtomicBoolean();
    private static boolean enabled;
    private static int bazaarRefresh = 60, auctionRefresh = 300, maximumAge = 900;
    private static long bazaarFileTime, auctionFileTime;
    private static volatile long nextRefresh;
    private static volatile Snapshot snapshot = new Snapshot(0, Map.of(), 0, Map.of());

    private SoloMarketData() {}

    public static void initialize() {
        Path config = Path.of("configuration/skyblock/solo-market.yml");
        try {
            if (Files.exists(config)) {
                try (var reader = Files.newBufferedReader(config)) {
                    Map<String, Object> values = new Yaml().load(reader);
                    enabled = Boolean.TRUE.equals(values.get("enabled"));
                    bazaarRefresh = Math.max(60, ((Number) values.getOrDefault("bazaar-refresh-seconds", 60)).intValue());
                    auctionRefresh = Math.max(300, ((Number) values.getOrDefault("auction-refresh-seconds", 300)).intValue());
                    maximumAge = Math.max(60, ((Number) values.getOrDefault("maximum-data-age-seconds", 900)).intValue());
                }
            }
        } catch (Exception e) {
            Logger.error(e, "Cannot load solo-market.yml; solo market disabled");
            enabled = false;
        }
        if (!enabled) return;
        MinecraftServer.getSchedulerManager().buildTask(() -> {
                    if (!SkyBlockGenericLoader.getLoadedPlayers().isEmpty()) refresh();
                })
                .repeat(Duration.ofSeconds(60)).schedule();
    }

    public static boolean enabled() { return enabled; }
    public static Snapshot snapshot() { return snapshot; }

    public static boolean fresh(long updated, long now) {
        return updated > 0 && updated <= now + 60_000 && now - updated <= maximumAge * 1000L;
    }

    public static void refresh() {
        if (!enabled || System.currentTimeMillis() < nextRefresh || !REFRESHING.compareAndSet(false, true)) return;
        nextRefresh = System.currentTimeMillis() + 30_000;
        CompletableFuture.runAsync(() -> {
            try {
                Files.createDirectories(DIRECTORY);
                loadCaches();
                // All island servers share this directory. Only one process contacts the API at a time.
                try (var channel = FileChannel.open(DIRECTORY.resolve("refresh.lock"), StandardOpenOption.CREATE, StandardOpenOption.WRITE);
                     var lock = channel.tryLock()) {
                    if (lock == null) return;
                    refreshBazaar();
                    refreshAuctions();
                }
                loadCaches();
            } catch (Exception e) {
                Logger.warn("Solo market refresh failed: {}", e.getMessage());
            } finally {
                REFRESHING.set(false);
            }
        });
    }

    private static void refreshBazaar() {
        Path path = DIRECTORY.resolve("bazaar.json");
        try {
            Path attempt = DIRECTORY.resolve("bazaar-attempt");
            if (recentFile(path, bazaarRefresh) || recentFile(attempt, bazaarRefresh)) return;
            Files.writeString(attempt, "");
            JSONObject result = request("bazaar");
            parseProducts(result);
            writeCache(path, result);
        } catch (Exception e) {
            Logger.warn("Bazaar data unavailable: {}", e.getMessage());
        }
    }

    private static void refreshAuctions() {
        Path path = DIRECTORY.resolve("auctions.json");
        try {
            Path attempt = DIRECTORY.resolve("auction-attempt");
            if (recentFile(path, auctionRefresh) || recentFile(attempt, auctionRefresh)) return;
            Files.writeString(attempt, "");
            JSONObject first = request("auctions?page=0");
            long updated = first.getLong("lastUpdated");
            int pages = first.getInt("totalPages");
            if (pages < 1 || pages > 200) throw new IOException("Invalid auction page count");
            JSONArray auctions = first.getJSONArray("auctions");
            Set<String> ids = new HashSet<>();
            for (int i = 0; i < auctions.length(); i++) ids.add(auctions.getJSONObject(i).getString("uuid"));
            for (int start = 1; start < pages; start += 8) {
                List<CompletableFuture<JSONObject>> requests = new ArrayList<>();
                for (int page = start; page < Math.min(pages, start + 8); page++) {
                    int requestedPage = page;
                    requests.add(CompletableFuture.supplyAsync(() -> {
                        try { return request("auctions?page=" + requestedPage); }
                        catch (Exception e) { throw new java.util.concurrent.CompletionException(e); }
                    }));
                }
                CompletableFuture.allOf(requests.toArray(CompletableFuture[]::new)).join();
                for (int offset = 0; offset < requests.size(); offset++) {
                    JSONObject next = requests.get(offset).join();
                    if (next.getLong("lastUpdated") != updated || next.getInt("totalPages") != pages || next.getInt("page") != start + offset)
                        throw new IOException("Auction snapshot changed during download; keeping previous snapshot");
                    JSONArray items = next.getJSONArray("auctions");
                    for (int i = 0; i < items.length(); i++) {
                        JSONObject item = items.getJSONObject(i);
                        if (!ids.add(item.getString("uuid"))) throw new IOException("Duplicate auction page");
                        auctions.put(item);
                    }
                }
            }
            if (auctions.length() != first.getInt("totalAuctions")) throw new IOException("Incomplete auction snapshot");
            JSONObject result = new JSONObject().put("lastUpdated", updated).put("auctions", auctions);
            writeCache(path, result);
        } catch (Exception e) {
            Logger.warn("Auction data unavailable: {}", e.getMessage());
        }
    }

    private static JSONObject request(String endpoint) throws IOException, InterruptedException {
        var request = HttpRequest.newBuilder(URI.create("https://api.hypixel.net/v2/skyblock/" + endpoint))
                .timeout(Duration.ofSeconds(20)).header("User-Agent", "HypixelRecreation-SoloMarket/1.0").GET().build();
        var response = HTTP.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) throw new IOException("Hypixel HTTP " + response.statusCode());
        JSONObject json = new JSONObject(response.body());
        if (!json.optBoolean("success")) throw new IOException("Hypixel returned unsuccessful response");
        if (!fresh(json.getLong("lastUpdated"), System.currentTimeMillis())) throw new IOException("Hypixel returned stale data");
        return json;
    }

    private static boolean recentFile(Path path, int seconds) throws IOException {
        return Files.exists(path) && System.currentTimeMillis() - Files.getLastModifiedTime(path).toMillis() < seconds * 1000L;
    }

    private static void writeCache(Path path, JSONObject json) throws IOException {
        Path temporary = Files.createTempFile(DIRECTORY, "snapshot-", ".tmp");
        try {
            Files.writeString(temporary, json.toString());
            try { Files.move(temporary, path, java.nio.file.StandardCopyOption.ATOMIC_MOVE, java.nio.file.StandardCopyOption.REPLACE_EXISTING); }
            catch (java.nio.file.AtomicMoveNotSupportedException ignored) {
                Files.move(temporary, path, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }
        } finally { Files.deleteIfExists(temporary); }
    }

    private static void loadCaches() throws IOException {
        Path bazaar = DIRECTORY.resolve("bazaar.json"), auctions = DIRECTORY.resolve("auctions.json");
        try {
            if (Files.exists(bazaar) && Files.getLastModifiedTime(bazaar).toMillis() != bazaarFileTime) {
                JSONObject json = new JSONObject(Files.readString(bazaar));
                Map<ItemType, Product> products = parseProducts(json);
                Snapshot previous = snapshot;
                snapshot = new Snapshot(json.getLong("lastUpdated"), products, previous.auctionUpdated(), previous.auctions());
                bazaarFileTime = Files.getLastModifiedTime(bazaar).toMillis();
            }
        } catch (Exception e) { Logger.warn("Cannot read Bazaar cache: {}", e.getMessage()); }
        try {
            if (Files.exists(auctions) && Files.getLastModifiedTime(auctions).toMillis() != auctionFileTime) {
                JSONObject json = new JSONObject(Files.readString(auctions));
                Map<String, Auction> listings = new HashMap<>();
                JSONArray items = json.getJSONArray("auctions");
                for (int i = 0; i < items.length(); i++) {
                    JSONObject raw = items.getJSONObject(i);
                    if (raw.getLong("end") <= System.currentTimeMillis()) continue;
                    try {
                        SkyBlockItem item = decodeAuctionItem(raw.getString("item_bytes"));
                        long price = raw.getLong("starting_bid");
                        if (price <= 0) continue;
                        String id = raw.getString("uuid");
                        listings.put(id, new Auction(id, raw.getString("item_name"), raw.optString("category"), price,
                                raw.getLong("end"), item.toUnderstandable().serialize(), item.getAttributeHandler().getPotentialType(),
                                raw.optBoolean("bin"), raw.optLong("highest_bid_amount"), raw.optJSONArray("bids") == null ? 0 : raw.getJSONArray("bids").length()));
                    } catch (Exception ignored) {
                        // Unsupported attributes must never turn an upgraded listing into a plain purchased item.
                    }
                }
                Snapshot previous = snapshot;
                snapshot = new Snapshot(previous.bazaarUpdated(), previous.products(), json.getLong("lastUpdated"), Map.copyOf(listings));
                auctionFileTime = Files.getLastModifiedTime(auctions).toMillis();
                Logger.info("Solo market: {} supported listings from {} auctions", listings.size(), items.length());
            }
        } catch (Exception e) { Logger.warn("Cannot read Auction cache: {}", e.getMessage()); }
    }

    static Map<ItemType, Product> parseProducts(JSONObject json) {
        Map<ItemType, Product> products = new EnumMap<>(ItemType.class);
        JSONObject raw = json.getJSONObject("products");
        for (String id : raw.keySet()) {
            ItemType type = itemType(id);
            if (type == null || ConfigurableSkyBlockItem.getFromID(type.name()) == null) continue;
            JSONObject product = raw.getJSONObject(id);
            JSONObject status = product.getJSONObject("quick_status");
            // Hypixel names these by the instant action: buy_summary contains asks, sell_summary contains bids.
            products.put(type, new Product(type, levels(product.getJSONArray("buy_summary"), true),
                    levels(product.getJSONArray("sell_summary"), false), status.optDouble("sellMovingWeek", 0),
                    status.optDouble("buyMovingWeek", 0)));
        }
        return Map.copyOf(products);
    }

    private static List<Level> levels(JSONArray array, boolean ascending) {
        Map<Double, Long> combined = new HashMap<>();
        for (int i = 0; i < array.length(); i++) {
            JSONObject entry = array.getJSONObject(i);
            double price = entry.getDouble("pricePerUnit");
            long amount = entry.getLong("amount");
            if (!Double.isFinite(price) || price <= 0 || amount <= 0) throw new IllegalArgumentException("Invalid market depth");
            combined.merge(price, amount, Math::addExact);
        }
        List<Level> levels = combined.entrySet().stream().map(e -> new Level(e.getKey(), e.getValue())).collect(java.util.stream.Collectors.toCollection(ArrayList::new));
        levels.sort(ascending ? Comparator.comparingDouble(Level::price) : Comparator.comparingDouble(Level::price).reversed());
        return List.copyOf(levels);
    }

    static ItemType itemType(String id) {
        return ItemType.get(switch (id) {
            case "LOG" -> "OAK_LOG";
            case "LOG:1" -> "SPRUCE_LOG";
            case "LOG:2" -> "BIRCH_LOG";
            case "LOG:3" -> "JUNGLE_LOG";
            case "LOG_2" -> "ACACIA_LOG";
            case "LOG_2:1" -> "DARK_OAK_LOG";
            case "INK_SACK" -> "INK_SAC";
            case "INK_SACK:3" -> "COCOA_BEANS";
            case "INK_SACK:4" -> "LAPIS_LAZULI";
            case "ENCHANTED_INK_SACK" -> "ENCHANTED_INK_SAC";
            case "RAW_FISH:1" -> "RAW_SALMON";
            case "RAW_FISH:2" -> "TROPICAL_FISH";
            case "RAW_FISH:3" -> "PUFFERFISH";
            case "PORK" -> "RAW_PORKCHOP";
            case "RABBIT" -> "RAW_RABBIT";
            case "ENCHANTED_RABBIT" -> "ENCHANTED_RAW_RABBIT";
            case "CARROT_ITEM" -> "CARROT";
            case "POTATO_ITEM" -> "POTATO";
            case "NETHER_STALK" -> "NETHER_WART";
            case "ENCHANTED_NETHER_STALK" -> "ENCHANTED_NETHER_WART";
            case "NETHER_STALK_DISTILLATE" -> "NETHER_WART_DISTILLATE";
            case "WATER_LILY" -> "LILY_PAD";
            case "ENCHANTED_WATER_LILY" -> "ENCHANTED_LILY_PAD";
            case "MELON" -> "MELON_SLICE";
            case "HAY_BLOCK" -> "HAY_BALE";
            case "ENCHANTED_HAY_BLOCK" -> "ENCHANTED_HAY_BALE";
            case "ENCHANTED_HUGE_MUSHROOM_1" -> "ENCHANTED_BROWN_MUSHROOM_BLOCK";
            case "ENCHANTED_HUGE_MUSHROOM_2" -> "ENCHANTED_RED_MUSHROOM_BLOCK";
            case "SULPHUR" -> "GUNPOWDER";
            case "SULPHUR_ORE" -> "SULPHUR";
            case "EXP_BOTTLE" -> "EXPERIENCE_BOTTLE";
            case "SNOW_BALL" -> "SNOWBALL";
            case "RED_ROSE" -> "POPPY";
            case "TITANIUM_ORE" -> "TITANIUM";
            default -> id;
        });
    }

    static SkyBlockItem decodeAuctionItem(String encoded) throws IOException {
        byte[] bytes = Base64.getDecoder().decode(encoded);
        CompoundBinaryTag root = BinaryTagIO.reader(2 * 1024 * 1024).read(new ByteArrayInputStream(bytes), BinaryTagIO.Compression.GZIP);
        var items = root.getList("i");
        if (items.size() != 1) throw new IllegalArgumentException("Invalid item count");
        CompoundBinaryTag stack = items.getCompound(0);
        CompoundBinaryTag extra = stack.getCompound("tag").getCompound("ExtraAttributes");
        String id = extra.getString("id");
        JSONObject pet = extra.getString("petInfo").isEmpty() ? null : new JSONObject(extra.getString("petInfo"));
        if (pet != null) id = pet.getString("type") + "_PET";
        ItemType type = itemType(id);
        if (type == null || ConfigurableSkyBlockItem.getFromID(type.name()) == null) throw new IllegalArgumentException("Unsupported item " + id);
        Set<String> supported = Set.of("id", "uuid", "timestamp", "originTag", "uid", "bossId", "spawnedFor", "donated_museum",
                "enchantments", "modifier", "rarity_upgrades", "hot_potato_count", "petInfo", "anvil_uses");
        for (String key : extra.keySet()) if (!supported.contains(key)) throw new IllegalArgumentException("Unsupported attribute " + key);
        if (extra.keySet().contains("donated_museum")) throw new IllegalArgumentException("Museum item");
        SkyBlockItem item = new SkyBlockItem(type);
        int amount = Byte.toUnsignedInt(stack.getByte("Count"));
        if (amount < 1 || amount > item.getItemStack().maxStackSize()) throw new IllegalArgumentException("Invalid stack size");
        item.setAmount(amount);
        var handler = item.getAttributeHandler();
        String modifier = extra.getString("modifier");
        if (!modifier.isEmpty()) handler.setReforge(modifier);
        int recombobulations = extra.getInt("rarity_upgrades");
        if (recombobulations < 0 || recombobulations > 1) throw new IllegalArgumentException("Unsupported rarity upgrade");
        if (recombobulations == 1) handler.setRecombobulated(true);
        CompoundBinaryTag enchants = extra.getCompound("enchantments");
        for (String name : enchants.keySet()) {
            EnchantmentType enchantment = EnchantmentType.valueOf(name.toUpperCase(Locale.ROOT));
            int level = enchants.getInt(name);
            if (level <= 0) throw new IllegalArgumentException("Invalid enchantment");
            handler.addEnchantment(new SkyBlockEnchantment(enchantment, level));
        }
        int potatoes = extra.getInt("hot_potato_count");
        if (potatoes < 0 || potatoes > 15) throw new IllegalArgumentException("Invalid potato count");
        if (potatoes > 0) {
            if (!item.hasComponent(HotPotatoableComponent.class)) throw new IllegalArgumentException("Unsupported potato upgrade");
            var data = handler.getHotPotatoBookData();
            data.setPotatoType(item.getComponent(HotPotatoableComponent.class).getPotatoType());
            data.addAmount(ItemType.HOT_POTATO_BOOK, Math.min(10, potatoes));
            if (potatoes > 10) data.addAmount(ItemType.FUMING_POTATO_BOOK, potatoes - 10);
        }
        if (pet != null) {
            if (!item.hasComponent(PetComponent.class)) throw new IllegalArgumentException("Unsupported pet");
            if (pet.optString("heldItem", "").length() > 0 || pet.optString("skin", "").length() > 0 || pet.optInt("candyUsed") > 0)
                throw new IllegalArgumentException("Unsupported pet upgrade");
            handler.setRarity(Rarity.valueOf(pet.getString("tier")));
            handler.setPetData(new ItemAttributePetData.PetData(pet.getDouble("exp"), null, null));
        }
        return item;
    }

    public record Level(double price, long amount) {}
    public record Product(ItemType type, List<Level> asks, List<Level> bids, double sellMovingWeek, double buyMovingWeek) {
        public double ask() { return asks.isEmpty() ? 0 : asks.getFirst().price(); }
        public double bid() { return bids.isEmpty() ? 0 : bids.getFirst().price(); }
    }
    public record Auction(String id, String name, String category, long price, long end, String item, ItemType type,
                          boolean bin, long highestBid, int bidCount) {
        public Auction(String id, String name, String category, long price, long end, String item, ItemType type) {
            this(id, name, category, price, end, item, type, true, 0, 0);
        }
        public Auction(String id, String name, String category, long price, long end, String item, ItemType type,
                       boolean bin, long highestBid) {
            this(id, name, category, price, end, item, type, bin, highestBid, 0);
        }
        public long minimumBid() { return highestBid > 0 ? Math.addExact(highestBid, 1) : price; }
        public AuctionCategories marketCategory() {
            return switch (category.toLowerCase(Locale.ROOT)) {
                case "weapon", "weapons" -> AuctionCategories.WEAPONS;
                case "armor", "armour" -> AuctionCategories.ARMOR;
                case "accessory", "accessories" -> AuctionCategories.ACCESSORIES;
                case "consumable", "consumables" -> AuctionCategories.CONSUMABLES;
                case "block", "blocks" -> AuctionCategories.BLOCKS;
                case "tool", "tools" -> AuctionCategories.TOOLS;
                default -> null;
            };
        }
    }
    public record Snapshot(long bazaarUpdated, Map<ItemType, Product> products, long auctionUpdated, Map<String, Auction> auctions) {}
}
