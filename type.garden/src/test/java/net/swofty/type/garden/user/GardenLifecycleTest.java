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

    @Test void missingSeedCompletesLoadExceptionallyInsteadOfHangingProfileSwitch() throws Exception {
        var seed = net.swofty.type.garden.world.GardenAssetRegistry.getGardenSeed();
        java.nio.file.Files.deleteIfExists(seed);
        var garden = new SkyBlockGarden(UUID.randomUUID());
        var first = garden.getSharedInstance();
        var failure = assertThrows(ExecutionException.class, () -> first.get(5, TimeUnit.SECONDS));
        assertTrue(failure.getCause().getMessage().contains("Failed to create Garden world"));
        assertFalse(garden.isCreated());
        assertNull(garden.getGardenInstance());
        var retry = garden.getSharedInstance();
        assertNotSame(first, retry);
        assertThrows(ExecutionException.class, () -> retry.get(5, TimeUnit.SECONDS));
        java.nio.file.Files.createDirectories(seed.getParent());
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
