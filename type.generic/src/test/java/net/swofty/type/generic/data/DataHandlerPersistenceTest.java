package net.swofty.type.generic.data;

import net.swofty.type.generic.data.datapoints.DatapointString;
import net.swofty.type.generic.user.HypixelPlayer;
import org.bson.Document;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class DataHandlerPersistenceTest {
    @Test
    void partialSaveReportsFailureAndCanBeRetried() {
        TestHandler handler = new TestHandler();
        handler.datapoints.put("inventory", new DatapointString("inventory", "sword"));
        handler.datapoints.put("coins", new DatapointString("coins", "100"));
        handler.rejectKey = "inventory";

        assertThrows(IllegalStateException.class, handler::saveBackedData);
        assertEquals("\"100\"", handler.stored.get("coins"));
        assertFalse(handler.stored.containsKey("inventory"));

        handler.rejectKey = null;
        assertDoesNotThrow(() -> handler.saveBackedData());
        assertEquals("\"sword\"", handler.stored.get("inventory"));
    }

    private static final class TestHandler extends DataHandler {
        private final Map<String, String> stored = new HashMap<>();
        private String rejectKey;

        private TestHandler() { super(UUID.randomUUID()); }

        @Override public void writeBackedValue(Enum<?> data, String key, String serialized) {
            if (key.equals(rejectKey)) throw new IllegalStateException("Storage unavailable");
            stored.put(key, serialized);
        }
        @Override public DataHandler fromDocument(Document document) { return this; }
        @Override public Document toDocument() { return new Document(); }
        @Override public void runOnLoad(HypixelPlayer player) {}
        @Override public void runOnSave(HypixelPlayer player) {}
    }
}
