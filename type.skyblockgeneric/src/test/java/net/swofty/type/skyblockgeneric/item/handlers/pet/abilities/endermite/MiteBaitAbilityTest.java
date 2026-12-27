package net.swofty.type.skyblockgeneric.item.handlers.pet.abilities.endermite;

import net.swofty.commons.skyblock.item.Rarity;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MiteBaitAbilityTest {
    @Test
    void scalesChanceByPetLevelAndLuckWithoutClampingAboveOneHundredPercent() {
        assertEquals(0.03, MiteBaitAbility.procChance(Rarity.LEGENDARY, 1, 1), 0.000001);
        assertEquals(30, MiteBaitAbility.procChance(Rarity.LEGENDARY, 10, 100), 0.000001);
        assertEquals(300, MiteBaitAbility.procChance(Rarity.LEGENDARY, 100, 100), 0.000001);
    }

    @Test
    void negativePetLuckCannotCreateNegativeProcChance() {
        assertEquals(0, MiteBaitAbility.procChance(Rarity.LEGENDARY, 100, -1));
    }

    @Test
    void rollsGuaranteedSpawnsAndFractionalChanceAboveOneHundredPercent() {
        assertEquals(3, MiteBaitAbility.rollSpawnCount(300, 99.99));
        assertEquals(3, MiteBaitAbility.rollSpawnCount(250, 49.99));
        assertEquals(2, MiteBaitAbility.rollSpawnCount(250, 50));
        assertEquals(0, MiteBaitAbility.rollSpawnCount(0, 0));
    }
}
