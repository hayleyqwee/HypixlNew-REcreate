package net.swofty.type.skyblockgeneric.minion;

import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.instance.InstanceContainer;
import net.minestom.server.instance.SharedInstance;
import net.minestom.server.instance.block.Block;
import net.swofty.DataAPI;
import net.swofty.commons.YamlFileUtils;
import net.swofty.commons.data.SwoftyData;
import net.swofty.commons.skyblock.item.ItemType;
import net.swofty.commons.skyblock.item.attribute.ItemAttribute;
import net.swofty.type.generic.utility.MathUtility;
import net.swofty.type.island.lifecycle.MinionLoadStep;
import net.swofty.type.skyblockgeneric.item.ConfigurableSkyBlockItem;
import net.swofty.type.skyblockgeneric.item.ItemConfigParser;
import net.swofty.type.skyblockgeneric.item.ItemQuantifiable;
import net.swofty.type.skyblockgeneric.item.SkyBlockItem;
import net.swofty.type.skyblockgeneric.minion.IslandMinionData.IslandMinion;
import net.swofty.type.skyblockgeneric.minion.extension.MinionExtensionData;
import net.swofty.type.skyblockgeneric.minion.extension.extensions.MinionFuelExtension;
import net.swofty.type.skyblockgeneric.user.island.IslandLifecycleContext;
import net.swofty.type.skyblockgeneric.user.island.SkyBlockIsland;
import org.junit.jupiter.api.*;
import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;

