package net.swofty.type.skyblockgeneric.item.handlers.pet.abilities.endermite;

import net.swofty.commons.skyblock.item.Rarity;
import net.swofty.commons.skyblock.statistics.ItemStatistic;
import net.minestom.server.coordinate.Pos;
import net.swofty.type.skyblockgeneric.entity.mob.mobs.theend.MobNestEndermite;
import net.swofty.type.skyblockgeneric.item.handlers.pet.PetHandler;
import net.swofty.type.skyblockgeneric.item.handlers.pet.abstr.PetAbility;
import net.swofty.type.skyblockgeneric.item.handlers.pet.abstr.PetAbilityRegistration;
import net.swofty.type.skyblockgeneric.item.handlers.pet.abstr.PetEvent;
import net.swofty.type.skyblockgeneric.item.handlers.pet.abstr.PetEventHandler;
import net.swofty.type.skyblockgeneric.utility.RarityValue;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

import static net.swofty.commons.StringUtility.decimalify;

@PetAbilityRegistration(pet = PetHandler.ENDERMITE, minimumRarity = Rarity.LEGENDARY,
        implemented = true)
public final class MiteBaitAbility implements PetAbility {
    private static final RarityValue<Double> CHANCE_PER_LEVEL =
            new RarityValue<>(0.0, 0.0, 0.0, 0.0, 0.03, 0.03, 0.0);

    @Override
    public String getName() {
        return "Mite Bait";
    }

    @Override
    public List<String> getDescription(Rarity rarity, int level) {
        double value = CHANCE_PER_LEVEL.getForRarity(rarity) * level;

        return List.of(
                "<7>Gain a <a>" + decimalify(value, 2) + "% <7>chance to dig up",
                "<7>a bonus <c>Nest Endermite <7>per",
                "<d>+1 <stat:pet_luck> <8>(Stacks above",
                "<8>100%)."
        );
    }

    @PetEventHandler
    public void onBlockMined(PetEvent.BlockMined event) {
        Rarity rarity = event.pet().getAttributeHandler().getRarity();
        int level = event.pet().getAttributeHandler().getPetData().getAsLevel(rarity);
        double petLuck = Math.max(0, event.player().getStatistics().allStatistics()
                .getOverall(ItemStatistic.PET_LUCK));
        double chance = procChance(rarity, level, petLuck);
        int spawnCount = rollSpawnCount(chance, ThreadLocalRandom.current().nextDouble(100));
        if (spawnCount == 0 || event.player().getInstance() == null || event.point() == null) return;

        Pos spawnPosition = new Pos(event.point().x() + 0.5, event.point().y() + 1, event.point().z() + 0.5);
        for (int i = 0; i < spawnCount; i++) {
            new MobNestEndermite().setInstance(event.player().getInstance(), spawnPosition);
        }
    }

    static double procChance(Rarity rarity, int level, double petLuck) {
        return Math.max(0, CHANCE_PER_LEVEL.getForRarity(rarity) * level * petLuck);
    }

    static int rollSpawnCount(double chance, double roll) {
        if (chance <= 0) return 0;
        return (int) (chance / 100) + (roll < chance % 100 ? 1 : 0);
    }
}
