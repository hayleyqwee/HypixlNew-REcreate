package net.swofty.type.skyblockgeneric.market;

import lombok.With;
import net.minestom.server.inventory.InventoryType;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.swofty.commons.skyblock.auctions.AuctionCategories;
import net.swofty.commons.skyblock.auctions.AuctionsFilter;
import net.swofty.commons.skyblock.auctions.AuctionsSorting;
import net.swofty.commons.skyblock.item.ItemType;
import net.swofty.commons.skyblock.item.UnderstandableSkyBlockItem;
import net.swofty.commons.text.Text;
import net.swofty.type.generic.gui.HypixelSignGUI;
import net.swofty.type.generic.gui.inventory.ItemStacks;
import net.swofty.type.generic.gui.v2.*;
import net.swofty.type.generic.gui.v2.context.ViewContext;
import net.swofty.type.skyblockgeneric.bazaar.BazaarCategories;
import net.swofty.type.skyblockgeneric.item.SkyBlockItem;
import net.swofty.type.skyblockgeneric.item.updater.NonPlayerItemUpdater;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;
import org.json.JSONObject;

import java.util.*;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;
import net.swofty.type.generic.utility.ScheduleUtility;

public final class SoloMarketView implements View<SoloMarketView.State> {
    private final AtomicBoolean trading = new AtomicBoolean();
    private static final int[] SLOTS = {10,11,12,13,14,15,16,19,20,21,22,23,24,25,28,29,30,31,32,33,34,37,38,39,40,41,42,43};

    public enum Screen { BAZAAR, PRODUCT, ORDERS, ORDER, AUCTIONS, LISTINGS, LISTING, BIDS, BID, CONFIRM }
    public enum Action { BUY, SELL, BUY_ORDER, SELL_ORDER, BUY_AUCTION, BID_AUCTION, SELL_AUCTION }

    @With
    public record State(UUID profile, Screen screen, String query, int page, ItemType type, int amount, double price,
                        Action action, SoloMarketData.Auction auction, double total, int slot, String item, String id,
                        AtomicBoolean confirmationUsed, BazaarCategories bazaarCategory, AuctionCategories auctionCategory,
                        AuctionsSorting auctionSorting, AuctionsFilter auctionFilter) {
        public State(UUID profile, Screen screen, String query, int page, ItemType type, int amount, double price,
                     Action action, SoloMarketData.Auction auction, double total, int slot, String item, String id) {
            this(profile, screen, query, page, type, amount, price, action, auction, total, slot, item, id, null,
                    null, AuctionCategories.WEAPONS, AuctionsSorting.LOWEST_BID, AuctionsFilter.SHOW_ALL);
        }

        public State {
            // History reopens the same confirmation, while a new quote must start unused.
            if (screen != Screen.CONFIRM) confirmationUsed = null;
            else if (confirmationUsed == null) confirmationUsed = new AtomicBoolean();
        }

        static State root(SkyBlockPlayer player, Screen screen) {
            return new State(player.getSkyblockDataHandler().getCurrentProfileId(), screen, "", 0, null, 1, 0, null,
                    null, 0, -1, null, null, null, null, AuctionCategories.WEAPONS,
                    AuctionsSorting.LOWEST_BID, AuctionsFilter.SHOW_ALL);
        }
    }

    public static void openBazaar(SkyBlockPlayer player) { open(player, Screen.BAZAAR); }
    public static void openAuctions(SkyBlockPlayer player) { open(player, Screen.AUCTIONS); }
    public static void openOrders(SkyBlockPlayer player) { open(player, Screen.ORDERS); }
    public static void openProduct(SkyBlockPlayer player, ItemType type) {
        SoloMarketData.refresh();
        player.openView(new SoloMarketView(), State.root(player, Screen.PRODUCT).withType(type));
    }

    private static void open(SkyBlockPlayer player, Screen screen) {
        SoloMarketData.refresh();
        State state = State.root(player, screen);
        player.openView(new SoloMarketView(), state);
    }

