package net.swofty.type.skyblockgeneric.minion.actions;

import lombok.Getter;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.EntityType;
import net.minestom.server.entity.ai.GoalSelector;
import net.minestom.server.entity.ai.TargetSelector;
import net.minestom.server.entity.ai.target.ClosestEntityTarget;
import net.minestom.server.entity.ai.target.LastEntityDamagerTarget;
import net.minestom.server.entity.damage.Damage;
import net.minestom.server.entity.damage.DamageType;
import net.minestom.server.instance.Instance;
import net.minestom.server.utils.time.TimeUnit;
import net.swofty.commons.StringUtility;
import net.swofty.commons.skyblock.item.ItemType;
import net.swofty.commons.skyblock.statistics.ItemStatistic;
import net.swofty.commons.skyblock.statistics.ItemStatistics;
import net.swofty.type.skyblockgeneric.entity.mob.MobType;
import net.swofty.type.skyblockgeneric.entity.mob.SkyBlockMob;
import net.swofty.type.skyblockgeneric.entity.mob.ai.VanillaMeleeAttackGoal;
import net.swofty.type.skyblockgeneric.entity.mob.ai.VanillaRandomStrollGoal;
import net.swofty.type.skyblockgeneric.item.SkyBlockItem;
import net.swofty.type.skyblockgeneric.loottable.BestiaryDropRarity;
import net.swofty.type.skyblockgeneric.loottable.MobLootTable;
import net.swofty.type.skyblockgeneric.loottable.OtherLoot;
import net.swofty.type.skyblockgeneric.loottable.SkyBlockLootTable;
import net.swofty.type.skyblockgeneric.minion.IslandMinionData;
import net.swofty.type.skyblockgeneric.minion.MinionAction;
import net.swofty.type.skyblockgeneric.minion.SkyBlockMinion.MobGapExpectation;
import net.swofty.type.skyblockgeneric.skill.SkillCategories;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;
import net.swofty.type.skyblockgeneric.utility.DamageIndicator;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.function.Supplier;

public class MinionKillMobAction extends MinionAction {
    @Getter
    private final Supplier<SkyBlockMob> mobSupplier;
    @Getter
    private final MobGapExpectation gap;
    private final EntityType entityType;
    private final SkyBlockLootTable lootTable;

    public MinionKillMobAction(Supplier<SkyBlockMob> mobSupplier) {
        this(mobSupplier, 2);
    }

    public MinionKillMobAction(Supplier<SkyBlockMob> mobSupplier, int height) {
        this.mobSupplier = mobSupplier;
        this.gap = new MobGapExpectation(height);
        this.entityType = null;
        this.lootTable = null;
    }

    public MinionKillMobAction(EntityType entityType, MobType type, ItemType drop, int height) {
        this.entityType = entityType;
        this.gap = new MobGapExpectation(height);
        this.lootTable = new MobLootTable("minion_" + entityType.key().value(),
                new MobLootTable.Drop(drop, 1, 100, BestiaryDropRarity.COMMON));
        this.mobSupplier = () -> new CombatMob(entityType, type, lootTable);
    }

    @Override
    public @NotNull List<SkyBlockItem> onAction(MinionActionEvent event, IslandMinionData.IslandMinion minion, Instance island) {
        Pos center = minion.getPosition();
        int range = 2 + minion.getBonusRange();
        Class<?> targetClass = entityType == null ? mobSupplier.get().getClass() : CombatMob.class;
        for (var entity : island.getNearbyEntities(center, range * 2 + 3)) {
            if (!(entity instanceof SkyBlockMob mob) || mob.isDead() || mob.getClass() != targetClass) continue;
            if (entityType != null && mob.getEntityType() != entityType) continue;
            Pos pos = mob.getPosition();
            int dx = Math.abs(pos.blockX() - center.blockX());
            int dz = Math.abs(pos.blockZ() - center.blockZ());
            int dy = pos.blockY() - center.blockY();
            if ((dx == 0 && dz == 0) || dx > range || dz > range || dy < -3 || dy > 2) continue;

            event.setToLook(pos);
            event.setAction(() -> {
                if (mob.isDead() || mob.isRemoved() || mob.getInstance() != island) {
                    event.setCancelled(true);
                    return;
                }
                new DamageIndicator().pos(mob.getPosition()).damage(mob.getHealth()).display(island);
                mob.damage(new Damage(DamageType.GENERIC_KILL, null, minion.getMinionEntity(), null, 0));
                mob.kill();
            });
            SkyBlockLootTable table = mob.getLootTable();
            if (table == null) return List.of();
            return table.roll(null, mob).stream()
                    .filter(record -> !SkyBlockLootTable.LootRecord.isNone(record))
                    .map(record -> new SkyBlockItem(record.getItemType(), record.getAmount())).toList();
        }

        Pos spawn = gap.findPosition(island, minion, true);
        event.setToLook(spawn == null ? center : spawn);
        event.setAction(() -> {
            if (spawn != null && gap.isClear(island, spawn)) {
                mobSupplier.get().setInstance(island, spawn.add(0.5, 0, 0.5));
            }
        });
        return List.of();
    }

    public SkyBlockLootTable getLootTable() {
        return lootTable == null ? mobSupplier.get().getLootTable() : lootTable;
    }

    @Override
    public boolean checkMaterials(IslandMinionData.IslandMinion minion, Instance island) {
        SkyBlockLootTable table = getLootTable();
        if (table == null) return true;
        List<ItemType> drops = table.getLootTableItems();
        return minion.getItemsInMinion().stream().noneMatch(stack -> {
            SkyBlockItem item = stack.getItem();
            return drops.contains(item.getAttributeHandler().getPotentialType())
                    && stack.getAmount() % item.getMaterial().maxStackSize() != 0;
        });
    }

    private static final class CombatMob extends SkyBlockMob {
        private final MobType type;
        private final SkyBlockLootTable lootTable;

        private CombatMob(EntityType entity, MobType type, SkyBlockLootTable lootTable) {
            super(entity, false);
            this.type = type;
            this.lootTable = lootTable;
            initializeMob();
        }

        @Override public String getDisplayName() { return StringUtility.toNormalCase(getEntityType().key().value()); }
        @Override public Integer getLevel() { return 1; }
        @Override public List<MobType> getMobTypes() { return List.of(type); }
        @Override public SkyBlockLootTable getLootTable() { return lootTable; }
        @Override public SkillCategories getSkillCategory() { return SkillCategories.COMBAT; }
        @Override public long damageCooldown() { return 200; }
        @Override public OtherLoot getOtherLoot() { return new OtherLoot(0, 0, 5); }

        @Override
        public List<GoalSelector> getGoalSelectors() {
            return List.of(new VanillaMeleeAttackGoal(this, 1.6, 20, TimeUnit.SERVER_TICK),
                    new VanillaRandomStrollGoal(this, 15));
        }

        @Override
        public List<TargetSelector> getTargetSelectors() {
            return List.of(new LastEntityDamagerTarget(this, 16),
                    new ClosestEntityTarget(this, 16, entity -> entity instanceof SkyBlockPlayer));
        }

        @Override
        public ItemStatistics getBaseStatistics() {
            return ItemStatistics.builder().withBase(ItemStatistic.HEALTH, 100D)
                    .withBase(ItemStatistic.SPEED, 70D).build();
        }
    }
}
