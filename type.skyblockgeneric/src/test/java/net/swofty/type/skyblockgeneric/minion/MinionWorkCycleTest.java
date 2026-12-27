package net.swofty.type.skyblockgeneric.minion;

import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.EntityType;
import net.minestom.server.event.inventory.InventoryPreClickEvent;
import net.minestom.server.instance.InstanceContainer;
import net.minestom.server.instance.SharedInstance;
import net.minestom.server.instance.block.Block;
import net.minestom.server.inventory.Inventory;
import net.minestom.server.inventory.InventoryType;
import net.minestom.server.inventory.click.Click;
import net.minestom.server.network.packet.server.SendablePacket;
import net.minestom.server.network.player.GameProfile;
import net.minestom.server.network.player.PlayerConnection;
import net.minestom.server.timer.Scheduler;
import net.swofty.DataAPI;
import net.swofty.commons.YamlFileUtils;
import net.swofty.commons.data.SwoftyData;
import net.swofty.commons.skyblock.item.ItemType;
import net.swofty.commons.skyblock.item.attribute.ItemAttribute;
import net.swofty.commons.skyblock.item.attribute.attributes.ItemAttributeMinionData.MinionData;
import net.swofty.type.generic.gui.inventory.HypixelInventoryGUI;
import net.swofty.type.generic.gui.inventory.item.GUIClickableItem;
import net.swofty.type.skyblockgeneric.data.SkyBlockDataHandler;
import net.swofty.type.skyblockgeneric.entity.MinionEntityImpl;
import net.swofty.type.skyblockgeneric.fishing.registry.FishingRegistry;
import net.swofty.type.skyblockgeneric.entity.mob.SkyBlockMob;
import net.swofty.type.skyblockgeneric.gui.inventories.GUIMinion;
import net.swofty.type.skyblockgeneric.item.ItemConfigParser;
import net.swofty.type.skyblockgeneric.item.SkyBlockItem;
import net.swofty.type.skyblockgeneric.minion.extension.MinionExtensions;
import net.swofty.type.skyblockgeneric.minion.extension.extensions.MinionUpgradeExtension;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;
import net.swofty.type.skyblockgeneric.user.island.SkyBlockIsland;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;

import java.lang.reflect.Proxy;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

import static net.swofty.type.skyblockgeneric.minion.MinionRegistry.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.params.provider.Arguments.arguments;

class MinionWorkCycleTest {
    private static final Pos CENTER = new Pos(8, 64, 8);
    private InstanceContainer world;
    private SharedInstance island;
    private final IslandMinionData placed = new IslandMinionData(null);
    private IslandMinionData.IslandMinion minion;
    private SkyBlockMinion type;
    private Pos target;

    @BeforeAll
    static void initialize() throws Exception {
        MinecraftServer.init();
        if (ItemAttribute.getPossibleAttributes().isEmpty()) ItemAttribute.registerItemAttributes();
        FishingRegistry.loadAll();
        Path items = Path.of("configuration/skyblock/items");
        if (!Files.exists(items.resolve("brewing.yml"))) items = Path.of("..").resolve(items);
        var crops = Set.of("WHEAT", "POTATO", "CARROT", "MELON_BLOCK", "NETHER_WART", "CACTUS");
        for (String file : List.of("vanilla/items/crops.yml", "brewing.yml", "minions.yml")) {
            var config = YamlFileUtils.loadYaml(items.resolve(file).toFile());
            for (var entry : (List<Map<String, Object>>) config.get("items")) {
                String id = entry.get("id").toString();
                if (crops.contains(id) || id.endsWith("_MINION")) ItemConfigParser.parseItem(entry).register();
            }
        }
    }

    @AfterAll
    static void stop() {
        MinecraftServer.stopCleanly();
    }

    @BeforeEach
    void createIsland() {
        world = MinecraftServer.getInstanceManager().createInstanceContainer();
        world.loadChunk(0, 0).join();
        island = MinecraftServer.getInstanceManager().createSharedInstance(world);
    }

    @AfterEach
    void removeIsland() {
        if (minion != null && !minion.getMinionEntity().isRemoved()) minion.removeMinion();
        MinecraftServer.getInstanceManager().unregisterInstance(island);
        MinecraftServer.getInstanceManager().unregisterInstance(world);
    }

