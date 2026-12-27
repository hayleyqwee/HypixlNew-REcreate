package net.swofty.type.skyblockgeneric.item.handlers.pet.abilities.jade_dragon;

import net.swofty.commons.skyblock.item.Rarity;
import net.swofty.commons.skyblock.statistics.ItemStatistic;
import net.swofty.commons.skyblock.statistics.ItemStatistics;
import net.swofty.type.skyblockgeneric.data.datapoints.DatapointHunting.HuntingData;
import net.swofty.type.skyblockgeneric.hunting.AttributeRegistry;
import net.swofty.type.skyblockgeneric.item.handlers.pet.PetHandler;
import net.swofty.type.skyblockgeneric.item.handlers.pet.abstr.PetAbility;
import net.swofty.type.skyblockgeneric.item.handlers.pet.abstr.PetAbilityRegistration;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;

import java.util.List;

@PetAbilityRegistration(pet = PetHandler.JADE_DRAGON, minimumRarity = Rarity.LEGENDARY, order = 3)
public final class ApexPredatorAbility implements PetAbility {

    @Override
    public String getName() {
        return "Apex Predator";
    }

    @Override
    public List<String> getDescription(Rarity rarity, int level) {
        return List.of(
                "<7>Increases your total <2>Sweep <7>by",
                "<2>0.1% <7>for every Maxed out Attribute",
                "<7>you unlocked."
        );
    }

    @Override
    public ItemStatistics getStatistics(SkyBlockPlayer player, Rarity rarity, int level) {
        return statisticsForMaxedAttributes(maxedAttributeCount(player.getHuntingData()));
    }

    static int maxedAttributeCount(HuntingData huntingData) {
        return (int) AttributeRegistry.values().stream()
                .filter(attribute -> huntingData.level(attribute.id()) == 10)
                .count();
    }

    static ItemStatistics statisticsForMaxedAttributes(int count) {
        return ItemStatistics.builder()
                .withAdditivePercentage(ItemStatistic.SWEEP, 0.1 * count)
                .build();
    }
}