    @Override
    public ViewConfiguration<State> configuration() {
        return ViewConfiguration.withString((s, c) -> switch (s.screen()) {
            case BAZAAR -> "Bazaar";
            case PRODUCT -> s.type().getDisplayName();
            case ORDERS, ORDER -> "Bazaar Orders";
            case AUCTIONS -> "Auction House";
            case LISTINGS, LISTING -> "Manage Auctions";
            case BIDS, BID -> "Your Bids";
            case CONFIRM -> "Confirm Transaction";
        }, InventoryType.CHEST_6_ROW);
    }

    @Override
    public void layout(ViewLayout<State> layout, State state, ViewContext ctx) {
        Components.fill(layout);
        Components.close(layout, 49);
        SkyBlockPlayer player = (SkyBlockPlayer) ctx.player();
        if (!state.profile().equals(player.getSkyblockDataHandler().getCurrentProfileId())) return;
        if (player.isIronman() && state.screen() != Screen.BAZAAR
                && !(state.type() == ItemType.BOOSTER_COOKIE && (state.screen() == Screen.PRODUCT
                || state.screen() == Screen.CONFIRM && state.action() == Action.BUY))) {
            layout.slot(22, (_, _) -> ItemStacks.named(Material.BARRIER, "<c>Unavailable on Ironman profiles"));
            return;
        }
        switch (state.screen()) {
            case BAZAAR -> bazaar(layout, state, ctx, player);
            case PRODUCT -> product(layout, state, ctx, player);
            case ORDERS, LISTINGS, BIDS -> orders(layout, state, ctx, player);
            case ORDER, LISTING, BID -> order(layout, state, ctx, player);
            case AUCTIONS -> auctions(layout, state, ctx, player);
            case CONFIRM -> confirm(layout, state, ctx, player);
        }
    }

    private void bazaar(ViewLayout<State> layout, State state, ViewContext ctx, SkyBlockPlayer player) {
        boolean ironman = player.isIronman();
        List<SoloMarketData.Product> products = bazaarProducts(SoloMarketData.snapshot(), ironman ? null : state.bazaarCategory(), state.query(), ironman);
        for (int i = state.page() * SLOTS.length; i < Math.min(products.size(), (state.page() + 1) * SLOTS.length); i++) {
            var product = products.get(i);
            var lore = new ArrayList<Text>();
            lore.add(Text.of("<7>Buy instantly: <6>{} coins", format(product.ask())));
            if (!ironman) lore.add(Text.of("<7>Sell instantly: <6>{} coins", format(product.bid())));
            lore.add(Text.of("<e>Click to view product!"));
            layout.slot(SLOTS[i % SLOTS.length], (_, _) -> ItemStacks.appendLore(display(new SkyBlockItem(product.type())), lore),
                    (_, c) -> c.replace(this, state.withScreen(Screen.PRODUCT).withType(product.type()).withAmount(1).withPrice(0)));
        }
        pagination(layout, state, products.size());
        if (!ironman) {
            button(layout, 0, Material.NETHER_STAR, state.bazaarCategory() == null ? "<a>All Categories" : "<7>All Categories",
                    (_, c) -> c.replace(this, state.withBazaarCategory(null).withPage(0)));
            for (BazaarCategories category : BazaarCategories.values()) {
                int slot = category.ordinal() + 1;
                button(layout, slot, category.getDisplayItem(), state.bazaarCategory() == category ? "<a>" + category : "<7>" + category,
                        (_, c) -> c.replace(this, state.withBazaarCategory(category).withPage(0)));
            }
        }
        button(layout, 46, Material.CLOCK, "<a>Refresh", (_, c) -> {
            SoloMarketData.refresh();
            c.replace(this, state);
        });
        search(layout, state);
        status(layout, SoloMarketData.snapshot().bazaarUpdated());
        if (ironman) return;
        button(layout, 48, Material.BOOK, "<a>Manage Orders", (_, c) -> {
            transact(player, state, () -> SoloMarket.settle(player, state.profile()), c,
                    state.withScreen(Screen.ORDERS).withPage(0), false);
        });
    }

