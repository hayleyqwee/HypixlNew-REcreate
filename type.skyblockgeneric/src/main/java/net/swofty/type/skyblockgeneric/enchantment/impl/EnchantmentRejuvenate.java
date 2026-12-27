package net.swofty.type.skyblockgeneric.enchantment.impl;

import net.swofty.commons.skyblock.statistics.ItemStatistic;
import net.swofty.commons.skyblock.statistics.ItemStatistics;
import net.swofty.type.skyblockgeneric.enchantment.EnchantmentSource;
import net.swofty.type.skyblockgeneric.enchantment.EnchantmentType;
import net.swofty.type.skyblockgeneric.enchantment.abstr.ConflictingEnch;
import net.swofty.type.skyblockgeneric.enchantment.abstr.Ench;
import net.swofty.type.skyblockgeneric.skill.SkillCategories;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;
import net.swofty.type.skyblockgeneric.utility.groups.EnchantItemGroups;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Map;

public final class EnchantmentRejuvenate implements Ench, ConflictingEnch {
    public static final int REQUIRED_ENCHANTING_LEVEL = 10;
    private static final ApplyLevels APPLY_LEVELS = new ApplyLevels(Map.of(1, 10, 2, 20, 3, 30, 4, 40, 5, 50));

    public static boolean meetsRequirement(SkyBlockPlayer player) {
        return player.getSkills().getCurrentLevel(SkillCategories.ENCHANTING) >= REQUIRED_ENCHANTING_LEVEL;
    }

    @Override
    public String getDescription(int level) {
        return "Grants <a>+" + level + " " + ItemStatistic.HEALTH_REGENERATION.getDisplayName() + "<7>.";
    }

    @Override
    public ApplyLevels getLevelsToApply(@NotNull SkyBlockPlayer player) {
        return APPLY_LEVELS;
    }

    @Override
    public List<EnchantItemGroups> getGroups() {
        return List.of(EnchantItemGroups.ARMOR);
    }

    @Override
    public ItemStatistics getStatistics(int level) {
        if (!APPLY_LEVELS.levelsFromTableToApply().containsKey(level)) return ItemStatistics.empty();
        return ItemStatistics.builder().withBase(ItemStatistic.HEALTH_REGENERATION, (double) level).build();
    }

    @Override
    public List<EnchantmentSource> getSources(SkyBlockPlayer player) {
        return List.of(new EnchantmentSource(EnchantmentSource.SourceType.CATACOMBS, 1, 3),
                new EnchantmentSource(EnchantmentSource.SourceType.BAZAAR, 1, 5));
    }

    @Override
    public List<EnchantmentType> getConflictingEnchantments() {
        return List.of(EnchantmentType.RESPITE);
    }
}
