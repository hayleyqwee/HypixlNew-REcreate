package net.swofty.type.skyblockgeneric.item.handlers.pet.abilities.mithril_golem;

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
import java.util.Arrays;

import static net.swofty.commons.StringUtility.commaify;

@PetAbilityRegistration(pet = PetHandler.MITHRIL_GOLEM, minimumRarity = Rarity.COMMON,
        implemented = true)
public final class MithrilAffinityAbility implements PetAbility {
    private static final long EFFECT_WINDOW_MILLIS = 1_000;
    private long effectGeneration;
    private static final RarityValue<Double> MINING_SPEED_PER_LEVEL =
            new RarityValue<>(1.0, 1.5, 1.5, 2.0, 2.0, 2.0, 0.0);

    @Override
    public String getName() {
        return "Mithril Affinity";
    }

    @Override
    public List<String> getDescription(Rarity rarity, int level) {
        String value = commaify(MINING_SPEED_PER_LEVEL.getForRarity(rarity) * level);

        return List.of(
                "<7>Grants <6>+" + value + " <stat:mining_speed> <7>when",
                "<7>mining <2>Mithril<7>."
        );
    }

    @PetEventHandler
    public void onBlockMining(PetEvent.BlockMining event) {
        Rarity rarity = event.pet().getAttributeHandler().getRarity();
        int level = event.pet().getAttributeHandler().getPetData().getAsLevel(rarity);
        double bonus = miningSpeedBonus(event.material(), rarity, level);
        if (bonus == 0) return;

        ItemStatistics snapshot = ItemStatistics.builder()
                .withBase(ItemStatistic.MINING_SPEED, bonus)
                .build();
        long generation = ++effectGeneration;
        long expiresAt = System.currentTimeMillis() + EFFECT_WINDOW_MILLIS;
        event.player().getStatistics().boostStatistic(TemporaryConditionalStatistic.builder()
                .withStatistics(player -> snapshot)
                .withExpiry(player -> player.getPetData().isActive(event.pet())
                        && effectGeneration == generation && System.currentTimeMillis() < expiresAt)
                .build());
    }

    static double miningSpeedBonus(net.minestom.server.item.Material material, Rarity rarity, int level) {
        if (material == null) return 0;
        boolean mithril = Arrays.stream(MineableBlock.values())
                .anyMatch(block -> block.name().startsWith("MITHRIL_") && block.getMaterial() == material);
        return mithril ? MINING_SPEED_PER_LEVEL.getForRarity(rarity) * level : 0;
    }
}
