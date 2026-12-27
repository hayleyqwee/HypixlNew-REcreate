package net.swofty.type.skyblockgeneric.resourcepack;

import net.minestom.server.MinecraftServer;
import net.minestom.server.component.DataComponents;
import net.minestom.server.entity.EquipmentSlot;
import net.minestom.server.entity.Metadata;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.network.packet.server.ServerPacket;
import net.minestom.server.network.packet.server.play.*;
import net.minestom.server.tag.Tag;
import org.junit.jupiter.api.*;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class SkyblockPackTest {
    @BeforeAll static void initialize() { MinecraftServer.init(); }
    @AfterAll static void stop() { MinecraftServer.stopCleanly(); }

    private ItemStack customArrow() {
        return ItemStack.builder(Material.ARROW).amount(64)
                .set(DataComponents.ITEM_MODEL, "hypixel_skyblock:item/flint_arrow")
                .set(DataComponents.TOOLTIP_STYLE, "hypixel_skyblock:common")
                .set(Tag.String("item_type"), "FLINT_ARROW").build();
    }

    @Test void fallbackPreservesTheItemAndDoesNotModifyTheServerStack() {
        var original = customArrow();
        var fallback = SkyblockPack.withoutPack(original);
        assertEquals(Material.ARROW, fallback.material());
        assertEquals(64, fallback.amount());
        assertEquals("FLINT_ARROW", fallback.getTag(Tag.String("item_type")));
        assertEquals("minecraft:arrow", fallback.get(DataComponents.ITEM_MODEL));
        assertNull(fallback.get(DataComponents.TOOLTIP_STYLE));
        assertEquals("hypixel_skyblock:common", original.get(DataComponents.TOOLTIP_STYLE));
        assertSame(fallback, SkyblockPack.withoutPack(fallback));
    }

    @Test void inventoriesCursorEquipmentAndDroppedItemsAllUseFallbacks() {
        var original = customArrow();
        var fallback = SkyblockPack.withoutPack(original);
        List<ServerPacket> packets = List.of(
                new WindowItemsPacket(2, 4, List.of(original), original),
                new SetSlotPacket(2, 4, (short) 3, original),
                new SetPlayerInventorySlotPacket(3, original),
                new SetCursorItemPacket(original),
                new EntityEquipmentPacket(12, Map.of(EquipmentSlot.MAIN_HAND, original)),
                new EntityMetaDataPacket(12, Map.of(8, Metadata.ItemStack(original), 0, Metadata.Byte((byte) 0))));
        for (var packet : packets) {
            var updated = SkyblockPack.withoutPack(packet);
            assertNotSame(packet, updated);
            assertSame(updated, SkyblockPack.withoutPack(updated));
        }
        var inventory = (WindowItemsPacket) SkyblockPack.withoutPack(packets.getFirst());
        assertEquals(2, inventory.windowId());
        assertEquals(4, inventory.stateId());
        assertEquals(List.of(fallback), inventory.items());
        assertEquals(fallback, inventory.carriedItem());
        var metadata = (EntityMetaDataPacket) SkyblockPack.withoutPack(packets.getLast());
        assertEquals(fallback, metadata.entries().get(8).value());
        assertEquals((byte) 0, metadata.entries().get(0).value());
    }

    @Test void vanillaAndOtherNamespacesAreUnchanged() {
        var item = ItemStack.of(Material.BOW).with(DataComponents.ITEM_MODEL, "another_pack:bow");
        assertSame(item, SkyblockPack.withoutPack(item));
        var packet = new SetSlotPacket(0, 1, (short) 0, item);
        assertSame(packet, SkyblockPack.withoutPack(packet));
    }
}
