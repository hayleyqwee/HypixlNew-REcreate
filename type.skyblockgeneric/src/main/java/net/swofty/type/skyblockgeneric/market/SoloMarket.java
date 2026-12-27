package net.swofty.type.skyblockgeneric.market;

import net.minestom.server.item.ItemStack;
import net.swofty.commons.skyblock.item.ItemType;
import net.swofty.commons.skyblock.item.UnderstandableSkyBlockItem;
import net.swofty.commons.data.SwoftyData;
import net.swofty.type.generic.data.datapoints.DatapointString;
import net.swofty.type.generic.data.datapoints.DatapointDouble;
import net.swofty.type.generic.data.domain.PlayerDataService;
import net.swofty.type.skyblockgeneric.data.SkyBlockDataHandler;
import net.swofty.type.skyblockgeneric.data.datapoints.DatapointInventory;
import net.swofty.type.skyblockgeneric.item.SkyBlockItem;
import net.swofty.type.skyblockgeneric.item.updater.PlayerItemUpdater;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;
import org.json.JSONArray;
import org.json.JSONObject;
import org.tinylog.Logger;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.function.Consumer;

public final class SoloMarket {
    public static final String IRONMAN_BAZAAR = "Ironman profiles may only buy Booster Cookies instantly.";
    public static final String IRONMAN_AUCTION = "The Auction House is unavailable on Ironman profiles.";
    private static final double SELL_TAX = 0.0125;
    private static final long WEEK = 7 * 24 * 60 * 60 * 1000L;

    private SoloMarket() {}

    public static JSONObject account(SkyBlockPlayer player) {
        String value = player.getSkyblockDataHandler().get(SkyBlockDataHandler.Data.SOLO_MARKET, DatapointString.class).getValue();
        return new JSONObject(value == null ? "{}" : value);
    }

    private static JSONArray array(JSONObject state, String key) {
        if (!state.has(key)) state.put(key, new JSONArray());
        return state.getJSONArray(key);
    }

    public static List<JSONObject> orders(SkyBlockPlayer player) {
        JSONObject state = account(player);
        return array(state, "orders").toList().stream().map(v -> new JSONObject((Map<?, ?>) v)).toList();
    }

    public static List<JSONObject> listings(SkyBlockPlayer player) {
        JSONObject state = account(player);
        return array(state, "listings").toList().stream().map(v -> new JSONObject((Map<?, ?>) v)).toList();
    }

    public static List<JSONObject> bids(SkyBlockPlayer player) {
        return array(account(player), "bids").toList().stream().map(v -> new JSONObject((Map<?, ?>) v)).toList();
    }

    public static boolean bought(JSONObject state, String id) {
        return state.optJSONObject("bought") != null && state.getJSONObject("bought").has(id);
    }

    public static Quote quote(SoloMarketData.Product product, boolean buy, int amount, JSONObject usage, double limit) {
        if (product == null || amount <= 0 || amount > 71_680 || !Double.isFinite(limit) || limit <= 0)
            throw new IllegalArgumentException("Invalid amount or price.");
        int remaining = amount;
        BigDecimal total = BigDecimal.ZERO;
        Map<String, Integer> consumed = new HashMap<>();
        for (var level : buy ? product.asks() : product.bids()) {
            if (buy ? level.price() > limit : level.price() < limit) break;
            String key = product.type().name() + (buy ? ":ask:" : ":bid:") + level.price();
            long available = Math.max(0L, level.amount() - usage.optLong(key));
            int take = (int) Math.min(remaining, available);
            if (take == 0) continue;
            total = total.add(BigDecimal.valueOf(level.price()).multiply(BigDecimal.valueOf(take)));
            consumed.put(key, take);
            remaining -= take;
            if (remaining == 0) break;
        }
        return new Quote(amount - remaining, total.setScale(2, buy ? RoundingMode.CEILING : RoundingMode.DOWN).doubleValue(), Map.copyOf(consumed));
    }

