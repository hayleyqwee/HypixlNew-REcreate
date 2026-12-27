package net.swofty.type.skyblockgeneric.entity.mob.mobs.theend;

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

public class MobEndstoneProtector extends BestiaryMob implements RegionPopulator {
    public MobEndstoneProtector() { super(EntityType.IRON_GOLEM); }
    @Override public float getNameDisplayHeightOffset() { return 1.2f; }
    @Override public String getDisplayName() { return "Endstone Protector"; }
    @Override public Integer getLevel() { return 100; }
    @Override public List<GoalSelector> getGoalSelectors() {
        return List.of(new MeleeAttackWithinRegionGoal(this, 1.4, 20, TimeUnit.SERVER_TICK, RegionType.DRAGONS_NEST),
                       new RandomRegionStrollGoal(this, 15, RegionType.DRAGONS_NEST));
    }
    @Override public List<TargetSelector> getTargetSelectors() {
        return List.of(new LastEntityDamagerTarget(this, 16),
                       new ClosestEntityRegionTarget(this, 10, e -> e instanceof SkyBlockPlayer, RegionType.DRAGONS_NEST));
    }
    @Override public ItemStatistics getBaseStatistics() {
        return ItemStatistics.builder().withBase(ItemStatistic.HEALTH, 5000000D).withBase(ItemStatistic.DAMAGE, 2000D).withBase(ItemStatistic.SPEED, 100D).build();
    }
    @Override public @Nullable SkyBlockLootTable getLootTable() {
        return new MobLootTable("ENDSTONE_PROTECTOR",
                new MobLootTable.Drop(ItemType.ENCHANTED_END_STONE, 16, 100, BestiaryDropRarity.COMMON),
                new MobLootTable.Drop(ItemType.ENDSTONE_ROSE, 1, 5, BestiaryDropRarity.RARE),
                new MobLootTable.Drop(ItemType.SUMMONING_EYE, 1, 2.5, BestiaryDropRarity.RARE),
                new MobLootTable.Drop(ItemType.SHARD_END_STONE_PROTECTOR, 1, 5, BestiaryDropRarity.RARE));
    }
    @Override public void kill() {
        super.kill();
        if (getLastDamageSource() != null && getLastDamageSource().getAttacker() instanceof SkyBlockPlayer p) {
            p.addBits(2000);
            p.sendMessage("<d><l>ENDSTONE PROTECTOR DEFEATED! <e>Rewarded <b>+2,000 Bits<e>!");
        }
    }
    @Override public SkillCategories getSkillCategory() { return SkillCategories.COMBAT; }
    @Override public long damageCooldown() { return 500; }
    @Override public OtherLoot getOtherLoot() { return new OtherLoot(3000, 5000, 300); }
    @Override public List<MobType> getMobTypes() { return List.of(MobType.ENDER); }
    @Override public int getMaxBestiaryTier() { return 10; }
    @Override public int getBestiaryBracket() { return 1; }
    @Override public String getMobID() { return "ENDSTONE_PROTECTOR"; }
    @Override public GUIMaterial getGuiMaterial() { return new GUIMaterial(Material.IRON_BLOCK); }
    @Override public List<Populator> getPopulators() { return List.of(new Populator(RegionType.DRAGONS_NEST, 1)); }
}