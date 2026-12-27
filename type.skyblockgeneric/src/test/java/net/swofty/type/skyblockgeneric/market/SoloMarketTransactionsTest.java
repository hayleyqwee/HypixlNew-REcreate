package net.swofty.type.skyblockgeneric.market;

import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.event.inventory.InventoryPreClickEvent;
import net.minestom.server.event.player.PlayerMoveEvent;
import net.minestom.server.inventory.click.Click;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.inventory.Inventory;
import net.minestom.server.inventory.InventoryType;
import net.minestom.server.network.packet.server.SendablePacket;
import net.minestom.server.network.player.GameProfile;
import net.minestom.server.network.player.PlayerConnection;
import net.swofty.DataAPI;
import net.swofty.PlayerField;
import net.swofty.LinkedField;
import net.swofty.commons.data.SwoftyData;
import net.swofty.commons.skyblock.bazaar.SuccessfulBazaarTransaction;
import net.swofty.commons.skyblock.item.ItemType;
import net.swofty.commons.skyblock.item.attribute.ItemAttribute;
import net.swofty.commons.text.Text;
import net.swofty.type.generic.data.DataWriteQueue;
import net.swofty.type.generic.data.datapoints.DatapointDouble;
import net.swofty.type.generic.data.datapoints.DatapointString;
import net.swofty.type.generic.entity.drop.ItemPickup;
import net.swofty.type.generic.entity.drop.VanillaItemPickupHandler;
import net.swofty.type.generic.gui.inventory.HypixelInventoryGUI;
import net.swofty.type.generic.gui.inventory.item.GUIClickableItem;
import net.swofty.type.generic.user.HypixelPlayer;
import net.swofty.type.skyblockgeneric.bazaar.BazaarAwarder;
import net.swofty.type.skyblockgeneric.bazaar.BazaarConnector;
import net.swofty.type.skyblockgeneric.data.SkyBlockDataHandler;
import net.swofty.type.skyblockgeneric.data.datapoints.DatapointCompletedBazaarTransactions;
import net.swofty.type.skyblockgeneric.entity.DroppedItemEntityImpl;
import net.swofty.type.skyblockgeneric.event.actions.item.ActionPlayerItemPickup;
import net.swofty.type.skyblockgeneric.gui.inventories.GUIViewPlayerProfile;
import net.swofty.type.skyblockgeneric.gui.inventories.auction.GUIAuctionBrowser;
import net.swofty.type.skyblockgeneric.gui.inventories.auction.GUIAuctionHouse;
import net.swofty.type.skyblockgeneric.gui.inventories.auction.GUIAuctionViewItem;
import net.swofty.type.skyblockgeneric.gui.inventories.bazaar.GUIBazaarOrderCompletedOptions;
import net.swofty.type.skyblockgeneric.gui.inventories.bazaar.GUISpecialBazaar;
import net.swofty.type.skyblockgeneric.item.ConfigurableSkyBlockItem;
import net.swofty.type.skyblockgeneric.item.SkyBlockItem;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;
import net.swofty.type.generic.gui.v2.ViewLayout;
import net.swofty.type.generic.gui.v2.ViewNavigator;
import net.swofty.type.generic.gui.v2.ViewSession;
import net.swofty.type.generic.gui.v2.DefaultState;
import net.swofty.type.generic.gui.v2.context.ClickContext;
import net.swofty.type.generic.gui.v2.context.ViewContext;
import org.json.JSONObject;
import org.junit.jupiter.api.*;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import net.swofty.transaction.Transaction;
import net.swofty.transaction.TransactionConsumer;

import static org.junit.jupiter.api.Assertions.*;

class SoloMarketTransactionsTest {
    private final Map<String, Object> storage = new ConcurrentHashMap<>();
    private Object previousAccount, previousProfile, previousSnapshot;
    private TestPlayer player;
    private UUID profile;
    private boolean rejectCommit;

    @BeforeAll
    static void initialize() throws Exception {
        MinecraftServer.init();
        var messages = new Properties();
        try (var reader = Files.newBufferedReader(Path.of("configuration/i18n/en_US/gui/gui_bazaar.properties"))) {
            messages.load(reader);
        }
        Text.translationKeyLookup(messages::containsKey);
        if (ItemAttribute.getPossibleAttributes().isEmpty()) ItemAttribute.registerItemAttributes();
        new ConfigurableSkyBlockItem("WHEAT", Material.WHEAT, List.of(), Map.of()).register();
        new ConfigurableSkyBlockItem("BOOSTER_COOKIE", Material.COOKIE, List.of(), Map.of()).register();
        new ConfigurableSkyBlockItem("DIAMOND_SWORD", Material.DIAMOND_SWORD, List.of(), Map.of()).register();
    }

    @AfterAll
    static void stop() {
        Text.translationKeyLookup(_ -> false);
        MinecraftServer.stopCleanly();
    }

    @BeforeEach
    void setup() throws Exception {
        DataAPI store = (DataAPI) Proxy.newProxyInstance(DataAPI.class.getClassLoader(), new Class<?>[]{DataAPI.class}, (_, method, args) -> {
            if (method.getName().equals("transaction")) {
                Map<String, Object> staged = new HashMap<>();
                Transaction transaction = (Transaction) Proxy.newProxyInstance(Transaction.class.getClassLoader(), new Class<?>[]{Transaction.class}, (_, operation, fields) -> {
                    String key = args[0] + ":" + ((PlayerField<?>) fields[0]).fullKey();
                    if (operation.getName().equals("set")) { staged.put(key, fields[1]); return null; }
                    if (operation.getName().equals("get")) return storage.get(key);
                    throw new UnsupportedOperationException(operation.toString());
                });
                ((TransactionConsumer) args[1]).accept(transaction);
                if (rejectCommit) throw new IllegalStateException("Simulated storage failure");
                storage.putAll(staged);
                return null;
            }
            if (method.getName().equals("get") || method.getName().equals("set")) {
                String field = args[1] instanceof PlayerField<?> f ? f.fullKey() : ((LinkedField<?, ?>) args[1]).fullKey();
                String key = args[0] + ":" + field;
                if (method.getName().equals("get")) return storage.get(key);
                if (args[2] == null) storage.remove(key); else storage.put(key, args[2]);
                return null;
            }
            if (Set.of("load", "flush", "unload").contains(method.getName())) return null;
            throw new UnsupportedOperationException(method.toString());
        });
        previousAccount = field(SwoftyData.class, "account").get(null);
        previousProfile = field(SwoftyData.class, "profile").get(null);
        previousSnapshot = field(SoloMarketData.class, "snapshot").get(null);
        field(SwoftyData.class, "account").set(null, store);
        field(SwoftyData.class, "profile").set(null, store);
        long now = System.currentTimeMillis();
        var product = new SoloMarketData.Product(ItemType.WHEAT,
                List.of(new SoloMarketData.Level(10, 2), new SoloMarketData.Level(12, 10)),
                List.of(new SoloMarketData.Level(8, 30)), 0, 0);
        field(SoloMarketData.class, "snapshot").set(null, new SoloMarketData.Snapshot(now, Map.of(ItemType.WHEAT, product), now, Map.of()));
        player = new TestPlayer();
        profile = player.data.getCurrentProfileId();
        player.data.get(SkyBlockDataHandler.Data.COINS, DatapointDouble.class).deserializeValue("1000");
    }

