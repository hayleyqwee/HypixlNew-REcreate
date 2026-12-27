package net.swofty.type.skyblockgeneric.enchantment.impl;

import net.swofty.type.skyblockgeneric.enchantment.EnchantmentSource;
import net.swofty.type.skyblockgeneric.enchantment.abstr.Ench;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;
import net.swofty.type.skyblockgeneric.utility.groups.EnchantItemGroups;

import java.util.List;
import java.util.Map;

public class EnchantmentUltimateWise implements Ench {
    public static final int MAX_LEVEL = 5;
    public static final int REQUIRED_ENCHANTING_LEVEL = 20;

    private static final ApplyLevels APPLY_LEVELS = new ApplyLevels(Map.of(1, 50, 2, 100, 3, 150, 4, 200, 5, 250));
    private static final List<EnchantItemGroups> GROUPS = List.of(
            EnchantItemGroups.SWORD, EnchantItemGroups.LONG_SWORD, EnchantItemGroups.FISHING_WEAPON,
            EnchantItemGroups.BOW, EnchantItemGroups.FISHING_ROD, EnchantItemGroups.GAUNTLET,
            EnchantItemGroups.PICKAXE, EnchantItemGroups.DRILL, EnchantItemGroups.TOOLS,
            EnchantItemGroups.HOE, EnchantItemGroups.AXE);

    public static int discountPercent(int level) {
        return 10 * Math.clamp(level, 0, MAX_LEVEL);
    }

    @Override
    public String getDescription(int level) {
        return "Reduces the ability mana cost of this item by <a>" + discountPercent(level) + "%<7>.";
    }

    @Override
    public ApplyLevels getLevelsToApply(SkyBlockPlayer player) {
        return APPLY_LEVELS;
    }

    @Override
    public List<EnchantItemGroups> getGroups() {
        return GROUPS;
    }

    @Override
    public List<EnchantmentSource> getSources(SkyBlockPlayer player) {
        return List.of(new EnchantmentSource(EnchantmentSource.SourceType.CATACOMBS, 1, 2),
                new EnchantmentSource(EnchantmentSource.SourceType.BAZAAR, 1, MAX_LEVEL));
    }
}
