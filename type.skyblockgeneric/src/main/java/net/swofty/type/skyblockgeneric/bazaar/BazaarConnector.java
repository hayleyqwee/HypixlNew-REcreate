package net.swofty.type.skyblockgeneric.bazaar;

import net.swofty.commons.ServiceType;
import net.swofty.commons.protocol.objects.bazaar.BazaarBuyProtocol;
import net.swofty.commons.protocol.objects.bazaar.BazaarCancelProtocol;
import net.swofty.commons.protocol.objects.bazaar.BazaarGetItemProtocol;
import net.swofty.commons.protocol.objects.bazaar.BazaarGetPendingOrdersProtocol;
import net.swofty.commons.protocol.objects.bazaar.BazaarGetPendingTransactionsProtocol;
import net.swofty.commons.protocol.objects.bazaar.BazaarProcessPendingTransactionsProtocol;
import net.swofty.commons.protocol.objects.bazaar.BazaarSellProtocol;
import net.swofty.commons.skyblock.item.ItemType;
import net.swofty.proxyapi.ProxyService;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;
import net.swofty.type.skyblockgeneric.market.SoloMarket;
import net.swofty.type.skyblockgeneric.market.SoloMarketData;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

public class BazaarConnector {
    private final SkyBlockPlayer player;
    private final ProxyService bazaarService;
    private static final DecimalFormat FORMATTER = new DecimalFormat("#,###.##");

    public BazaarConnector(SkyBlockPlayer player) {
        this.player = player;
        this.bazaarService = new ProxyService(ServiceType.BAZAAR);
    }

    private UUID getPlayerProfileUUID() {
        return player.getSkyblockDataHandler().getCurrentProfileId();
    }

    public CompletableFuture<List<BazaarOrder>> getPendingOrders() {
        var message = new BazaarGetPendingOrdersProtocol.BazaarGetPendingOrdersMessage(
                player.getUuid(),
                getPlayerProfileUUID()
        );

        return bazaarService.<BazaarGetPendingOrdersProtocol.BazaarGetPendingOrdersMessage,
                        BazaarGetPendingOrdersProtocol.BazaarGetPendingOrdersResponse>handleRequest(message)
                .thenApply(response -> response.orders().stream()
                        .map(order -> new BazaarOrder(
                                order.orderId(),
                                order.itemName(),
                                OrderSide.valueOf(order.side()),
                                order.price(),
                                order.amount(),
                                order.profileUUID()
                        ))
                        .toList());
    }

    public CompletableFuture<Boolean> cancelOrder(UUID orderId) {
        var message = new BazaarCancelProtocol.CancelMessage(
                orderId,
                player.getUuid(),
                getPlayerProfileUUID()
        );

        return bazaarService.<BazaarCancelProtocol.CancelMessage,
                        BazaarCancelProtocol.CancelResponse>handleRequest(message)
                .thenApply(response -> response.success());
    }

    public CompletableFuture<BazaarItemData> getItemData(ItemType itemType) {
        if (SoloMarketData.enabled()) {
            var product = SoloMarketData.snapshot().products().get(itemType);
            UUID virtual = new UUID(0, 0);
            return CompletableFuture.completedFuture(new BazaarItemData(itemType.name(),
                    product == null ? List.of() : product.bids().stream().map(l -> new MarketOrder(virtual, virtual, l.price(), l.amount())).toList(),
                    product == null ? List.of() : product.asks().stream().map(l -> new MarketOrder(virtual, virtual, l.price(), l.amount())).toList()));
        }
        var message = new BazaarGetItemProtocol.BazaarGetItemMessage(itemType.name());

        return bazaarService.<BazaarGetItemProtocol.BazaarGetItemMessage,
                        BazaarGetItemProtocol.BazaarGetItemResponse>handleRequest(message)
                .thenApply(response -> {
                    var buyOrders = response.buyOrders().stream()
                            .map(order -> new MarketOrder(
                                    order.playerUUID(),
                                    order.profileUUID(),
                                    order.price(),
                                    order.amount()
                            ))
                            .toList();

                    var sellOrders = response.sellOrders().stream()
                            .map(order -> new MarketOrder(
                                    order.playerUUID(),
                                    order.profileUUID(),
                                    order.price(),
                                    order.amount()
                            ))
                            .toList();

                    return new BazaarItemData(response.itemName(), buyOrders, sellOrders);
                });
    }

