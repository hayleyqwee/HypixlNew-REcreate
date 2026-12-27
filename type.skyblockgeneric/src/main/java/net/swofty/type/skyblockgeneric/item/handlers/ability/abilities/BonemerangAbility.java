package net.swofty.type.skyblockgeneric.item.handlers.ability.abilities;

import net.minestom.server.collision.CollisionUtils;
import net.minestom.server.collision.EntityCollisionResult;
import net.minestom.server.component.DataComponents;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.entity.Entity;
import net.minestom.server.entity.EntityType;
import net.minestom.server.entity.metadata.display.ItemDisplayMeta;
import net.minestom.server.item.ItemStack;
import net.minestom.server.tag.Tag;
import net.swofty.commons.skyblock.statistics.ItemStatistic;
import net.swofty.commons.skyblock.statistics.ItemStatistics;
import net.swofty.type.generic.utility.ScheduleUtility;
import net.swofty.type.skyblockgeneric.entity.mob.SkyBlockMob;
import net.swofty.type.skyblockgeneric.hunting.AttributeEffectService;
import net.swofty.type.skyblockgeneric.item.SkyBlockItem;
import net.swofty.type.skyblockgeneric.item.components.ItemModelComponent;
import net.swofty.type.skyblockgeneric.item.handlers.ability.RegisteredAbility;
import net.swofty.type.skyblockgeneric.item.handlers.pet.abstr.PetEvent;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;
import net.swofty.type.skyblockgeneric.user.statistics.PlayerStatistics;
import net.swofty.type.skyblockgeneric.utility.AttackService;

import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import static net.minestom.server.entity.PlayerHand.MAIN;

public final class BonemerangAbility extends RegisteredAbility {
    private static final Tag<String> TRACKED_ID = Tag.String("unique-tracked-id");
    private static final Tag<Set<String>> ACTIVE_BONES = Tag.Transient("bonemerang-active-bones");
    private static final double RANGE = 13.5;
    private static final double STEP_SPEED = 1;
    private static final int MAX_TARGETS = 10;
    private static final int RECOVERY_TICKS = 60;

    public BonemerangAbility() {
        super("BONEMERANG_SWING", "Swing", (_, _) -> "Throw a bone a short distance, dealing the damage an arrow would. "
                        + "Deals double damage when coming back. Pierces up to 10 foes.",
                AbilityActivation.RIGHT_CLICK, 0, new NoAbilityCost(),
                (player, item, _, _) -> throwBone(player, item));
    }

    private static boolean throwBone(SkyBlockPlayer player, SkyBlockItem item) {
        var instance = player.getInstance();
        Pos origin = flightOrigin(player);
        if (instance == null || player.isDead() || !instance.isChunkLoaded(origin)) return false;

        ItemStack held = player.getItemInHand(MAIN);
        if (new SkyBlockItem(held).getItemType() != item.getItemType()) return false;
        String id = held.getTag(TRACKED_ID);
        if (id == null || id.equals("none")) {
            id = UUID.randomUUID().toString();
            held = held.withTag(TRACKED_ID, id);
            player.setItemInHand(MAIN, held);
        }

        Set<String> active = player.getTag(ACTIVE_BONES);
        if (active == null) {
            active = ConcurrentHashMap.newKeySet();
            player.setTag(ACTIVE_BONES, active);
        }
        if (!active.add(id)) return false;

        var bone = new Bone(player, item, held, origin.direction(), active, id);
        bone.setInstance(instance, origin).exceptionally(_ -> {
            bone.remove();
            return null;
        });
        return true;
    }

    private static Pos flightOrigin(SkyBlockPlayer player) {
        return player.getPosition().add(0, player.getEyeHeight() - 0.1, 0);
    }

    private static final class Bone extends Entity {
        private final SkyBlockPlayer owner;
        private final SkyBlockItem weapon;
        private final Vec direction;
        private final ItemStatistics throwStats;
        private final Set<String> active;
        private final String id;
        private final Map<Integer, Boolean> hitLegs = new HashMap<>();
        private double distance;
        private int age;
        private boolean returning;
        private boolean shattered;