    private static JSONObject usage(JSONObject state, long updated) {
        if (state.optLong("depthSnapshot") != updated) {
            state.put("depthSnapshot", updated).put("usage", new JSONObject());
        }
        return state.getJSONObject("usage");
    }

    private static void consume(JSONObject usage, Quote quote) {
        quote.consumed().forEach((key, value) -> usage.put(key, usage.optLong(key) + value));
    }

    public static String instant(SkyBlockPlayer player, UUID profile, ItemType type, int amount, boolean buy, double acceptedTotal) {
        return change(player, profile, state -> {
            requireBazaar(player, type, buy);
            var snapshot = SoloMarketData.snapshot();
            JSONObject usage = usage(state, snapshot.bazaarUpdated());
            Quote quote = quote(snapshot.products().get(type), buy, amount, usage, buy ? Double.MAX_VALUE : Double.MIN_VALUE);
            if (quote.amount() != amount) throw new IllegalArgumentException("Not enough offers available for this amount.");
            double total = buy ? quote.total() : netSale(quote.total());
            if (buy ? total > acceptedTotal : total < acceptedTotal)
                throw new IllegalArgumentException("The price changed. Please confirm the new price.");
            if (buy) {
                if (capacity(player, type) < amount) throw new IllegalArgumentException("Not enough inventory space!");
                debit(player, total);
                deliver(player, type, amount);
            } else {
                takeCommodity(player, type, amount);
                credit(player, total);
            }
            consume(usage, quote);
        });
    }

    public static double preview(SkyBlockPlayer player, ItemType type, int amount, boolean buy) {
        requireBazaar(player, type, buy);
        var snapshot = SoloMarketData.snapshot();
        JSONObject state = account(player);
        Quote result = quote(snapshot.products().get(type), buy, amount, usage(state, snapshot.bazaarUpdated()),
                buy ? Double.MAX_VALUE : Double.MIN_VALUE);
        if (result.amount() != amount) throw new IllegalArgumentException("Not enough offers available for this amount.");
        return buy ? result.total() : netSale(result.total());
    }

    public static String placeOrder(SkyBlockPlayer player, UUID profile, ItemType type, int amount, double price, boolean buy) {
        return change(player, profile, state -> {
            requireBazaar(player, type, false);
            if (amount < 1 || amount > 71_680 || !Double.isFinite(price) || price < 0.1 || price != money(price))
                throw new IllegalArgumentException("Invalid amount or price.");
            double total = money(price * amount);
            if (buy) debit(player, total); else takeCommodity(player, type, amount);
            JSONObject order = new JSONObject().put("id", UUID.randomUUID().toString()).put("type", type.name())
                    .put("buy", buy).put("price", price).put("amount", amount).put("remaining", amount)
                    .put("items", 0).put("coins", 0).put("lastUpdated", SoloMarketData.snapshot().bazaarUpdated())
                    .put("created", System.currentTimeMillis());
            array(state, "orders").put(order);
        });
    }

    public static String claimOrder(SkyBlockPlayer player, UUID profile, String id, boolean cancel) {
        return change(player, profile, state -> {
            if (player.isIronman()) throw new IllegalArgumentException(IRONMAN_BAZAAR);
            JSONArray orders = array(state, "orders");
            int index = index(orders, id);
            JSONObject order = orders.getJSONObject(index);
            int remaining = order.getInt("remaining");
            int items = order.getInt("items");
            double coins = order.getDouble("coins");
            if (cancel) {
                if (order.getBoolean("buy")) coins += money(order.getDouble("price") * remaining);
                else items += remaining;
                remaining = 0;
            }
            ItemType type = ItemType.valueOf(order.getString("type"));
            if (items > 0) deliver(player, type, items);
            if (coins > 0) credit(player, coins);
            order.put("remaining", remaining).put("items", 0).put("coins", 0);
            if (remaining == 0) orders.remove(index);
        });
    }

