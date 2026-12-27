package net.swofty.commons.skyblock.item.attribute.attributes;

import net.swofty.commons.skyblock.item.Rarity;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PetProgressTest {
    @Test
    void progressStartsAtZeroAndUsesOnlyExperienceWithinTheLevel() {
        for (Rarity rarity : new Rarity[]{Rarity.COMMON, Rarity.UNCOMMON, Rarity.RARE,
                Rarity.EPIC, Rarity.LEGENDARY, Rarity.MYTHIC}) {
            var data = new ItemAttributePetData.PetData(0, null, null);
            for (int level = 1; level < 100; level++) {
                data.setLevel(level, rarity);
                assertEquals(level, data.getAsLevel(rarity));
                assertEquals(0, data.getExperienceInCurrentLevel(rarity));
                long required = data.getExperienceForLevel(level + 1, rarity)
                        - data.getExperienceForLevel(level, rarity);
                data.addExperience(required / 2.0, rarity);
                assertEquals(required / 2.0, data.getExperienceInCurrentLevel(rarity));
            }
            data.setLevel(100, rarity);
            assertEquals(0, data.getExperienceInCurrentLevel(rarity));
        }
    }
}