    private void product(ViewLayout<State> layout, State state, ViewContext ctx, SkyBlockPlayer player) {
        var product = SoloMarketData.snapshot().products().get(state.type());
        if (product == null) return;
        layout.slot(13, (_, _) -> display(new SkyBlockItem(state.type())));
        for (int i = 0; i < 2; i++) {
            int amount = i == 0 ? 1 : 64;
            button(layout, i == 0 ? 20 : 22, Material.PAPER, "<a>Amount: " + amount,
                    (_, c) -> c.replace(this, state.withAmount(amount)));
        }
        button(layout, 24, Material.OAK_SIGN, "<a>Custom Amount: " + state.amount(), (_, c) ->
                number(player, "Enter amount", value -> {
                    if (value != Math.floor(value) || value < 1 || value > 71_680) throw new IllegalArgumentException("Enter a whole amount from 1 to 71,680.");
                    player.openView(this, state.withAmount(value.intValue()));
                }));
        tradeButton(layout, 10, state, Action.BUY, player, "<a>Buy Instantly", Material.GOLDEN_HORSE_ARMOR);
        button(layout, 48, Material.ARROW, "<a>Go Back", (_, c) -> c.replace(this, state.withScreen(Screen.BAZAAR).withType(null)));
        status(layout, SoloMarketData.snapshot().bazaarUpdated());
        if (player.isIronman()) return;
        double buyPrice = state.price() > 0 ? state.price() : SoloMarket.money(Math.max(.1, product.bid() + .1));
        double sellPrice = state.price() > 0 ? state.price() : SoloMarket.money(Math.max(.1, product.ask() - .1));
        button(layout, 30, Material.OAK_SIGN, state.price() == 0 ? "<a>Custom Order Price" : "<a>Order price: " + format(state.price()), (_, c) ->
                number(player, "Price per unit", value -> {
                    if (value < .1) throw new IllegalArgumentException("The price must be at least 0.1 coins.");
                    player.openView(this, state.withPrice(SoloMarket.money(value)));
                }));
        tradeButton(layout, 16, state, Action.SELL, player, "<6>Sell Instantly", Material.HOPPER);
        tradeButton(layout, 28, state.withPrice(buyPrice), Action.BUY_ORDER, player, "<a>Create Buy Order", Material.MAP);
        tradeButton(layout, 34, state.withPrice(sellPrice), Action.SELL_ORDER, player, "<6>Create Sell Offer", Material.FILLED_MAP);
        button(layout, 32, Material.CHEST, "<a>Sell Inventory (" + SoloMarket.commodityAmount(player, state.type()) + ")", (_, c) -> {
            int amount = SoloMarket.commodityAmount(player, state.type());
            if (amount < 1) { player.sendMessage("<c>You do not have any unmodified items to sell."); return; }
            prepare(state.withAmount(amount), Action.SELL, c, player);
        });
    }

    private void tradeButton(ViewLayout<State> layout, int slot, State state, Action action, SkyBlockPlayer player, String name, Material material) {
        boolean order = action == Action.BUY_ORDER || action == Action.SELL_ORDER;
        String cost;
        try { cost = format(order ? SoloMarket.money(state.price() * state.amount())
                : SoloMarket.preview(player, state.type(), state.amount(), action == Action.BUY)); }
        catch (IllegalArgumentException ignored) { cost = "Unavailable"; }
        String finalCost = cost;
        layout.slot(slot, (_, _) -> ItemStacks.item(material, 1, Text.of(name), List.of(
                Text.of("<7>Amount: <a>{}", state.amount()), Text.of("<7>Total: <6>{}", finalCost),
                Text.of(order ? "<7>Price per unit: <6>{}" : "<7>Includes applicable sell tax.", order ? format(state.price()) : ""),
                Text.of("<e>Click to continue!"))), (_, c) -> prepare(state, action, c, player));
    }

    private void prepare(State state, Action action, ViewContext ctx, SkyBlockPlayer player) {
        try {
            double total = action == Action.BUY_ORDER || action == Action.SELL_ORDER
                    ? SoloMarket.money(state.price() * state.amount())
                    : SoloMarket.preview(player, state.type(), state.amount(), action == Action.BUY);
            ctx.replace(this, state.withAction(action).withTotal(total).withScreen(Screen.CONFIRM));
        } catch (IllegalArgumentException e) { player.sendMessage(Text.of("<c>{}", e.getMessage())); }
    }