    static Stream<Arguments> combatMinions() {
        return Stream.of(
                arguments(BLAZE, EntityType.BLAZE, 2, ItemType.BLAZE_ROD),
                arguments(CAVE_SPIDER, EntityType.CAVE_SPIDER, 1, ItemType.SPIDER_EYE),
                arguments(CREEPER, EntityType.CREEPER, 2, ItemType.GUNPOWDER),
                arguments(ENDERMAN, EntityType.ENDERMAN, 3, ItemType.ENDER_PEARL),
                arguments(GHAST, EntityType.GHAST, 3, ItemType.GHAST_TEAR),
                arguments(MAGMA_CUBE, EntityType.MAGMA_CUBE, 1, ItemType.MAGMA_CREAM),
                arguments(SKELETON, EntityType.SKELETON, 2, ItemType.BONE),
                arguments(SLIME, EntityType.SLIME, 1, ItemType.SLIME_BALL),
                arguments(SPIDER, EntityType.SPIDER, 1, ItemType.STRING),
                arguments(COW, EntityType.COW, 1, ItemType.RAW_BEEF),
                arguments(CHICKEN, EntityType.CHICKEN, 1, ItemType.RAW_CHICKEN),
                arguments(PIG, EntityType.PIG, 1, ItemType.PORKCHOP),
                arguments(RABBIT, EntityType.RABBIT, 1, ItemType.RABBIT),
                arguments(ZOMBIE, EntityType.ZOMBIE, 2, ItemType.ROTTEN_FLESH));
    }

    @ParameterizedTest(name = "{0} spawns in its required gap and collects loot")
    @MethodSource("combatMinions")
    void combatCycle(MinionRegistry registry, EntityType entity, int height, ItemType expected) {
        place(registry);
        for (int y = -3; y <= 4; y++) fillLayer(y, Block.STONE);
        Pos gap = CENTER.add(1, 0, 0);
        for (int y = 0; y < height - 1; y++) island.setBlock(gap.add(0, y, 0), Block.AIR);
        assertFalse(canWork());
        island.setBlock(gap.add(0, height - 1, 0), Block.AIR);
        assertTrue(canWork());
        assertTrue(work().isEmpty());
        var mobs = island.getEntities().stream().filter(SkyBlockMob.class::isInstance).map(SkyBlockMob.class::cast).toList();
        assertEquals(1, mobs.size());
        var mob = mobs.getFirst();
        assertEquals(entity, mob.getEntityType());
        assertTrue(mob.getPosition().sameBlock(gap));
        var loot = work();
        assertTrue(mob.isDead());
        assertTrue(loot.stream().anyMatch(item -> item.getAttributeHandler().getPotentialType() == expected));
        collectAndPickUp(loot);
    }

    @Test
    void identicalCoordinatesDoNotShareTargetsBetweenIslands() {
        place(CREEPER);
        var spawn = new MinionAction.MinionActionEvent();
        assertTrue(type.getAction().onAction(spawn, minion, world).isEmpty());
        spawn.getAction().run();
        var other = world.getEntities().stream().filter(SkyBlockMob.class::isInstance)
                .map(SkyBlockMob.class::cast).findFirst().orElseThrow();
        try {
            assertTrue(work().isEmpty());
            assertFalse(work().isEmpty());
            assertFalse(other.isDead());
        } finally {
            other.kill();
        }
    }

    @Test
    void interruptedHarvestDoesNotCreditMissingCrop() {
        place(PUMPKIN);
        fillLayer(-1, Block.DIRT);
        Pos pumpkin = CENTER.add(1, 0, 0);
        island.setBlock(pumpkin, Block.PUMPKIN);
        var scheduler = startRotation();
        island.setBlock(pumpkin, Block.AIR);
        finishRotation(scheduler);
        assertEquals(0, minion.getGeneratedItems());
        minion.setLastAction(0);
        island.setBlock(pumpkin, Block.PUMPKIN);
        finishRotation(scheduler);
        assertEquals(1, minion.getGeneratedItems());
        assertTrue(island.getBlock(pumpkin).air());
    }

    @Test
    void fishingMinionUsesConfiguredWaterLoot() {
        place(FISHING);
        fillLayer(-1, Block.WATER);
        assertTrue(canWork());

        var loot = work();

        assertEquals(1, loot.size());
        assertTrue(FishingRegistry.getTable("DEFAULT_WATER").items().stream()
                .map(entry -> ItemType.get(entry.itemId()))
                .anyMatch(type -> type == loot.getFirst().getAttributeHandler().getPotentialType()));
        collectAndPickUp(loot);
    }

    @Test
    void treeMinionCutsAndReplantsItsLogArea() {
        place(OAK);
        fillLayer(-1, Block.OAK_LOG);
        assertTrue(canWork());

        var loot = work();

        assertEquals(ItemType.OAK_LOG, loot.getFirst().getAttributeHandler().getPotentialType());
        assertEquals(1, loot.getFirst().getAmount());
        assertTrue(island.getBlock(target).air());
        collectAndPickUp(loot);
    }