    public static String buyAuction(SkyBlockPlayer player, UUID profile, SoloMarketData.Auction accepted) {
        return change(player, profile, state -> {
            requireAuction(player);
            var snapshot = SoloMarketData.snapshot();
            if (!SoloMarketData.fresh(snapshot.auctionUpdated(), System.currentTimeMillis()))
                throw new IllegalArgumentException("Auction data is updating. Please try again shortly.");
            var current = snapshot.auctions().get(accepted.id());
            if (current == null || !current.bin() || current.end() <= System.currentTimeMillis() || bought(state, current.id()))
                throw new IllegalArgumentException("This auction is no longer available.");
            if (current.price() != accepted.price() || !current.item().equals(accepted.item()))
                throw new IllegalArgumentException("This auction changed. Please reopen the listing.");
            SkyBlockItem item = new SkyBlockItem(UnderstandableSkyBlockItem.deserialize(current.item()));
            ItemStack delivery = PlayerItemUpdater.playerUpdate(player, item.getItemStack(), true).build();
            if (!player.canFitItem(delivery)) throw new IllegalArgumentException("Not enough inventory space!");
            debit(player, current.price());
            if (!player.getInventory().addItemStack(delivery)) throw new IllegalStateException("Inventory changed during delivery");
            if (!state.has("bought")) state.put("bought", new JSONObject());
            state.getJSONObject("bought").put(current.id(), current.end());
        });
    }

    public static String bidAuction(SkyBlockPlayer player, UUID profile, SoloMarketData.Auction accepted, long price) {
        return change(player, profile, state -> {
            requireAuction(player);
            var snapshot = SoloMarketData.snapshot();
            var current = snapshot.auctions().get(accepted.id());
            if (!SoloMarketData.fresh(snapshot.auctionUpdated(), System.currentTimeMillis()) || current == null
                    || current.bin() || current.end() <= System.currentTimeMillis() || !current.item().equals(accepted.item()))
                throw new IllegalArgumentException("This auction is no longer available. Please refresh.");
            if (price < current.minimumBid()) throw new IllegalArgumentException("The minimum bid changed. Please reopen the auction.");
            JSONArray bids = array(state, "bids");
            JSONObject previous = null;
            for (int i = 0; i < bids.length(); i++) if (bids.getJSONObject(i).getString("id").equals(current.id())) previous = bids.getJSONObject(i);
            long held = previous == null ? 0 : previous.getLong("price");
            if (price <= held) throw new IllegalArgumentException("Your new bid must exceed your previous bid.");
            debit(player, price - held);
            if (previous == null) {
                previous = new JSONObject().put("id", current.id()).put("item", current.item()).put("type", current.type().name())
                        .put("end", current.end()).put("status", "ACTIVE");
                bids.put(previous);
            }
            previous.put("price", price).put("lastSeen", snapshot.auctionUpdated()).put("highestBid", current.highestBid()).put("status", "ACTIVE");
        });
    }

    public static String claimBid(SkyBlockPlayer player, UUID profile, String id) {
        return change(player, profile, state -> {
            requireAuction(player);
            reconcile(state, SoloMarketData.snapshot(), System.currentTimeMillis());
            JSONArray bids = array(state, "bids");
            int index = index(bids, id);
            JSONObject bid = bids.getJSONObject(index);
            if (bid.getString("status").equals("ACTIVE")) throw new IllegalArgumentException("This auction is still running.");
            if (bid.getString("status").equals("WON")) {
                SkyBlockItem item = new SkyBlockItem(UnderstandableSkyBlockItem.deserialize(bid.getString("item")));
                ItemStack delivery = PlayerItemUpdater.playerUpdate(player, item.getItemStack(), true).build();
                if (!player.canFitItem(delivery)) throw new IllegalArgumentException("Not enough inventory space!");
                if (!player.getInventory().addItemStack(delivery)) throw new IllegalStateException("Inventory changed during delivery");
            } else credit(player, bid.getLong("price"));
            bids.remove(index);
        });
    }