        private Bone(SkyBlockPlayer owner, SkyBlockItem weapon, ItemStack held, Vec direction, Set<String> active, String id) {
            super(EntityType.ITEM_DISPLAY);
            this.owner = owner;
            this.weapon = weapon;
            this.direction = direction;
            this.active = active;
            this.id = id;
            this.throwStats = owner.getStatistics().allStatistics();
            setHasPhysics(false);
            collidesWithEntities = false;
            setNoGravity(true);
            setBoundingBox(0.25, 0.25, 0.25);
            setSynchronizationTicks(1);
            var display = held.withAmount(1);
            if (weapon.hasComponent(ItemModelComponent.class)) {
                display = display.with(DataComponents.ITEM_MODEL, weapon.getComponent(ItemModelComponent.class).getItemModel());
            }
            ((ItemDisplayMeta) getEntityMeta()).setItemStack(display);
        }

        @Override
        public void tick(long time) {
            super.tick(time);
            if (isRemoved()) return;
            var instance = getInstance();
            if (owner.getInstance() != instance || owner.isRemoved() || owner.isDead() || ++age > RECOVERY_TICKS) {
                remove();
                return;
            }

            Pos start = getPosition();
            Vec toOwner = Vec.fromPoint(flightOrigin(owner).sub(start));
            boolean catches = returning && toOwner.lengthSquared() <= STEP_SPEED * STEP_SPEED;
            Vec step = returning ? (catches ? toOwner : toOwner.normalize().mul(STEP_SPEED))
                    : direction.mul(Math.min(STEP_SPEED, RANGE - distance));
            if (step.lengthSquared() == 0) {
                remove();
                return;
            }
            Pos end = start.add(step);
            if (!instance.isChunkLoaded(end)) {
                remove();
                return;
            }

            var wall = CollisionUtils.handlePhysics(this, step, null, true);
            var collisions = CollisionUtils.checkEntityCollisions(this, step, 3,
                    entity -> entity instanceof SkyBlockMob mob && !mob.isDead() && !mob.isRemoved(), wall);
            collisions.sort(Comparator.comparingDouble(EntityCollisionResult::percentage));
            for (var collision : collisions) {
                var mob = (SkyBlockMob) collision.entity();
                int entityId = mob.getEntityId();
                Boolean previousLeg = hitLegs.get(entityId);
                if (previousLeg != null && previousLeg == returning) continue;
                if (previousLeg == null && hitLegs.size() >= MAX_TARGETS) {
                    shatter();
                    return;
                }
                hitLegs.put(entityId, returning);
                hit(mob);
            }
            if (wall.hasCollision()) {
                shatter();
                return;
            }
            if (catches) {
                remove();
                return;
            }

            refreshPosition(end.withYaw(start.yaw() + 60));
            if (!returning) {
                distance += step.length();
                returning = distance >= RANGE - 1.0e-6;
            }
        }

        private void hit(SkyBlockMob mob) {
            var hit = PlayerStatistics.runPrimaryDamageFormula(throwStats, mob.getStatistics());
            float damage = (float) (hit.getKey() * (returning ? 2 : 1)
                    * AttributeEffectService.outgoingDamageMultiplier(owner.getHuntingData(), mob, true));
            boolean critical = hit.getValue();
            if (!AttackService.applyHit(owner, mob, damage, critical)) return;
            AttackService.scheduleExtraHits(owner, mob, damage, critical, throwStats.getOverall(ItemStatistic.FEROCITY));
            var petData = owner.getPetData();
            petData.dispatch(new PetEvent.RangedDamageDealt(owner, petData.getEnabledPet(), mob, weapon, damage));
        }

        private void shatter() {
            shattered = true;
            remove();
        }

        @Override
        public void remove() {
            if (isRemoved()) return;
            super.remove();
            if (shattered) ScheduleUtility.delay(() -> active.remove(id), RECOVERY_TICKS);
            else active.remove(id);
        }
    }
}
