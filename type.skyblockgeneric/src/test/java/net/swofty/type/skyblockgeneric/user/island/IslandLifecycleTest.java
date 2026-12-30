package net.swofty.type.skyblockgeneric.user.island;

import net.hollowcube.polar.PolarWorld;
import net.hollowcube.polar.PolarWriter;
import net.minestom.server.MinecraftServer;
import net.minestom.server.world.DimensionType;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.EntityType;
import net.minestom.server.event.player.PlayerSpawnEvent;
import net.minestom.server.instance.Instance;
import net.minestom.server.instance.block.Block;
import net.minestom.server.network.packet.server.SendablePacket;
import net.minestom.server.network.player.GameProfile;
import net.minestom.server.network.player.PlayerConnection;
import net.swofty.commons.ServerType;
import net.swofty.type.generic.HypixelConst;
import net.swofty.type.generic.HypixelTypeLoader;
import net.swofty.type.skyblockgeneric.user.ProfileMode;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;
import net.swofty.type.skyblockgeneric.block.attribute.BlockAttribute;
import net.swofty.type.skyblockgeneric.chest.SingleChest;
import net.swofty.type.island.events.traditional.ActionPlayerTeleport;
import net.swofty.type.island.lifecycle.IslandLifecycleSteps;
import net.swofty.type.skyblockgeneric.minion.MinionRegistry;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.swofty.DataAPI;
import net.swofty.commons.data.SwoftyData;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

class IslandLifecycleTest {
    private static Object previousAccount;
    private static Object previousPool;
    private static MemoryJedis storage;
    private static HypixelTypeLoader previousLoader;
    private CountDownLatch entered;
    private CountDownLatch release;
    private CountDownLatch saveEntered;
    private CountDownLatch saveRelease;

    @BeforeAll static void initialize() throws Exception {
        MinecraftServer.init();
        previousLoader = HypixelConst.getTypeLoader();
        HypixelConst.setTypeLoader((HypixelTypeLoader) Proxy.newProxyInstance(
                HypixelTypeLoader.class.getClassLoader(), new Class[]{HypixelTypeLoader.class},
                (_, method, _) -> method.getName().equals("getType") ? ServerType.SKYBLOCK_ISLAND : null));
        MinecraftServer.getDimensionTypeRegistry().register("skyblock:island", DimensionType.builder().build());
        Path template = Path.of("configuration/world/hypixel_skyblock_island_template.polar");
        Files.createDirectories(template.getParent());
        Files.write(template, PolarWriter.write(new PolarWorld()));
        BlockAttribute.registerBlockAttributes();
        IslandLifecycleSteps.register();
        previousAccount = field("account").get(null);
        previousPool = field("pool").get(null);
        field("account").set(null, Proxy.newProxyInstance(DataAPI.class.getClassLoader(), new Class[]{DataAPI.class}, (_, _, _) -> null));
        storage = new MemoryJedis();
        field("pool").set(null, new JedisPool() {
            @Override public Jedis getResource() { return storage; }
        });
    }

    @AfterAll static void stop() throws Exception {
        field("account").set(null, previousAccount);
        field("pool").set(null, previousPool);
        HypixelConst.setTypeLoader(previousLoader);
        MinecraftServer.stopCleanly();
    }

    @AfterEach void releaseLoad() { if (release != null) release.countDown(); }

    @Test void islandRetainsTheProfileIdUsedToCreateItsLifecycle() {
        UUID profileId = UUID.randomUUID();
        SkyBlockIsland island = new SkyBlockIsland(UUID.randomUUID(), profileId);

        assertEquals(profileId, island.getProfileID());
        assertEquals(ProfileMode.CLASSIC, island.getProfileMode());
        SkyBlockIsland.discard(island.getIslandID());
        island.runVacantCheck();
    }

    @Test void vacantCheckCannotUnloadAnIslandWhileLoadStepsAreRunning() throws Exception {
        SkyBlockIsland island = loadingIsland();
        CompletableFuture<?> load = island.getSharedInstance();
        assertTrue(entered.await(10, TimeUnit.SECONDS));
        var instance = island.getIslandInstance();
        island.runVacantCheck();
        assertSame(instance, island.getIslandInstance(), "Loading islands must stay alive until LOAD finishes");
        release.countDown();
        assertSame(instance, load.get(10, TimeUnit.SECONDS));
        island.runVacantCheck();
        assertNull(island.getIslandInstance(), "An unused completed load should still unload normally");
    }