    public static String sellAuction(SkyBlockPlayer player, UUID profile, int slot, String expectedItem, double price) {
        return change(player, profile, state -> {
            requireAuction(player);
            if (slot < 0 || slot >= 36 || !Double.isFinite(price) || price < 1)
                throw new IllegalArgumentException("Invalid auction price.");
            SkyBlockItem item = new SkyBlockItem(player.getInventory().getItemStack(slot));
            if (!item.toUnderstandable().serialize().equals(expectedItem) || item.getAttributeHandler().getSoulBoundData() != null)
                throw new IllegalArgumentException("This item cannot be auctioned or has changed.");
            ItemType type = item.getAttributeHandler().getPotentialType();
            if (type == null || SoloMarketData.snapshot().products().containsKey(type))
                throw new IllegalArgumentException("Sell this item through the Bazaar.");
            // Retain the project's existing listing fee and its 48-hour duration charge.
            double fee = Math.floor(price * .05 + LISTING_DURATION / 180_000.0);
            debit(player, fee);
            player.getInventory().setItemStack(slot, ItemStack.AIR);
            array(state, "listings").put(new JSONObject().put("id", UUID.randomUUID().toString()).put("item", expectedItem)
                    .put("type", type.name()).put("price", money(price)).put("created", System.currentTimeMillis())
                    .put("end", System.currentTimeMillis() + LISTING_DURATION).put("sold", false));
        });
    }

    private static final long LISTING_DURATION = 48 * 60 * 60 * 1000L;

    public static String claimListing(SkyBlockPlayer player, UUID profile, String id) {
        return change(player, profile, state -> {
            requireAuction(player);
            JSONArray listings = array(state, "listings");
            int index = index(listings, id);
            JSONObject listing = listings.getJSONObject(index);
            if (listing.getBoolean("sold")) credit(player, listing.getDouble("price"));
            else {
                SkyBlockItem item = new SkyBlockItem(UnderstandableSkyBlockItem.deserialize(listing.getString("item")));
                ItemStack delivery = PlayerItemUpdater.playerUpdate(player, item.getItemStack(), true).build();
                if (!player.canFitItem(delivery)) throw new IllegalArgumentException("Not enough inventory space!");
                if (!player.getInventory().addItemStack(delivery)) throw new IllegalStateException("Inventory changed during delivery");
            }
            listings.remove(index);
        });
    }

    public static String settle(SkyBlockPlayer player, UUID profile) {
        return change(player, profile, state -> {
            if (player.isIronman()) throw new IllegalArgumentException(IRONMAN_BAZAAR);
            reconcile(state, SoloMarketData.snapshot(), System.currentTimeMillis());
        });
    }