    public CompletableFuture<BazaarStatistics> getItemStatistics(ItemType itemType) {
        return getItemData(itemType).thenApply(data -> {
            var buyStats = calculateBuyStatistics(data.buyOrders());
            var sellStats = calculateSellStatistics(data.sellOrders());

            return new BazaarStatistics(
                    buyStats.highestPrice(),
                    buyStats.lowestPrice(),
                    buyStats.averagePrice(),
                    sellStats.lowestPrice(),
                    sellStats.highestPrice(),
                    sellStats.averagePrice()
            );
        });
    }

    private static CompletableFuture<BazaarResult> unavailableOnIronman() {
        return CompletableFuture.completedFuture(new BazaarResult(false, SoloMarket.IRONMAN_BAZAAR));
    }

    public CompletableFuture<BazaarResult> createBuyOrder(ItemType itemType, double pricePerUnit, int quantity) {
        if (player.isIronman()) return unavailableOnIronman();
        return submitBuyOrder(itemType, pricePerUnit, quantity, getPlayerProfileUUID());
    }

    private CompletableFuture<BazaarResult> submitBuyOrder(ItemType itemType, double pricePerUnit, int quantity, UUID profile) {
        var message = new BazaarBuyProtocol.BazaarBuyMessage(
                itemType.name(),
                quantity,
                pricePerUnit,
                player.getUuid(),
                profile
        );

        return bazaarService.<BazaarBuyProtocol.BazaarBuyMessage,
                        BazaarBuyProtocol.BazaarBuyResponse>handleRequest(message)
                .thenApply(response -> new BazaarResult(
                        response.success(),
                        response.success() ? "Buy order created!" : "Failed to create buy order"
                ));
    }

    public CompletableFuture<BazaarResult> createSellOrder(ItemType itemType, double pricePerUnit, int quantity) {
        if (player.isIronman()) return unavailableOnIronman();
        var message = new BazaarSellProtocol.BazaarSellMessage(
                itemType.name(),
                player.getUuid(),
                getPlayerProfileUUID(),
                pricePerUnit,
                quantity
        );

        return bazaarService.<BazaarSellProtocol.BazaarSellMessage,
                        BazaarSellProtocol.BazaarSellResponse>handleRequest(message)
                .thenApply(response -> new BazaarResult(
                        response.success(),
                        response.success() ? "Sell order created!" : "Failed to create sell order"
                ));
    }

    public CompletableFuture<BazaarResult> instantBuy(ItemType itemType, int quantity) {
        if (player.isIronman() && itemType != ItemType.BOOSTER_COOKIE) return unavailableOnIronman();
        UUID profile = getPlayerProfileUUID();
        if (SoloMarketData.enabled()) {
            return CompletableFuture.supplyAsync(() -> { try {
                double total = SoloMarket.preview(player, itemType, quantity, true);
                String error = SoloMarket.instant(player, profile, itemType, quantity, true, total);
                return new BazaarResult(error == null, error == null ? "Purchase completed!" : error);
            } catch (IllegalArgumentException e) {
                return new BazaarResult(false, e.getMessage());
            }});
        }
        return getItemStatistics(itemType).thenCompose(stats -> {
            if (!profile.equals(getPlayerProfileUUID())) return profileChanged();
            if (player.isIronman() && itemType != ItemType.BOOSTER_COOKIE) return unavailableOnIronman();
            if (stats.bestAsk() <= 0) {
                return CompletableFuture.completedFuture(
                        new BazaarResult(false, "No sell offers available!")
                );
            }

            double priceWithFee = stats.bestAsk() * 1.04;
            double totalCost = priceWithFee * quantity;

            if (totalCost > player.getCoins()) {
                return CompletableFuture.completedFuture(
                        new BazaarResult(false, "Need " + FORMATTER.format(totalCost) + " coins!")
                );
            }

            int maxSpace = player.maxItemFit(itemType);
            if (quantity > maxSpace) {
                return CompletableFuture.completedFuture(
                        new BazaarResult(false, "Not enough inventory space!")
                );
            }

            player.removeCoins(totalCost);

            return submitBuyOrder(itemType, priceWithFee, quantity, profile)
                    .thenApply(result -> {
                        player.getBazaarConnector().processAllPendingTransactions();
                        return result;
                    });
        });
    }

