package net.swofty.type.skyblockgeneric.item.handlers.pet.abilities.endermite;

import net.swofty.commons.skyblock.item.Rarity;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MoreStonksAbilityTest {
    @Test
    void scalesEndStoneDropChanceByPetLevel() {
        assertEquals(5, MoreStonksAbility.extraDropChance(Rarity.COMMON, 10));
        assertEquals(10, MoreStonksAbility.extraDropChance(Rarity.EPIC, 10));
    }

    @Test
    void rollsPercentageChanceAtItsBoundary() {
        assertTrue(MoreStonksAbility.rollExtraDrop(5, 4.999));
        assertFalse(MoreStonksAbility.rollExtraDrop(5, 5));
        assertFalse(MoreStonksAbility.rollExtraDrop(0, 0));
    }

}
