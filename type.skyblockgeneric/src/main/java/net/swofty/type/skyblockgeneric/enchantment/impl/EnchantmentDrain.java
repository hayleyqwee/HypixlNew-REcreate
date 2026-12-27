package net.swofty.type.skyblockgeneric.enchantment.impl;

import net.minestom.server.entity.LivingEntity;
import net.minestom.server.tag.Tag;
import net.swofty.type.skyblockgeneric.enchantment.EnchantmentSource;
import net.swofty.type.skyblockgeneric.enchantment.EnchantmentType;
import net.swofty.type.skyblockgeneric.enchantment.abstr.ConflictingEnch;
import net.swofty.type.skyblockgeneric.enchantment.abstr.DamageEventEnchant;
import net.swofty.type.skyblockgeneric.enchantment.abstr.Ench;
import net.swofty.type.skyblockgeneric.enchantment.abstr.EnchFromTable;
import net.swofty.type.skyblockgeneric.entity.mob.SkyBlockMob;
import net.swofty.type.skyblockgeneric.skill.SkillCategories;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;
import net.swofty.type.skyblockgeneric.utility.groups.EnchantItemGroups;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

public class EnchantmentDrain implements Ench, EnchFromTable, DamageEventEnchant, ConflictingEnch {

    public static final int REQUIRED_ENCHANTING_LEVEL = 15;
    private static final long COOLDOWN_NANOS = TimeUnit.SECONDS.toNanos(1);
    private static final Tag<Long> LAST_PROC = Tag.Transient("skyblock:drain_last_proc");
    private static final Map<Integer, Integer> APPLY_LEVELS = Map.of(1, 20, 2, 25, 3, 30, 4, 50, 5, 200);
    private static final Map<Integer, Integer> TABLE_LEVELS = Map.of(1, 20, 2, 25, 3, 30);

    public static boolean meetsRequirement(SkyBlockPlayer player) {
        return player.getSkills().getCurrentLevel(SkillCategories.ENCHANTING) >= REQUIRED_ENCHANTING_LEVEL;
    }

    @Override
    public String getDescription(int level) {
        return "Restores <a>" + (level * 0.5f) + " Vitality<7> when you hit a mob. <8>(1s cooldown)";
    }

    @Override
    public ApplyLevels getLevelsToApply(@NotNull SkyBlockPlayer player) {
        return new ApplyLevels(APPLY_LEVELS);
    }

    @Override
    public List<EnchantItemGroups> getGroups() {
        return List.of(EnchantItemGroups.SWORD, EnchantItemGroups.GAUNTLET, EnchantItemGroups.LONG_SWORD);
    }

    @Override
    public TableLevels getLevelsFromTableToApply(@NotNull SkyBlockPlayer player) {
        return new TableLevels(TABLE_LEVELS);
    }

    @Override
    public List<EnchantmentSource> getSources(SkyBlockPlayer player) {
        List<EnchantmentSource> sources = Ench.super.getSources(player);
        sources.add(new EnchantmentSource(EnchantmentSource.SourceType.EXPERIMENTS, 4, 5));
        return sources;
    }

    @Override
    public int getRequiredBookshelfPower() {
        return 0;
    }

    @Override
    public void onDamageDealt(SkyBlockPlayer player, LivingEntity target, double damageDealt, int level) {
        if (!(target instanceof SkyBlockMob) || !APPLY_LEVELS.containsKey(level)) return;
        long now = System.nanoTime();
        Long lastProc = player.getTag(LAST_PROC);
        if ((lastProc != null && now - lastProc < COOLDOWN_NANOS) || !meetsRequirement(player)) return;

        player.setTag(LAST_PROC, now);
        player.restoreVitality(level * 0.5f);
    }

    @Override
    public List<EnchantmentType> getConflictingEnchantments() {
        return List.of(EnchantmentType.MANA_STEAL);
    }
}


