package net.swofty.type.skyblockgeneric.item.components;

import net.swofty.commons.skyblock.item.ItemType;
import net.swofty.type.skyblockgeneric.item.components.UpgradesComponent.UpgradeLevel;
import net.swofty.type.skyblockgeneric.item.components.UpgradesComponent.UpgradeRequirement;
import net.swofty.type.skyblockgeneric.item.components.UpgradesComponent.UpgradeRequirement.EssenceRequirement;
import net.swofty.type.skyblockgeneric.item.components.UpgradesComponent.UpgradeRequirement.ItemRequirement;
import org.junit.jupiter.api.Test;

import java.util.List;

import static net.swofty.type.skyblockgeneric.item.components.UpgradesComponent.UpgradeRequirement.RequirementType.*;
import static org.junit.jupiter.api.Assertions.*;

class UpgradesComponentTest {
    @Test
    void repeatedCostsRequireTheCombinedBalance() {
        var essence = new UpgradeRequirement(ESSENCE, new EssenceRequirement("WITHER", 150));
        var item = new UpgradeRequirement(ITEM, new ItemRequirement(ItemType.DIAMOND, 2));
        var level = new UpgradeLevel(1, List.of(essence, item, essence, item));
        var component = new UpgradesComponent(List.of(level));
        assertFalse(component.hasRequirements(0, List.of(essence, item)::contains));
        var total = List.of(new UpgradeRequirement(ESSENCE, new EssenceRequirement("WITHER", 300)),
                new UpgradeRequirement(ITEM, new ItemRequirement(ItemType.DIAMOND, 4)));
        assertEquals(total, level.requirements());
        assertTrue(component.hasRequirements(0, total::contains));
        var max = new UpgradeRequirement(ITEM, new ItemRequirement(ItemType.DIAMOND, Integer.MAX_VALUE));
        assertThrows(ArithmeticException.class, () -> new UpgradeLevel(1, List.of(max, item)));
    }

    @Test
    void hyperionEssenceCostsSelectOnlyTheFollowingLevel() {
        var first = new UpgradeLevel(1, List.of(new UpgradeRequirement(ESSENCE, new EssenceRequirement("WITHER", 150))));
        var second = new UpgradeLevel(2, List.of(new UpgradeRequirement(ESSENCE, new EssenceRequirement("WITHER", 300))));
        var component = new UpgradesComponent(List.of(second, first));

        assertEquals(first, component.nextLevel(0).orElseThrow());
        assertEquals(second, component.nextLevel(1).orElseThrow());
        assertTrue(component.hasRequirements(0, first.requirements()::contains));
        assertFalse(component.hasRequirements(1, first.requirements()::contains));
        assertFalse(component.hasRequirements(2, ignored -> true));
        assertTrue(new UpgradesComponent(List.of(second)).nextLevel(0).isEmpty());
    }

    @Test
    void mixedCostRequiresBothItemAndEssence() {
        var essence = new UpgradeRequirement(ESSENCE, new EssenceRequirement("WITHER", 150));
        var item = new UpgradeRequirement(ITEM, new ItemRequirement(ItemType.DIAMOND, 2));
        var component = new UpgradesComponent(List.of(new UpgradeLevel(1, List.of(essence, item))));

        assertFalse(component.hasRequirements(0, essence::equals));
        assertFalse(component.hasRequirements(0, item::equals));
        assertTrue(component.hasRequirements(0, List.of(essence, item)::contains));
    }

    @Test
    void emptyAndInvalidCostsCannotPassAvailabilityChecks() {
        var empty = new UpgradesComponent(List.of(new UpgradeLevel(1, List.of())));
        assertFalse(empty.hasRequirements(0, ignored -> true));
        for (var invalid : List.of(
                new UpgradeRequirement(ESSENCE, new EssenceRequirement("WITHER", 0)),
                new UpgradeRequirement(ESSENCE, new EssenceRequirement(" ", 1)),
                new UpgradeRequirement(ITEM, new ItemRequirement(ItemType.DIAMOND, -1)),
                new UpgradeRequirement(ITEM, new EssenceRequirement("WITHER", 150)),
                new UpgradeRequirement(ITEM, null))) {
            var component = new UpgradesComponent(List.of(new UpgradeLevel(1, List.of(invalid))));
            assertFalse(component.hasRequirements(0, ignored -> true), invalid.toString());
        }
    }
}