    @Test void concurrentCallersShareOneInFlightLoad() throws Exception {
        SkyBlockIsland island = loadingIsland();
        var first = island.getSharedInstance();
        assertTrue(entered.await(10, TimeUnit.SECONDS));
        var second = island.getSharedInstance();
        assertSame(first, second, "A second caller must wait for the same complete initialization");
        assertFalse(second.isDone());
        release.countDown();
        assertSame(first.get(10, TimeUnit.SECONDS), second.get(10, TimeUnit.SECONDS));
        island.runVacantCheck();
    }

    @Test void firstSpawnReturnsBeforeIslandLoadAndInstanceTransferFinish() throws Exception {
        var island = loadingIsland();
        var player = new ArrivingPlayer();
        player.setSkyBlockIsland(island);
        var spawn = new Pos(7.5, 100, 7.5);
        player.setRespawnPoint(spawn);
        var initial = MinecraftServer.getInstanceManager().createInstanceContainer();
        var handler = new ActionPlayerTeleport();
        try {
            handler.run(new PlayerSpawnEvent(player, initial, false));
            assertNull(island.getInstanceLoad());
            var tick = CompletableFuture.runAsync(() -> handler.run(new PlayerSpawnEvent(player, initial, true)));
            assertTrue(entered.await(10, TimeUnit.SECONDS));
            tick.get(2, TimeUnit.SECONDS);
            release.countDown();
            assertTrue(player.entered.await(10, TimeUnit.SECONDS));
            assertFalse(player.teleported.isDone());
            island.runVacantCheck();
            assertNotNull(island.getIslandInstance());
            player.transfer.complete(null);
            assertEquals(spawn, player.teleported.get(5, TimeUnit.SECONDS));
        } finally {
            release.countDown();
            player.transfer.complete(null);
            MinecraftServer.getInstanceManager().unregisterInstance(initial);
            island.runVacantCheck();
        }
    }

