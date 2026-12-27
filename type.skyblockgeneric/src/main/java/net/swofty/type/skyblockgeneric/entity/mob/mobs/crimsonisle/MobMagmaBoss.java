package net.swofty.type.skyblockgeneric.entity.mob.mobs.crimsonisle;

import net.minestom.server.entity.EntityType;
import net.minestom.server.entity.ai.GoalSelector;
import net.minestom.server.entity.ai.TargetSelector;
import net.minestom.server.entity.ai.target.LastEntityDamagerTarget;
import net.minestom.server.entity.metadata.cube.SlimeMeta;
import net.minestom.server.item.Material;
import net.minestom.server.utils.time.TimeUnit;
import net.swofty.commons.skyblock.item.ItemType;
import net.swofty.commons.skyblock.statistics.ItemStatistic;
import net.swofty.commons.skyblock.statistics.ItemStatistics;
import net.swofty.type.generic.gui.inventory.item.GUIMaterial;
import net.swofty.type.skyblockgeneric.entity.mob.BestiaryMob;
import net.swofty.type.skyblockgeneric.entity.mob.MobType;
import net.swofty.type.skyblockgeneric.entity.mob.ai.ClosestEntityRegionTarget;
import net.swofty.type.skyblockgeneric.entity.mob.ai.MeleeAttackWithinRegionGoal;
import net.swofty.type.skyblockgeneric.entity.mob.ai.RandomRegionStrollGoal;
import net.swofty.type.skyblockgeneric.entity.mob.impl.RegionPopulator;
import net.swofty.type.skyblockgeneric.loottable.*;
import net.swofty.type.skyblockgeneric.region.RegionType;
import net.swofty.type.skyblockgeneric.skill.SkillCategories;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;
import org.jetbrains.annotations.Nullable;
import java.util.List;

public class MobMagmaBoss extends BestiaryMob implements RegionPopulator {
    public MobMagmaBoss() { super(EntityType.MAGMA_CUBE); }
    @Override public void onInit() { editEntityMeta(SlimeMeta.class, meta -> meta.setSize(6)); }
    @Override public float getNameDisplayHeightOffset() { return 1.8f; }
    @Override public String getDisplayName() { return "Magma Boss"; }
    @Override public Integer getLevel() { return 100; }
    @Override public List<GoalSelector> getGoalSelectors() {
        return List.of(new MeleeAttackWithinRegionGoal(this, 1.5, 20, TimeUnit.SERVER_TICK, RegionType.CRIMSON_ISLE),
                       new RandomRegionStrollGoal(this, 15, RegionType.CRIMSON_ISLE));
    }
    @Override public List<TargetSelector> getTargetSelectors() {
        return List.of(new LastEntityDamagerTarget(this, 16),
                       new ClosestEntityRegionTarget(this, 16, e -> e instanceof SkyBlockPlayer, RegionType.CRIMSON_ISLE));
    }
    @Override public ItemStatistics getBaseStatistics() {
        return ItemStatistics.builder().withBase(ItemStatistic.HEALTH, 500000D).withBase(ItemStatistic.DAMAGE, 2500D).withBase(ItemStatistic.SPEED, 100D).build();
    }
    @Override public @Nullable SkyBlockLootTable getLootTable() {
        return new MobLootTable("MAGMA_BOSS",
                new MobLootTable.Drop(ItemType.MAGMA_CREAM, 5, 100, BestiaryDropRarity.COMMON),
                new MobLootTable.Drop(ItemType.BLAZE_ROD, 3, 100, BestiaryDropRarity.COMMON),
                new MobLootTable.Drop(ItemType.EMBER_ROD, 1, 2, BestiaryDropRarity.RARE),
                new MobLootTable.Drop(ItemType.ARMOR_OF_MAGMA_HELMET, 1, 2, BestiaryDropRarity.RARE),
                new MobLootTable.Drop(ItemType.ARMOR_OF_MAGMA_CHESTPLATE, 1, 2, BestiaryDropRarity.RARE),
                new MobLootTable.Drop(ItemType.ARMOR_OF_MAGMA_LEGGINGS, 1, 2, BestiaryDropRarity.RARE),
                new MobLootTable.Drop(ItemType.ARMOR_OF_MAGMA_BOOTS, 1, 2, BestiaryDropRarity.RARE));
    }
    @Override public void kill() {
        super.kill();
        if (getLastDamageSource() != null && getLastDamageSource().getAttacker() instanceof SkyBlockPlayer p) {
            p.addBits(1000);
            p.sendMessage("<6><l>MAGMA BOSS DEFEATED! <e>You slew the <c>Magma Boss <e>(<b>+1,000 Bits<e>)!");
        }
    }
    @Override public SkillCategories getSkillCategory() { return SkillCategories.COMBAT; }
    @Override public long damageCooldown() { return 500; }
    @Override public OtherLoot getOtherLoot() { return new OtherLoot(2500, 2000, 200); }
    @Override public List<MobType> getMobTypes() { return List.of(MobType.CUBIC, MobType.INFERNAL); }
    @Override public int getMaxBestiaryTier() { return 10; }
    @Override public int getBestiaryBracket() { return 1; }
    @Override public String getMobID() { return "MAGMA_BOSS"; }
    @Override public GUIMaterial getGuiMaterial() { return new GUIMaterial(Material.MAGMA_CREAM); }
    @Override public List<Populator> getPopulators() { return List.of(new Populator(RegionType.CRIMSON_ISLE, 1)); }
}