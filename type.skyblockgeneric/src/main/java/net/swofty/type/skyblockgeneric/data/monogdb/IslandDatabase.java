package net.swofty.type.skyblockgeneric.data.monogdb;

import com.mongodb.client.MongoClient;
import net.swofty.commons.data.SwoftyData;
import net.swofty.commons.skyblock.IslandStorage;
import net.swofty.type.generic.data.mongodb.MongoDB;
import org.bson.Document;
import org.bson.json.JsonMode;
import org.bson.json.JsonWriterSettings;
import org.bson.types.Binary;
import redis.clients.jedis.Jedis;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

public record IslandDatabase(String profileUuid) implements MongoDB {
    private static final String STRUCTURED_VALUE_PREFIX = "\u001eisland-json-v1:";
    private static final JsonWriterSettings STRUCTURED_JSON_SETTINGS = JsonWriterSettings.builder()
            .outputMode(JsonMode.EXTENDED)
            .build();

    public static void connect(MongoClient client) {
    }

    private byte[] islandKey() {
        return IslandStorage.key(profileUuid);
    }

    @Override
    public void set(String key, Object value) {
        insertOrUpdate(key, value);
    }

    public void insertOrUpdate(String key, Object value) {
        byte[] bytes;
        if (value instanceof Binary binary) {
            bytes = binary.getData();
        } else if (value instanceof Map<?, ?> || value instanceof List<?>) {
            String json = new Document("value", value).toJson(STRUCTURED_JSON_SETTINGS);
            bytes = (STRUCTURED_VALUE_PREFIX + json).getBytes(StandardCharsets.UTF_8);
        } else {
            bytes = String.valueOf(value).getBytes(StandardCharsets.UTF_8);
        }
        try (Jedis jedis = SwoftyData.jedisPool().getResource()) {
            jedis.hset(islandKey(), key.getBytes(StandardCharsets.UTF_8), bytes);
        }
    }

    public void saveWorld(byte[] data, long lastSaved, int version) {
        try (Jedis jedis = SwoftyData.jedisPool().getResource()) {
            jedis.hset(islandKey(), Map.of(
                    "data".getBytes(StandardCharsets.UTF_8), data,
                    "lastSaved".getBytes(StandardCharsets.UTF_8), Long.toString(lastSaved).getBytes(StandardCharsets.UTF_8),
                    "version".getBytes(StandardCharsets.UTF_8), Integer.toString(version).getBytes(StandardCharsets.UTF_8)));
        }
    }

    @Override
    public Object get(String key, Object def) {
        byte[] raw;
        try (Jedis jedis = SwoftyData.jedisPool().getResource()) {
            raw = jedis.hget(islandKey(), key.getBytes(StandardCharsets.UTF_8));
        }
        if (raw == null) return def;
        if (def == Binary.class) return new Binary(raw);
        String value = new String(raw, StandardCharsets.UTF_8);
        if (def == Integer.class) return Integer.parseInt(value);
        if (def == Long.class) return Long.parseLong(value);
        if (def instanceof Map<?, ?> || def == Map.class || def instanceof List<?> || def == List.class) {
            Object structured = decodeStructuredValue(key, value);
            boolean expectsMap = def instanceof Map<?, ?> || def == Map.class;
            if (expectsMap ? structured instanceof Map<?, ?> : structured instanceof List<?>) return structured;
            throw new IllegalStateException("Stored island field '" + key + "' is not a "
                    + (expectsMap ? "map" : "list"));
        }
        return value;
    }

    public boolean has(String key) {
        try (Jedis jedis = SwoftyData.jedisPool().getResource()) {
            return jedis.hexists(islandKey(), key.getBytes(StandardCharsets.UTF_8));
        }
    }

    public boolean exists() {
        return IslandStorage.exists(profileUuid);
    }

    @Override
    public boolean remove(String id) {
        return IslandStorage.delete(id);
    }