    private static CompletableFuture<BazaarResult> profileChanged() {
        return CompletableFuture.completedFuture(new BazaarResult(false, "Your profile changed. Please reopen the market."));
    }

    public CompletableFuture<BazaarResult> instantSell(ItemType itemType) {
        if (player.isIronman()) return unavailableOnIronman();
        UUID profile = getPlayerProfileUUID();
        if (SoloMarketData.enabled()) {
            return CompletableFuture.supplyAsync(() -> { try {
                int amount = SoloMarket.commodityAmount(player, itemType);
                double total = SoloMarket.preview(player, itemType, amount, false);
                String error = SoloMarket.instant(player, profile, itemType, amount, false, total);
                return new BazaarResult(error == null, error == null ? "Sale completed!" : error);
            } catch (IllegalArgumentException e) {
                return new BazaarResult(false, e.getMessage());
            }});
        }
        int availableAmount = player.getAmountInInventory(itemType);
        if (availableAmount <= 0) {
            return CompletableFuture.completedFuture(
                    new BazaarResult(false, "You don't have any " + itemType.getDisplayName() + "!")
            );
        }

        return getItemStatistics(itemType).thenCompose(stats -> {
            if (!profile.equals(getPlayerProfileUUID())) return profileChanged();
            if (player.isIronman()) return unavailableOnIronman();
            if (stats.bestBid() <= 0) {
                return CompletableFuture.completedFuture(
                        new BazaarResult(false, "No buy orders available!")
                );
            }

            var takenItems = player.takeItem(itemType, availableAmount);
            if (takenItems == null) {
                return CompletableFuture.completedFuture(
                        new BazaarResult(false, "Failed to remove items from inventory!")
                );
            }

            return createSellOrder(itemType, stats.bestBid(), availableAmount)
                    .thenApply(result -> {
                        player.getBazaarConnector().processAllPendingTransactions();
                        return result;
                    });
        });
    }

    public CompletableFuture<Boolean> isOnline() {
        if (SoloMarketData.enabled()) return CompletableFuture.completedFuture(SoloMarketData.fresh(SoloMarketData.snapshot().bazaarUpdated(), System.currentTimeMillis()));
        return bazaarService.isOnline();
    }

    public CompletableFuture<List<PendingTransaction>> getPendingTransactions() {
        var message = new BazaarGetPendingTransactionsProtocol.BazaarGetPendingTransactionsMessage(
                player.getUuid(),
                getPlayerProfileUUID()
        );

        return bazaarService.<BazaarGetPendingTransactionsProtocol.BazaarGetPendingTransactionsMessage,
                        BazaarGetPendingTransactionsProtocol.BazaarGetPendingTransactionsResponse>handleRequest(message)
                .thenApply(response -> response.transactions().stream()
                        .map(txInfo -> new PendingTransaction(
                                txInfo.id(),
                                txInfo.transactionType(),
                                new org.json.JSONObject(txInfo.transactionData()),
                                txInfo.createdAt()
                        ))
                        .collect(Collectors.toList()));
    }

