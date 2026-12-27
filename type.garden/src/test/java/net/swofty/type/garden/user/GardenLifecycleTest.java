package net.swofty.type.garden.user;

import com.mongodb.client.FindIterable;
import com.mongodb.client.MongoCollection;
import net.minestom.server.MinecraftServer;
import net.minestom.server.world.DimensionType;
import net.swofty.DataAPI;
import net.swofty.commons.data.SwoftyData;
import net.swofty.type.skyblockgeneric.data.monogdb.GardenDatabase;
import org.bson.Document;
import org.junit.jupiter.api.*;
import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class GardenLifecycleTest {
    private static Object previousAccount;
    private static Object previousPool;
    private static MongoCollection<Document> previousCollection;

    @BeforeAll static void initialize() throws Exception {
        MinecraftServer.init();
        MinecraftServer.getDimensionTypeRegistry().register("skyblock:island", DimensionType.builder().build());
        previousAccount = field("account").get(null);
        previousPool = field("pool").get(null);
        previousCollection = GardenDatabase.collection;
        field("account").set(null, Proxy.newProxyInstance(DataAPI.class.getClassLoader(),
                new Class<?>[]{DataAPI.class}, (_, _, _) -> null));
        field("pool").set(null, new JedisPool() {
            @Override public Jedis getResource() {
                return new Jedis() {
                    @Override public String hget(String key, String name) { return null; }
                    @Override public void close() {}
                };
            }
        });
        GardenDatabase.collection = emptyCollection();
    }

    @AfterAll static void stop() throws Exception {
        field("account").set(null, previousAccount);
        field("pool").set(null, previousPool);
        GardenDatabase.collection = previousCollection;
        MinecraftServer.stopCleanly();
    }

    @Test void missingSeedBuildsTheStarterGardenBeforeArrivals() throws Exception {
        java.nio.file.Files.deleteIfExists(net.swofty.type.garden.world.GardenAssetRegistry.getGardenSeed());
        var garden = new SkyBlockGarden(UUID.randomUUID());
        try {
            var instance = garden.getSharedInstance().get(10, TimeUnit.SECONDS);
            assertEquals(net.minestom.server.instance.block.Block.STONE_BRICKS, instance.getBlock(0, 70, 0));
            assertEquals(net.minestom.server.instance.block.Block.AIR, instance.getBlock(0, 71, 0));
            assertEquals("7", instance.getBlock(6, 71, 6).getProperty("age"));
        } finally {
            garden.runVacantCheck();
        }
    }

    @Test void unreadableSeedCompletesLoadExceptionallyInsteadOfHangingProfileSwitch() throws Exception {
        var seed = net.swofty.type.garden.world.GardenAssetRegistry.getGardenSeed();
        java.nio.file.Files.deleteIfExists(seed);
        java.nio.file.Files.createDirectories(seed);
        var garden = new SkyBlockGarden(UUID.randomUUID());
        int registeredBefore = MinecraftServer.getInstanceManager().getInstances().size();
        var first = garden.getSharedInstance();
        var failure = assertThrows(ExecutionException.class, () -> first.get(5, TimeUnit.SECONDS));
        assertTrue(failure.getCause().getMessage().contains("Failed to create Garden world"));
        assertFalse(garden.isCreated());
        assertNull(garden.getGardenInstance());
        assertEquals(registeredBefore, MinecraftServer.getInstanceManager().getInstances().size(), "Failed load must release both registered instances");
        var retry = garden.getSharedInstance();
        assertNotSame(first, retry);
        assertThrows(ExecutionException.class, () -> retry.get(5, TimeUnit.SECONDS));
        java.nio.file.Files.delete(seed);
        java.nio.file.Files.write(seed, net.hollowcube.polar.PolarWriter.write(new net.hollowcube.polar.PolarWorld()));
        try {
            var loaded = garden.getSharedInstance().get(10, TimeUnit.SECONDS);
            assertSame(loaded, garden.getGardenInstance());
            assertTrue(garden.isCreated());
            garden.runVacantCheck();
            assertNull(garden.getGardenInstance());
            assertFalse(garden.isCreated());
        } finally {
            java.nio.file.Files.deleteIfExists(seed);
        }
    }

    @SuppressWarnings("unchecked")
    @Test void concurrentRequestsShareOneLoadAndVacantCheckWaitsForIt() throws Exception {
        var seed = net.swofty.type.garden.world.GardenAssetRegistry.getGardenSeed();
        java.nio.file.Files.createDirectories(seed.getParent());
        java.nio.file.Files.write(seed, net.hollowcube.polar.PolarWriter.write(new net.hollowcube.polar.PolarWorld()));
        var entered = new java.util.concurrent.CountDownLatch(1);
        var release = new java.util.concurrent.CountDownLatch(1);
        var empty = emptyCollection();
        GardenDatabase.collection = (MongoCollection<Document>) Proxy.newProxyInstance(MongoCollection.class.getClassLoader(),
                new Class<?>[]{MongoCollection.class}, (_, method, args) -> {
                    if (method.getName().equals("find")) {
                        entered.countDown();
                        if (!release.await(10, TimeUnit.SECONDS)) throw new IllegalStateException("Load gate timed out");
                    }
                    return method.invoke(empty, args);
                });
        var garden = new SkyBlockGarden(UUID.randomUUID());
        try {
            var first = garden.getSharedInstance();
            assertTrue(entered.await(5, TimeUnit.SECONDS));
            var second = garden.getSharedInstance();
            assertSame(first, second, "Concurrent Garden requests must await the same complete load");
            var instance = garden.getGardenInstance();
            garden.runVacantCheck();
            assertSame(instance, garden.getGardenInstance());
            assertFalse(first.isDone());
            release.countDown();
            assertSame(first.get(10, TimeUnit.SECONDS), second.get(10, TimeUnit.SECONDS));
            assertSame(first, garden.getSharedInstance());
            garden.runVacantCheck();
            assertNull(garden.getGardenInstance());
            assertNotSame(first, garden.getSharedInstance());
        } finally {
            release.countDown();
            GardenDatabase.collection = empty;
            garden.getSharedInstance().get(10, TimeUnit.SECONDS);
            garden.runVacantCheck();
            java.nio.file.Files.deleteIfExists(seed);
        }
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(booleans = {false, true})
    void profileSwitchArrivalKeepsTargetGardenUntilInstanceTransferFinishes(boolean fails) throws Exception {
        var seed = net.swofty.type.garden.world.GardenAssetRegistry.getGardenSeed();
        java.nio.file.Files.createDirectories(seed.getParent());
        java.nio.file.Files.write(seed, net.hollowcube.polar.PolarWriter.write(new net.hollowcube.polar.PolarWorld()));
        var player = new ArrivingPlayer();
        var source = new SkyBlockGarden(UUID.randomUUID());
        var target = new SkyBlockGarden(player.data.getCurrentProfileId());
        var instance = target.getSharedInstance().get(10, TimeUnit.SECONDS);
        var transfer = java.util.concurrent.CompletableFuture.runAsync(() -> source.switchProfile(player));
        try {
            assertTrue(player.entered.await(5, TimeUnit.SECONDS));
            target.runVacantCheck();
            assertSame(instance, target.getGardenInstance(), "Pending profile arrival must keep the target Garden loaded");
            assertFalse(transfer.isDone());
            if (fails) {
                player.arrival.completeExceptionally(new IllegalStateException("Transfer rejected"));
                assertThrows(ExecutionException.class, () -> transfer.get(5, TimeUnit.SECONDS));
            } else {
                player.arrival.complete(null);
                transfer.get(5, TimeUnit.SECONDS);
            }
            assertSame(target, player.getSkyBlockGarden());
            target.runVacantCheck();
            assertNull(target.getGardenInstance());
        } finally {
            player.arrival.complete(null);
            transfer.handle((_, _) -> null).get(5, TimeUnit.SECONDS);
            target.runVacantCheck();
            java.nio.file.Files.deleteIfExists(seed);
        }
    }

    @Test void failedFirstSpawnReturnsPlayerToIsland() throws Exception {
        var player = new ArrivingPlayer();
        var garden = SkyBlockGarden.getOrCreate(player.data.getCurrentProfileId());
        var instance = garden.getSharedInstance().get(10, TimeUnit.SECONDS);
        try {
            var event = new net.swofty.type.garden.events.traditional.ActionPlayerTeleport();
            event.run(new net.minestom.server.event.player.PlayerSpawnEvent(player, instance, true));
            player.arrival.completeExceptionally(new IllegalStateException("Transfer rejected"));
            assertEquals(net.swofty.commons.ServerType.SKYBLOCK_ISLAND, player.destination.get(2, TimeUnit.SECONDS));
            assertFalse(player.teleported.isDone());
        } finally {
            garden.runVacantCheck();
        }
    }

    @Test void firstSpawnKeepsGardenLoadedAndTeleportsOnlyAfterInstanceTransfer() throws Exception {
        var seed = net.swofty.type.garden.world.GardenAssetRegistry.getGardenSeed();
        java.nio.file.Files.createDirectories(seed.getParent());
        java.nio.file.Files.write(seed, net.hollowcube.polar.PolarWriter.write(new net.hollowcube.polar.PolarWorld()));
        var player = new ArrivingPlayer();
        var garden = SkyBlockGarden.getOrCreate(player.data.getCurrentProfileId());
        var instance = garden.getSharedInstance().get(10, TimeUnit.SECONDS);
        var event = new net.swofty.type.garden.events.traditional.ActionPlayerTeleport();
        try {
            event.run(new net.minestom.server.event.player.PlayerSpawnEvent(player, instance, false));
            assertEquals(1, player.entered.getCount());
            event.run(new net.minestom.server.event.player.PlayerSpawnEvent(player, instance, true));
            assertTrue(player.entered.await(5, TimeUnit.SECONDS));
            assertFalse(player.teleported.isDone(), "Position transfer must await instance transfer");
            garden.runVacantCheck();
            assertSame(instance, garden.getGardenInstance());
            player.arrival.complete(null);
            player.teleported.get(5, TimeUnit.SECONDS);
            garden.runVacantCheck();
            assertNull(garden.getGardenInstance());
        } finally {
            player.arrival.complete(null);
            garden.runVacantCheck();
            java.nio.file.Files.deleteIfExists(seed);
        }
    }

    @Test void vacantLoopUnloadsGardenAfterAllPlayersHaveLeft() throws Exception {
        var seed = net.swofty.type.garden.world.GardenAssetRegistry.getGardenSeed();
        java.nio.file.Files.createDirectories(seed.getParent());
        java.nio.file.Files.write(seed, net.hollowcube.polar.PolarWriter.write(new net.hollowcube.polar.PolarWorld()));
        var garden = SkyBlockGarden.getOrCreate(UUID.randomUUID());
        try {
            garden.getSharedInstance().get(10, TimeUnit.SECONDS);
            assertTrue(garden.getGardenInstance().getPlayers().isEmpty());
            var scheduler = net.minestom.server.timer.Scheduler.newScheduler();
            SkyBlockGarden.runVacantLoop(scheduler);
            scheduler.processTickEnd();
            assertNull(garden.getGardenInstance(), "Vacant world must be found without any online player referencing it");
            assertFalse(garden.isCreated());
        } finally {
            garden.runVacantCheck();
            java.nio.file.Files.deleteIfExists(seed);
        }
    }

    @Test void blocksSaveAndReloadOnlyInTheirOwnProfileGarden() throws Exception {
        var seed = net.swofty.type.garden.world.GardenAssetRegistry.getGardenSeed();
        java.nio.file.Files.createDirectories(seed.getParent());
        java.nio.file.Files.write(seed, net.hollowcube.polar.PolarWriter.write(new net.hollowcube.polar.PolarWorld()));
        var documents = new java.util.concurrent.ConcurrentHashMap<String, Document>();
        var codec = com.mongodb.MongoClientSettings.getDefaultCodecRegistry();
        @SuppressWarnings("unchecked") var collection = (MongoCollection<Document>) Proxy.newProxyInstance(
                MongoCollection.class.getClassLoader(), new Class<?>[]{MongoCollection.class}, (_, method, args) -> {
                    String id = ((org.bson.conversions.Bson) args[0]).toBsonDocument(Document.class, codec).getString("_id").getValue();
                    if (method.getName().equals("find")) {
                        return Proxy.newProxyInstance(FindIterable.class.getClassLoader(), new Class<?>[]{FindIterable.class},
                                (_, find, _) -> {
                                    if (find.getName().equals("first")) return documents.get(id);
                                    throw new UnsupportedOperationException(find.toString());
                                });
                    }
                    if (method.getName().equals("updateOne")) {
                        var update = ((org.bson.conversions.Bson) args[1]).toBsonDocument(Document.class, codec);
                        var values = Document.parse(update.getDocument("$set").toJson());
                        documents.computeIfAbsent(id, _ -> new Document("_id", id)).putAll(values);
                        return null;
                    }
                    throw new UnsupportedOperationException(method.toString());
                });
        GardenDatabase.collection = collection;
        var firstId = UUID.randomUUID();
        var secondId = UUID.randomUUID();
        var first = new SkyBlockGarden(firstId);
        var second = new SkyBlockGarden(secondId);
        try {
            var firstInstance = first.getSharedInstance().get(10, TimeUnit.SECONDS);
            var secondInstance = second.getSharedInstance().get(10, TimeUnit.SECONDS);
            var firstContainer = firstInstance.getInstanceContainer();
            var secondContainer = secondInstance.getInstanceContainer();
            firstInstance.loadChunk(0, 0).get(5, TimeUnit.SECONDS);
            secondInstance.loadChunk(0, 0).get(5, TimeUnit.SECONDS);
            firstInstance.setBlock(0, 80, 0, net.minestom.server.instance.block.Block.DIAMOND_BLOCK);
            secondInstance.setBlock(0, 80, 0, net.minestom.server.instance.block.Block.EMERALD_BLOCK);
            SkyBlockGarden.saveLoadedGardens();
            assertEquals(java.util.Set.of(firstId.toString(), secondId.toString()), documents.keySet());
            assertSame(firstInstance, first.getGardenInstance(), "Shutdown flush saves worlds before player cleanup unloads them");
            assertSame(secondInstance, second.getGardenInstance());
            first.runVacantCheck();
            second.runVacantCheck();
            assertFalse(MinecraftServer.getInstanceManager().getInstances().contains(firstInstance));
            assertFalse(MinecraftServer.getInstanceManager().getInstances().contains(firstContainer));
            assertFalse(MinecraftServer.getInstanceManager().getInstances().contains(secondInstance));
            assertFalse(MinecraftServer.getInstanceManager().getInstances().contains(secondContainer));
            assertEquals(java.util.Set.of(firstId.toString(), secondId.toString()), documents.keySet());
            assertNotEquals(documents.get(firstId.toString()).get("polar_blob"), documents.get(secondId.toString()).get("polar_blob"));
            assertTrue(documents.get(firstId.toString()).getLong("last_saved") > 0);
            var restoredFirst = first.getSharedInstance().get(10, TimeUnit.SECONDS);
            var restoredSecond = second.getSharedInstance().get(10, TimeUnit.SECONDS);
            restoredFirst.loadChunk(0, 0).get(5, TimeUnit.SECONDS);
            restoredSecond.loadChunk(0, 0).get(5, TimeUnit.SECONDS);
            assertEquals(net.minestom.server.instance.block.Block.DIAMOND_BLOCK, restoredFirst.getBlock(0, 80, 0));
            assertEquals(net.minestom.server.instance.block.Block.EMERALD_BLOCK, restoredSecond.getBlock(0, 80, 0));
        } finally {
            first.runVacantCheck();
            second.runVacantCheck();
            GardenDatabase.collection = emptyCollection();
            java.nio.file.Files.deleteIfExists(seed);
        }
    }

    @Test void concurrentProfileEntriesReturnOneRegisteredGarden() throws Exception {
        UUID profile = UUID.randomUUID();
        var constructors = new java.util.concurrent.CountDownLatch(2);
        var originalPool = field("pool").get(null);
        field("pool").set(null, new JedisPool() {
            @Override public Jedis getResource() {
                return new Jedis() {
                    @Override public String hget(String key, String name) {
                        constructors.countDown();
                        try {
                            if (!constructors.await(5, TimeUnit.SECONDS)) throw new IllegalStateException("Constructor gate timed out");
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                            throw new RuntimeException(e);
                        }
                        return null;
                    }
                    @Override public void close() {}
                };
            }
        });
        try {
            var first = java.util.concurrent.CompletableFuture.supplyAsync(() -> SkyBlockGarden.getOrCreate(profile));
            var second = java.util.concurrent.CompletableFuture.supplyAsync(() -> SkyBlockGarden.getOrCreate(profile));
            assertSame(first.get(10, TimeUnit.SECONDS), second.get(10, TimeUnit.SECONDS));
            assertSame(first.get(), SkyBlockGarden.getGarden(profile));
            new SkyBlockGarden(profile);
            assertSame(first.get(), SkyBlockGarden.getOrCreate(profile));
        } finally {
            field("pool").set(null, originalPool);
        }
    }

    private static final class ArrivingPlayer extends net.swofty.type.skyblockgeneric.user.SkyBlockPlayer {
        private final java.util.concurrent.CountDownLatch entered = new java.util.concurrent.CountDownLatch(1);
        private final java.util.concurrent.CompletableFuture<Void> arrival = new java.util.concurrent.CompletableFuture<>();
        private final java.util.concurrent.CompletableFuture<Void> teleported = new java.util.concurrent.CompletableFuture<>();
        private final java.util.concurrent.CompletableFuture<net.swofty.commons.ServerType> destination = new java.util.concurrent.CompletableFuture<>();
        @Override public void sendTo(net.swofty.commons.ServerType type) { destination.complete(type); }
        private final net.swofty.type.skyblockgeneric.data.SkyBlockDataHandler data;

        private ArrivingPlayer() throws Exception {
            super(new net.minestom.server.network.player.GameProfile(UUID.randomUUID(), "GardenArrival"),
                    new net.minestom.server.network.player.PlayerConnection() {
                        @Override public void sendPacket(net.minestom.server.network.packet.server.SendablePacket packet) {}
                        @Override public java.net.SocketAddress getRemoteAddress() {
                            return new java.net.InetSocketAddress("localhost", 25565);
                        }
                    });
            var constructor = net.swofty.type.skyblockgeneric.data.SkyBlockDataHandler.class.getDeclaredConstructor(UUID.class, UUID.class);
            constructor.setAccessible(true);
            data = constructor.newInstance(getUuid(), UUID.randomUUID());
        }
        @Override public net.swofty.type.skyblockgeneric.data.SkyBlockDataHandler getSkyblockDataHandler() { return data; }
        @Override public java.util.concurrent.CompletableFuture<Void> setInstance(net.minestom.server.instance.Instance instance,
                                                                               net.minestom.server.coordinate.Pos position) {
            entered.countDown();
            return arrival;
        }
        @Override public java.util.concurrent.CompletableFuture<Void> teleport(net.minestom.server.coordinate.Pos position) {
            teleported.complete(null);
            return teleported;
        }
    }

    @SuppressWarnings("unchecked")
    private static MongoCollection<Document> emptyCollection() {
        return (MongoCollection<Document>) Proxy.newProxyInstance(MongoCollection.class.getClassLoader(),
                new Class<?>[]{MongoCollection.class}, (_, method, _) -> {
                    if (method.getName().equals("find")) {
                        return Proxy.newProxyInstance(FindIterable.class.getClassLoader(),
                                new Class<?>[]{FindIterable.class}, (_, _, _) -> null);
                    }
                    if (method.getName().equals("updateOne")) return null;
                    throw new UnsupportedOperationException(method.toString());
                });
    }

    private static Field field(String name) throws Exception {
        var field = SwoftyData.class.getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }
}