    @Test void profileSwitchVacantCheckCannotUnloadTargetIslandDuringArrival() throws Exception {
        SkyBlockIsland target = loadingIsland();
        var player = new ArrivingPlayer();
        player.setDataTransitioning(true);
        var arrival = target.teleport(player);
        assertTrue(entered.await(10, TimeUnit.SECONDS));
        release.countDown();
        assertTrue(player.entered.await(10, TimeUnit.SECONDS));
        var instance = target.getIslandInstance();

        target.runVacantCheck();

        assertSame(instance, target.getIslandInstance(), "A profile switch arrival must keep its target island loaded");
        assertFalse(arrival.isDone());
        player.transfer.complete(null);
        arrival.get(10, TimeUnit.SECONDS);
        target.runVacantCheck();
        assertNull(target.getIslandInstance());
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void pendingArrivalSurvivesVacantCheckAndReleasesOnCompletion(boolean fails) throws Exception {
        SkyBlockIsland island = loadingIsland();
        var player = new ArrivingPlayer();
        player.setDataTransitioning(true);
        var arrival = island.teleport(player);
        assertTrue(entered.await(10, TimeUnit.SECONDS));
        release.countDown();
        assertTrue(player.entered.await(10, TimeUnit.SECONDS));
        var instance = island.getIslandInstance();
        island.runVacantCheck();
        assertSame(instance, island.getIslandInstance(), "An arrival must protect the island until setInstance completes");
        assertFalse(arrival.isDone());
        if (fails) {
            player.transfer.completeExceptionally(new IllegalStateException("Failed transfer"));
            assertThrows(CompletionException.class, arrival::join);
        } else {
            player.transfer.complete(null);
            arrival.get(10, TimeUnit.SECONDS);
        }
        island.runVacantCheck();
        assertNull(island.getIslandInstance(), "Both successful and failed arrivals release their reservation");
    }

    @ParameterizedTest
    @EnumSource(ProfileMode.class)
    void starterChestAndMinionAreReadyBeforeArrivalAndDoNotResetOnReload(ProfileMode mode) throws Exception {
        UUID id = UUID.randomUUID();
        SkyBlockIsland island = SkyBlockIsland.getOrCreate(id, id, mode);
        assertSame(island, SkyBlockIsland.getOrCreate(id, id));
        assertEquals(mode, new IslandLifecycleContext(island, false, List.of(), List.of(id)).profileMode());
        var initialized = new CompletableFuture<IslandLifecycleContext>();
        IslandLifecycle.register(new IslandLifecycleStep() {
            @Override public IslandLifecyclePhase phase() { return IslandLifecyclePhase.INITIALIZE; }
            @Override public void run(IslandLifecycleContext context) {
                if (id.equals(context.profileId())) initialized.complete(context);
            }
        });
        var player = new ArrivingPlayer();
        var arrival = island.teleport(player);
        assertTrue(player.entered.await(10, TimeUnit.SECONDS));
        var context = initialized.get(10, TimeUnit.SECONDS);
        assertTrue(context.onlineMembers().isEmpty());
        assertEquals(mode, context.profileMode());
        var instance = island.getIslandInstance();
        var jerry = island.getJerryInformation().getJerry();
        assertEquals(EntityType.VILLAGER, jerry.getEntityType());
        assertSame(instance, jerry.getInstance());
        assertEquals(island.getJerryInformation().getJerryPosition(), jerry.getPosition());
        assertTrue(instance.getBlock(6, 100, 43).compare(Block.NETHER_PORTAL));
        assertNotNull(island.getSamPosition());
        var chest = new SingleChest(instance, new Pos(10, 93, 38));
        assertEquals(ItemStack.of(Material.DIRT, 5), chest.getItem(0));
        assertEquals(ItemStack.of(Material.GRASS_BLOCK, 7), chest.getItem(1));
        assertEquals(ItemStack.of(Material.COBBLESTONE, 8), chest.getItem(2));
        assertEquals(ItemStack.of(Material.WATER_BUCKET), chest.getItem(3));
        assertEquals(ItemStack.of(Material.LAVA_BUCKET), chest.getItem(4));
        assertEquals(ItemStack.of(Material.BONE_MEAL, 3), chest.getItem(5));
        for (int slot = 6; slot < 27; slot++) {
            assertEquals(ItemStack.AIR, chest.getItem(slot), "Unexpected starter item in slot " + slot);
        }
        assertEquals(1, island.getMinionData().getMinions().size(), "MinionLoad must run before the starter minion is initialized");
        var starter = island.getMinionData().getMinions().getFirst();
        assertEquals(MinionRegistry.COBBLESTONE, starter.getMinion());
        assertEquals(1, starter.getTier());
        assertSame(instance, starter.getMinionEntity().getInstance());
        assertSame(instance, island.getSharedInstance().get(10, TimeUnit.SECONDS));
        assertEquals(1, island.getMinionData().getMinions().size());
        chest.setItem(0, ItemStack.of(Material.DIRT, 2));
        island.getMinionData().getMinions().getFirst().removeMinion();
        island.getMinionData().getMinions().clear();
        player.transfer.complete(null);
        arrival.get(10, TimeUnit.SECONDS);
        island.runVacantCheck();
        assertNull(island.getIslandInstance());
        var reload = island.getSharedInstance().get(10, TimeUnit.SECONDS);
        assertNotSame(instance, reload);
        assertTrue(jerry.isRemoved());
        assertSame(reload, island.getJerryInformation().getJerry().getInstance());
        assertTrue(reload.getBlock(6, 100, 43).compare(Block.NETHER_PORTAL));
        assertEquals(ItemStack.of(Material.DIRT, 2), new SingleChest(reload, new Pos(10, 93, 38)).getItem(0));
        assertTrue(island.getMinionData().getMinions().isEmpty(), "Reload must not regenerate a removed starter minion");
        island.runVacantCheck();
    }

    @Test void concurrentCoopMembersGetOneIslandHandle() throws Exception {
        UUID id = UUID.randomUUID();
        var start = new CountDownLatch(1);
        storage.concurrentConstructors = new CountDownLatch(32);
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            var requests = new ArrayList<Future<SkyBlockIsland>>();
            for (int i = 0; i < 32; i++) {
                requests.add(executor.submit(() -> {
                    start.await();
                    return SkyBlockIsland.getOrCreate(id, UUID.randomUUID());
                }));
            }
            start.countDown();
            SkyBlockIsland first = requests.getFirst().get(10, TimeUnit.SECONDS);
            for (var request : requests) assertSame(first, request.get(10, TimeUnit.SECONDS));
            SkyBlockIsland.discard(id);
            first.runVacantCheck();
        } finally {
            storage.concurrentConstructors = null;
        }
    }