    @AfterEach
    void restore() throws Exception {
        ViewNavigator.remove(player);
        DataWriteQueue.drainAll();
        field(SwoftyData.class, "account").set(null, previousAccount);
        field(SwoftyData.class, "profile").set(null, previousProfile);
        field(SoloMarketData.class, "snapshot").set(null, previousSnapshot);
    }

    @Test
    void purchaseConfirmationCannotBeReusedAfterSuccessButANewPurchaseAtTheSamePriceWorks() throws Exception {
        var view = new SoloMarketView();
        var confirm = openBuyConfirmation(view);
        var oldButton = savedConfirmButton(confirm);
        click(confirm, 11);
        click(confirm, 11);
        awaitMarket(view);
        assertEquals(990, player.getCoins());
        assertEquals(1, player.countItem(ItemType.WHEAT));
        assertEquals(10, SoloMarket.preview(player, ItemType.WHEAT, 1, true));
        oldButton.run();
        awaitMarket(view);
        assertEquals(990, player.getCoins());
        assertEquals(1, player.countItem(ItemType.WHEAT));

        var product = ViewNavigator.get(player).getCurrentSession();
        click(product, 10);
        var fresh = ViewNavigator.get(player).getCurrentSession();
        assertEquals(10, ((SoloMarketView.State) fresh.state()).total());
        click(fresh, 11);
        awaitMarket(view);
        assertEquals(980, player.getCoins());
        assertEquals(2, player.countItem(ItemType.WHEAT));
    }