    private void auctions(ViewLayout<State> layout, State state, ViewContext ctx, SkyBlockPlayer player) {
        JSONObject account = SoloMarket.account(player);
        long now = System.currentTimeMillis();
        List<SoloMarketData.Auction> auctions = auctionListings(SoloMarketData.snapshot(), account, state, now);
        for (int i = state.page() * SLOTS.length; i < Math.min(auctions.size(), (state.page() + 1) * SLOTS.length); i++) {
            var auction = auctions.get(i);
            layout.slot(SLOTS[i % SLOTS.length], (_, _) -> ItemStacks.appendLore(display(new SkyBlockItem(UnderstandableSkyBlockItem.deserialize(auction.item()))),
                    List.of(Text.empty(), Text.of(auction.bin() ? "<7>Buy it now: <6>{} coins" : "<7>Minimum bid: <6>{} coins", format(auction.bin() ? auction.price() : auction.minimumBid())),
                            Text.of(auction.bin() ? "<e>Click to inspect and buy!" : "<e>Click to place a bid!"))),
                    (_, c) -> {
                        if (auction.bin()) c.replace(this, state.withScreen(Screen.CONFIRM).withAction(Action.BUY_AUCTION).withAuction(auction).withTotal(auction.price()));
                        else number(player, "Your bid", price -> {
                            if (price != Math.floor(price) || price < auction.minimumBid() || price >= Long.MAX_VALUE)
                                throw new IllegalArgumentException("Invalid bid.");
                            player.openView(this, state.withScreen(Screen.CONFIRM).withAction(Action.BID_AUCTION).withAuction(auction).withTotal(price));
                        });
                    });
        }
        pagination(layout, state, auctions.size());
        button(layout, 46, Material.CLOCK, "<a>Refresh", (_, c) -> {
            SoloMarketData.refresh();
            c.replace(this, state);
        });
        search(layout, state);
        button(layout, 48, Material.GOLDEN_HORSE_ARMOR, "<a>Manage Auctions", (_, c) -> {
            transact(player, state, () -> SoloMarket.settle(player, state.profile()), c,
                    state.withScreen(Screen.LISTINGS).withPage(0), false);
        });
        button(layout, 51, Material.GOLD_INGOT, "<a>Create BIN (item in hand)", (_, c) -> {
            int slot = player.getHeldSlot();
            ItemStack stack = player.getInventory().getItemStack(slot);
            if (stack.isAir()) { player.sendMessage("<c>Hold the item you want to sell."); return; }
            String item = new SkyBlockItem(stack).toUnderstandable().serialize();
            number(player, "BIN price", price -> {
                if (price < 1) throw new IllegalArgumentException("The price must be at least 1 coin.");
                double rounded = SoloMarket.money(price);
                player.openView(this, state.withScreen(Screen.CONFIRM).withAction(Action.SELL_AUCTION)
                        .withPrice(rounded).withSlot(slot).withItem(item).withTotal(Math.floor(rounded * .05 + 960)));
            });
        });
        button(layout, 52, Material.MAP, "<a>Your Bids", (_, c) ->
                transact(player, state, () -> SoloMarket.settle(player, state.profile()), c, state.withScreen(Screen.BIDS).withPage(0), false));
        button(layout, 50, Material.HOPPER, "<a>Sort: " + state.auctionSorting().name().replace('_', ' '), (_, c) -> {
            AuctionsSorting[] sorting = AuctionsSorting.values();
            int next = (state.auctionSorting().ordinal() + 1) % sorting.length;
            if (state.auctionFilter() == AuctionsFilter.BIN_ONLY && sorting[next] == AuctionsSorting.MOST_BIDS) next++;
            c.replace(this, state.withAuctionSorting(sorting[next % sorting.length]).withPage(0));
        });
        button(layout, 51, Material.GOLD_BLOCK, "<a>Filter: " + state.auctionFilter().name().replace('_', ' '), (_, c) -> {
            AuctionsFilter[] filters = AuctionsFilter.values();
            c.replace(this, state.withAuctionFilter(filters[(state.auctionFilter().ordinal() + 1) % filters.length]).withPage(0));
        });
        for (AuctionCategories category : AuctionCategories.values()) {
            int slot = category.ordinal();
            button(layout, slot, category.getDisplayMaterial(), state.auctionCategory() == category ? "<a>" + category.name() : "<7>" + category.name(),
                    (_, c) -> c.replace(this, state.withAuctionCategory(category).withPage(0)));
        }
        status(layout, SoloMarketData.snapshot().auctionUpdated());
    }