    static void reconcile(JSONObject state, SoloMarketData.Snapshot snapshot, long now) {
        JSONArray allOrders = array(state, "orders");
        for (int i = 0; i < allOrders.length(); i++) {
            JSONObject order = allOrders.getJSONObject(i);
            int remaining = order.getInt("remaining");
            if (remaining == 0 || now - order.getLong("created") < WEEK) continue;
            if (order.getBoolean("buy")) order.put("coins", money(order.getDouble("coins") + order.getDouble("price") * remaining));
            else order.put("items", order.getInt("items") + remaining);
            order.put("remaining", 0);
        }
        if (SoloMarketData.fresh(snapshot.bazaarUpdated(), now)) {
            JSONObject usage = usage(state, snapshot.bazaarUpdated());
            JSONArray orders = array(state, "orders");
            for (int i = 0; i < orders.length(); i++) {
                JSONObject order = orders.getJSONObject(i);
                int remaining = order.getInt("remaining");
                if (remaining == 0) continue;
                long previous = order.getLong("lastUpdated");
                if (previous >= snapshot.bazaarUpdated()) continue;
                order.put("lastUpdated", snapshot.bazaarUpdated());
                if (now - order.getLong("created") >= WEEK) continue;
                var product = snapshot.products().get(ItemType.valueOf(order.getString("type")));
                if (product == null) continue;
                boolean buy = order.getBoolean("buy");
                double price = order.getDouble("price");
                Quote crossed = quote(product, buy, remaining, usage, price);
                int fill = crossed.amount();
                double actual = crossed.total();
                consume(usage, crossed);
                double best = buy ? product.bid() : product.ask();
                if (fill < remaining && best > 0 && (buy ? price >= best : price <= best)) {
                    // The API has no per-order executions. Approximate passive fills using observed weekly taker volume.
                    long elapsed = Math.min(snapshot.bazaarUpdated() - previous, maximumObservedInterval());
                    double volume = buy ? product.sellMovingWeek() : product.buyMovingWeek();
                    String flowKey = product.type().name() + (buy ? ":buyFlow" : ":sellFlow");
                    if (!state.has("flow")) state.put("flow", new JSONObject());
                    JSONObject flows = state.getJSONObject("flow");
                    JSONObject flow = flows.optJSONObject(flowKey);
                    if (flow == null) { flow = new JSONObject().put("updated", previous).put("available", 0); flows.put(flowKey, flow); }
                    if (flow.getLong("updated") < snapshot.bazaarUpdated()) {
                        elapsed = Math.min(snapshot.bazaarUpdated() - flow.getLong("updated"), maximumObservedInterval());
                        flow.put("available", flow.getDouble("available") % 1 + Math.max(0, volume) * elapsed / WEEK)
                                .put("updated", snapshot.bazaarUpdated());
                    }
                    int passive = (int) Math.min(remaining - fill, Math.floor(flow.getDouble("available")));
                    flow.put("available", flow.getDouble("available") - passive);
                    fill += passive;
                    actual += money(price * passive);
                }
                if (fill == 0) continue;
                order.put("remaining", remaining - fill);
                if (buy) {
                    order.put("items", order.getInt("items") + fill);
                    order.put("coins", money(order.getDouble("coins") + Math.max(0, price * fill - actual)));
                } else order.put("coins", money(order.getDouble("coins") + netSale(actual)));
            }
        }
        JSONObject bought = state.optJSONObject("bought");
        if (bought != null) for (String id : new HashSet<>(bought.keySet())) if (bought.getLong(id) < now) bought.remove(id);
        if (!SoloMarketData.fresh(snapshot.auctionUpdated(), now)) return;
        JSONArray bids = array(state, "bids");
        for (int i = 0; i < bids.length(); i++) {
            JSONObject bid = bids.getJSONObject(i);
            if (!bid.getString("status").equals("ACTIVE")) continue;
            var current = snapshot.auctions().get(bid.getString("id"));
            if (current != null) {
                bid.put("highestBid", Math.max(bid.getLong("highestBid"), current.highestBid())).put("lastSeen", snapshot.auctionUpdated());
                if (current.highestBid() >= bid.getLong("price")) bid.put("status", "OUTBID");
            }
            if (!bid.getString("status").equals("ACTIVE")) continue;
            if (now >= bid.getLong("end")) {
                // A local bid never enters Hypixel. Settle this simulated auction against the last observed competition.
                bid.put("status", bid.getLong("highestBid") < bid.getLong("price") ? "WON" : "OUTBID");
            } else if (current == null && snapshot.auctionUpdated() > bid.getLong("lastSeen")) bid.put("status", "CANCELLED");
        }
        JSONArray listings = array(state, "listings");
        for (int i = 0; i < listings.length(); i++) {
            JSONObject listing = listings.getJSONObject(i);
            if (listing.getBoolean("sold") || listing.getLong("end") <= now || now - listing.getLong("created") < 60_000) continue;
            String serialized = listing.getString("item");
            // Only compare identical upgrades and stack sizes, so an unupgraded item cannot sell at a maxed item's price.
            double comparable = snapshot.auctions().values().stream()
                    .filter(a -> a.bin() && a.type().name().equals(listing.getString("type")) && a.end() > now)
                    .filter(a -> equivalent(serialized, a.item()))
                    .mapToDouble(SoloMarketData.Auction::price).min().orElse(0);
            if (comparable > 0 && listing.getDouble("price") <= comparable) listing.put("sold", true);
        }
    }

    private static long maximumObservedInterval() { return 15 * 60 * 1000L; }

