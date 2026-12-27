package net.swofty.type.skyblockgeneric.minion;

import net.minestom.server.coordinate.Pos;
import net.minestom.server.MinecraftServer;
import net.swofty.commons.skyblock.item.ItemType;
import net.swofty.commons.skyblock.item.attribute.ItemAttribute;
import net.swofty.type.skyblockgeneric.item.ItemQuantifiable;
import net.swofty.type.skyblockgeneric.item.SkyBlockItem;
import net.swofty.type.skyblockgeneric.minion.extension.MinionExtensionData;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class MinionStorageTest {
    @BeforeAll
    static void registerAttributes() {
        MinecraftServer.init();
        if (ItemAttribute.getPossibleAttributes().isEmpty()) ItemAttribute.registerItemAttributes();
    }

    @AfterAll
    static void stopServer() {
        MinecraftServer.stopCleanly();
    }

    @Test
    void separatePartialStacksCannotShareTheSameSlot() {
        var minion = minion();
        int slots = MinionRegistry.COBBLESTONE.asSkyBlockMinion().getTiers().getFirst().getSlots();
        minion.getItemsInMinion().add(new ItemQuantifiable(ItemType.COBBLESTONE, (slots - 1) * 64));
        minion.getItemsInMinion().add(new ItemQuantifiable(ItemType.DIAMOND, 1));
        assertEquals(slots, minion.getOccupiedSlots());
        assertFalse(minion.addItem(new SkyBlockItem(ItemType.COAL, 1)));
        assertTrue(minion.addItem(new SkyBlockItem(ItemType.DIAMOND, 63)));
        assertFalse(minion.addItem(new SkyBlockItem(ItemType.DIAMOND, 1)));
    }

    @Test
    void serializedMinionPreservesActionTime() {
        var minion = minion();
        minion.setLastAction(123456789L);
        var restored = IslandMinionData.IslandMinion.deserialize(minion.serialize());
        assertEquals(123456789L, restored.getLastAction());
    }

    private IslandMinionData.IslandMinion minion() {
        return new IslandMinionData.IslandMinion(UUID.randomUUID(), Pos.ZERO,
                MinionRegistry.COBBLESTONE, 1, new ArrayList<>(), 0, 0, null,
                new MinionHandler.InternalMinionTags(), new MinionExtensionData(), false);
    }
}