    public CompletableFuture<TransactionProcessResult> processPendingTransactions(List<String> transactionIds) {
        var message = new BazaarProcessPendingTransactionsProtocol.BazaarProcessPendingTransactionsMessage(
                player.getUuid(),
                getPlayerProfileUUID(),
                transactionIds
        );

        return bazaarService.<BazaarProcessPendingTransactionsProtocol.BazaarProcessPendingTransactionsMessage,
                        BazaarProcessPendingTransactionsProtocol.BazaarProcessPendingTransactionsResponse>handleRequest(message)
                .thenApply(response -> new TransactionProcessResult(
                        response.processedCount(),
                        response.failedCount(),
                        response.successfulTransactionIds(),
                        response.failedTransactionIds()
                ));
    }

    public CompletableFuture<TransactionProcessResult> processAllPendingTransactions() {
        if (SoloMarketData.enabled()) {
            SoloMarketData.refresh();
            UUID profile = player.getSkyblockDataHandler().getCurrentProfileId();
            return CompletableFuture.supplyAsync(() -> {
                SoloMarket.settle(player, profile);
                return new TransactionProcessResult(0, 0, List.of(), List.of());
            });
        }
        // Non-blocking service availability check
        return isOnline().thenCompose(online -> {
            if (!online) {
                return CompletableFuture.completedFuture(new TransactionProcessResult(0, 0, List.of(), List.of()));
            }

            return getPendingTransactions().thenCompose(transactions -> {
                if (transactions == null || transactions.isEmpty()) {
                    return CompletableFuture.completedFuture(new TransactionProcessResult(0, 0, List.of(), List.of()));
                }

                return processTransactions(transactions);
            });
        });
    }

    private CompletableFuture<TransactionProcessResult> processTransactions(List<PendingTransaction> transactions) {

            player.sendMessage("<6>[Bazaar] <7>Processing {} pending transaction{}...",
                    transactions.size(), transactions.size() == 1 ? "" : "s");

            List<String> successfulIds = new ArrayList<>();
            List<String> failedIds = new ArrayList<>();

            for (PendingTransaction tx : transactions) {
                try {
                    boolean processed = BazaarAwarder.processPendingTransaction(
                            player,
                            tx.transactionType(),
                            tx.transactionData()
                    );

                    if (processed) {
                        successfulIds.add(tx.id());
                    } else {
                        failedIds.add(tx.id());
                    }
                } catch (Exception e) {
                    org.tinylog.Logger.error(e, "Failed to process pending transaction {}", tx.id());
                    failedIds.add(tx.id());
                }
            }

            CompletableFuture<TransactionProcessResult> result;
            if (!successfulIds.isEmpty()) {
                result = processPendingTransactions(successfulIds)
                        .thenApply(dbResult -> new TransactionProcessResult(
                                successfulIds.size(),
                                failedIds.size(),
                                successfulIds,
                                failedIds
                        ));
            } else {
                result = CompletableFuture.completedFuture(
                        new TransactionProcessResult(0, failedIds.size(), List.of(), failedIds)
                );
            }

            return result.thenApply(finalResult -> {
                if (finalResult.isFullySuccessful()) {
                    player.sendMessage("<6>[Bazaar] <a>All pending transactions processed successfully!");
                } else if (finalResult.hasFailures()) {
                    player.sendMessage("<6>[Bazaar] <e>Processed {} transaction{}, {} failed.",
                            finalResult.processedCount(), finalResult.processedCount() == 1 ? "" : "s",
                            finalResult.failedCount());
                } else if (finalResult.processedCount() > 0) {
                    player.sendMessage("<6>[Bazaar] <a>Processed {} pending transaction{}!",
                            finalResult.processedCount(), finalResult.processedCount() == 1 ? "" : "s");
                }
                return finalResult;
            });
    }