    static List<SoloMarketData.Product> bazaarProducts(SoloMarketData.Snapshot snapshot, BazaarCategories category,
                                                        String query, boolean ironman) {
        return snapshot.products().values().stream()
                .filter(p -> !ironman || p.type() == ItemType.BOOSTER_COOKIE)
                .filter(p -> category == null || Optional.ofNullable(BazaarCategories.getFromItem(p.type()))
                        .map(entry -> entry.getKey() == category).orElse(false))
                .filter(p -> matches(p.type().getDisplayName() + " " + p.type().name(), query))
                .sorted(Comparator.comparing(p -> p.type().getDisplayName())).toList();
    }

    static List<SoloMarketData.Auction> auctionListings(SoloMarketData.Snapshot snapshot, JSONObject account,
                                                         State state, long now) {
        Comparator<SoloMarketData.Auction> comparator = switch (state.auctionSorting()) {
            case HIGHEST_BID -> Comparator.comparingLong(SoloMarketData.Auction::price).reversed();
            case LOWEST_BID -> Comparator.comparingLong(SoloMarketData.Auction::price);
            case ENDING_SOON -> Comparator.comparingLong(SoloMarketData.Auction::end);
            case MOST_BIDS -> Comparator.comparingInt(SoloMarketData.Auction::bidCount).reversed();
        };
        return snapshot.auctions().values().stream()
                .filter(a -> a.end() > now && !SoloMarket.bought(account, a.id()))
                .filter(a -> state.auctionCategory() == null || a.marketCategory() == state.auctionCategory())
                .filter(a -> switch (state.auctionFilter()) {
                    case SHOW_ALL -> true;
                    case BIN_ONLY -> a.bin();
                    case AUCTIONS_ONLY -> !a.bin();
                })
                .filter(a -> matches(a.name() + " " + a.type().name() + " " + a.category(), state.query()))
                .sorted(comparator).toList();
    }

    private void orders(ViewLayout<State> layout, State state, ViewContext ctx, SkyBlockPlayer player) {
        boolean bazaar = state.screen() == Screen.ORDERS;
        boolean bids = state.screen() == Screen.BIDS;
        List<JSONObject> values = bazaar ? SoloMarket.orders(player) : bids ? SoloMarket.bids(player) : SoloMarket.listings(player);
        for (int i = state.page() * SLOTS.length; i < Math.min(values.size(), (state.page() + 1) * SLOTS.length); i++) {
            JSONObject order = values.get(i);
            String name = bazaar ? (order.getBoolean("buy") ? "Buy " : "Sell ") + order.getString("type") : order.getString("type");
            List<Text> lore = new ArrayList<>();
            lore.add(Text.of("<7>Price: <6>{}", format(order.getDouble("price"))));
            if (bazaar) {
                lore.add(Text.of("<7>Remaining: <a>{}/{}", order.getInt("remaining"), order.getInt("amount")));
                lore.add(Text.of("<7>Items to claim: <a>{}", order.getInt("items")));
                lore.add(Text.of("<7>Coins to claim: <6>{}", format(order.getDouble("coins"))));
            } else if (bids) lore.add(Text.of("<7>Status: <e>{}", order.getString("status")));
            else lore.add(Text.of(order.getBoolean("sold") ? "<a>Sold! Click to claim coins." : "<e>Click to inspect or cancel."));
            layout.slot(SLOTS[i % SLOTS.length], (_, _) -> ItemStacks.item(Material.PAPER, 1, Text.of("<a>{}", name), lore),
                    (_, c) -> c.replace(this, state.withScreen(bazaar ? Screen.ORDER : bids ? Screen.BID : Screen.LISTING).withId(order.getString("id"))));
        }
        pagination(layout, state, values.size());
        button(layout, 48, Material.ARROW, "<a>Go Back", (_, c) -> c.replace(this, state.withScreen(bazaar ? Screen.BAZAAR : Screen.AUCTIONS).withPage(0)));
        button(layout, 50, Material.CLOCK, "<a>Refresh", (_, c) -> {
            transact(player, state, () -> SoloMarket.settle(player, state.profile()), c, state, false);
        });
    }

