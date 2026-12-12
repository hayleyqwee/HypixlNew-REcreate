package net.swofty.type.skyblockgeneric.data;

import net.minestom.server.MinecraftServer;
import net.swofty.commons.data.SwoftyData;
import net.swofty.commons.skyblock.item.ItemType;
import net.swofty.commons.skyblock.item.attribute.ItemAttribute;
import net.swofty.type.generic.data.DataWriteQueue;
import net.swofty.type.generic.data.mongodb.UserDatabase;
import net.swofty.type.skyblockgeneric.data.datapoints.DatapointInventory;
import net.swofty.type.skyblockgeneric.item.SkyBlockItem;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named = "SKYBLOCK_TEST_REDIS", matches = ".+")
class ProfileRedisPersistenceTest {
    private static final UUID OWNER = id("owner");
    private static final UUID FIRST = id("first");
    private static final UUID SECOND = id("second");

    @BeforeAll static void initialize() {
        MinecraftServer.init();
        ItemAttribute.registerItemAttributes();
        SwoftyData.bootstrap(System.getenv("SKYBLOCK_TEST_REDIS"));
    }

    @AfterAll static void shutdown() {
        DataWriteQueue.drainAll();
        new SkyBlockDomain().unload(OWNER);
        SwoftyData.shutdown();
        MinecraftServer.stopCleanly();
    }

    @Test void selectedProfileAndSeparateDataSurviveJvmRestart() {
        var database = new UserDatabase(OWNER);
        var domain = new SkyBlockDomain();
        if (System.getProperty("profileFixturePhase").equals("write")) {
            assertTrue(database.getProfiles().getProfiles().isEmpty(), "Use an isolated empty Redis fixture");
            var profiles = database.getProfiles();
            profiles.addProfile(FIRST);
            profiles.addProfile(SECOND);
            profiles.setCurrentlySelected(FIRST);
            database.saveProfiles(profiles);
            domain.load(OWNER);
            var first = SkyBlockDataHandler.getUser(OWNER);
            first.get(SkyBlockDataHandler.Data.PROFILE_NAME).deserializeValue("\"Apple\"");
            first.get(SkyBlockDataHandler.Data.COINS).deserializeValue("123.0");
            first.get(SkyBlockDataHandler.Data.BITS).deserializeValue("4800");
            first.get(SkyBlockDataHandler.Data.INVENTORY, DatapointInventory.class).getValue().getItems()
                    .put(0, new SkyBlockItem(ItemType.DIAMOND, 3).toUnderstandable());
            first.saveToApi();
            SwoftyData.profile().flush(FIRST);
            domain.unload(OWNER);
            profiles.setCurrentlySelected(SECOND);
            database.saveProfiles(profiles);
            domain.load(OWNER);
            var second = SkyBlockDataHandler.getUser(OWNER);
            second.get(SkyBlockDataHandler.Data.PROFILE_NAME).deserializeValue("\"Banana\"");
            second.get(SkyBlockDataHandler.Data.COINS).deserializeValue("456.0");
            second.saveToApi();
            SwoftyData.profile().flush(SECOND);
            domain.unload(OWNER);
            return;
        }

        assertEquals(List.of(FIRST, SECOND), database.getProfiles().getProfiles());
        assertEquals(SECOND, database.getProfiles().getCurrentlySelected());
        domain.load(OWNER);
        var second = SkyBlockDataHandler.getUser(OWNER);
        assertEquals(SECOND, second.getCurrentProfileId());
        assertEquals(SECOND, second.get(SkyBlockDataHandler.Data.ISLAND_UUID).getValue());
        assertEquals("Banana", second.get(SkyBlockDataHandler.Data.PROFILE_NAME).getValue());
        assertEquals(456.0, second.get(SkyBlockDataHandler.Data.COINS).getValue());
        assertEquals(0, second.get(SkyBlockDataHandler.Data.BITS).getValue());
        assertTrue(second.get(SkyBlockDataHandler.Data.INVENTORY, DatapointInventory.class).getValue().getItems().isEmpty());
        domain.unload(OWNER);
        var profiles = database.getProfiles();
        profiles.setCurrentlySelected(FIRST);
        database.saveProfiles(profiles);
        domain.load(OWNER);
        var first = SkyBlockDataHandler.getUser(OWNER);
        assertEquals(FIRST, first.getCurrentProfileId());
        assertEquals(FIRST, first.get(SkyBlockDataHandler.Data.ISLAND_UUID).getValue());
        assertEquals("Apple", first.get(SkyBlockDataHandler.Data.PROFILE_NAME).getValue());
        assertEquals(123.0, first.get(SkyBlockDataHandler.Data.COINS).getValue());
        assertEquals(4800, first.get(SkyBlockDataHandler.Data.BITS).getValue());
        var diamond = new SkyBlockItem(first.get(SkyBlockDataHandler.Data.INVENTORY, DatapointInventory.class)
                .getValue().getItems().get(0));
        assertEquals(ItemType.DIAMOND, diamond.getAttributeHandler().getPotentialType());
        assertEquals(3, diamond.getAmount());
    }

    private static UUID id(String label) {
        return UUID.nameUUIDFromBytes(("profile-restart-fixture-" + label).getBytes(StandardCharsets.UTF_8));
    }
}
