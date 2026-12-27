package net.swofty.type.skyblockgeneric.item.handlers.pet.abilities.endermite;

import net.swofty.commons.skyblock.item.ItemType;
import net.swofty.commons.skyblock.item.Rarity;
import net.swofty.commons.skyblock.item.attribute.ItemAttribute;
import net.swofty.commons.skyblock.statistics.ItemStatistics;
import net.minestom.server.particle.Particle;
import net.swofty.type.skyblockgeneric.item.ConfigurableSkyBlockItem;
import net.swofty.type.skyblockgeneric.item.SkyBlockItem;
import net.swofty.type.skyblockgeneric.item.components.PetComponent;
import net.swofty.type.skyblockgeneric.item.handlers.pet.abstr.PetEvent;
import net.swofty.type.skyblockgeneric.utility.RarityValue;
import net.swofty.type.skyblockgeneric.item.handlers.pet.KatUpgrade;
import net.swofty.type.skyblockgeneric.item.handlers.ability.RegisteredAbility;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DailyCommuterAbilityTest {
    @BeforeAll
    static void registerItemAttributes() {
        if (ItemAttribute.getPossibleAttributes().isEmpty()) ItemAttribute.registerItemAttributes();
        var config = new ConfigurableSkyBlockItem(ItemType.ENDERMITE_PET.name(), ItemType.ENDERMITE_PET.material,
                java.util.List.of(), java.util.Map.of());
        config.addComponent(new PetComponent("Endermite", RarityValue.zeroInteger(), null,
                ItemStatistics.empty(), new RarityValue<>(ItemStatistics.empty(), ItemStatistics.empty(), ItemStatistics.empty(), ItemStatistics.empty(), ItemStatistics.empty(), ItemStatistics.empty(), ItemStatistics.empty()), Particle.CRIT,
                "COMBAT", "", "ENDERMITE", false), true);
        config.register();
    }

    @Test
    void reducesManaCostByRarityRateTimesPetLevel() {
        SkyBlockItem pet = new SkyBlockItem(ItemType.ENDERMITE_PET);
        pet.getAttributeHandler().setRarity(Rarity.EPIC);
        pet.getAttributeHandler().getPetData().setLevel(50, Rarity.EPIC);
        PetEvent.ManaCost event = new PetEvent.ManaCost(null, pet, ability("ETHER_TRANSMISSION"), 100);

        new DailyCommuterAbility().onManaCost(event);

        assertEquals(80, event.cost());
    }

    @Test
    void doesNotDiscountNonTransmissionAbilities() {
        SkyBlockItem pet = new SkyBlockItem(ItemType.ENDERMITE_PET);
        pet.getAttributeHandler().setRarity(Rarity.EPIC);
        pet.getAttributeHandler().getPetData().setLevel(50, Rarity.EPIC);
        PetEvent.ManaCost event = new PetEvent.ManaCost(null, pet, ability("WITHER_IMPACT"), 100);

        new DailyCommuterAbility().onManaCost(event);

        assertEquals(100, event.cost());
    }

    private static RegisteredAbility ability(String id) {
        return new RegisteredAbility(id, id, (_, _) -> "", RegisteredAbility.AbilityActivation.RIGHT_CLICK,
                0, new RegisteredAbility.NoAbilityCost(), (_, _, _, _) -> true);
    }
}