    public List<Document> getAll() {
        return List.of();
    }

    public Document getDocument() {
        try (Jedis jedis = SwoftyData.jedisPool().getResource()) {
            Set<byte[]> storedFields = jedis.hkeys(islandKey());
            if (storedFields == null || storedFields.isEmpty()) return null;

            List<byte[]> fields = new ArrayList<>(storedFields.size());
            for (byte[] field : storedFields) {
                if (!"data".equals(new String(field, StandardCharsets.UTF_8))) fields.add(field);
            }

            List<byte[]> values = fields.isEmpty()
                    ? List.of()
                    : jedis.hmget(islandKey(), fields.toArray(byte[][]::new));
            Document document = new Document("_id", profileUuid);
            for (int i = 0; i < fields.size(); i++) {
                byte[] raw = values.get(i);
                if (raw == null) continue;
                String key = new String(fields.get(i), StandardCharsets.UTF_8);
                String value = new String(raw, StandardCharsets.UTF_8);
                document.put(key, decodeDocumentValue(key, value));
            }
            return document;
        }
    }

    private static Object decodeDocumentValue(String key, String value) {
        if (value.startsWith(STRUCTURED_VALUE_PREFIX)) {
            return parseStructuredDocument(key, value.substring(STRUCTURED_VALUE_PREFIX.length()), false);
        }
        if (value.startsWith("{") || value.startsWith("[")) {
            return parseStructuredDocument(key, value, true);
        }
        if (key.equals("version")) {
            try {
                return Integer.parseInt(value);
            } catch (NumberFormatException exception) {
                throw malformedStructuredField(key, exception);
            }
        }
        if (key.equals("lastSaved")) {
            try {
                return Long.parseLong(value);
            } catch (NumberFormatException exception) {
                throw malformedStructuredField(key, exception);
            }
        }
        if (key.startsWith("jerry_position_") || key.startsWith("sam_position_")) {
            try {
                return Double.parseDouble(value);
            } catch (NumberFormatException exception) {
                throw malformedStructuredField(key, exception);
            }
        }
        return value;
    }

    private static Object decodeStructuredValue(String key, String value) {
        if (value.startsWith(STRUCTURED_VALUE_PREFIX)) {
            return parseStructuredDocument(key, value.substring(STRUCTURED_VALUE_PREFIX.length()), false);
        }
        return parseStructuredDocument(key, value, true);
    }

    private static Object parseStructuredDocument(String key, String value, boolean legacyValue) {
        try {
            if (legacyValue) {
                rejectUnquotedEquals(key, value);
                if (value.startsWith("{")) new org.json.JSONObject(value);
                else new org.json.JSONArray(value);
            }
            Document document = legacyValue
                    ? Document.parse("{\"value\":" + value + "}")
                    : Document.parse(value);
            if (!document.containsKey("value")) {
                throw new IllegalStateException("Stored island field '" + key + "' has no structured value");
            }
            return document.get("value");
        } catch (RuntimeException exception) {
            if (exception instanceof IllegalStateException stateException) throw stateException;
            throw malformedStructuredField(key, exception);
        }
    }

    private static void rejectUnquotedEquals(String key, String value) {
        boolean inString = false;
        boolean escaped = false;
        for (int i = 0; i < value.length(); i++) {
            char current = value.charAt(i);
            if (inString) {
                if (escaped) escaped = false;
                else if (current == '\\') escaped = true;
                else if (current == '"') inString = false;
            } else if (current == '"') {
                inString = true;
            } else if (current == '=') {
                throw malformedStructuredField(key,
                        new IllegalArgumentException("Unquoted equals sign in legacy collection text"));
            }
        }
    }

    private static IllegalStateException malformedStructuredField(String key, RuntimeException cause) {
        return new IllegalStateException("Cannot decode island field '" + key
                + "' as structured JSON; legacy Java collection text cannot be recovered safely", cause);
    }
}
