package net.swofty.type.skyblockgeneric.item;

import net.minestom.server.MinecraftServer;
import net.minestom.server.tag.Tag;
import net.swofty.commons.skyblock.item.ItemType;
import net.swofty.commons.skyblock.item.attribute.ItemAttribute;
import net.swofty.commons.text.Text;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MasterStarsAttributeTest {
    private static final Tag<String> MASTER_STARS = Tag.String("master_stars");

    @BeforeAll
    static void registerAttributes() {
        MinecraftServer.init();
        if (ItemAttribute.getPossibleAttributes().isEmpty()) ItemAttribute.registerItemAttributes();
    }

    @AfterAll
    static void stop() {
        MinecraftServer.stopCleanly();
    }

    @Test
    void masterStarsPersistAndRenderOnceAfterReload() {
        var item = new SkyBlockItem(ItemType.HYPERION);
        assertEquals(List.of(), starLines(item));
        item.getAttributeHandler().setMasterStars(1);
        assertEquals(List.of("1 Master Star"), starLines(item));

        item.getAttributeHandler().setMasterStars(3);
        var stack = item.getItemStack();
        assertEquals("3", stack.getTag(MASTER_STARS));
        var loaded = new SkyBlockItem(stack);
        assertEquals(3, loaded.getAttributeHandler().getMasterStars());
        assertEquals(List.of("3 Master Stars"), starLines(loaded));
        assertThrows(IllegalArgumentException.class, () -> loaded.getAttributeHandler().setMasterStars(-1));
        assertEquals("3", loaded.getItemStack().getTag(MASTER_STARS));
        loaded.getAttributeHandler().setMasterStars(0);
        assertEquals(List.of(), starLines(new SkyBlockItem(loaded.getItemStack())));
    }

    @Test
    void ordinaryLevelSurvivesCloneAndInventorySerializationIndependently() {
        var sword = new SkyBlockItem(ItemType.HYPERION);
        var attributes = sword.getAttributeHandler();
        assertEquals(0, attributes.getUpgradeLevel());
        attributes.setUpgradeLevel(5);
        attributes.setMasterStars(2);
        var copy = sword.clone();
        assertEquals(sword.attributes.size(), copy.attributes.size());
        for (var attribute : sword.attributes) {
            var cloned = copy.getAttribute(attribute.getKey());
            org.junit.jupiter.api.Assertions.assertNotSame(attribute, cloned);
            assertEquals(attribute.getValue(), cloned.getValue(), attribute.getKey());
        }
        attributes.setUpgradeLevel(0);
        assertThrows(IllegalArgumentException.class, () -> attributes.setUpgradeLevel(-1));
        var restored = new SkyBlockItem(net.swofty.commons.skyblock.item.UnderstandableSkyBlockItem.deserialize(
                copy.toUnderstandable().serialize()));
        assertEquals(5, restored.getAttributeHandler().getUpgradeLevel());
        assertEquals(2, restored.getAttributeHandler().getMasterStars());
        assertEquals(0, attributes.getUpgradeLevel());
        assertEquals(2, attributes.getMasterStars());
    }

    @Test
    void ordinaryUpgradeLevelDoesNotSupplyMissingOrInvalidMasterStars() {
        var stack = new SkyBlockItem(ItemType.HYPERION).getItemStack()
                .withTag(Tag.String("upgrade_level"), "5");
        for (String raw : new String[]{null, "", "invalid", "-1", "2147483648"}) {
            var loaded = new SkyBlockItem(stack.withTag(MASTER_STARS, raw));
            assertEquals(5, loaded.getAttributeHandler().getUpgradeLevel());
            assertEquals(0, loaded.getAttributeHandler().getMasterStars());
            assertEquals("0", loaded.getItemStack().getTag(MASTER_STARS));
            assertEquals(List.of(), starLines(loaded));
        }
    }

    private static List<String> starLines(SkyBlockItem item) {
        return item.getLoreText().stream().map(Text::plain).filter(line -> line.contains("Master Star")).toList();
    }
}
