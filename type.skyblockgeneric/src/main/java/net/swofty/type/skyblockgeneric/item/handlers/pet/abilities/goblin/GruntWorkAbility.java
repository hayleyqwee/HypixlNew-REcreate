package net.swofty.type.skyblockgeneric.item.handlers.pet.abilities.goblin;

import net.swofty.commons.skyblock.item.Rarity;
import net.swofty.commons.skyblock.statistics.ItemStatistic;
import net.swofty.commons.skyblock.statistics.ItemStatistics;
import net.swofty.type.skyblockgeneric.item.handlers.pet.PetHandler;
import net.swofty.type.skyblockgeneric.item.handlers.pet.abstr.PetAbility;
import net.swofty.type.skyblockgeneric.item.handlers.pet.abstr.PetAbilityRegistration;
import net.swofty.type.skyblockgeneric.item.handlers.pet.abstr.PetEvent;
import net.swofty.type.skyblockgeneric.item.handlers.pet.abstr.PetEventHandler;
import net.swofty.type.skyblockgeneric.region.mining.MineableBlock;
import net.swofty.type.skyblockgeneric.user.statistics.TemporaryConditionalStatistic;
import net.swofty.type.skyblockgeneric.utility.RarityValue;

import java.util.List;

import static net.swofty.commons.StringUtility.commaify;

@PetAbilityRegistration(pet = PetHandler.GOBLIN, minimumRarity = Rarity.LEGENDARY, order = 0,
        implemented = true)
public final class GruntWorkAbility implements PetAbility {
    private long effectGeneration;
    private static final long EFFECT_WINDOW_MILLIS = 1_000;
    private static final RarityValue<Double> MINING_SPEED_PER_LEVEL =
            new RarityValue<>(0.0, 0.0, 0.0, 0.0, 2.5, 0.0, 0.0);

    @Override
    public String getName() {
        return "Grunt Work";
    }

    @Override
    public List<String> getDescription(Rarity rarity, int level) {
        String value = commaify(MINING_SPEED_PER_LEVEL.getForRarity(rarity) * level);

        return List.of(
                "<7>Gain <6>+" + value + " <stat:mining_speed> <7>when mining",
                "<6>Ores<7>."
        );
    }

    @PetEventHandler
    public void onBlockMined(PetEvent.BlockMining event) {
        double bonus = miningSpeedBonus(event.material(), event.pet().getAttributeHandler().getRarity(),
                event.pet().getAttributeHandler().getPetData().getAsLevel(event.pet().getAttributeHandler().getRarity()));
        if (bonus == 0) return;
        var sourcePet = event.pet();
        ItemStatistics snapshot = ItemStatistics.builder()
                .withBase(ItemStatistic.MINING_SPEED, bonus)
                .build();
        long generation = ++effectGeneration;
        long expiresAt = System.currentTimeMillis() + EFFECT_WINDOW_MILLIS;
        event.player().getStatistics().boostStatistic(TemporaryConditionalStatistic.builder()
                .withStatistics(player -> snapshot)
                .withExpiry(player -> player.getPetData().isActive(sourcePet)
                        && effectGeneration == generation && System.currentTimeMillis() < expiresAt)
                .build());
    }

    static double miningSpeedBonus(net.minestom.server.item.Material material, Rarity rarity, int level) {
        if (material == null) return 0;
        MineableBlock block = java.util.Arrays.stream(MineableBlock.values())
                .filter(candidate -> candidate.getMaterial() == material)
                .findFirst().orElse(null);
        if (block == null || block.getBlockType().specificBlockFortune() != ItemStatistic.ORE_FORTUNE) return 0;
        return MINING_SPEED_PER_LEVEL.getForRarity(rarity) * level;
    }
}