    private void order(ViewLayout<State> layout, State state, ViewContext ctx, SkyBlockPlayer player) {
        boolean bazaar = state.screen() == Screen.ORDER;
        boolean bid = state.screen() == Screen.BID;
        var order = (bazaar ? SoloMarket.orders(player) : bid ? SoloMarket.bids(player) : SoloMarket.listings(player)).stream()
                .filter(o -> o.getString("id").equals(state.id())).findFirst().orElse(null);
        if (order == null) return;
        if (!bazaar) layout.slot(13, (_, _) -> display(new SkyBlockItem(UnderstandableSkyBlockItem.deserialize(order.getString("item")))));
        button(layout, 11, Material.CHEST, "<a>Claim", (_, c) -> {
            transact(player, state, () -> bazaar ? SoloMarket.claimOrder(player, state.profile(), state.id(), false)
                    : bid ? SoloMarket.claimBid(player, state.profile(), state.id()) : SoloMarket.claimListing(player, state.profile(), state.id()), c,
                    state.withScreen(bazaar ? Screen.ORDERS : bid ? Screen.BIDS : Screen.LISTINGS), true);
        });
        if (!bid && (bazaar || !order.getBoolean("sold"))) button(layout, 15, Material.BARRIER, "<c>Cancel and return remaining escrow", (_, c) -> {
            transact(player, state, () -> bazaar ? SoloMarket.claimOrder(player, state.profile(), state.id(), true)
                    : SoloMarket.claimListing(player, state.profile(), state.id()), c,
                    state.withScreen(bazaar ? Screen.ORDERS : Screen.LISTINGS), true);
        });
        button(layout, 48, Material.ARROW, "<a>Go Back", (_, c) -> c.replace(this, state.withScreen(bazaar ? Screen.ORDERS : bid ? Screen.BIDS : Screen.LISTINGS)));
    }

    private void confirm(ViewLayout<State> layout, State state, ViewContext ctx, SkyBlockPlayer player) {
        boolean auction = state.action() == Action.BUY_AUCTION || state.action() == Action.BID_AUCTION || state.action() == Action.SELL_AUCTION;
        State back = state.withScreen(auction ? Screen.AUCTIONS : Screen.PRODUCT).withAuction(null);
        if (state.confirmationUsed().get()) {
            button(layout, 48, Material.ARROW, "<a>Go Back", (_, c) -> c.replace(this, back));
            return;
        }
        SkyBlockItem item = state.action() == Action.BUY_AUCTION || state.action() == Action.BID_AUCTION ? new SkyBlockItem(UnderstandableSkyBlockItem.deserialize(state.auction().item()))
                : state.action() == Action.SELL_AUCTION ? new SkyBlockItem(UnderstandableSkyBlockItem.deserialize(state.item())) : new SkyBlockItem(state.type());
        layout.slot(13, (_, _) -> ItemStacks.appendLore(display(item), List.of(
                Text.empty(), Text.of("<7>Amount: <a>{}", auction ? item.getAmount() : state.amount()),
                Text.of(state.action() == Action.SELL_AUCTION ? "<7>Listing fee: <6>{} coins" : "<7>Total: <6>{} coins", format(state.total())),
                Text.of("<7>{}", state.action().name().replace('_', ' ')))));
        button(layout, 11, Material.LIME_STAINED_GLASS_PANE, "<a>Confirm", (_, c) -> {
            transact(player, state, () -> switch (state.action()) {
                case BUY, SELL -> SoloMarket.instant(player, state.profile(), state.type(), state.amount(), state.action() == Action.BUY, state.total());
                case BUY_ORDER, SELL_ORDER -> SoloMarket.placeOrder(player, state.profile(), state.type(), state.amount(), state.price(), state.action() == Action.BUY_ORDER);
                case BUY_AUCTION -> SoloMarket.buyAuction(player, state.profile(), state.auction());
                case BID_AUCTION -> SoloMarket.bidAuction(player, state.profile(), state.auction(), (long) state.total());
                case SELL_AUCTION -> SoloMarket.sellAuction(player, state.profile(), state.slot(), state.item(), state.price());
            }, c, back, true);
        });
        button(layout, 15, Material.RED_STAINED_GLASS_PANE, "<c>Cancel", (_, c) -> {
            if (isCurrent(state, c) && state.confirmationUsed().compareAndSet(false, true)) c.replace(this, back);
        });
    }

