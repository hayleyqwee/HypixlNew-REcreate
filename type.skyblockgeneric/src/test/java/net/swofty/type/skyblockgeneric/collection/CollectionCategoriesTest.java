package net.swofty.type.skyblockgeneric.collection;

import net.minestom.server.item.Material;
import net.swofty.commons.skyblock.item.ItemType;
import net.swofty.type.skyblockgeneric.data.datapoints.DatapointCollection.PlayerCollection;
import net.swofty.type.skyblockgeneric.user.ProfileMode;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class CollectionCategoriesTest {
    @Test
    void sackUnlocksUseTheConfiguredTropicalFishThresholds() {
        CustomCollectionAward.loadRequirements();
        int[] thresholds = {100, 200, 400, 800, 1600, 4000};
        for (int i = 0; i < thresholds.length; i++) {
            var award = i == 0 ? CustomCollectionAward.SACK_OF_SACKS
                    : CustomCollectionAward.valueOf("SACK_OF_SACKS_UPGRADE_" + i);
            assertEquals(Map.entry(ItemType.TROPICAL_FISH, thresholds[i]), CustomCollectionAward.AWARD_CACHE.get(award));
        }
    }

    @Test
    void loadsStrandedYamlFromRootWithoutPlaceholderRewards() {
        assertTrue(Files.isRegularFile(Path.of("configuration/skyblock/collections/stranded.yml")));
        var stranded = CollectionLoader.loadFromFile("Stranded");
        assertNotNull(stranded);
        assertEquals(Material.OAK_SAPLING, stranded.getDisplayIcon());
        assertEquals(0, stranded.getCollections().length);

        var display = new PlayerCollection(Map.of()).getDisplay(new ArrayList<>(), stranded);
        assertTrue(display.getFirst().contains(String.format("%.2f", 0.0)));
        assertTrue(display.getLast().endsWith("<e>0<6>/<e>0"));
    }

    @Test
    void strandedIsOnlyAddedForStrandedProfiles() {
        var shared = CollectionCategories.getCategories();
        assertEquals(6, shared.size());
        var stranded = CollectionCategories.STRANDED.getCategory();
        assertNotNull(stranded);
        assertFalse(shared.contains(stranded));
        var expected = new ArrayList<>(shared);
        expected.add(stranded);
        assertEquals(expected, CollectionCategories.getCategories(ProfileMode.STRANDED));
        assertEquals(shared, CollectionCategories.getCategories(ProfileMode.CLASSIC));
        assertEquals(shared, CollectionCategories.getCategories(ProfileMode.IRONMAN));
        assertNull(CollectionCategories.getCategory(ItemType.OAK_SAPLING));
    }

    @Test
    void progressCountsOnlyDistinctVisibleCollections() {
        var player = new PlayerCollection(Map.of(ItemType.COBBLESTONE, 1, ItemType.SEEDS, 0, ItemType.OAK_SAPLING, 10));
        for (var mode : ProfileMode.values()) {
            var types = EnumSet.noneOf(ItemType.class);
            for (var category : CollectionCategories.getCategories(mode)) {
                for (var item : category.getCollections()) {
                    assertTrue(types.add(item.type()), item.type().name());
                }
            }
            assertSame(CollectionCategories.MINING.getCategory(), CollectionCategories.getCategory(ItemType.COBBLESTONE, mode));
            assertSame(CollectionCategories.FARMING.getCategory(), CollectionCategories.getCategory(ItemType.SEEDS, mode));
            var display = player.getDisplay(new ArrayList<>(), mode);
            assertTrue(display.getLast().endsWith("<e>1<6>/<e>" + types.size()));
        }
        assertEquals(player.getDisplay(new ArrayList<>(), ProfileMode.CLASSIC), player.getDisplay(new ArrayList<>()));
    }
}