import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class MinionOfflineTest {
    private static final Pos CENTER = new Pos(8, 64, 8);
    private static final long START = 1_750_000_000_000L;
    private static final Map<String, ConfigurableSkyBlockItem> previous = new HashMap<>();
    private InstanceContainer world;

    @BeforeAll static void initialize() throws Exception {
        MinecraftServer.init();
        if (ItemAttribute.getPossibleAttributes().isEmpty()) ItemAttribute.registerItemAttributes();
        Path items = Path.of("configuration/skyblock/items");
        if (!Files.exists(items.resolve("brewing.yml"))) items = Path.of("..").resolve(items);
        var selected = Set.of("COBBLESTONE", "WHEAT", "SEEDS", "COAL", "IRON_ORE", "IRON_BLOCK", "IRON_INGOT",
                "ENCHANTED_COBBLESTONE", "ENCHANTED_LAVA_BUCKET", "CATALYST", "BUDGET_HOPPER", "ENCHANTED_HOPPER",
                "MINION_EXPANDER", "COMPACTOR", "SUPER_COMPACTOR_3000", "AUTO_SMELTER", "SOLAR_PANEL");
        for (String file : List.of("vanilla/items/crops.yml", "vanilla/blocks/stone/cobblestone.yml", "mining/vanilla.yml",
                "miscellaneous/fuel.yml", "miscellaneous/shipping.yml", "miscellaneous/upgrade.yml", "compactedItems.yml")) {
            var config = YamlFileUtils.loadYaml(items.resolve(file).toFile());
            for (var entry : (List<Map<String, Object>>) config.get("items")) {
                String id = entry.get("id").toString();
                if (!selected.contains(id)) continue;
                previous.put(id, ConfigurableSkyBlockItem.getFromID(id));
                ItemConfigParser.parseItem(entry).register();
            }
        }
    }

    @AfterAll static void stop() {
        previous.forEach((id, config) -> {
            if (config == null) ConfigurableSkyBlockItem.getIDs().remove(id);
            else config.register();
        });
        MinecraftServer.stopCleanly();
    }

    @BeforeEach void startWorld() {
        world = MinecraftServer.getInstanceManager().createInstanceContainer();
        world.loadChunk(0, 0).join();
    }

    @AfterEach void removeWorld() {
        MinecraftServer.getInstanceManager().unregisterInstance(world);
    }

    private IslandMinion minion(MinionRegistry type, int tier) {
        return new IslandMinion(UUID.randomUUID(), CENTER, type, tier, new ArrayList<>(), 0, START,
                null, new MinionHandler.InternalMinionTags(), new MinionExtensionData(), false);
    }

    private static int amount(IslandMinion minion, ItemType type) {
        return minion.getItemsInMinion().stream().filter(i -> i.getItem().getAttributeHandler().getPotentialType() == type)
                .mapToInt(ItemQuantifiable::getAmount).sum();
    }

    private void prepareMine(Block block) {
        MathUtility.getRangeExcludingSelf(CENTER.sub(0, 1, 0), 2).forEach(p -> world.setBlock(p, block));
        world.setBlock(CENTER.sub(1, 1, 0), Block.AIR);
    }

    @Test void emptyMineFillsBeforeHarvestAndDoesNotReplayOnReload() {
        var mine = minion(MinionRegistry.COBBLESTONE, 1);
        mine.produceOffline(world, START, START + 24 * 14_000);
        assertEquals(0, mine.getGeneratedItems());
        var loaded = IslandMinion.deserialize(mine.serialize());
        long end = START + 27 * 14_000 + 7000;
        assertTrue(loaded.produceOffline(world, START, end));
        assertEquals(2, loaded.getGeneratedItems());
        assertEquals(end - 7000, loaded.getLastAction());
        var retry = IslandMinion.deserialize(loaded.serialize());
        assertFalse(retry.produceOffline(world, START, end));
        assertFalse(retry.produceOffline(world, START, end - 1));
        assertEquals(2, amount(retry, ItemType.COBBLESTONE));
        retry.produceOffline(world, end, end + 21_000);
        assertEquals(3, amount(retry, ItemType.COBBLESTONE));
    }

    @Test void cropNeedsBothActionsAndRetainsPartialProgressOnUnload() {
        prepareMine(Block.DIRT);
        world.setBlock(CENTER.sub(1, 1, 0), Block.FARMLAND);
        var wheat = minion(MinionRegistry.WHEAT, 2);
        wheat.setLastAction(START - 5_000);
        wheat.produceOffline(world, START, START + 24_999);
        assertTrue(wheat.getItemsInMinion().isEmpty());
        wheat = IslandMinion.deserialize(wheat.serialize());
        wheat.produceOffline(world, START, START + 25_000);
        assertEquals(1, amount(wheat, ItemType.WHEAT));
        assertTrue(amount(wheat, ItemType.SEEDS) >= 1 && amount(wheat, ItemType.SEEDS) <= 4);
    }

    @Test void zeroSaveAndBadLocationDoNotPayOutAndBlockedTimeIsDiscarded() {
        var mine = minion(MinionRegistry.COBBLESTONE, 1);
        assertFalse(mine.produceOffline(world, 0, START));
        world.setBlock(CENTER.sub(1, 1, 0), Block.DIRT);
        mine.getExtensionData().getMinionExtension(19).fromString("COAL:" + START + ":1");
        long end = START + 1_800_000;
        mine.produceOffline(world, START, end);
        assertNull(mine.getExtensionData().getFuel());
        assertEquals(0, mine.getGeneratedItems());
        prepareMine(Block.COBBLESTONE);
        mine.produceOffline(world, START, end + 28_000);
        assertEquals(1, mine.getGeneratedItems());
    }

    @Test void permanentFuelUpgradesAndMithrilUseMillisecondIntervals() {
        var mine = minion(MinionRegistry.COBBLESTONE, 1);
        mine.setMithrilInfusion(true);
        mine.getExtensionData().getMinionExtension(19).fromString("ENCHANTED_LAVA_BUCKET:" + START + ":1");
        mine.getExtensionData().getMinionExtension(37).fromString("MINION_EXPANDER");
        MathUtility.getRangeExcludingSelf(CENTER.sub(0, 1, 0), 3).forEach(p -> world.setBlock(p, Block.COBBLESTONE));
        mine.produceOffline(world, START, START + 29_999);
        assertEquals(1, mine.getGeneratedItems());
        mine.produceOffline(world, START, START + 30_000);
        assertEquals(2, mine.getGeneratedItems());
        assertNotNull(mine.getExtensionData().getFuel());
    }

    @Test void finiteFuelUsesPartialStackThenExpiresAtItsOriginalDeadline() {
        prepareMine(Block.COBBLESTONE);
        var mine = minion(MinionRegistry.COBBLESTONE, 2);
        long insertion = START - 1_800_000 + 40_000;
        mine.getExtensionData().getMinionExtension(19).fromString("COAL:" + insertion + ":2");
        mine.produceOffline(world, START, START + 40_000);
        assertEquals("COAL:" + (START + 40_000) + ":1", mine.getExtensionData().getMinionExtension(19).toString());
        assertEquals(1, mine.getGeneratedItems());
        mine = IslandMinion.deserialize(mine.serialize());
        mine.produceOffline(world, START, START + 1_840_000 + 1_400_000);
        assertNull(mine.getExtensionData().getFuel());
        assertEquals(119, mine.getGeneratedItems());
    }

    @Test void fuelExpiryCarriesPartialActionAcrossReload() {
        prepareMine(Block.COBBLESTONE);
        var mine = minion(MinionRegistry.COBBLESTONE, 1);
        mine.getExtensionData().getMinionExtension(19).fromString("COAL:" + (START - 1_800_000 + 20_000) + ":1");
        var singlePass = IslandMinion.deserialize(mine.serialize());
        mine.produceOffline(world, START, START + 20_000);
        assertNull(mine.getExtensionData().getFuel());
        assertEquals(0, mine.getGeneratedItems());
        mine = IslandMinion.deserialize(mine.serialize());
        mine.produceOffline(world, START, START + 27_000);
        singlePass.produceOffline(world, START, START + 27_000);
        assertEquals(1, mine.getGeneratedItems());
        assertEquals(singlePass.getGeneratedItems(), mine.getGeneratedItems());
        assertEquals(singlePass.getLastAction(), mine.getLastAction());
    }

    @Test void catalystMultipliesOnlyHarvestsCompletedWhileActive() {
        prepareMine(Block.COBBLESTONE);
        var mine = minion(MinionRegistry.COBBLESTONE, 1);
        mine.getExtensionData().getMinionExtension(19).fromString("CATALYST:" + (START - 10_800_000 + 42_000) + ":1");
        mine.produceOffline(world, START, START + 84_000);
        assertEquals(5, mine.getGeneratedItems());
        assertNull(mine.getExtensionData().getFuel());
    }

    @Test void catalystIsExpiredAtTheHarvestDeadline() {
        prepareMine(Block.COBBLESTONE);
        var mine = minion(MinionRegistry.COBBLESTONE, 1);
        mine.getExtensionData().getMinionExtension(19).fromString("CATALYST:" + (START - 10_800_000 + 28_000) + ":1");
        mine.produceOffline(world, START, START + 28_000);
        assertEquals(1, mine.getGeneratedItems());
        assertNull(mine.getExtensionData().getFuel());
    }

    @Test void toppingUpOldFuelPreservesTheCurrentItemsBurnTime() {
        var mine = minion(MinionRegistry.COBBLESTONE, 1);
        long insertion = System.currentTimeMillis() - 60_000;
        var fuel = (MinionFuelExtension) mine.getExtensionData().getMinionExtension(19);
        fuel.fromString("COAL:" + insertion);
        assertEquals(2, fuel.addFuel(mine, 19, new SkyBlockItem(ItemType.COAL, 2)));
        assertEquals("COAL:" + insertion + ":3", fuel.toString());
        assertTrue(fuel.refresh(insertion + 1_800_000));
        assertEquals("COAL:" + (insertion + 1_800_000) + ":2", fuel.toString());
    }

    @Test void solarPanelRespectsIslandTime() {
        prepareMine(Block.COBBLESTONE);
        var mine = minion(MinionRegistry.COBBLESTONE, 1);
        mine.getExtensionData().getMinionExtension(19).fromString("SOLAR_PANEL:" + START + ":1");
        world.setTime(0);
        mine.produceOffline(world, START, START + 22_400);
        assertEquals(1, mine.getGeneratedItems());
        world.setTime(12_000);
        mine.produceOffline(world, START, START + 44_800);
        assertEquals(1, mine.getGeneratedItems());
        mine.produceOffline(world, START, START + 50_400);
        assertEquals(2, mine.getGeneratedItems());
    }

    @Test void compactorCombinesSmeltedOreWithExistingIngots() {
        prepareMine(Block.IRON_ORE);
        var iron = minion(MinionRegistry.IRON, 2);
        iron.getExtensionData().getMinionExtension(37).fromString("COMPACTOR");
        iron.getExtensionData().getMinionExtension(46).fromString("AUTO_SMELTER");
        iron.getItemsInMinion().add(new ItemQuantifiable(ItemType.IRON_INGOT, 8));
        iron.produceOffline(world, START, START + 12 * 34_000);
        assertEquals(2, amount(iron, ItemType.IRON_BLOCK));
        assertEquals(2, amount(iron, ItemType.IRON_INGOT));
        assertEquals(12, iron.getGeneratedItems());
    }

    @Test void enchantedRecipeRequiresSpaceForTheIngredients() {
        prepareMine(Block.COBBLESTONE);
        var mine = minion(MinionRegistry.COBBLESTONE, 2);
        mine.getExtensionData().getMinionExtension(37).fromString("SUPER_COMPACTOR_3000");
        mine.produceOffline(world, START, START + 165 * 28_000);
        assertEquals(1, amount(mine, ItemType.ENCHANTED_COBBLESTONE));
        assertEquals(5, amount(mine, ItemType.COBBLESTONE));
        assertEquals(165, mine.getGeneratedItems());
        var small = minion(MinionRegistry.COBBLESTONE, 1);
        small.getExtensionData().getMinionExtension(37).fromString("SUPER_COMPACTOR_3000");
        small.produceOffline(world, START, START + 165 * 28_000);
        assertEquals(64, amount(small, ItemType.COBBLESTONE));
        assertEquals(0, amount(small, ItemType.ENCHANTED_COBBLESTONE));
    }

    @Test void compactionFillsLastFreeSlotAndSellsOnlyFurtherRawItems() {
        prepareMine(Block.IRON_ORE);
        var iron = minion(MinionRegistry.IRON, 2);
        iron.getExtensionData().getMinionExtension(37).fromString("COMPACTOR");
        iron.getExtensionData().getMinionExtension(46).fromString("AUTO_SMELTER");
        iron.getExtensionData().getMinionExtension(28).fromString("ENCHANTED_HOPPER:0:0");
        iron.getItemsInMinion().add(new ItemQuantifiable(ItemType.DIAMOND, 1));
        iron.getItemsInMinion().add(new ItemQuantifiable(ItemType.IRON_BLOCK, 63));
        iron.produceOffline(world, START, START + 28 * 34_000);
        assertEquals(65, amount(iron, ItemType.IRON_BLOCK));
        assertEquals(1, amount(iron, ItemType.DIAMOND));
        assertEquals(3, iron.getOccupiedSlots());
        assertEquals(18, iron.getGeneratedItems());
        assertEquals("ENCHANTED_HOPPER:10.0:14.0", iron.getExtensionData().getMinionExtension(28).toString());
    }

    @Test void largeIntervalSellsOnlyOverflowWithoutOneIterationPerAction() {
        prepareMine(Block.COBBLESTONE);
        var mine = minion(MinionRegistry.COBBLESTONE, 1);
        mine.getExtensionData().getMinionExtension(28).fromString("BUDGET_HOPPER:2:1");
        mine.getItemsInMinion().add(new ItemQuantifiable(ItemType.COBBLESTONE, 62));
        long end = START + 10_000_000L * 28_000;
        assertTimeout(Duration.ofSeconds(2), () -> mine.produceOffline(world, START, end));
        assertEquals(64, amount(mine, ItemType.COBBLESTONE));
        assertEquals(2, mine.getGeneratedItems());
        var loaded = IslandMinion.deserialize(mine.serialize());
        loaded.produceOffline(world, START, end);
        assertEquals("BUDGET_HOPPER:1.0E7:5000000.0", loaded.getExtensionData().getMinionExtension(28).toString());
    }

    @Test void mobUsesItsConfiguredLootWithoutSpawningEntities() {
        var blaze = minion(MinionRegistry.BLAZE, 1);
        blaze.produceOffline(world, START, START + 5 * 33_000);
        assertEquals(2, amount(blaze, ItemType.BLAZE_ROD));
        assertTrue(world.getEntities().isEmpty());
    }

    @Test void lostWriteResponseDoesNotPublishOrReplayRewardsOrChangeWorldTimestamp() throws Exception {
        var shared = MinecraftServer.getInstanceManager().createSharedInstance(world);
        var account = SwoftyData.class.getDeclaredField("account");
        var pool = SwoftyData.class.getDeclaredField("pool");
        account.setAccessible(true);
        pool.setAccessible(true);
        var previousAccount = account.get(null);
        var previousPool = pool.get(null);
        var storage = new MinionStorage();
        var id = UUID.randomUUID();
        try (var database = new JedisPool() {
            @Override public Jedis getResource() { return storage; }
        }) {
            account.set(null, Proxy.newProxyInstance(DataAPI.class.getClassLoader(), new Class<?>[]{DataAPI.class}, (_, _, _) -> null));
            pool.set(null, database);
            var island = new SkyBlockIsland(id, UUID.randomUUID()) {
                @Override public SharedInstance getIslandInstance() { return shared; }
            };
            var context = new IslandLifecycleContext(island, false, List.of(), List.of());
            var step = new MinionLoadStep();
            long saved = System.currentTimeMillis() - 29 * 14_000;
            island.setLastSaved(saved);
            var mine = new IslandMinion(UUID.randomUUID(), new Pos(16, 64, 16), MinionRegistry.COBBLESTONE, 1,
                    new ArrayList<>(), 0, saved, null, new MinionHandler.InternalMinionTags(), new MinionExtensionData(), false);
            island.getDatabase().insertOrUpdate("minions", Map.of(mine.getMinionUUID().toString(), mine.serialize()));
            island.getDatabase().insertOrUpdate("lastSaved", saved);
            storage.failAfterWrite = true;
            assertThrows(IllegalStateException.class, () -> step.run(context));
            assertNull(island.getMinionData());
            assertTrue(shared.getEntities().isEmpty());
            assertTrue(shared.isChunkLoaded(1, 1));
            assertEquals(saved, island.getLastSaved());
            assertEquals(saved, island.getDatabase().getDocument().getLong("lastSaved"));
            storage.failAfterWrite = false;
            step.run(context);
            var loaded = island.getMinionData().getMinions().getFirst();
            try {
                assertEquals(3, loaded.getGeneratedItems());
                assertEquals(3, amount(loaded, ItemType.COBBLESTONE));
                assertEquals(saved, island.getDatabase().getDocument().getLong("lastSaved"));
                assertTrue(loaded.getInternalMinionTags().getOfflineUntil() > saved);
            } finally {
                loaded.removeMinion();
                SkyBlockIsland.discard(id);
                island.runVacantCheck();
            }
        } finally {
            account.set(null, previousAccount);
            pool.set(null, previousPool);
            MinecraftServer.getInstanceManager().unregisterInstance(shared);
        }
    }

    private static final class MinionStorage extends Jedis {
        private final Map<String, byte[]> values = new HashMap<>();
        private boolean failAfterWrite;
        @Override public String hget(String key, String field) { return null; }
        @Override public byte[] hget(byte[] key, byte[] field) {
            return values.get(new String(field, StandardCharsets.UTF_8));
        }
        @Override public long hset(byte[] key, byte[] field, byte[] value) {
            values.put(new String(field, StandardCharsets.UTF_8), value);
            if (failAfterWrite) throw new IllegalStateException("Reply lost");
            return 1;
        }
        @Override public Set<byte[]> hkeys(byte[] key) {
            var fields = new HashSet<byte[]>();
            values.keySet().forEach(field -> fields.add(field.getBytes(StandardCharsets.UTF_8)));
            return fields;
        }
        @Override public List<byte[]> hmget(byte[] key, byte[]... fields) {
            return Arrays.stream(fields).map(field -> values.get(new String(field, StandardCharsets.UTF_8))).toList();
        }
        @Override public void close() {}
    }

    @Test void onlineCompactorUsesTheConfiguredRecipeAtTheSameThreshold() {
        var iron = minion(MinionRegistry.IRON, 2);
        iron.getExtensionData().getMinionExtension(37).fromString("COMPACTOR");
        iron.getItemsInMinion().add(new ItemQuantifiable(ItemType.IRON_INGOT, 8));
        MinionAction.onMinionIteration(iron, iron.getMinion().asSkyBlockMinion(), List.of(new SkyBlockItem(ItemType.IRON_INGOT)));
        assertEquals(1, amount(iron, ItemType.IRON_BLOCK));
        assertEquals(0, amount(iron, ItemType.IRON_INGOT));
        assertEquals(1, iron.getGeneratedItems());
    }
}