    static boolean equivalent(String left, String right) {
        var a = new SkyBlockItem(UnderstandableSkyBlockItem.deserialize(left));
        var b = new SkyBlockItem(UnderstandableSkyBlockItem.deserialize(right));
        new net.swofty.type.skyblockgeneric.item.updater.NonPlayerItemUpdater(a).getUpdatedItem();
        new net.swofty.type.skyblockgeneric.item.updater.NonPlayerItemUpdater(b).getUpdatedItem();
        a.getAttribute("unique-tracked-id").setValue("none");
        b.getAttribute("unique-tracked-id").setValue("none");
        return a.isSimilar(b);
    }

    private static int index(JSONArray values, String id) {
        for (int i = 0; i < values.length(); i++) if (values.getJSONObject(i).getString("id").equals(id)) return i;
        throw new IllegalArgumentException("This order is no longer available.");
    }

    private static void requireAuction(SkyBlockPlayer player) {
        if (player.isIronman()) throw new IllegalArgumentException(IRONMAN_AUCTION);
    }

    private static void requireBazaar(SkyBlockPlayer player, ItemType type, boolean instantBuy) {
        if (player.isIronman() && (!instantBuy || type != ItemType.BOOSTER_COOKIE))
            throw new IllegalArgumentException(IRONMAN_BAZAAR);
        if (!SoloMarketData.fresh(SoloMarketData.snapshot().bazaarUpdated(), System.currentTimeMillis()))
            throw new IllegalArgumentException("Bazaar data is updating. Please try again shortly.");
        if (!SoloMarketData.snapshot().products().containsKey(type)) throw new IllegalArgumentException("This item is unavailable.");
    }

    private static void debit(SkyBlockPlayer player, double amount) {
        if (!Double.isFinite(amount) || amount < 0 || !Double.isFinite(player.getCoins()) || player.getCoins() < amount)
            throw new IllegalArgumentException("Not enough coins!");
        player.getSkyblockDataHandler().get(SkyBlockDataHandler.Data.COINS, DatapointDouble.class)
                .deserializeValue(Double.toString(player.getCoins() - amount));
    }

    private static void credit(SkyBlockPlayer player, double amount) {
        double result = player.getCoins() + amount;
        if (!Double.isFinite(amount) || amount < 0 || !Double.isFinite(result)) throw new IllegalArgumentException("Invalid coin amount.");
        player.getSkyblockDataHandler().get(SkyBlockDataHandler.Data.COINS, DatapointDouble.class).deserializeValue(Double.toString(result));
    }

    public static int commodityAmount(SkyBlockPlayer player, ItemType type) {
        int amount = 0;
        for (int slot = 0; slot < 36; slot++) {
            SkyBlockItem item = new SkyBlockItem(player.getInventory().getItemStack(slot));
            if (isCommodity(item, type)) amount += item.getAmount();
        }
        return amount;
    }

    private static boolean isCommodity(SkyBlockItem item, ItemType type) {
        if (item.getAttributeHandler().getPotentialType() != type || item.getAttributeHandler().getSoulBoundData() != null) return false;
        return item.isSimilar(new SkyBlockItem(type, item.getAmount()));
    }

    private static void takeCommodity(SkyBlockPlayer player, ItemType type, int amount) {
        if (commodityAmount(player, type) < amount) throw new IllegalArgumentException("Not enough unmodified items in your inventory!");
        for (int slot = 0; slot < 36 && amount > 0; slot++) {
            ItemStack stack = player.getInventory().getItemStack(slot);
            if (!isCommodity(new SkyBlockItem(stack), type)) continue;
            int take = Math.min(amount, stack.amount());
            player.getInventory().setItemStack(slot, stack.consume(take));
            amount -= take;
        }
    }

    private static void deliver(SkyBlockPlayer player, ItemType type, int amount) {
        if (capacity(player, type) < amount) throw new IllegalArgumentException("Not enough inventory space!");
        int maximum = new SkyBlockItem(type).getItemStack().maxStackSize();
        while (amount > 0) {
            int size = Math.min(maximum, amount);
            ItemStack stack = PlayerItemUpdater.playerUpdate(player, new SkyBlockItem(type, size).getItemStack(), true).build();
            if (!player.getInventory().addItemStack(stack)) throw new IllegalStateException("Inventory changed during delivery");
            amount -= size;
        }
    }