    @Override
    public void onClose(State state, ViewContext context, ViewSession.CloseReason reason) {
        if (state.screen() == Screen.CONFIRM) state.confirmationUsed().set(true);
    }

    private static boolean isCurrent(State state, ViewContext context) {
        var session = context.session();
        return session != null && !session.isClosed() && session.state() == state
                && context.player().getOpenInventory() == context.inventory();
    }

    private void pagination(ViewLayout<State> layout, State state, int size) {
        if (state.page() > 0) button(layout, 45, Material.ARROW, "<a>Previous Page", (_, c) -> c.replace(this, state.withPage(state.page() - 1)));
        if ((state.page() + 1) * SLOTS.length < size) button(layout, 53, Material.ARROW, "<a>Next Page", (_, c) -> c.replace(this, state.withPage(state.page() + 1)));
    }

    private void search(ViewLayout<State> layout, State state) {
        button(layout, 50, Material.OAK_SIGN, "<a>Search: " + state.query(), (_, c) ->
                new HypixelSignGUI(c.player()).open(new String[]{"Search", state.query()}).thenAccept(query -> {
                    if (query != null) c.player().openView(this, state.withQuery(query.trim()).withPage(0));
                }));
    }

    private void status(ViewLayout<State> layout, long updated) {
        boolean fresh = SoloMarketData.fresh(updated, System.currentTimeMillis());
        layout.slot(4, (_, _) -> ItemStacks.item(fresh ? Material.EMERALD : Material.CLOCK, 1,
                Text.of(fresh ? "<a>Market available" : "<e>Market data updating"),
                List.of(Text.of(fresh ? "<7>Prices updated {}s ago." : "<7>Trading resumes when fresh data arrives.", Math.max(0, (System.currentTimeMillis() - updated) / 1000)))));
    }

    private static void button(ViewLayout<State> layout, int slot, Material material, String name,
                               java.util.function.BiConsumer<net.swofty.type.generic.gui.v2.context.ClickContext<State>, ViewContext> handler) {
        layout.slot(slot, (_, _) -> ItemStacks.named(material, name), handler);
    }

    private static ItemStack.Builder display(SkyBlockItem item) { return new NonPlayerItemUpdater(item).getUpdatedItem(); }
    private static boolean matches(String value, String query) { return value.toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT)); }
    private static String format(double value) { return String.format(Locale.US, "%,.2f", value); }
    private static void result(SkyBlockPlayer player, String error) {
        player.sendMessage(error == null ? Text.of("<a>Transaction completed!") : Text.of("<c>{}", error));
    }

    private void transact(SkyBlockPlayer player, State state, Supplier<String> action, ViewContext context, State next, boolean notify) {
        if (!isCurrent(state, context) || !trading.compareAndSet(false, true)) return;
        if (state.screen() == Screen.CONFIRM && !state.confirmationUsed().compareAndSet(false, true)) {
            trading.set(false);
            return;
        }
        CompletableFuture.supplyAsync(action).whenComplete((error, failure) -> ScheduleUtility.nextTick(() -> {
            trading.set(false);
            if (!player.isOnline() || !state.profile().equals(player.getSkyblockDataHandler().getCurrentProfileId())) return;
            if (failure != null) {
                org.tinylog.Logger.error(failure, "Solo market operation failed");
                result(player, "The market is temporarily unavailable.");
            } else if (notify || error != null) result(player, error);
            if (isCurrent(state, context)) context.replace(this, next);
        }));
    }

    private static void number(SkyBlockPlayer player, String label, Consumer<Double> action) {
        new HypixelSignGUI(player).open(new String[]{label, ""}).thenAccept(input -> {
            if (input == null) return;
            try {
                double value = Double.parseDouble(input.replace(",", "").trim());
                if (!Double.isFinite(value) || value <= 0) throw new NumberFormatException();
                action.accept(value);
            } catch (IllegalArgumentException e) { player.sendMessage("<c>Please enter a valid positive number."); }
        });
    }
}
