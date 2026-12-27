package net.swofty.type.skyblockgeneric.entity.mob.mobs.spidersden;

import net.minestom.server.entity.EntityType;
import net.minestom.server.entity.ai.GoalSelector;
import net.minestom.server.entity.ai.TargetSelector;
import net.minestom.server.entity.ai.target.LastEntityDamagerTarget;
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

public class MobBroodmother extends BestiaryMob implements RegionPopulator {
    public MobBroodmother() { super(EntityType.SPIDER); }
    @Override public String getDisplayName() { return "Broodmother"; }
    @Override public Integer getLevel() { return 12; }
    @Override public List<GoalSelector> getGoalSelectors() {
        return List.of(new MeleeAttackWithinRegionGoal(this, 1.8, 20, TimeUnit.SERVER_TICK, RegionType.SPIDERS_DEN),
                       new RandomRegionStrollGoal(this, 15, RegionType.SPIDERS_DEN));
    }
    @Override public List<TargetSelector> getTargetSelectors() {
        return List.of(new LastEntityDamagerTarget(this, 16),
                       new ClosestEntityRegionTarget(this, 12, e -> e instanceof SkyBlockPlayer, RegionType.SPIDERS_DEN));
    }
    @Override public ItemStatistics getBaseStatistics() {
        return ItemStatistics.builder().withBase(ItemStatistic.HEALTH, 6000D).withBase(ItemStatistic.DAMAGE, 150D).withBase(ItemStatistic.SPEED, 115D).build();
    }
    @Override public @Nullable SkyBlockLootTable getLootTable() {
        return new MobLootTable("BROODMOTHER",
                new MobLootTable.Drop(ItemType.STRING, 3, 100, BestiaryDropRarity.COMMON),
                new MobLootTable.Drop(ItemType.SPIDER_EYE, 2, 100, BestiaryDropRarity.COMMON),
                new MobLootTable.Drop(ItemType.ARACHNE_FRAGMENT, 2, 5, BestiaryDropRarity.RARE),
                new MobLootTable.Drop(ItemType.SPIDER_BOOTS, 1, 2, BestiaryDropRarity.RARE),
                new MobLootTable.Drop(ItemType.ARACHNE_HELMET, 1, 1, BestiaryDropRarity.RARE),
                new MobLootTable.Drop(ItemType.ARACHNE_CHESTPLATE, 1, 1, BestiaryDropRarity.RARE));
    }
    @Override public void kill() {
        super.kill();
        if (getLastDamageSource() != null && getLastDamageSource().getAttacker() instanceof SkyBlockPlayer p) {
            p.addBits(500);
            p.sendMessage("<5><l>BOSS DEFEATED! <e>You slew the <c>Broodmother <e>(<b>+500 Bits<e>)!");
        }
    }
    @Override public SkillCategories getSkillCategory() { return SkillCategories.COMBAT; }
    @Override public long damageCooldown() { return 500; }
    @Override public OtherLoot getOtherLoot() { return new OtherLoot(250, 500, 50); }
    @Override public List<MobType> getMobTypes() { return List.of(MobType.ARTHROPOD); }
    @Override public int getMaxBestiaryTier() { return 5; }
    @Override public int getBestiaryBracket() { return 1; }
    @Override public String getMobID() { return "BROODMOTHER"; }
    @Override public GUIMaterial getGuiMaterial() { return new GUIMaterial(Material.SPIDER_EYE); }
    @Override public List<Populator> getPopulators() { return List.of(new Populator(RegionType.SPIDERS_DEN, 1)); }
}