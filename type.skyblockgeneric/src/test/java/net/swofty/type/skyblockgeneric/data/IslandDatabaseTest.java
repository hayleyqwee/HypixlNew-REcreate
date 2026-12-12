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
    void malformedLegacyCollectionTextFailsWithFieldContext() {
        String profile = UUID.randomUUID().toString();
        putRaw(profile, "minions", "{MINION_UUID={tier=2}}");
        IslandDatabase database = new IslandDatabase(profile);
        assertEquals("{MINION_UUID={tier=2}}", database.get("minions", "missing"));

        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> database.get("minions", Map.of()));

        assertTrue(exception.getMessage().contains("minions"));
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
