package net.swofty.type.skyblockgeneric.item.handlers.pet.abilities.jade_dragon;

import net.swofty.commons.skyblock.statistics.ItemStatistic;
import net.swofty.type.skyblockgeneric.data.datapoints.DatapointHunting.HuntingData;
import net.swofty.type.skyblockgeneric.hunting.AttributeDefinition;
import net.swofty.type.skyblockgeneric.hunting.AttributeRegistry;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ApexPredatorAbilityTest {
    @Test
    void addsSweepPercentageForEveryMaxedAttribute() {
        assertEquals(1.002, ApexPredatorAbility.statisticsForMaxedAttributes(2)
                .getAdditive(ItemStatistic.SWEEP), 0.000001);
    }

    @Test
    void onlyCountsAttributesThatReachedLevelTen() {
        HuntingData huntingData = new HuntingData();
        AttributeDefinition first = AttributeRegistry.values().iterator().next();
        AttributeDefinition second = AttributeRegistry.values().stream().skip(1).findFirst().orElseThrow();
        maxOut(huntingData, first);
        huntingData.addShards(second.id(), second.rarity().cumulativeForLevel(9));
        huntingData.syphon(second.id(), second.rarity().cumulativeForLevel(9));

        assertEquals(1, ApexPredatorAbility.maxedAttributeCount(huntingData));
    }

    private static void maxOut(HuntingData huntingData, AttributeDefinition definition) {
        int required = definition.rarity().cumulativeForLevel(10);
        huntingData.addShards(definition.id(), required);
        huntingData.syphon(definition.id(), required);
    }
}
