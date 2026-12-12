package net.swofty.type.skyblockgeneric.data;

import net.swofty.commons.data.SwoftyData;
import net.swofty.commons.skyblock.IslandStorage;
import net.swofty.DataAPI;
import net.swofty.type.skyblockgeneric.data.monogdb.IslandDatabase;
import org.bson.Document;
import org.bson.types.Binary;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.jupiter.api.Assertions.*;

class IslandDatabaseTest {
    private Object previousPool;
    private Object previousAccount;
    private MemoryJedis storage;

    @BeforeEach
    void installStorage() throws Exception {
        previousPool = field("pool").get(null);
        previousAccount = field("account").get(null);
        field("account").set(null, Proxy.newProxyInstance(DataAPI.class.getClassLoader(),
                new Class[]{DataAPI.class}, (_, _, _) -> null));
        storage = new MemoryJedis();
        field("pool").set(null, new JedisPool() {
            @Override
            public Jedis getResource() {
                return storage;
            }
        });
    }

    @AfterEach
    void restoreStorage() throws Exception {
        field("pool").set(null, previousPool);
        field("account").set(null, previousAccount);
    }

    @Test
    void structuredMetadataRoundTripsAsTypedValues() {
        IslandDatabase database = new IslandDatabase(UUID.randomUUID().toString());
        Map<String, Object> minions = Map.of(
                "minion", Map.of(
                        "name", "comma, equals= brace { value }",
                        "tier", 7,
                        "nested", List.of(Map.of("text", "a,b=c{}"), 12L)));
        List<Map<String, Object>> placements = List.of(Map.of(
                "id", "a,b=c{}",
                "position", List.of(1.25, 64, -2.5),
                "metadata", Map.of("display", "{literal= text, with commas}")));

        database.insertOrUpdate("minions", minions);
        database.insertOrUpdate("furniture_placements", placements);

        assertEquals(minions, database.get("minions", Map.of()));
        assertEquals(placements, database.get("furniture_placements", List.of()));
        Document document = database.getDocument();
        assertEquals(minions, document.get("minions"));
        assertEquals(placements, document.get("furniture_placements"));
    }

    @Test
    void documentRestoresNumericPositionsAndLeavesPolarBytesOut() {
        String profile = UUID.randomUUID().toString();
        IslandDatabase database = new IslandDatabase(profile);
        byte[] polar = {0, 1, -1, 42};
        database.insertOrUpdate("data", new Binary(polar));
        putRaw(profile, "version", "3");
        putRaw(profile, "lastSaved", "1234567890");
        putRaw(profile, "jerry_position_x", "9.5");
        putRaw(profile, "jerry_position_y", "100");
        putRaw(profile, "sam_position_x", "10");

        Document document = database.getDocument();

        assertNotNull(document);
        assertEquals(3, database.get("version", Integer.class));
        assertEquals(1234567890L, database.get("lastSaved", Long.class));
        assertEquals(3, document.getInteger("version"));
        assertEquals(1234567890L, document.get("lastSaved"));
        assertEquals(100.0, document.getDouble("jerry_position_y"));
        assertEquals(10.0, document.getDouble("sam_position_x"));
        assertFalse(document.containsKey("data"));
        assertArrayEquals(polar, ((Binary) database.get("data", Binary.class)).getData());
        assertFalse(storage.lastMetadataFetch.contains("data"));
    }

    @Test
    void saveWorldStoresPolarBytesAndTypedMetadata() {
        String profile = UUID.randomUUID().toString();
        IslandDatabase database = new IslandDatabase(profile);
        byte[] polar = {0, 1, -1, 42};

        database.saveWorld(polar, 1234567890L, 3);

        assertArrayEquals(polar, ((Binary) database.get("data", Binary.class)).getData());
        assertEquals(3, database.get("version", Integer.class));
        assertEquals(1234567890L, database.get("lastSaved", Long.class));
        Document document = database.getDocument();
        assertEquals(3, document.getInteger("version"));
        assertEquals(1234567890L, document.get("lastSaved"));
        assertFalse(storage.lastMetadataFetch.contains("data"));
    }

    @Test
    void legacyMinionCollectionTextRestoresNestedItemsAndMetadata() {
        String profile = UUID.randomUUID().toString();
        String minionId = UUID.randomUUID().toString();
        String itemJson = "{\"itemKey\":\"COBBLESTONE\",\"amount\":1,\"material\":\"minecraft:cobblestone\",\"attr-lore\":\"a,b=c{}\"}";
        Map<String, Object> minion = new java.util.LinkedHashMap<>();
        minion.put("position", "3,100,36");
        minion.put("itemsInMinion", List.of(itemJson + ",4"));
        minion.put("minion", "COBBLESTONE");
        minion.put("lastAction", 1234567890L);
        minion.put("tier", 2);
        minion.put("generatedItems", 4);
        minion.put("minionUUID", minionId);
        minion.put("extensionData", "{\"0\":{\"serialized\":\"MINION_EXPANDER\"}}");
        minion.put("mithrilInfusion", false);
        putRaw(profile, "minions", Map.of(minionId, minion).toString());
        putRaw(profile, "welcome", "{literal= text, with commas}");
        IslandDatabase database = new IslandDatabase(profile);

        Document document = database.getDocument();
        Map<String, Object> minions = document.get("minions", Map.class);
        Map<String, Object> restored = (Map<String, Object>) minions.get(minionId);

        assertEquals("{literal= text, with commas}", document.getString("welcome"));
        assertEquals(minionId, restored.get("minionUUID"));
        assertEquals("3,100,36", restored.get("position"));
        assertEquals(List.of(itemJson + ",4"), restored.get("itemsInMinion"));
        assertEquals(1234567890L, restored.get("lastAction"));
        assertEquals(2, restored.get("tier"));
        assertEquals("{\"0\":{\"serialized\":\"MINION_EXPANDER\"}}", restored.get("extensionData"));
        assertFalse((Boolean) restored.get("mithrilInfusion"));
        assertEquals(minions, database.get("minions", Map.of()));
    }

