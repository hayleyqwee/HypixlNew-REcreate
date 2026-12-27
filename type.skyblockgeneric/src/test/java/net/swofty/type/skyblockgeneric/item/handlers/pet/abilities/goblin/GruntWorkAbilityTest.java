package net.swofty.type.skyblockgeneric.item.handlers.pet.abilities.goblin;

import net.minestom.server.item.Material;
import net.swofty.commons.skyblock.item.Rarity;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GruntWorkAbilityTest {
    @Test
    void scalesMiningSpeedWithPetLevelOnOre() {
        assertEquals(25, GruntWorkAbility.miningSpeedBonus(Material.DIAMOND_ORE, Rarity.LEGENDARY, 10));
    }

    @Test
    void doesNotGrantBonusForNonOreOrNullMaterial() {
        assertEquals(0, GruntWorkAbility.miningSpeedBonus(Material.STONE, Rarity.LEGENDARY, 10));
        assertEquals(0, GruntWorkAbility.miningSpeedBonus(null, Rarity.LEGENDARY, 10));
    }
}