    @Test
    void mobAlreadyKilledDuringRotationDoesNotDropTwice() {
        place(BLAZE);
        assertTrue(work().isEmpty());
        var scheduler = startRotation();
        island.getEntities().stream().filter(SkyBlockMob.class::isInstance)
                .map(SkyBlockMob.class::cast).findFirst().orElseThrow().kill();
        finishRotation(scheduler);
        assertEquals(0, minion.getGeneratedItems());
    }

    private Scheduler startRotation() {
        minion.setLastAction(0);
        Scheduler scheduler = Scheduler.newScheduler();
        new MinionHandler(scheduler).start();
        scheduler.processTickEnd();
        assertEquals(MinionHandler.InternalMinionTags.State.ROTATING, minion.getInternalMinionTags().getState());
        return scheduler;
    }

    private void finishRotation(Scheduler scheduler) {
        for (int tick = 0; tick < 30; tick++) {
            scheduler.processTick();
            scheduler.processTickEnd();
        }
        assertEquals(MinionHandler.InternalMinionTags.State.IDLE, minion.getInternalMinionTags().getState());
    }

    static Stream<Arguments> farmMinions() {
        return Stream.of(
                arguments(CACTUS, Block.SAND, Block.CACTUS, ItemType.CACTUS, 1, 1),
                arguments(CARROT, Block.FARMLAND, Block.CARROTS.withProperty("age", "7"), ItemType.CARROT, 2, 5),
                arguments(MELON, Block.DIRT, Block.MELON, ItemType.MELON_SLICE, 3, 7),
                arguments(MUSHROOM, Block.MYCELIUM, Block.RED_MUSHROOM, ItemType.RED_MUSHROOM, 1, 1),
                arguments(NETHER_WART, Block.SOUL_SAND, Block.NETHER_WART.withProperty("age", "3"), ItemType.NETHER_WART, 2, 4),
                arguments(POTATO, Block.FARMLAND, Block.POTATOES.withProperty("age", "7"), ItemType.POTATO, 2, 5),
                arguments(PUMPKIN, Block.DIRT, Block.PUMPKIN, ItemType.PUMPKIN, 1, 1),
                arguments(SUGAR_CANE, Block.SAND, Block.SUGAR_CANE, ItemType.SUGAR_CANE, 1, 1),
                arguments(WHEAT, Block.FARMLAND, Block.WHEAT.withProperty("age", "7"), ItemType.WHEAT, 1, 1));
    }

    @ParameterizedTest(name = "{0} requires soil, plants and collects the configured crop")
    @MethodSource("farmMinions")
    void cropCycle(MinionRegistry registry, Block soil, Block crop, ItemType expected, int min, int max) {
        place(registry);
        fillLayer(-1, Block.STONE);
        assertFalse(canWork());
        fillLayer(-1, soil);
        island.setBlock(CENTER.add(1, 0, 0), Block.STONE);
        assertFalse(canWork());
        island.setBlock(CENTER.add(1, 0, 0), Block.AIR);
        assertTrue(canWork());
        assertTrue(work().isEmpty());
        Pos planted = target;
        assertEquals(CENTER.blockY(), planted.blockY());
        assertFalse(CENTER.sameBlock(planted));
        assertEquals(crop, island.getBlock(planted));
        assertTrue(island.getBlock(planted.sub(0, 1, 0)).compare(soil));
        assertTrue(canWork());
        var loot = work();
        assertTrue(island.getBlock(planted).air());
        assertEquals(expected, loot.getFirst().getAttributeHandler().getPotentialType());
        assertTrue(loot.getFirst().getAmount() >= min && loot.getFirst().getAmount() <= max);
        if (registry == WHEAT) {
            assertEquals(ItemType.SEEDS, loot.getLast().getAttributeHandler().getPotentialType());
            assertTrue(loot.getLast().getAmount() >= 1 && loot.getLast().getAmount() <= 4);
        }
        collectAndPickUp(loot);
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void repeatedPickupReturnsMinionInventoryAndUpgradeOnlyOnce(boolean concurrent) throws Exception {
        place(CARROT);
        minion.addItem(new SkyBlockItem(ItemType.CARROT, 7));
        minion.getExtensionData().setData(MinionExtensions.UPGRADE_SLOT.getSlots()[0],
                new MinionUpgradeExtension(ItemType.MINION_EXPANDER, null));
        var player = new PickupPlayer();
        var owner = emptyIsland();
        try {
            owner.setMinionData(placed);
            player.setSkyBlockIsland(owner);
            var gui = new GUIMinion(minion);
            var menu = new Inventory(InventoryType.CHEST_6_ROW, "Test");
            gui.onOpen(new HypixelInventoryGUI.InventoryGUIOpenEvent(player, gui, menu));
            var pickup = (GUIClickableItem) gui.get(53);
            Runnable click = () -> pickup.run(new InventoryPreClickEvent(menu, player, new Click.Left(53)), player);
            if (concurrent) {
                var barrier = new CyclicBarrier(2);
                try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
                    var first = executor.submit(() -> {
                        barrier.await(5, TimeUnit.SECONDS);
                        click.run();
                        return null;
                    });
                    barrier.await(5, TimeUnit.SECONDS);
                    click.run();
                    first.get(5, TimeUnit.SECONDS);
                }
            } else {
                click.run();
                click.run();
            }
            ((GUIClickableItem) gui.get(48)).run(new InventoryPreClickEvent(menu, player, new Click.Left(48)), player);
            assertEquals(Map.of(ItemType.CARROT_MINION, 1, ItemType.CARROT, 7, ItemType.MINION_EXPANDER, 1), player.items);
            assertTrue(placed.getMinions().isEmpty());
            assertFalse(MinionEntityImpl.getActiveMinions().contains(minion.getMinionEntity()));
        } finally {
            SkyBlockIsland.discard(owner.getIslandID());
            owner.runVacantCheck();
        }
    }

