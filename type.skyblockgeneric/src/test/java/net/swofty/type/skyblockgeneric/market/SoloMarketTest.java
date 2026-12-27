package net.swofty.type.skyblockgeneric.market;

import net.kyori.adventure.nbt.BinaryTagIO;
import net.kyori.adventure.nbt.CompoundBinaryTag;
import net.kyori.adventure.nbt.ListBinaryTag;
import net.minestom.server.MinecraftServer;
import net.minestom.server.item.Material;
import net.swofty.commons.skyblock.item.ItemType;
import net.swofty.commons.skyblock.auctions.AuctionCategories;
import net.swofty.commons.skyblock.auctions.AuctionsFilter;
import net.swofty.commons.skyblock.auctions.AuctionsSorting;
import net.swofty.commons.skyblock.item.attribute.ItemAttribute;
import net.swofty.type.skyblockgeneric.item.ConfigurableSkyBlockItem;
import net.swofty.type.skyblockgeneric.item.SkyBlockItem;
import net.swofty.type.skyblockgeneric.bazaar.BazaarCategories;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.jupiter.api.*;

import java.io.ByteArrayOutputStream;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class SoloMarketTest {
    @BeforeAll
    static void initialize() {
        MinecraftServer.init();
        if (ItemAttribute.getPossibleAttributes().isEmpty()) ItemAttribute.registerItemAttributes();
        new ConfigurableSkyBlockItem("WHEAT", Material.WHEAT, List.of(), Map.of()).register();
        new ConfigurableSkyBlockItem("DIAMOND_SWORD", Material.DIAMOND_SWORD, List.of(), Map.of()).register();
    }

    @AfterAll
    static void stop() { MinecraftServer.stopCleanly(); }

    private SoloMarketData.Product product(double volume) {
        return new SoloMarketData.Product(ItemType.WHEAT,
                List.of(new SoloMarketData.Level(10, 2), new SoloMarketData.Level(12, 10)),
                List.of(new SoloMarketData.Level(8, 3), new SoloMarketData.Level(7, 9)), volume, volume);
    }

    @Test
    void instantBuyWalksAsksAndRespectsPreviouslyConsumedDepth() {
        var product = product(0);
        var first = SoloMarket.quote(product, true, 4, new JSONObject(), Double.MAX_VALUE);
        assertEquals(4, first.amount());
        assertEquals(44, first.total());
        var usage = new JSONObject();
        first.consumed().forEach(usage::put);
        var second = SoloMarket.quote(product, true, 2, usage, Double.MAX_VALUE);
        assertEquals(24, second.total());
    }

    @Test
    void instantSellWalksBidsAndAppliesExistingTax() {
        var quote = SoloMarket.quote(product(0), false, 5, new JSONObject(), Double.MIN_VALUE);
        assertEquals(38, quote.total());
        assertEquals(37.52, SoloMarket.netSale(quote.total()));
    }

    @Test
    void limitOrderNeverCrossesItsLimitAndReportsPartialLiquidity() {
        var buy = SoloMarket.quote(product(0), true, 8, new JSONObject(), 10);
        assertEquals(2, buy.amount());
        assertEquals(20, buy.total());
        var sell = SoloMarket.quote(product(0), false, 8, new JSONObject(), 8);
        assertEquals(3, sell.amount());
        assertEquals(24, sell.total());
    }

    @Test
    void bazaarCategoryFilterUsesTheExistingCategoryCatalogAndKeepsAllAsDefault() {
        var wheat = new SoloMarketData.Product(ItemType.WHEAT, List.of(), List.of(), 0, 0);
        var diamond = new SoloMarketData.Product(ItemType.DIAMOND, List.of(), List.of(), 0, 0);
        var snapshot = new SoloMarketData.Snapshot(1, Map.of(ItemType.WHEAT, wheat, ItemType.DIAMOND, diamond), 0, Map.of());

        assertEquals(2, SoloMarketView.bazaarProducts(snapshot, null, "", false).size());
        assertEquals(List.of(ItemType.WHEAT), SoloMarketView.bazaarProducts(snapshot, BazaarCategories.FARMING, "", false)
                .stream().map(SoloMarketData.Product::type).toList());
        assertTrue(SoloMarketView.bazaarProducts(snapshot, BazaarCategories.MINING, "", true).isEmpty());
    }

    @Test
    void auctionFiltersAndSortingUseCategoryBinStateAndBidCount() {
        long now = System.currentTimeMillis();
        String encoded = new SkyBlockItem(ItemType.DIAMOND_SWORD).toUnderstandable().serialize();
        var lowBin = new SoloMarketData.Auction("low", "Low", "weapon", 10, now + 10_000, encoded,
                ItemType.DIAMOND_SWORD, true, 0, 1);
        var highBid = new SoloMarketData.Auction("high", "High", "weapon", 30, now + 20_000, encoded,
                ItemType.DIAMOND_SWORD, false, 40, 4);
        var armor = new SoloMarketData.Auction("armor", "Armor", "armor", 5, now + 5_000, encoded,
                ItemType.DIAMOND_SWORD, true, 0, 0);
        var snapshot = new SoloMarketData.Snapshot(0, Map.of(), now,
                Map.of(lowBin.id(), lowBin, highBid.id(), highBid, armor.id(), armor));
        var state = new SoloMarketView.State(UUID.randomUUID(), SoloMarketView.Screen.AUCTIONS, "", 0, null,
                1, 0, null, null, 0, -1, null, null);

        var all = SoloMarketView.auctionListings(snapshot, new JSONObject(), state.withAuctionCategory(null), now);
        assertEquals(3, all.size());
        assertEquals(List.of("low", "high"), SoloMarketView.auctionListings(snapshot, new JSONObject(),
                state.withAuctionCategory(AuctionCategories.WEAPONS), now).stream().map(SoloMarketData.Auction::id).toList());
        assertEquals(List.of("high", "low"), SoloMarketView.auctionListings(snapshot, new JSONObject(),
                state.withAuctionCategory(AuctionCategories.WEAPONS).withAuctionSorting(AuctionsSorting.MOST_BIDS), now)
                .stream().map(SoloMarketData.Auction::id).toList());
        assertEquals(List.of("low"), SoloMarketView.auctionListings(snapshot, new JSONObject(),
                state.withAuctionCategory(AuctionCategories.WEAPONS).withAuctionFilter(AuctionsFilter.BIN_ONLY), now)
                .stream().map(SoloMarketData.Auction::id).toList());
        assertEquals("high", SoloMarketView.auctionListings(snapshot, new JSONObject(),
                state.withAuctionCategory(null).withAuctionSorting(AuctionsSorting.HIGHEST_BID), now).getFirst().id());
        assertEquals("armor", SoloMarketView.auctionListings(snapshot, new JSONObject(),
                state.withAuctionCategory(null).withAuctionSorting(AuctionsSorting.ENDING_SOON), now).getFirst().id());
        assertEquals(List.of("high"), SoloMarketView.auctionListings(snapshot, new JSONObject(),
                state.withAuctionCategory(null).withAuctionFilter(AuctionsFilter.AUCTIONS_ONLY), now).stream()
                .map(SoloMarketData.Auction::id).toList());
    }

    @Test
    void rejectsNonFiniteAndInvalidInputs() {
        for (int amount : new int[]{0, -1, 71_681})
            assertThrows(IllegalArgumentException.class, () -> SoloMarket.quote(product(0), true, amount, new JSONObject(), 10));
        assertThrows(IllegalArgumentException.class, () -> SoloMarket.quote(product(0), true, 1, new JSONObject(), Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> SoloMarket.money(Double.POSITIVE_INFINITY));
        assertThrows(IllegalArgumentException.class, () -> SoloMarket.money(-1));
    }

    @Test
    void apiSummaryNamesMapToTheCorrectSideAndSortLevels() {
        var raw = new JSONObject().put("products", new JSONObject().put("WHEAT", new JSONObject()
                .put("buy_summary", new JSONArray().put(level(12, 4)).put(level(10, 2)))
                .put("sell_summary", new JSONArray().put(level(7, 8)).put(level(8, 3)))
                .put("quick_status", new JSONObject())));
        var parsed = SoloMarketData.parseProducts(raw).get(ItemType.WHEAT);
        assertEquals(10, parsed.ask());
        assertEquals(8, parsed.bid());
    }

    @Test
    void legacyApiIdentifiersCannotConfuseGunpowderWithSulphurOrDifferentFish() {
        assertEquals(ItemType.GUNPOWDER, SoloMarketData.itemType("SULPHUR"));
        assertEquals(ItemType.SULPHUR, SoloMarketData.itemType("SULPHUR_ORE"));
        assertEquals(ItemType.RAW_SALMON, SoloMarketData.itemType("RAW_FISH:1"));
        assertEquals(ItemType.COCOA_BEANS, SoloMarketData.itemType("INK_SACK:3"));
        assertEquals(ItemType.EXPERIENCE_BOTTLE, SoloMarketData.itemType("EXP_BOTTLE"));
    }

    private JSONObject level(double price, int amount) {
        return new JSONObject().put("pricePerUnit", price).put("amount", amount);
    }

    private JSONObject order(boolean buy, int amount, double price, long previous) {
        return new JSONObject().put("id", UUID.randomUUID().toString()).put("type", "WHEAT")
                .put("buy", buy).put("price", price).put("amount", amount).put("remaining", amount)
                .put("items", 0).put("coins", 0).put("lastUpdated", previous).put("created", previous);
    }

    @Test
    void buyOrderReservesLimitValueButReturnsPriceImprovement() {
        long now = System.currentTimeMillis();
        JSONObject order = order(true, 4, 12, now - 60_000);
        JSONObject state = new JSONObject().put("orders", new JSONArray().put(order));
        SoloMarket.reconcile(state, snapshot(now, product(0)), now);
        assertEquals(0, order.getInt("remaining"));
        assertEquals(4, order.getInt("items"));
        assertEquals(4, order.getDouble("coins"));
        SoloMarket.reconcile(state, snapshot(now, product(0)), now);
        assertEquals(4, order.getInt("items"));
        assertEquals(4, order.getDouble("coins"));
    }

    @Test
    void multipleOrdersShareTheSameDepth() {
        long now = System.currentTimeMillis();
        JSONObject first = order(true, 2, 10, now - 60_000), second = order(true, 2, 10, now - 60_000);
        JSONObject state = new JSONObject().put("orders", new JSONArray().put(first).put(second));
        SoloMarket.reconcile(state, snapshot(now, product(0)), now);
        assertEquals(2, first.getInt("items"));
        assertEquals(0, second.getInt("items"));
        assertEquals(2, second.getInt("remaining"));
    }

    @Test
    void sellOrderAccruesCoinsWithTaxAndLeavesUnfilledRemainder() {
        long now = System.currentTimeMillis();
        JSONObject order = order(false, 5, 8, now - 60_000);
        JSONObject state = new JSONObject().put("orders", new JSONArray().put(order));
        SoloMarket.reconcile(state, snapshot(now, product(0)), now);
        assertEquals(2, order.getInt("remaining"));
        assertEquals(23.7, order.getDouble("coins"));
    }

    @Test
    void staleSnapshotDoesNotExecuteOrdersOrFabricateOfflineTrades() {
        long now = System.currentTimeMillis();
        JSONObject order = order(true, 4, 12, now - 2_000_000);
        JSONObject state = new JSONObject().put("orders", new JSONArray().put(order));
        SoloMarket.reconcile(state, snapshot(now - 1_000_000, product(1_000_000)), now);
        assertEquals(4, order.getInt("remaining"));
        assertEquals(0, order.getInt("items"));
    }

    @Test
    void passiveVolumeAccumulatesFractionsAndIsSharedAcrossOrders() {
        long now = System.currentTimeMillis();
        double halfPerMinute = 5040;
        JSONObject first = order(true, 2, 8.1, now - 60_000), second = order(true, 2, 8.1, now - 60_000);
        JSONObject state = new JSONObject().put("orders", new JSONArray().put(first).put(second));
        SoloMarket.reconcile(state, snapshot(now, product(halfPerMinute)), now);
        assertEquals(0, first.getInt("items") + second.getInt("items"));
        SoloMarket.reconcile(state, snapshot(now + 60_000, product(halfPerMinute)), now + 60_000);
        assertEquals(1, first.getInt("items") + second.getInt("items"));
    }

    @Test
    void expiredOrdersDoNotFillFromNewData() {
        long now = System.currentTimeMillis();
        JSONObject order = order(true, 4, 12, now - 8 * 86_400_000L);
        JSONObject state = new JSONObject().put("orders", new JSONArray().put(order));
        SoloMarket.reconcile(state, snapshot(now, product(1_000_000)), now);
        assertEquals(0, order.getInt("remaining"));
        assertEquals(0, order.getInt("items"));
        assertEquals(48, order.getDouble("coins"));
    }

    @Test
    void importedItemPreservesEnchantmentsAndRecombobulation() throws Exception {
        CompoundBinaryTag extra = CompoundBinaryTag.builder().putString("id", "DIAMOND_SWORD")
                .putInt("rarity_upgrades", 1).put("enchantments", CompoundBinaryTag.builder().putInt("sharpness", 5).build()).build();
        SkyBlockItem imported = SoloMarketData.decodeAuctionItem(encoded(extra));
        assertEquals(ItemType.DIAMOND_SWORD, imported.getAttributeHandler().getPotentialType());
        assertTrue(imported.getAttributeHandler().isRecombobulated());
        assertEquals(5, imported.getAttributeHandler().getEnchantments().findFirst().orElseThrow().level());
    }

    @Test
    void unsupportedUpgradeCannotBePurchasedAsAPlainItem() throws Exception {
        var extra = CompoundBinaryTag.builder().putString("id", "DIAMOND_SWORD").putInt("upgrade_level", 5).build();
        String encoded = encoded(extra);
        assertThrows(IllegalArgumentException.class, () -> SoloMarketData.decodeAuctionItem(encoded));
    }

    @Test
    void purchasedAuctionIdSurvivesStateSerialization() {
        JSONObject state = new JSONObject().put("bought", new JSONObject().put("abc", System.currentTimeMillis() + 500_000));
        assertTrue(SoloMarket.bought(new JSONObject(state.toString()), "abc"));
        assertFalse(SoloMarket.bought(state, "def"));
    }

    private SoloMarketData.Snapshot snapshot(long now, SoloMarketData.Product product) {
        return new SoloMarketData.Snapshot(now, Map.of(ItemType.WHEAT, product), 0, Map.of());
    }

    private String encoded(CompoundBinaryTag extra) throws Exception {
        var stack = CompoundBinaryTag.builder().putByte("Count", (byte) 1)
                .put("tag", CompoundBinaryTag.builder().put("ExtraAttributes", extra).build()).build();
        var root = CompoundBinaryTag.builder().put("i", ListBinaryTag.from(List.of(stack))).build();
        var output = new ByteArrayOutputStream();
        BinaryTagIO.writer().write(root, output, BinaryTagIO.Compression.GZIP);
        return Base64.getEncoder().encodeToString(output.toByteArray());
    }
}