    private OrderStatistics calculateBuyStatistics(List<MarketOrder> buyOrders) {
        if (buyOrders.isEmpty()) {
            return new OrderStatistics(0, 0, 0);
        }

        // Single-pass calculation for better performance
        double total = 0;
        double highest = Double.MIN_VALUE;
        double lowest = Double.MAX_VALUE;

        for (MarketOrder order : buyOrders) {
            double price = order.price();
            total += price;
            if (price > highest) highest = price;
            if (price < lowest) lowest = price;
        }

        double average = total / buyOrders.size();
        return new OrderStatistics(highest, lowest, average);
    }

    private OrderStatistics calculateSellStatistics(List<MarketOrder> sellOrders) {
        if (sellOrders.isEmpty()) {
            return new OrderStatistics(0, 0, 0);
        }

        // Single-pass calculation for better performance
        double total = 0;
        double highest = Double.MIN_VALUE;
        double lowest = Double.MAX_VALUE;

        for (MarketOrder order : sellOrders) {
            double price = order.price();
            total += price;
            if (price > highest) highest = price;
            if (price < lowest) lowest = price;
        }

        double average = total / sellOrders.size();
        return new OrderStatistics(highest, lowest, average);
    }

    public enum OrderSide {
        BUY, SELL
    }

    public record BazaarOrder(
            UUID orderId,
            String itemName,
            OrderSide side,
            double price,
            double amount,
            UUID profileUUID
    ) {
        public ItemType getItemType() {
            try {
                return ItemType.valueOf(itemName);
            } catch (IllegalArgumentException e) {
                return null;
            }
        }

        public double getTotalValue() {
            return price * amount;
        }
    }

    public record MarketOrder(
            UUID playerUUID,
            UUID profileUUID,
            double price,
            double amount
    ) {}

    public record BazaarItemData(
            String itemName,
            List<MarketOrder> buyOrders,
            List<MarketOrder> sellOrders
    ) {
        public ItemType getItemType() {
            try {
                return ItemType.valueOf(itemName);
            } catch (IllegalArgumentException e) {
                return null;
            }
        }

        public boolean hasBuyOrders() {
            return !buyOrders.isEmpty();
        }

        public boolean hasSellOrders() {
            return !sellOrders.isEmpty();
        }
    }

    public record BazaarStatistics(
            double bestBid,
            double worstBid,
            double averageBid,
            double bestAsk,
            double worstAsk,
            double averageAsk
    ) {}

    public record BazaarResult(
            boolean success,
            String message
    ) {}

    public record PendingTransaction(
            String id,
            String transactionType,
            org.json.JSONObject transactionData,
            java.time.Instant createdAt
    ) {
        public boolean isSuccessfulTransaction() {
            return "SuccessfulBazaarTransaction".equals(transactionType);
        }

        public boolean isExpiredOrderTransaction() {
            return "OrderExpiredBazaarTransaction".equals(transactionType);
        }

        public String getDescription() {
            try {
                if (isSuccessfulTransaction()) {
                    String itemName = transactionData.getString("itemName");
                    double quantity = transactionData.getDouble("quantity");
                    double price = transactionData.getDouble("pricePerUnit");
                    return String.format("Trade completed: %.0fx %s at %.2f coins each",
                            quantity, itemName, price);
                } else if (isExpiredOrderTransaction()) {
                    String itemName = transactionData.getString("itemName");
                    String side = transactionData.getString("side");
                    double quantity = transactionData.getDouble("remainingQty");
                    return String.format("%s order expired: %.0fx %s",
                            side, quantity, itemName);
                }
            } catch (Exception e) {
                // Fall back to generic description if parsing fails
            }
            return "Pending " + transactionType;
        }
    }

    public record TransactionProcessResult(
            int processedCount,
            int failedCount,
            List<String> successfulTransactionIds,
            List<String> failedTransactionIds
    ) {
        public boolean hasFailures() {
            return failedCount > 0;
        }

        public boolean isFullySuccessful() {
            return failedCount == 0 && processedCount > 0;
        }
    }

    private record OrderStatistics(
            double highestPrice,
            double lowestPrice,
            double averagePrice
    ) {}
}