    @Test
    void purchaseConfirmationCompetingClicksChargeOnce() throws Exception {
        var view = new SoloMarketView();
        var confirm = openBuyConfirmation(view);
        var start = new CyclicBarrier(2);
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            var first = executor.submit(() -> { start.await(5, TimeUnit.SECONDS); click(confirm, 11); return null; });
            var second = executor.submit(() -> { start.await(5, TimeUnit.SECONDS); click(confirm, 11); return null; });
            first.get(5, TimeUnit.SECONDS);
            second.get(5, TimeUnit.SECONDS);
        }
        awaitMarket(view);
        assertEquals(990, player.getCoins());
        assertEquals(1, player.countItem(ItemType.WHEAT));
    }

    @Test
    void purchaseConfirmationAfterCancelOrCloseCannotCharge() throws Exception {
        var view = new SoloMarketView();
        var confirm = openBuyConfirmation(view);
        var oldButton = savedConfirmButton(confirm);
        click(confirm, 15);
        assertTrue(confirm.isClosed());
        oldButton.run();
        awaitMarket(view);
        assertEquals(1000, player.getCoins());
        assertEquals(0, player.countItem(ItemType.WHEAT));

        var next = openBuyConfirmation(view);
        var afterClose = savedConfirmButton(next);
        next.close(ViewSession.CloseReason.SERVER_EXITED);
        afterClose.run();
        awaitMarket(view);
        assertEquals(1000, player.getCoins());
        assertEquals(0, player.countItem(ItemType.WHEAT));
    }

    @Test
    void purchaseConfirmationFromHistoryCannotReplayAnAcceptedTradeOrReplaceANewerMenu() throws Exception {
        var view = new SoloMarketView();
        var confirm = openBuyConfirmation(view);
        click(confirm, 11);
        var other = player.openView(view, SoloMarketView.State.root(player, SoloMarketView.Screen.BAZAAR));
        awaitMarket(view);
        var navigator = ViewNavigator.get(player);
        assertSame(other, navigator.getCurrentSession());
        assertTrue(navigator.pop());
        var restored = navigator.getCurrentSession();
        assertSame(confirm.state(), restored.state());
        click(restored, 11);
        awaitMarket(view);
        assertEquals(990, player.getCoins());
        assertEquals(1, player.countItem(ItemType.WHEAT));
    }

    @Test
    void purchaseConfirmationCannotBeReactivatedByFundingARejectedQuote() throws Exception {
        var view = new SoloMarketView();
        var confirm = openBuyConfirmation(view);
        var oldButton = savedConfirmButton(confirm);
        player.setCoins(0);
        click(confirm, 11);
        awaitMarket(view);
        assertEquals(0, player.getCoins());
        assertEquals(0, player.countItem(ItemType.WHEAT));
        player.setCoins(1000);
        oldButton.run();
        awaitMarket(view);
        assertEquals(1000, player.getCoins());
        assertEquals(0, player.countItem(ItemType.WHEAT));
        click(ViewNavigator.get(player).getCurrentSession(), 10);
        click(ViewNavigator.get(player).getCurrentSession(), 11);
        awaitMarket(view);
        assertEquals(990, player.getCoins());
        assertEquals(1, player.countItem(ItemType.WHEAT));
    }

    @Test
    void purchaseConfirmationAbandonedInHistoryRequiresANewQuote() throws Exception {
        var view = new SoloMarketView();
        var confirm = openBuyConfirmation(view);
        var navigator = ViewNavigator.get(player);
        player.openView(view, SoloMarketView.State.root(player, SoloMarketView.Screen.BAZAAR));
        assertTrue(confirm.isClosed());
        assertTrue(navigator.pop());
        var restored = navigator.getCurrentSession();
        click(restored, 11);
        awaitMarket(view);
        assertEquals(1000, player.getCoins());
        assertEquals(0, player.countItem(ItemType.WHEAT));
        click(restored, 48);
        assertEquals(SoloMarketView.Screen.PRODUCT, ((SoloMarketView.State) navigator.getCurrentSession().state()).screen());
    }

    @Test
    void purchaseConfirmationCompletesWithoutOverwritingANewerStateInTheSameInventory() throws Exception {
        var view = new SoloMarketView();
        var confirm = openBuyConfirmation(view);
        click(confirm, 11);
        var updated = confirm.state().withScreen(SoloMarketView.Screen.BAZAAR);
        confirm.setState(updated);
        awaitMarket(view);
        assertSame(confirm, ViewNavigator.get(player).getCurrentSession());
        assertSame(updated, confirm.state());
        assertEquals(990, player.getCoins());
        assertEquals(1, player.countItem(ItemType.WHEAT));
    }

    @Test
    void purchaseConfirmationRejectsThePreviousButtonWhenTheSameInventoryChangesState() throws Exception {
        var view = new SoloMarketView();
        var confirm = openBuyConfirmation(view);
        var oldButton = savedConfirmButton(confirm);
        confirm.setState(confirm.state().withScreen(SoloMarketView.Screen.PRODUCT));
        oldButton.run();
        awaitMarket(view);
        assertSame(confirm, ViewNavigator.get(player).getCurrentSession());
        assertEquals(1000, player.getCoins());
        assertEquals(0, player.countItem(ItemType.WHEAT));
    }

    private ViewSession<SoloMarketView.State> openBuyConfirmation(SoloMarketView view) {
        var product = player.openView(view, SoloMarketView.State.root(player, SoloMarketView.Screen.PRODUCT).withType(ItemType.WHEAT));
        click(product, 10);
        var session = ViewNavigator.get(player).getCurrentSession().context().session(SoloMarketView.State.class);
        assertEquals(SoloMarketView.Screen.CONFIRM, session.state().screen());
        assertEquals(SoloMarketView.Action.BUY, session.state().action());
        assertEquals(10, session.state().total());
        return session;
    }

    @SuppressWarnings("unchecked")
    private Runnable savedConfirmButton(ViewSession<SoloMarketView.State> session) throws Exception {
        var layout = (ViewLayout<SoloMarketView.State>) field(ViewSession.class, "cachedLayout").get(session);
        var handler = layout.components().get(11).onClick();
        var click = new ClickContext<>(11, new Click.Left(11), player, session.state());
        return () -> handler.accept(click, session.context());
    }

    private void click(ViewSession<?> session, int slot) {
        var event = new InventoryPreClickEvent(session.inventory(), player, new Click.Left(slot));
        session.onPreClickEvent(event);
        assertTrue(event.isCancelled());
    }

    private void awaitMarket(SoloMarketView view) throws Exception {
        var trading = (AtomicBoolean) field(SoloMarketView.class, "trading").get(view);
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (trading.get() && System.nanoTime() < deadline) {
            MinecraftServer.getSchedulerManager().processTick();
            Thread.sleep(1);
        }
        assertFalse(trading.get(), "The market transaction did not finish");
    }

    @Test
    void actualBuyChargesWeightedPriceAndAddsExactQuantity() {
        assertNull(SoloMarket.instant(player, profile, ItemType.WHEAT, 4, true, 44));
        assertEquals(956, player.getCoins());
        assertEquals(4, player.countItem(ItemType.WHEAT));
        assertEquals(24, SoloMarket.preview(player, ItemType.WHEAT, 2, true));
    }

    @Test
    void insufficientCoinsOrChangedPriceCannotChargeOrDeliver() {
        assertNotNull(SoloMarket.instant(player, profile, ItemType.WHEAT, 4, true, 40));
        assertEquals(1000, player.getCoins());
        assertEquals(0, player.countItem(ItemType.WHEAT));
        player.setCoins(1);
        assertNotNull(SoloMarket.instant(player, profile, ItemType.WHEAT, 4, true, 44));
        assertEquals(1, player.getCoins());
        assertEquals(0, player.countItem(ItemType.WHEAT));
    }

    @Test
    void fullInventoryCannotLoseCoinsOrSendItemsToStash() {
        for (int slot = 0; slot < 36; slot++) player.getInventory().setItemStack(slot, ItemStack.of(Material.STONE, 64));
        assertNotNull(SoloMarket.instant(player, profile, ItemType.WHEAT, 4, true, 44));
        assertEquals(1000, player.getCoins());
        assertEquals(0, player.countItem(ItemType.WHEAT));
    }

    @Test
    void buyOrderEscrowCanOnlyBeRefundedOnce() {
        assertNull(SoloMarket.placeOrder(player, profile, ItemType.WHEAT, 5, 8.1, true));
        assertEquals(959.5, player.getCoins());
        String id = SoloMarket.orders(player).getFirst().getString("id");
        assertNull(SoloMarket.claimOrder(player, profile, id, true));
        assertEquals(1000, player.getCoins());
        assertNotNull(SoloMarket.claimOrder(player, profile, id, true));
        assertEquals(1000, player.getCoins());
    }

    @Test
    void sellOrderReturnsOriginalQuantityWhenCancelled() {
        player.getInventory().setItemStack(0, new SkyBlockItem(ItemType.WHEAT, 10).getItemStack());
        assertNull(SoloMarket.placeOrder(player, profile, ItemType.WHEAT, 6, 12, false));
        assertEquals(4, player.countItem(ItemType.WHEAT));
        String id = SoloMarket.orders(player).getFirst().getString("id");
        assertNull(SoloMarket.claimOrder(player, profile, id, true));
        assertEquals(10, player.countItem(ItemType.WHEAT));
        assertEquals(1000, player.getCoins());
    }

    @Test
    void instantSellTakesOnlyUnmodifiedItemsAndPaysAfterTax() {
        player.getInventory().setItemStack(0, new SkyBlockItem(ItemType.WHEAT, 5).getItemStack());
        SkyBlockItem upgraded = new SkyBlockItem(ItemType.WHEAT, 2);
        upgraded.getAttributeHandler().setRecombobulated(true);
        player.getInventory().setItemStack(1, upgraded.getItemStack());
        assertEquals(5, SoloMarket.commodityAmount(player, ItemType.WHEAT));
        assertNull(SoloMarket.instant(player, profile, ItemType.WHEAT, 5, false, 39.5));
        assertEquals(1039.5, player.getCoins());
        assertEquals(2, player.countItem(ItemType.WHEAT));
        assertTrue(new SkyBlockItem(player.getInventory().getItemStack(1)).getAttributeHandler().isRecombobulated());
    }

    @Test
    void profileSwitchAndIronmanRefuseWithoutTouchingBalances() {
        assertNotNull(SoloMarket.instant(player, UUID.randomUUID(), ItemType.WHEAT, 1, true, 10));
        player.ironman();
        assertNotNull(SoloMarket.instant(player, profile, ItemType.WHEAT, 1, true, 10));
        assertEquals(1000, player.getCoins());
        assertEquals(0, player.countItem(ItemType.WHEAT));
    }

    @Test
    void ironmanOnlyBuysCookiesInstantly() throws Exception {
        var before = SoloMarketData.snapshot();
        var products = new HashMap<>(before.products());
        products.put(ItemType.BOOSTER_COOKIE, new SoloMarketData.Product(ItemType.BOOSTER_COOKIE,
                List.of(new SoloMarketData.Level(10, 6)), List.of(new SoloMarketData.Level(8, 6)), 0, 0));
        field(SoloMarketData.class, "snapshot").set(null,
                new SoloMarketData.Snapshot(before.bazaarUpdated(), products, before.auctionUpdated(), Map.of()));
        player.ironman();
        assertEquals(10, SoloMarket.preview(player, ItemType.BOOSTER_COOKIE, 1, true));
        assertNull(SoloMarket.instant(player, profile, ItemType.BOOSTER_COOKIE, 1, true, 10));
        assertNotNull(SoloMarket.instant(player, profile, ItemType.BOOSTER_COOKIE, 1, false, 7.9));
        assertNotNull(SoloMarket.placeOrder(player, profile, ItemType.BOOSTER_COOKIE, 1, 10, true));
        assertNotNull(SoloMarket.placeOrder(player, profile, ItemType.BOOSTER_COOKIE, 1, 10, false));
        assertEquals(990, player.getCoins());
        assertEquals(1, player.countItem(ItemType.BOOSTER_COOKIE));
        assertThrows(IllegalArgumentException.class, () -> SoloMarket.preview(player, ItemType.WHEAT, 1, true));
        assertThrows(IllegalArgumentException.class, () -> SoloMarket.preview(player, ItemType.BOOSTER_COOKIE, 1, false));

        var initial = SoloMarketView.State.root(player, SoloMarketView.Screen.BAZAAR);
        var cookie = initial.withScreen(SoloMarketView.Screen.PRODUCT).withType(ItemType.BOOSTER_COOKIE);
        assertEquals(Material.COOKIE, material(initial, 10));
        assertNotEquals(Material.BOOK, material(initial, 48));
        assertEquals(Material.GOLDEN_HORSE_ARMOR, material(cookie, 10));
        for (int slot : List.of(16, 28, 30, 32, 34)) assertEquals(Material.BLACK_STAINED_GLASS_PANE, material(cookie, slot));
    }

    @Test
    void ironmanBlocksDirectAccessToStaleMenusAndPendingAssets() {
        var item = new SkyBlockItem(ItemType.DIAMOND_SWORD);
        String encoded = item.toUnderstandable().serialize();
        player.setCoins(10_000);
        player.getInventory().setItemStack(0, item.getItemStack());
        assertNull(SoloMarket.sellAuction(player, profile, 0, encoded, 100));
        assertNull(SoloMarket.placeOrder(player, profile, ItemType.WHEAT, 5, 8.1, true));
        var order = SoloMarket.orders(player).getFirst().getString("id");
        var listing = SoloMarket.listings(player).getFirst().getString("id");
        var initial = SoloMarketView.State.root(player, SoloMarketView.Screen.BAZAAR);
        assertEquals(Material.BOOK, material(initial, 48));
        double escrow = player.getCoins();
        player.ironman();
        assertNotNull(SoloMarket.claimOrder(player, profile, order, true));
        assertNotNull(SoloMarket.claimListing(player, profile, listing));
        assertNotNull(SoloMarket.settle(player, profile));
        assertEquals(escrow, player.getCoins());
        assertEquals(0, player.countItem(ItemType.DIAMOND_SWORD));
        assertEquals(1, SoloMarket.orders(player).size());
        assertEquals(1, SoloMarket.listings(player).size());
        for (var screen : SoloMarketView.Screen.values()) {
            if (screen == SoloMarketView.Screen.BAZAAR) continue;
            assertEquals(Material.BARRIER, material(initial.withScreen(screen).withType(ItemType.WHEAT), 22));
        }
        assertEquals(Material.BARRIER, material(initial.withScreen(SoloMarketView.Screen.CONFIRM)
                .withType(ItemType.BOOSTER_COOKIE).withAction(SoloMarketView.Action.SELL), 22));
    }

    private Material material(SoloMarketView.State state, int slot) {
        var layout = new ViewLayout<SoloMarketView.State>(InventoryType.CHEST_6_ROW);
        var context = new ViewContext(player, new Inventory(InventoryType.CHEST_6_ROW, "Test"), null);
        new SoloMarketView().layout(layout, state, context);
        return layout.components().get(slot).render().apply(state, context).build().material();
    }

    @Test
    void ironmanConnectorRejectsRestrictedActionsBeforeAnyServiceRequest() {
        var connector = new BazaarConnector(player) {
            @Override public CompletableFuture<BazaarStatistics> getItemStatistics(ItemType itemType) {
                return CompletableFuture.completedFuture(new BazaarStatistics(0, 0, 0, 0, 0, 0));
            }
        };
        assertEquals("No sell offers available!", connector.instantBuy(ItemType.WHEAT, 1).join().message());
        player.ironman();
        assertEquals("No sell offers available!", connector.instantBuy(ItemType.BOOSTER_COOKIE, 1).join().message());
        for (var result : List.of(connector.instantBuy(ItemType.WHEAT, 1), connector.instantSell(ItemType.BOOSTER_COOKIE),
                connector.createBuyOrder(ItemType.BOOSTER_COOKIE, 10, 1), connector.createSellOrder(ItemType.WHEAT, 10, 1))) {
            assertFalse(result.join().success());
            assertTrue(result.join().message().contains("Ironman"));
        }
        assertEquals(1000, player.getCoins());
    }

    @Test
    void ironmanLegacyMarketDeliversOnlyPurchasedCookiesAndChecksProfile() {
        var completed = player.data.get(SkyBlockDataHandler.Data.COMPLETED_BAZAAR_TRANSACTIONS,
                DatapointCompletedBazaarTransactions.class).getValue();
        var buyer = new SuccessfulBazaarTransaction("WHEAT", player.getUuid(), profile, UUID.randomUUID(), UUID.randomUUID(),
                10, 10, 1, 0, 0, UUID.randomUUID(), UUID.randomUUID(), Instant.now());
        var seller = new SuccessfulBazaarTransaction("BOOSTER_COOKIE", UUID.randomUUID(), UUID.randomUUID(), player.getUuid(), profile,
                10, 10, 1, 0, 0, UUID.randomUUID(), UUID.randomUUID(), Instant.now());
        var cookie = new SuccessfulBazaarTransaction("BOOSTER_COOKIE", player.getUuid(), profile, UUID.randomUUID(), UUID.randomUUID(),
                10, 10, 6, 0, 0, UUID.randomUUID(), UUID.randomUUID(), Instant.now());
        assertTrue(BazaarAwarder.processSuccessfulTransaction(player, buyer));
        player.ironman();
        assertFalse(BazaarAwarder.processSuccessfulTransaction(player, buyer));
        assertFalse(BazaarAwarder.processSuccessfulTransaction(player, seller));
        assertTrue(BazaarAwarder.processSuccessfulTransaction(player, cookie));
        assertEquals(2, completed.getUnclaimedCount());
        assertEquals(6, completed.getUnclaimedTransactions().getLast().getQuantity());
        player.data = SkyBlockDataHandler.initUserWithDefaultData(player.getUuid(), UUID.randomUUID());
        player.ironman();
        assertFalse(BazaarAwarder.processSuccessfulTransaction(player, cookie));
    }

    @Test
    void ironmanIgnoresDelayedQuotesFromClassicBeforeTakingCoinsOrItems() {
        var quote = new CompletableFuture<BazaarConnector.BazaarStatistics>();
        var connector = new BazaarConnector(player) {
            @Override public CompletableFuture<BazaarStatistics> getItemStatistics(ItemType itemType) { return quote; }
        };
        player.getInventory().setItemStack(0, new SkyBlockItem(ItemType.WHEAT, 4).getItemStack());
        var buy = connector.instantBuy(ItemType.WHEAT, 1);
        var sell = connector.instantSell(ItemType.WHEAT);
        assertFalse(buy.isDone());
        assertFalse(sell.isDone());
        player.data = SkyBlockDataHandler.initUserWithDefaultData(player.getUuid(), UUID.randomUUID());
        player.ironman();
        player.setCoins(100);
        quote.complete(new BazaarConnector.BazaarStatistics(5, 5, 5, 10, 10, 10));
        assertFalse(buy.join().success());
        assertFalse(sell.join().success());
        assertEquals(100, player.getCoins());
        assertEquals(4, player.countItem(ItemType.WHEAT));
    }

    @Test
    void ironmanRefusesStaleClaimsAndRefundsExpiredCookiesWithoutGrantingThem() {
        var completed = player.data.get(SkyBlockDataHandler.Data.COMPLETED_BAZAAR_TRANSACTIONS,
                DatapointCompletedBazaarTransactions.class).getValue();
        var wheat = DatapointCompletedBazaarTransactions.CompletedBazaarTransaction.createBuyTransaction(
                "WHEAT", 1, 10, 10, UUID.randomUUID());
        var expired = DatapointCompletedBazaarTransactions.CompletedBazaarTransaction.createExpiredBuyOrder(
                "BOOSTER_COOKIE", 6, 10, UUID.randomUUID());
        completed.addTransaction(wheat);
        completed.addTransaction(expired);
        var stale = (GUIClickableItem) new GUIBazaarOrderCompletedOptions(List.of(wheat), null).get(16);
        var refund = (GUIClickableItem) new GUIBazaarOrderCompletedOptions(List.of(expired), null).get(16);
        player.ironman();
        stale.run(null, player);
        assertFalse(wheat.isClaimed());
        assertEquals(0, player.countItem(ItemType.WHEAT));
        refund.run(null, player);
        refund.run(null, player);
        assertTrue(expired.isClaimed());
        assertEquals(1060, player.getCoins());
        assertEquals(0, player.countItem(ItemType.BOOSTER_COOKIE));
    }

    @Test
    void completedBazaarRewardsAreClaimedOnceAcrossConcurrentClicks() throws Exception {
        var completed = player.data.get(SkyBlockDataHandler.Data.COMPLETED_BAZAAR_TRANSACTIONS,
                DatapointCompletedBazaarTransactions.class).getValue();
        var transaction = DatapointCompletedBazaarTransactions.CompletedBazaarTransaction.createBuyTransaction(
                "WHEAT", 3, 10, 10, UUID.randomUUID());
        completed.addTransaction(transaction);
        var claim = (GUIClickableItem) new GUIBazaarOrderCompletedOptions(List.of(transaction), null).get(16);
        var ready = new java.util.concurrent.CountDownLatch(2);
        var start = new java.util.concurrent.CountDownLatch(1);

        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            var first = executor.submit(() -> {
                clickBazaarClaim(ready, start, claim);
                return null;
            });
            var second = executor.submit(() -> {
                clickBazaarClaim(ready, start, claim);
                return null;
            });
            assertTrue(ready.await(5, TimeUnit.SECONDS));
            start.countDown();
            first.get(5, TimeUnit.SECONDS);
            second.get(5, TimeUnit.SECONDS);
        }

        assertTrue(transaction.isClaimed());
        assertEquals(3, player.countItem(ItemType.WHEAT));
    }

    private void clickBazaarClaim(java.util.concurrent.CountDownLatch ready,
                                  java.util.concurrent.CountDownLatch start,
                                  GUIClickableItem claim) throws InterruptedException {
        ready.countDown();
        assertTrue(start.await(5, TimeUnit.SECONDS));
        claim.run(null, player);
    }

    @Test
    void ironmanSpecialBazaarFitsAllButtons() {
        var view = new GUISpecialBazaar();
        var type = view.configuration().getInventoryType();
        assertEquals(InventoryType.CHEST_5_ROW, type);
        var layout = new ViewLayout<DefaultState>(type);
        view.layout(layout, null, new ViewContext(player, new Inventory(type, "Test"), null));
        assertTrue(layout.components().containsKey(31));
        assertTrue(layout.components().containsKey(40));
    }

    @Test
    void ironmanCannotOpenAnAuctionThroughTheBrowserOrDirectView() {
        player.ironman();
        var house = new GUIAuctionHouse();
        var browser = new GUIAuctionBrowser();
        var item = new GUIAuctionViewItem(UUID.randomUUID(), browser);
        for (var gui : List.of(house, browser, item)) {
            gui.open(player);
            assertNull(gui.getPlayer());
            assertTrue(player.lastMessage.contains("Ironman"));
            player.lastMessage = "";
        }
        String encoded = new SkyBlockItem(ItemType.DIAMOND_SWORD).toUnderstandable().serialize();
        var listing = new SoloMarketData.Auction("ironman", "Sword", "weapon", 100, System.currentTimeMillis() + 500_000,
                encoded, ItemType.DIAMOND_SWORD);
        assertTrue(SoloMarket.buyAuction(player, profile, listing).contains("Ironman"));
        assertTrue(SoloMarket.sellAuction(player, profile, 0, encoded, 100).contains("Ironman"));
        assertTrue(SoloMarket.bidAuction(player, profile, listing, 100).contains("Ironman"));
        assertTrue(SoloMarket.claimBid(player, profile, listing.id()).contains("Ironman"));
        assertEquals(1000, player.getCoins());
        assertEquals(0, player.countItem(ItemType.DIAMOND_SWORD));
    }

    @Test
    void ironmanTradeRequestRequiresTheSameCoopInBothDirections() {
        var other = new TestPlayer();
        assertTrue(hasTradeButton(player, other));
        player.ironman();
        assertFalse(hasTradeButton(player, other));
        assertFalse(hasTradeButton(other, player));
        other.ironman();
        player.data.get(SkyBlockDataHandler.Data.IS_COOP).deserializeValue("true");
        other.data.get(SkyBlockDataHandler.Data.IS_COOP).deserializeValue("true");
        assertFalse(hasTradeButton(player, other));
        String island = JSONObject.quote(UUID.randomUUID().toString());
        player.data.get(SkyBlockDataHandler.Data.ISLAND_UUID).deserializeValue(island);
        other.data.get(SkyBlockDataHandler.Data.ISLAND_UUID).deserializeValue(island);
        assertTrue(hasTradeButton(player, other));
    }

    private boolean hasTradeButton(TestPlayer viewer, TestPlayer target) {
        var gui = new GUIViewPlayerProfile(target) {
            @Override public void updateItemStacks(Inventory inventory, HypixelPlayer player) {}
        };
        gui.onOpen(new HypixelInventoryGUI.InventoryGUIOpenEvent(viewer, gui, new Inventory(InventoryType.CHEST_6_ROW, "Test")));
        return gui.get(16) instanceof GUIClickableItem;
    }

    @Test
    void ironmanDropsRemainAvailableOnlyToTheirOriginalProfile() {
        class Drop extends DroppedItemEntityImpl {
            Drop(TestPlayer owner) { super(new SkyBlockItem(ItemType.WHEAT), owner); }
            boolean merges(Drop other) { return canMergeWith(other); }
        }
        var other = new TestPlayer();
        var classic = new Drop(player);
        try {
            assertTrue(classic.merges(new Drop(player)));
            assertFalse(classic.merges(new Drop(other)));
            player.data = SkyBlockDataHandler.initUserWithDefaultData(player.getUuid(), UUID.randomUUID());
            player.ironman();
            var ironman = new Drop(player);
            assertTrue(ironman.canPickUp(player));
            assertFalse(ironman.canPickUp(other));
            assertFalse(classic.canPickUp(player));
            assertFalse(ironman.merges(classic));
            assertTrue(ironman.merges(new Drop(player)));
        } finally {
            DroppedItemEntityImpl.getDroppedItems().remove(player);
            DroppedItemEntityImpl.getDroppedItems().remove(other);
        }
    }

    @Test
    void ironmanCoopDropAccessUsesTheCandidatesCurrentProfileAfterReload() {
        var member = new TestPlayer();
        var outsider = new TestPlayer();
        player.ironman();
        member.ironman();
        outsider.ironman();
        UUID island = UUID.randomUUID();
        joinCoop(player, island);
        joinCoop(member, island);
        joinCoop(outsider, UUID.randomUUID());
        var drop = new DroppedItemEntityImpl(new SkyBlockItem(ItemType.WHEAT), player);
        try {
            assertNotEquals(player.data.getCurrentProfileId(), member.data.getCurrentProfileId());
            assertTrue(drop.canPickUp(member));
            assertFalse(drop.canPickUp(outsider));

            var saved = member.data.toProfileDocument();
            member.data = SkyBlockDataHandler.initUserWithDefaultData(member.getUuid(), UUID.randomUUID());
            member.ironman();
            assertFalse(drop.canPickUp(member));
            assertEquals(0, ItemPickup.pickup(member, drop));
            member.data = SkyBlockDataHandler.createFromProfileOnly(saved);
            assertTrue(drop.canPickUp(member));

            member.data.get(SkyBlockDataHandler.Data.IS_COOP).deserializeValue("false");
            assertFalse(drop.canPickUp(member));
            member.data.get(SkyBlockDataHandler.Data.IS_COOP).deserializeValue("true");
            assertTrue(drop.canPickUp(member));
            assertFalse(drop.isRemoved());
        } finally {
            drop.remove();
            DroppedItemEntityImpl.getDroppedItems().remove(player);
        }
    }

    @Test
    void ironmanCoopDropIsVisibleAndCollectedOnceWithoutGenericPickupBypass() {
        var member = new TestPlayer();
        var outsider = new TestPlayer();
        player.ironman();
        member.ironman();
        outsider.ironman();
        UUID island = UUID.randomUUID();
        joinCoop(player, island);
        joinCoop(member, island);
        var instance = MinecraftServer.getInstanceManager().createInstanceContainer();
        var drop = new DroppedItemEntityImpl(new SkyBlockItem(ItemType.WHEAT, 3), player);
        try {
            instance.loadChunk(0, 0).join();
            instance.enableAutoChunkLoad(false);
            Pos position = new Pos(0, 70, 0);
            player.setInstance(instance, position).join();
            member.setInstance(instance, position).join();
            outsider.setInstance(instance, position).join();
            drop.setInstance(instance, position).join();
            drop.setPickupDelay(java.time.Duration.ZERO);
            assertTrue(drop.getViewers().contains(member));
            assertFalse(drop.getViewers().contains(outsider));

            var outsiderMove = new PlayerMoveEvent(outsider, position, true);
            new VanillaItemPickupHandler().run(outsiderMove);
            new ActionPlayerItemPickup().run(outsiderMove);
            assertFalse(drop.isRemoved());
            assertEquals(0, outsider.countItem(ItemType.WHEAT));
            assertEquals(0, ItemPickup.pickup(outsider, drop));

            var memberMove = new PlayerMoveEvent(member, position, true);
            new ActionPlayerItemPickup().run(memberMove);
            new VanillaItemPickupHandler().run(memberMove);
            new ActionPlayerItemPickup().run(memberMove);
            assertTrue(drop.isRemoved());
            assertEquals(3, member.countItem(ItemType.WHEAT));
            assertEquals(0, player.countItem(ItemType.WHEAT));

            var next = new DroppedItemEntityImpl(new SkyBlockItem(ItemType.WHEAT, 2), player);
            next.setInstance(instance, position).join();
            next.setPickupDelay(java.time.Duration.ZERO);
            new VanillaItemPickupHandler().run(memberMove);
            assertTrue(next.isRemoved());
            assertEquals(5, member.countItem(ItemType.WHEAT));
        } finally {
            drop.remove();
            player.remove();
            member.remove();
            outsider.remove();
            DroppedItemEntityImpl.getDroppedItems().remove(player);
            MinecraftServer.getInstanceManager().unregisterInstance(instance);
        }
    }

    @Test
    void coopDropsDoNotMergeAcrossOwnersOrProfiles() {
        class Drop extends DroppedItemEntityImpl {
            Drop(TestPlayer owner) { super(new SkyBlockItem(ItemType.WHEAT), owner); }
            boolean merges(Drop other) { return canMergeWith(other); }
        }
        var member = new TestPlayer();
        UUID island = UUID.randomUUID();
        joinCoop(player, island);
        joinCoop(member, island);
        var original = new Drop(player);
        try {
            assertTrue(original.merges(new Drop(player)));
            assertFalse(original.merges(new Drop(member)));
            player.data.get(SkyBlockDataHandler.Data.IS_COOP).deserializeValue("false");
            assertFalse(original.merges(new Drop(player)));
            player.data = SkyBlockDataHandler.initUserWithDefaultData(player.getUuid(), UUID.randomUUID());
            joinCoop(player, island);
            assertFalse(original.merges(new Drop(player)));
        } finally {
            DroppedItemEntityImpl.getDroppedItems().remove(player);
            DroppedItemEntityImpl.getDroppedItems().remove(member);
        }
    }

    private void joinCoop(TestPlayer player, UUID island) {
        player.data.get(SkyBlockDataHandler.Data.IS_COOP).deserializeValue("true");
        player.data.get(SkyBlockDataHandler.Data.ISLAND_UUID).deserializeValue(JSONObject.quote(island.toString()));
    }

    @Test
    void ironmanCanStillReceiveItemsFromGameProgression() {
        player.ironman();

        player.giveLoot(new SkyBlockItem(ItemType.WHEAT), 1, null);

        assertEquals(1, player.countItem(ItemType.WHEAT));
    }

    @Test
    void auctionPurchaseCannotRepeatAndKeepsItsUpgrades() throws Exception {
        SkyBlockItem sword = new SkyBlockItem(ItemType.DIAMOND_SWORD);
        sword.getAttributeHandler().setRecombobulated(true);
        var listing = new SoloMarketData.Auction("test", "Sword", "weapon", 100, System.currentTimeMillis() + 500_000,
                sword.toUnderstandable().serialize(), ItemType.DIAMOND_SWORD);
        var before = SoloMarketData.snapshot();
        field(SoloMarketData.class, "snapshot").set(null, new SoloMarketData.Snapshot(before.bazaarUpdated(), before.products(), before.auctionUpdated(), Map.of("test", listing)));
        assertNull(SoloMarket.buyAuction(player, profile, listing));
        assertEquals(900, player.getCoins());
        assertTrue(new SkyBlockItem(player.getInventory().getItemStack(0)).getAttributeHandler().isRecombobulated());
        assertNotNull(SoloMarket.buyAuction(player, profile, listing));
        assertEquals(900, player.getCoins());
        assertEquals(1, player.countItem(ItemType.DIAMOND_SWORD));
    }

    @Test
    void ordersAndBalancesPersistWithoutCrossingProfiles() {
        assertNull(SoloMarket.placeOrder(player, profile, ItemType.WHEAT, 5, 8.1, true));
        DataWriteQueue.drainAll();
        var restored = SkyBlockDataHandler.initUserWithDefaultData(player.getUuid(), profile);
        restored.get(SkyBlockDataHandler.Data.SOLO_MARKET, DatapointString.class).deserializeValue(
                SwoftyData.profile().get(profile, SkyBlockDataHandler.Data.SOLO_MARKET.profileField()));
        assertEquals(1, new JSONObject(restored.get(SkyBlockDataHandler.Data.SOLO_MARKET, DatapointString.class).getValue()).getJSONArray("orders").length());
        assertNull(SwoftyData.profile().get(UUID.randomUUID(), SkyBlockDataHandler.Data.SOLO_MARKET.profileField()));
        assertEquals("959.5", SwoftyData.profile().get(profile, SkyBlockDataHandler.Data.COINS.profileField()));
    }

    @Test
    void partiallyFilledBuyOrderClaimsItemsAndRefundsUnusedPrincipalOnce() throws Exception {
        assertNull(SoloMarket.placeOrder(player, profile, ItemType.WHEAT, 4, 10, true));
        assertEquals(960, player.getCoins());
        var before = SoloMarketData.snapshot();
        field(SoloMarketData.class, "snapshot").set(null, new SoloMarketData.Snapshot(before.bazaarUpdated() + 1, before.products(), before.auctionUpdated(), Map.of()));
        assertNull(SoloMarket.settle(player, profile));
        var order = SoloMarket.orders(player).getFirst();
        assertEquals(2, order.getInt("items"));
        assertEquals(2, order.getInt("remaining"));
        assertNull(SoloMarket.claimOrder(player, profile, order.getString("id"), true));
        assertEquals(980, player.getCoins());
        assertEquals(2, player.countItem(ItemType.WHEAT));
        assertTrue(SoloMarket.orders(player).isEmpty());
    }

    @Test
    void listingCanBeCancelledWithoutDuplicatingTheItem() {
        var item = new SkyBlockItem(ItemType.DIAMOND_SWORD);
        String encoded = item.toUnderstandable().serialize();
        player.setCoins(10_000);
        player.getInventory().setItemStack(0, item.getItemStack());
        assertNull(SoloMarket.sellAuction(player, profile, 0, encoded, 100));
        assertEquals(9035, player.getCoins());
        assertEquals(0, player.countItem(ItemType.DIAMOND_SWORD));
        var listing = SoloMarket.listings(player).getFirst();
        assertNull(SoloMarket.claimListing(player, profile, listing.getString("id")));
        assertEquals(1, player.countItem(ItemType.DIAMOND_SWORD));
        assertNotNull(SoloMarket.claimListing(player, profile, listing.getString("id")));
        assertEquals(1, player.countItem(ItemType.DIAMOND_SWORD));
        assertEquals(9035, player.getCoins());
    }

    @Test
    void rejectedCommitRestoresCoinsInventoryAndEscrowTogether() {
        rejectCommit = true;
        assertNotNull(SoloMarket.instant(player, profile, ItemType.WHEAT, 4, true, 44));
        assertEquals(1000, player.getCoins());
        assertEquals(0, player.countItem(ItemType.WHEAT));
        assertTrue(SoloMarket.orders(player).isEmpty());
        assertNull(SwoftyData.profile().get(profile, SkyBlockDataHandler.Data.SOLO_MARKET.profileField()));
        assertNull(SwoftyData.profile().get(profile, SkyBlockDataHandler.Data.COINS.profileField()));
        assertNull(SwoftyData.profile().get(profile, SkyBlockDataHandler.Data.INVENTORY.profileField()));
    }

    @Test
    void normalAuctionBidEscrowIsAdjustedAndWinningItemClaimedOnce() throws Exception {
        long now = System.currentTimeMillis();
        var item = new SkyBlockItem(ItemType.DIAMOND_SWORD).toUnderstandable().serialize();
        var auction = new SoloMarketData.Auction("bid-test", "Sword", "weapon", 50, now + 10_000, item, ItemType.DIAMOND_SWORD, false, 60);
        var before = SoloMarketData.snapshot();
        field(SoloMarketData.class, "snapshot").set(null, new SoloMarketData.Snapshot(before.bazaarUpdated(), before.products(), now, Map.of(auction.id(), auction)));
        assertNull(SoloMarket.bidAuction(player, profile, auction, 100));
        assertEquals(900, player.getCoins());
        assertNull(SoloMarket.bidAuction(player, profile, auction, 150));
        assertEquals(850, player.getCoins());
        assertNotNull(SoloMarket.claimBid(player, profile, auction.id()));
        var state = SoloMarket.account(player);
        state.getJSONArray("bids").getJSONObject(0).put("end", now - 1);
        player.data.get(SkyBlockDataHandler.Data.SOLO_MARKET, DatapointString.class).setValue(state.toString());
        assertNull(SoloMarket.claimBid(player, profile, auction.id()));
        assertEquals(1, player.countItem(ItemType.DIAMOND_SWORD));
        assertEquals(850, player.getCoins());
        assertNotNull(SoloMarket.claimBid(player, profile, auction.id()));
        assertEquals(1, player.countItem(ItemType.DIAMOND_SWORD));
    }

    @Test
    void outbidAuctionRefundsTheReservedCoinsOnce() throws Exception {
        long now = System.currentTimeMillis();
        var item = new SkyBlockItem(ItemType.DIAMOND_SWORD).toUnderstandable().serialize();
        var auction = new SoloMarketData.Auction("outbid-test", "Sword", "weapon", 50, now + 100_000, item, ItemType.DIAMOND_SWORD, false, 60);
        var before = SoloMarketData.snapshot();
        field(SoloMarketData.class, "snapshot").set(null, new SoloMarketData.Snapshot(before.bazaarUpdated(), before.products(), now, Map.of(auction.id(), auction)));
        assertNull(SoloMarket.bidAuction(player, profile, auction, 100));
        var raised = new SoloMarketData.Auction(auction.id(), auction.name(), auction.category(), auction.price(), auction.end(), auction.item(), auction.type(), false, 120);
        field(SoloMarketData.class, "snapshot").set(null, new SoloMarketData.Snapshot(before.bazaarUpdated(), before.products(), now + 1, Map.of(raised.id(), raised)));
        assertNull(SoloMarket.claimBid(player, profile, auction.id()));
        assertEquals(1000, player.getCoins());
        assertEquals(0, player.countItem(ItemType.DIAMOND_SWORD));
        assertNotNull(SoloMarket.claimBid(player, profile, auction.id()));
        assertEquals(1000, player.getCoins());
    }

    @Test
    void marketMenusAndConfirmationRenderWithoutAServiceConnection() {
        var view = new SoloMarketView();
        var initial = SoloMarketView.State.root(player, SoloMarketView.Screen.BAZAAR);
        for (var state : List.of(initial, initial.withScreen(SoloMarketView.Screen.PRODUCT).withType(ItemType.WHEAT),
                initial.withScreen(SoloMarketView.Screen.AUCTIONS), initial.withScreen(SoloMarketView.Screen.ORDERS),
                initial.withScreen(SoloMarketView.Screen.CONFIRM).withType(ItemType.WHEAT).withAction(SoloMarketView.Action.BUY).withTotal(10))) {
            var layout = new ViewLayout<SoloMarketView.State>(InventoryType.CHEST_6_ROW);
            var context = new ViewContext(player, new Inventory(InventoryType.CHEST_6_ROW, "Test"), null);
            assertDoesNotThrow(() -> view.layout(layout, state, context));
            layout.components().values().forEach(component -> assertDoesNotThrow(() -> component.render().apply(state, context).build()));
        }
    }

    private static Field field(Class<?> type, String name) throws Exception {
        Field field = type.getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }

    private static final class TestPlayer extends SkyBlockPlayer {
        private SkyBlockDataHandler data;
        private String lastMessage = "";

        TestPlayer() {
            super(new GameProfile(UUID.randomUUID(), "MarketTest"), new PlayerConnection() {
                @Override public void sendPacket(SendablePacket packet) {}
                @Override public SocketAddress getRemoteAddress() { return new InetSocketAddress("127.0.0.1", 25565); }
            });
            data = SkyBlockDataHandler.initUserWithDefaultData(getUuid(), UUID.randomUUID());
        }

        @Override public SkyBlockDataHandler getSkyblockDataHandler() { return data; }
        @Override public boolean isOnline() { return true; }
        @Override public BazaarConnector getBazaarConnector() {
            return new BazaarConnector(this) {
                @Override public CompletableFuture<List<BazaarOrder>> getPendingOrders() {
                    return CompletableFuture.completedFuture(List.of());
                }
            };
        }
        @Override public void sendMessage(String message) { lastMessage = message; }
        void ironman() { data.get(SkyBlockDataHandler.Data.PROFILE_MODE).deserializeValue(JSONObject.quote("IRONMAN")); }
    }
}
