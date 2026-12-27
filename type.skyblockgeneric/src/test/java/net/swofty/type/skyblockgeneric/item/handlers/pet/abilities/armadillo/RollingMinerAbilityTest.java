package net.swofty.type.skyblockgeneric.item.handlers.pet.abilities.armadillo;

import net.minestom.server.particle.Particle;
import net.minestom.server.item.Material;
import net.swofty.commons.skyblock.item.ItemType;
import net.swofty.commons.skyblock.item.Rarity;
import net.swofty.commons.skyblock.item.attribute.ItemAttribute;
import net.swofty.commons.skyblock.statistics.ItemStatistics;
import net.swofty.type.skyblockgeneric.item.ConfigurableSkyBlockItem;
import net.swofty.type.skyblockgeneric.item.SkyBlockItem;
import net.swofty.type.skyblockgeneric.item.components.PetComponent;
import net.swofty.type.skyblockgeneric.item.handlers.pet.abstr.PetEvent;
import net.swofty.type.skyblockgeneric.utility.RarityValue;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RollingMinerAbilityTest {
    @BeforeAll
    static void registerPetItem() {
        if (ItemAttribute.getPossibleAttributes().isEmpty()) ItemAttribute.registerItemAttributes();
        var config = new ConfigurableSkyBlockItem(ItemType.ARMADILLO_PET.name(), ItemType.ARMADILLO_PET.material,
                List.of(), Map.of());
        config.addComponent(new PetComponent("Armadillo", RarityValue.zeroInteger(), null,
                ItemStatistics.empty(), new RarityValue<>(ItemStatistics.empty(), ItemStatistics.empty(),
                ItemStatistics.empty(), ItemStatistics.empty(), ItemStatistics.empty(), ItemStatistics.empty(),
                ItemStatistics.empty()), Particle.CRIT, "MINING", "", "ARMADILLO", false), true);
        config.register();
    }

    @Test
    void doublesGemstoneDropOnFirstReadyProc() {
        SkyBlockItem pet = new SkyBlockItem(ItemType.ARMADILLO_PET);
        pet.getAttributeHandler().setRarity(Rarity.EPIC);
        pet.getAttributeHandler().getPetData().setLevel(50, Rarity.EPIC);
        List<SkyBlockItem> drops = new ArrayList<>(List.of(new SkyBlockItem(ItemType.ROUGH_RUBY_GEM)));
        PetEvent.BlockMined event = new PetEvent.BlockMined(null, pet, Material.STONE, null, null, drops);

        new RollingMinerAbility().onBlockMined(event);

        assertEquals(2, event.drops().size());
        assertEquals(ItemType.ROUGH_RUBY_GEM, event.drops().get(1).getItemType());
    }

    @Test
    void ignoresNonGemstoneDrops() {
        List<SkyBlockItem> drops = new ArrayList<>(List.of(new SkyBlockItem(ItemType.STONE)));
        PetEvent.BlockMined event = new PetEvent.BlockMined(null, new SkyBlockItem(ItemType.ARMADILLO_PET),
                Material.STONE, null, null, drops);

        new RollingMinerAbility().onBlockMined(event);

        assertEquals(1, event.drops().size());
    }
}