    @Test
    void legacyFurnitureCollectionsRestoreForExistingIslands() {
        String profile = UUID.randomUUID().toString();
        String placementId = UUID.randomUUID().toString();
        Map<String, Object> placement = new java.util.LinkedHashMap<>();
        placement.put("id", placementId);
        placement.put("furnitureName", "experimentation_table");
        placement.put("pool", "EXPERIMENTATION_TABLE");
        placement.put("displayName", "Experimentation Table");
        placement.put("blockX", 10.0);
        placement.put("blockY", 93.0);
        placement.put("blockZ", 38.0);
        placement.put("offsetX", 10.5);
        placement.put("offsetY", 93.0);
        placement.put("offsetZ", 38.5);
        placement.put("entityBackedBlockType", "EXPERIMENTATION_TABLE");
        placement.put("rotationYaw", 90.0f);
        putRaw(profile, "furniture_counts", Map.of("EXPERIMENTATION_TABLE", 1).toString());
        putRaw(profile, "furniture_placements", List.of(placement).toString());
        IslandDatabase database = new IslandDatabase(profile);

        assertEquals("Experimentation Table", ((List<Map<String, Object>>) database.getDocument()
                .get("furniture_placements")).getFirst().get("displayName"));
        assertEquals(Map.of("EXPERIMENTATION_TABLE", 1), database.get("furniture_counts", Map.of()));
        List<Map<String, Object>> restored = (List<Map<String, Object>>) database.get("furniture_placements", List.of());
        assertEquals(placementId, restored.getFirst().get("id"));
        assertEquals("Experimentation Table", restored.getFirst().get("displayName"));
        assertEquals(10.5, ((Number) restored.getFirst().get("offsetX")).doubleValue());
    }

    @Test
    void malformedLegacyMithrilInfusionIsRejected() {
        String profile = UUID.randomUUID().toString();
        String minionId = UUID.randomUUID().toString();
        putRaw(profile, "minions", Map.of(minionId, Map.of("mithrilInfusion", "tru")).toString());
        IslandDatabase database = new IslandDatabase(profile);

        IllegalStateException exception = assertThrows(IllegalStateException.class, database::getDocument);

        assertTrue(exception.getMessage().contains("minions"));
    }

    @Test
    void unsupportedMalformedLegacyCollectionFailsWithFieldContext() {
        String profile = UUID.randomUUID().toString();
        putRaw(profile, "unknown_collection", "{NOT_A_SUPPORTED_LEGACY_VALUE");
        IslandDatabase database = new IslandDatabase(profile);

        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> database.get("unknown_collection", Map.of()));

        assertTrue(exception.getMessage().contains("unknown_collection"));
    }

    private void putRaw(String profile, String field, String value) {
        storage.put(IslandStorage.key(profile), field, value.getBytes(StandardCharsets.UTF_8));
    }

    private static Field field(String name) throws Exception {
        Field field = SwoftyData.class.getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }

    private static final class MemoryJedis extends Jedis {
        private final Map<String, Map<String, byte[]>> hashes = new ConcurrentHashMap<>();
        private final List<String> lastMetadataFetch = new ArrayList<>();

        void put(byte[] key, String field, byte[] value) {
            hashes.computeIfAbsent(text(key), _ -> new ConcurrentHashMap<>()).put(field, value);
        }

        @Override
        public byte[] hget(byte[] key, byte[] field) {
            return hashes.getOrDefault(text(key), Map.of()).get(text(field));
        }

        @Override
        public long hset(byte[] key, byte[] field, byte[] value) {
            hashes.computeIfAbsent(text(key), _ -> new ConcurrentHashMap<>()).put(text(field), value);
            return 1;
        }

        @Override
        public long hset(byte[] key, Map<byte[], byte[]> values) {
            values.forEach((field, value) -> put(key, text(field), value));
            return values.size();
        }

        @Override
        public Set<byte[]> hkeys(byte[] key) {
            Set<byte[]> fields = new LinkedHashSet<>();
            hashes.getOrDefault(text(key), Map.of()).keySet()
                    .forEach(field -> fields.add(field.getBytes(StandardCharsets.UTF_8)));
            return fields;
        }

        @Override
        public List<byte[]> hmget(byte[] key, byte[]... fields) {
            List<byte[]> values = new ArrayList<>(fields.length);
            for (byte[] field : fields) {
                String name = text(field);
                lastMetadataFetch.add(name);
                values.add(hashes.getOrDefault(text(key), Map.of()).get(name));
            }
            return values;
        }

        @Override
        public void close() {
        }

        private static String text(byte[] bytes) {
            return new String(bytes, StandardCharsets.UTF_8);
        }
    }
}