    private static SkyBlockIsland emptyIsland() throws Exception {
        var account = SwoftyData.class.getDeclaredField("account");
        var pool = SwoftyData.class.getDeclaredField("pool");
        account.setAccessible(true);
        pool.setAccessible(true);
        var previousAccount = account.get(null);
        var previousPool = pool.get(null);
        try (var database = new JedisPool() {
            @Override public Jedis getResource() {
                return new Jedis() {
                    @Override public String hget(String key, String field) { return null; }
                    @Override public byte[] hget(byte[] key, byte[] field) { return null; }
                };
            }
        }) {
            account.set(null, Proxy.newProxyInstance(DataAPI.class.getClassLoader(), new Class<?>[]{DataAPI.class}, (_, _, _) -> null));
            pool.set(null, database);
            return new SkyBlockIsland(UUID.randomUUID(), UUID.randomUUID());
        } finally {
            account.set(null, previousAccount);
            pool.set(null, previousPool);
        }
    }

    private static final class PickupPlayer extends SkyBlockPlayer {
        private final Map<ItemType, Integer> items = new ConcurrentHashMap<>();
        private final SkyBlockDataHandler data = SkyBlockDataHandler.initUserWithDefaultData(getUuid(), UUID.randomUUID());

        private PickupPlayer() {
            super(new GameProfile(UUID.randomUUID(), "MinionPickup"), new PlayerConnection() {
                @Override public void sendPacket(SendablePacket packet) {}
                @Override public SocketAddress getRemoteAddress() { return new InetSocketAddress("localhost", 25565); }
            });
        }

        @Override public SkyBlockDataHandler getSkyblockDataHandler() { return data; }
        @Override public void addAndUpdateItem(SkyBlockItem item) {
            if (item != null) items.merge(item.getAttributeHandler().getPotentialType(), item.getAmount(), Integer::sum);
        }
    }

    private void place(MinionRegistry registry) {
        minion = placed.initializeMinion(CENTER, registry, new MinionData(2, 0), false);
        minion.spawnMinion(island);
        assertTrue(MinionEntityImpl.getActiveMinions().contains(minion.getMinionEntity()));
        type = minion.getMinionEntity().getMinion();
    }

    private void fillLayer(int offset, Block block) {
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                if (x != 0 || z != 0) island.setBlock(CENTER.add(x, offset, z), block);
            }
        }
    }

    private boolean canWork() {
        return type.getExpectations().stream().allMatch(rule -> rule.meetsExpectation(island, minion));
    }

    private List<SkyBlockItem> work() {
        var event = new MinionAction.MinionActionEvent();
        var items = type.getAction().onAction(event, minion, island);
        target = event.getToLook();
        assertNotNull(target);
        event.getAction().run();
        return items;
    }

    private void collectAndPickUp(List<SkyBlockItem> loot) {
        MinionAction.onMinionIteration(minion, type, loot);
        int total = loot.stream().mapToInt(SkyBlockItem::getAmount).sum();
        assertEquals(total, minion.getGeneratedItems());
        assertFalse(type.getAction().checkMaterials(minion, island));
        var item = minion.asSkyBlockItem().getAttributeHandler();
        assertEquals(minion.getMinion().getItemType(), item.getPotentialType());
        assertEquals(new MinionData(2, total), item.getMinionData());
        minion.removeMinion();
        assertFalse(MinionEntityImpl.getActiveMinions().contains(minion.getMinionEntity()));
    }
}
