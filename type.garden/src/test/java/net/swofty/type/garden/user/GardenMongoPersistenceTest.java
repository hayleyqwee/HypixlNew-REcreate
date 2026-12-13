package net.swofty.type.garden.user;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import net.hollowcube.polar.PolarWorld;
import net.hollowcube.polar.PolarWriter;
import net.minestom.server.instance.block.Block;
import net.swofty.type.garden.world.GardenAssetRegistry;
import net.swofty.type.skyblockgeneric.data.monogdb.GardenDatabase;
import org.bson.types.Binary;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named = "SKYBLOCK_TEST_MONGO", matches = ".+")
class GardenMongoPersistenceTest {
    private static final UUID FIRST = UUID.nameUUIDFromBytes("garden-restart-first".getBytes(StandardCharsets.UTF_8));
    private static final UUID SECOND = UUID.nameUUIDFromBytes("garden-restart-second".getBytes(StandardCharsets.UTF_8));
    private static MongoClient client;

    @BeforeAll static void initialize() throws Exception {
        GardenLifecycleTest.initialize();
        client = MongoClients.create(System.getenv("SKYBLOCK_TEST_MONGO"));
        GardenDatabase.connect(client);
    }

    @AfterAll static void stop() throws Exception {
        if ("shutdown-write".equals(System.getProperty("gardenFixturePhase"))) return;
        if (client != null) client.close();
        GardenLifecycleTest.stop();
    }

    @Test void separateProfileWorldsSurviveProcessAndDatabaseRestart() throws Exception {
        boolean shutdownWrite = "shutdown-write".equals(System.getProperty("gardenFixturePhase"));
        boolean writing = shutdownWrite || "write".equals(System.getProperty("gardenFixturePhase"));
        var seed = GardenAssetRegistry.getGardenSeed();
        if (writing) {
            assertFalse(new GardenDatabase(FIRST.toString()).exists());
            assertFalse(new GardenDatabase(SECOND.toString()).exists());
            Files.createDirectories(seed.getParent());
            Files.write(seed, PolarWriter.write(new PolarWorld()));
        } else {
            assertFalse(Files.exists(seed), "Read process must restore the saved world without the seed");
        }
        var first = SkyBlockGarden.getOrCreate(FIRST);
        var second = SkyBlockGarden.getOrCreate(SECOND);
        try {
            var firstWorld = first.getSharedInstance().get(15, TimeUnit.SECONDS);
            var secondWorld = second.getSharedInstance().get(15, TimeUnit.SECONDS);
            firstWorld.loadChunk(0, 0).get(5, TimeUnit.SECONDS);
            secondWorld.loadChunk(0, 0).get(5, TimeUnit.SECONDS);
            if (writing) {
                firstWorld.setBlock(0, 80, 0, Block.DIAMOND_BLOCK);
                secondWorld.setBlock(0, 80, 0, Block.EMERALD_BLOCK);
            }
            assertEquals(Block.DIAMOND_BLOCK, firstWorld.getBlock(0, 80, 0));
            assertEquals(Block.EMERALD_BLOCK, secondWorld.getBlock(0, 80, 0));
            if (shutdownWrite) {
                assertFalse(new GardenDatabase(FIRST.toString()).exists());
                assertFalse(new GardenDatabase(SECOND.toString()).exists());
                SkyBlockGarden.runVacantLoop(net.minestom.server.timer.Scheduler.newScheduler());
                return;
            }
            first.runVacantCheck();
            second.runVacantCheck();
            assertNull(first.getGardenInstance());
            assertNull(second.getGardenInstance());
            var firstDocument = new GardenDatabase(FIRST.toString()).getDocument();
            var secondDocument = new GardenDatabase(SECOND.toString()).getDocument();
            assertInstanceOf(Binary.class, firstDocument.get("polar_blob"));
            assertTrue(firstDocument.getLong("last_saved") > 0);
            assertEquals(SkyBlockGarden.CURRENT_GARDEN_VERSION, firstDocument.getInteger("version"));
            assertNotEquals(firstDocument.get("polar_blob"), secondDocument.get("polar_blob"));
        } finally {
            if (!shutdownWrite) {
                first.runVacantCheck();
                second.runVacantCheck();
            }
            Files.deleteIfExists(seed);
        }
    }
}
