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
        if (isLegacyStructuredField(key) && (value.startsWith("{") || value.startsWith("["))) {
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

    private static boolean isLegacyStructuredField(String key) {
        return key.equals("minions") || key.equals("furniture_counts") || key.equals("furniture_placements");
    }

    private static Object parseStructuredDocument(String key, String value, boolean legacyValue) {
        try {
            Document document = legacyValue
                    ? Document.parse("{\"value\":" + value + "}")
                    : Document.parse(value);
            if (!document.containsKey("value")) {
                throw new IllegalStateException("Stored island field '" + key + "' has no structured value");
            }
            return document.get("value");
        } catch (RuntimeException exception) {
            if (legacyValue) return parseLegacyCollection(key, value);
            if (exception instanceof IllegalStateException stateException) throw stateException;
            throw malformedStructuredField(key, exception);
        }
    }

    private static Object parseLegacyCollection(String key, String value) {
        try {
            return switch (key) {
                case "minions" -> new LegacyMinionsParser(value).parse();
                case "furniture_counts", "furniture_placements" -> new LegacyCollectionsParser(value).parse();
                default -> throw new IllegalArgumentException("No legacy collection format is defined for this field");
            };
        } catch (RuntimeException exception) {
            throw malformedStructuredField(key, exception);
        }
    }

    private static IllegalStateException malformedStructuredField(String key, RuntimeException cause) {
        return new IllegalStateException("Cannot decode island field '" + key
                + "' as structured JSON; legacy Java collection text cannot be recovered safely", cause);
    }

    private static final class LegacyCollectionsParser {
        private final String input;
        private int index;

        private LegacyCollectionsParser(String input) {
            this.input = input;
        }

        private Object parse() {
            Object value = readValue();
            skipWhitespace();
            if (index != input.length()) throw invalidLegacyValue();
            return value;
        }

        private Object readValue() {
            skipWhitespace();
            if (index >= input.length()) throw invalidLegacyValue();
            return switch (input.charAt(index)) {
                case '{' -> readMap();
                case '[' -> readList();
                default -> readScalar(readUntil(',', '}', ']'));
            };
        }

        private Map<String, Object> readMap() {
            expect('{');
            Map<String, Object> values = new java.util.LinkedHashMap<>();
            skipWhitespace();
            while (!take('}')) {
                String key = readUntil('=');
                expect('=');
                values.put(key, readValue());
                skipWhitespace();
                if (take('}')) break;
                expect(',');
            }
            return values;
        }

        private List<Object> readList() {
            expect('[');
            List<Object> values = new ArrayList<>();
            skipWhitespace();
            while (!take(']')) {
                values.add(readValue());
                skipWhitespace();
                if (take(']')) break;
                expect(',');
            }
            return values;
        }

        private String readUntil(char... delimiters) {
            int start = index;
            while (index < input.length() && !matches(input.charAt(index), delimiters)) index++;
            if (start == index) throw invalidLegacyValue();
            return input.substring(start, index).trim();
        }

        private void expect(char expected) {
            skipWhitespace();
            if (index >= input.length() || input.charAt(index++) != expected) throw invalidLegacyValue();
        }

        private boolean take(char expected) {
            skipWhitespace();
            if (index < input.length() && input.charAt(index) == expected) {
                index++;
                return true;
            }
            return false;
        }

        private void skipWhitespace() {
            while (index < input.length() && Character.isWhitespace(input.charAt(index))) index++;
        }

        private static boolean matches(char value, char[] delimiters) {
            for (char delimiter : delimiters) if (value == delimiter) return true;
            return false;
        }

        private static Object readScalar(String value) {
            if (value.equals("null")) return null;
            if (value.equals("true")) return true;
            if (value.equals("false")) return false;
            try {
                return Integer.valueOf(value);
            } catch (NumberFormatException ignored) {
            }
            try {
                return Long.valueOf(value);
            } catch (NumberFormatException ignored) {
            }
            try {
                return Double.valueOf(value);
            } catch (NumberFormatException ignored) {
                return value;
            }
        }

        private static IllegalArgumentException invalidLegacyValue() {
            return new IllegalArgumentException("Invalid legacy collection syntax");
        }
    }

    private static final class LegacyMinionsParser {
        private final String input;
        private int index;

        private LegacyMinionsParser(String input) {
            this.input = input;
        }

        private Map<String, Object> parse() {
            expect('{');
            Map<String, Object> minions = new java.util.LinkedHashMap<>();
            while (!take('}')) {
                String id = readUntil('=');
                expect('=');
                minions.put(id, readMinion());
                if (take('}')) break;
                expect(',');
            }
            if (index != input.length()) throw invalidLegacyValue();
            return minions;
        }

        private Map<String, Object> readMinion() {
            expect('{');
            Map<String, Object> minion = new java.util.LinkedHashMap<>();
            while (!take('}')) {
                String key = readUntil('=');
                expect('=');
                Object value = switch (key) {
                    case "position" -> readPosition();
                    case "itemsInMinion" -> readItems();
                    case "extensionData" -> readJsonObject();
                    case "lastAction" -> Long.parseLong(readUntil(',', '}'));
                    case "tier", "generatedItems" -> Integer.parseInt(readUntil(',', '}'));
                    case "mithrilInfusion" -> readBoolean();
                    default -> LegacyCollectionsParser.readScalar(readUntil(',', '}'));
                };
                minion.put(key, value);
                if (take('}')) break;
                expect(',');
            }
            return minion;
        }

        private boolean readBoolean() {
            String value = readUntil(',', '}');
            if (!value.equals("true") && !value.equals("false")) throw invalidLegacyValue();
            return Boolean.parseBoolean(value);
        }

        private String readPosition() {
            String x = readUntil(',');
            expect(',');
            String y = readUntil(',');
            expect(',');
            String z = readUntil(',', '}');
            Integer.parseInt(x);
            Integer.parseInt(y);
            Integer.parseInt(z);
            return x + "," + y + "," + z;
        }

        private List<String> readItems() {
            expect('[');
            List<String> items = new ArrayList<>();
            while (!take(']')) {
                String json = readJsonObject();
                expect(',');
                String amount = readUntil(',', ']');
                Integer.parseInt(amount);
                items.add(json + "," + amount);
                if (take(']')) break;
                expect(',');
            }
            return items;
        }

        private String readJsonObject() {
            skipWhitespace();
            if (index >= input.length() || input.charAt(index) != '{') throw invalidLegacyValue();
            int start = index;
            int depth = 0;
            boolean inString = false;
            boolean escaped = false;
            do {
                char current = input.charAt(index++);
                if (inString) {
                    if (escaped) escaped = false;
                    else if (current == '\\') escaped = true;
                    else if (current == '"') inString = false;
                } else if (current == '"') inString = true;
                else if (current == '{') depth++;
                else if (current == '}' && --depth == 0) break;
            } while (index < input.length());
            if (depth != 0 || inString) throw invalidLegacyValue();
            String json = input.substring(start, index);
            new org.json.JSONObject(json);
            return json;
        }

        private String readUntil(char... delimiters) {
            int start = index;
            while (index < input.length() && !LegacyCollectionsParser.matches(input.charAt(index), delimiters)) index++;
            if (start == index) throw invalidLegacyValue();
            return input.substring(start, index).trim();
        }

        private void expect(char expected) {
            skipWhitespace();
            if (index >= input.length() || input.charAt(index++) != expected) throw invalidLegacyValue();
        }

        private boolean take(char expected) {
            skipWhitespace();
            if (index < input.length() && input.charAt(index) == expected) {
                index++;
                return true;
            }
            return false;
        }

        private void skipWhitespace() {
            while (index < input.length() && Character.isWhitespace(input.charAt(index))) index++;
        }

        private static IllegalArgumentException invalidLegacyValue() {
            return new IllegalArgumentException("Invalid legacy minion collection syntax");
        }
    }
}