    private static int capacity(SkyBlockPlayer player, ItemType type) {
        int capacity = 0;
        ItemStack expected = PlayerItemUpdater.playerUpdate(player, new SkyBlockItem(type).getItemStack(), true).build();
        for (int slot = 0; slot < 36; slot++) {
            ItemStack stack = player.getInventory().getItemStack(slot);
            if (stack.isAir()) capacity += expected.maxStackSize();
            else if (stack.isSimilar(expected)) capacity += Math.max(0, expected.maxStackSize() - stack.amount());
        }
        return capacity;
    }

    public static double money(double value) {
        if (!Double.isFinite(value) || value < 0) throw new IllegalArgumentException("Invalid price.");
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }

    public static double netSale(double total) {
        return BigDecimal.valueOf(total).multiply(BigDecimal.valueOf(1 - SELL_TAX)).setScale(2, RoundingMode.DOWN).doubleValue();
    }

    private static String change(SkyBlockPlayer player, UUID profile, Consumer<JSONObject> action) {
        String[] error = {null};
        PlayerDataService.runLifecycleTransition(player.getUuid(), () -> {
            if (!player.isOnline() || PlayerDataService.isSaveSuppressed(player.getUuid())
                    || !profile.equals(player.getSkyblockDataHandler().getCurrentProfileId())) {
                error[0] = "Your profile changed. Please reopen the market.";
                return;
            }
            var data = player.getSkyblockDataHandler();
            var point = data.get(SkyBlockDataHandler.Data.SOLO_MARKET, DatapointString.class);
            String before = point.getValue();
            var previousInventory = data.get(SkyBlockDataHandler.Data.INVENTORY, DatapointInventory.class).deepClone();
            ItemStack[] inventory = player.getInventory().getItemStacks().clone();
            double coins = player.getCoins();
            try {
                JSONObject state = new JSONObject(before == null ? "{}" : before);
                action.accept(state);
                boolean inventoryChanged = !Arrays.equals(inventory, player.getInventory().getItemStacks());
                var inventoryPoint = inventoryChanged ? (DatapointInventory) SkyBlockDataHandler.Data.INVENTORY.onQuit.apply(player) : previousInventory;
                String marketValue = point.getSerializer().serialize(state.toString());
                String coinValue = data.get(SkyBlockDataHandler.Data.COINS, DatapointDouble.class).getSerializedValue();
                String inventoryValue = inventoryPoint.getSerializedValue();
                if (!state.toString().equals(before) || player.getCoins() != coins || inventoryChanged) {
                    SwoftyData.profile().transaction(profile, (net.swofty.transaction.TransactionConsumer) tx -> {
                        tx.set(SkyBlockDataHandler.Data.SOLO_MARKET.profileField(), marketValue);
                        tx.set(SkyBlockDataHandler.Data.COINS.profileField(), coinValue);
                        tx.set(SkyBlockDataHandler.Data.INVENTORY.profileField(), inventoryValue);
                    });
                }
                point.deserializeValue(marketValue);
                data.get(SkyBlockDataHandler.Data.INVENTORY, DatapointInventory.class).deserializeValue(inventoryValue);
            } catch (Exception e) {
                data.get(SkyBlockDataHandler.Data.COINS, DatapointDouble.class).deserializeValue(Double.toString(coins));
                for (int slot = 0; slot < inventory.length; slot++) player.getInventory().setItemStack(slot, inventory[slot]);
                point.deserializeValue(point.getSerializer().serialize(before));
                data.get(SkyBlockDataHandler.Data.INVENTORY, DatapointInventory.class).setFrom(previousInventory);
                error[0] = e instanceof IllegalArgumentException ? e.getMessage() : "The transaction failed. Your coins and inventory were restored.";
                if (!(e instanceof IllegalArgumentException)) Logger.error(e, "Solo market transaction failed for {}", player.getUuid());
            }
        });
        return error[0];
    }

    public record Quote(int amount, double total, Map<String, Integer> consumed) {}
}