    @Test void islandRequestedWhileSavingWaitsForUnloadBeforeCreatingItsNextHandle() throws Exception {
        UUID id = UUID.randomUUID();
        SkyBlockIsland island = SkyBlockIsland.getOrCreate(id, id);
        island.getSharedInstance().get(10, TimeUnit.SECONDS);
        saveEntered = new CountDownLatch(1);
        saveRelease = new CountDownLatch(1);
        CountDownLatch enteredSave = saveEntered;
        CountDownLatch releaseSave = saveRelease;
        IslandLifecycle.register(new IslandLifecycleStep() {
            @Override public IslandLifecyclePhase phase() { return IslandLifecyclePhase.SAVE; }
            @Override public void run(IslandLifecycleContext context) {
                if (context.island() != island) return;
                enteredSave.countDown();
                try { assertTrue(releaseSave.await(10, TimeUnit.SECONDS)); }
                catch (InterruptedException e) { throw new RuntimeException(e); }
            }
        });
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            Future<?> unload = executor.submit(island::runVacantCheck);
            assertTrue(enteredSave.await(10, TimeUnit.SECONDS));
            Future<SkyBlockIsland> duringUnload = executor.submit(() -> SkyBlockIsland.getOrCreate(id, UUID.randomUUID()));
            assertFalse(duringUnload.isDone(), "New callers must wait on the island being safely saved");
            releaseSave.countDown();
            unload.get(10, TimeUnit.SECONDS);
            SkyBlockIsland afterUnload = duringUnload.get(10, TimeUnit.SECONDS);
            assertNotSame(island, afterUnload, "A new island handle may be created only after unload completes");
            assertSame(afterUnload, SkyBlockIsland.getOrCreate(id, UUID.randomUUID()));
            afterUnload.runVacantCheck();
        } finally {
            saveRelease.countDown();
        }
    }

    @Test void legacyMinionMetadataSurvivesServerLoadSaveAndReload() throws Exception {
        UUID id = UUID.randomUUID();
        SkyBlockIsland island = SkyBlockIsland.getOrCreate(id, id);
        island.getSharedInstance().get(10, TimeUnit.SECONDS);
        var original = island.getMinionData().getMinions().getFirst();
        original.setMithrilInfusion(true);
        original.setGeneratedItems(42);
        var legacy = island.getMinionData().serialize();
        island.runVacantCheck();
        storage.worlds.get("hsb:island:" + id).put("minions", legacy.toString().getBytes(StandardCharsets.UTF_8));
        storage.worlds.get("hsb:island:" + id).put("lastSaved", "0".getBytes(StandardCharsets.UTF_8));

        island.getSharedInstance().get(10, TimeUnit.SECONDS);
        var restored = island.getMinionData().getMinions().getFirst();
        assertEquals(original.getMinionUUID(), restored.getMinionUUID());
        assertEquals(original.getPosition(), restored.getPosition());
        assertTrue(restored.isMithrilInfusion());
        assertEquals(42, restored.getGeneratedItems());
        assertNotNull(restored.getMinionEntity());
        island.runVacantCheck();
        storage.worlds.get("hsb:island:" + id).put("lastSaved", "0".getBytes(StandardCharsets.UTF_8));

        island.getSharedInstance().get(10, TimeUnit.SECONDS);
        var reloaded = island.getMinionData().getMinions().getFirst();
        assertEquals(original.getMinionUUID(), reloaded.getMinionUUID());
        assertTrue(reloaded.isMithrilInfusion());
        assertEquals(42, reloaded.getGeneratedItems());
        island.runVacantCheck();
    }

    @Test void failedLoadReleasesArrivalAndCanBeRetried() throws Exception {
        SkyBlockIsland island = loadingIsland();
        var shouldFail = new java.util.concurrent.atomic.AtomicBoolean(true);
        IslandLifecycle.register(new IslandLifecycleStep() {
            @Override public IslandLifecyclePhase phase() { return IslandLifecyclePhase.LOAD; }
            @Override public int order() { return -1; }
            @Override public void run(IslandLifecycleContext context) {
                if (context.island() == island && shouldFail.getAndSet(false)) {
                    throw new IllegalStateException("Failed loading step");
                }
            }
        });
        assertThrows(CompletionException.class, () -> island.teleport(new ArrivingPlayer()).join());
        assertNull(island.getIslandInstance());
        assertFalse(island.getCreated());
        release.countDown();
        assertNotNull(island.getSharedInstance().get(10, TimeUnit.SECONDS));
        island.runVacantCheck();
        assertNull(island.getIslandInstance(), "A failed load must release its arrival reservation");
    }

    private SkyBlockIsland loadingIsland() {
        UUID id = UUID.randomUUID();
        storage.worlds.put("hsb:island:" + id, new ConcurrentHashMap<>(Map.of(
                "data", PolarWriter.write(new PolarWorld()),
                "version", "1".getBytes(StandardCharsets.UTF_8),
                "lastSaved", "0".getBytes(StandardCharsets.UTF_8))));
        entered = new CountDownLatch(1);
        release = new CountDownLatch(1);
        var enteredLatch = entered;
        var releaseLatch = release;
        IslandLifecycle.register(new IslandLifecycleStep() {
            @Override public IslandLifecyclePhase phase() { return IslandLifecyclePhase.LOAD; }
            @Override public void run(IslandLifecycleContext context) {
                if (!context.island().getIslandID().equals(id)) return;
                enteredLatch.countDown();
                try { assertTrue(releaseLatch.await(10, TimeUnit.SECONDS)); }
                catch (InterruptedException e) { throw new RuntimeException(e); }
            }
        });
        return new SkyBlockIsland(id, id);
    }

    private static Field field(String name) throws Exception {
        Field field = SwoftyData.class.getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }

    private static final class MemoryJedis extends Jedis {
        private final Map<String, Map<String, byte[]>> worlds = new ConcurrentHashMap<>();
        private volatile CountDownLatch concurrentConstructors;
        @Override public String hget(String key, String field) {
            var constructors = concurrentConstructors;
            if (constructors != null) {
                constructors.countDown();
                try { constructors.await(100, TimeUnit.MILLISECONDS); }
                catch (InterruptedException e) { throw new RuntimeException(e); }
            }
            return null;
        }
        @Override public boolean exists(byte[] key) { return worlds.containsKey(text(key)); }
        @Override public boolean hexists(byte[] key, byte[] field) { return worlds.getOrDefault(text(key), Map.of()).containsKey(text(field)); }
        @Override public byte[] hget(byte[] key, byte[] field) { return worlds.getOrDefault(text(key), Map.of()).get(text(field)); }
        @Override public long hset(byte[] key, byte[] field, byte[] value) {
            worlds.computeIfAbsent(text(key), _ -> new ConcurrentHashMap<>()).put(text(field), value);
            return 1;
        }
        @Override public Set<byte[]> hkeys(byte[] key) {
            Set<byte[]> fields = new LinkedHashSet<>();
            worlds.getOrDefault(text(key), Map.of()).keySet()
                    .forEach(field -> fields.add(field.getBytes(StandardCharsets.UTF_8)));
            return fields;
        }
        @Override public List<byte[]> hmget(byte[] key, byte[]... fields) {
            Map<String, byte[]> world = worlds.getOrDefault(text(key), Map.of());
            return Arrays.stream(fields).map(field -> world.get(text(field))).toList();
        }
        @Override public long hset(byte[] key, Map<byte[], byte[]> values) {
            var world = worlds.computeIfAbsent(text(key), _ -> new ConcurrentHashMap<>());
            values.forEach((field, value) -> world.put(text(field), value));
            return values.size();
        }
        @Override public void close() {}
        private static String text(byte[] bytes) { return new String(bytes, StandardCharsets.UTF_8); }
    }

    private static final class ArrivingPlayer extends SkyBlockPlayer {
        private final CompletableFuture<Void> transfer = new CompletableFuture<>();
        private final CompletableFuture<Pos> teleported = new CompletableFuture<>();
        private final CountDownLatch entered = new CountDownLatch(1);
        private ArrivingPlayer() {
            super(new GameProfile(UUID.randomUUID(), "IslandArrival"), new PlayerConnection() {
                @Override public void sendPacket(SendablePacket packet) {}
                @Override public SocketAddress getRemoteAddress() { return new InetSocketAddress("localhost", 25565); }
            });
        }
        @Override public CompletableFuture<Void> setInstance(Instance instance, Pos spawnPosition) {
            entered.countDown();
            return transfer;
        }
        @Override public CompletableFuture<Void> teleport(Pos position) {
            teleported.complete(position);
            return CompletableFuture.completedFuture(null);
        }
    }
}
