package net.swofty.type.skyblockgeneric.item.handlers.pet.abilities.mithril_golem;

import net.minestom.server.item.Material;
import net.swofty.commons.skyblock.item.Rarity;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MithrilAffinityAbilityTest {
    @Test
    void scalesMiningSpeedByLevelForMithrilBlocks() {
        assertEquals(10, MithrilAffinityAbility.miningSpeedBonus(Material.GRAY_WOOL, Rarity.COMMON, 10));
        assertEquals(20, MithrilAffinityAbility.miningSpeedBonus(Material.PRISMARINE, Rarity.COMMON, 20));
    }

    @Test
    void excludesOtherDwarvenMetalAndUnknownBlocks() {
        assertEquals(0, MithrilAffinityAbility.miningSpeedBonus(Material.POLISHED_DIORITE, Rarity.COMMON, 10));
        assertEquals(0, MithrilAffinityAbility.miningSpeedBonus(Material.STONE, Rarity.COMMON, 10));
        assertEquals(0, MithrilAffinityAbility.miningSpeedBonus(null, Rarity.COMMON, 10));
    }
}
