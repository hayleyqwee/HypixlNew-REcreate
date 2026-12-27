package net.swofty.type.skyblockgeneric.item.handlers.ability.abilities;

import net.minestom.server.coordinate.Point;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.EntityType;
import net.minestom.server.entity.LivingEntity;
import net.minestom.server.entity.metadata.other.ArmorStandMeta;
import net.minestom.server.instance.Instance;
import net.minestom.server.timer.Task;
import net.minestom.server.timer.TaskSchedule;
import net.swofty.commons.skyblock.statistics.ItemStatistic;
import net.swofty.commons.skyblock.statistics.ItemStatistics;
import net.swofty.commons.skyblock.item.ItemType;
import net.swofty.type.skyblockgeneric.item.SkyBlockItem;
import net.swofty.type.skyblockgeneric.item.handlers.ability.RegisteredAbility;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;
import net.swofty.type.skyblockgeneric.user.statistics.TemporaryStatistic;

import java.util.Comparator;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

public final class PowerOrbAbility {
    private static final Map<SkyBlockPlayer, ActiveOrb> ACTIVE_ORBS = new HashMap<>();

    private PowerOrbAbility() {}

    public static void registerAll(Consumer<RegisteredAbility> register) {
        registerOrb(register, "RADIANT_POWER_ORB", ItemType.RADIANT_POWER_ORB, 1, 30, 15, 25, 0, 0, 18);
        registerOrb(register, "MANA_FLUX_POWER_ORB", ItemType.MANA_FLUX_POWER_ORB, 2, 40, 20, 50, 0.5, 10, 18);
        registerOrb(register, "OVERFLUX_POWER_ORB", ItemType.OVERFLUX_POWER_ORB, 3, 50, 25, 100, 1, 25, 18);
        registerOrb(register, "PLASMAFLUX_POWER_ORB", ItemType.PLASMAFLUX_POWER_ORB, 4, 60, 30, 125, 1.25, 35, 20);
    }

    private static void registerOrb(Consumer<RegisteredAbility> register, String id, ItemType itemType, int tier,
                                    int ownerHealing, int allyHealing, int healthRegen,
                                    double manaRegen, int strength, int radius) {
        register.accept(new RegisteredAbility(id, "Deploy",
                (_, _) -> description(ownerHealing, allyHealing, healthRegen, manaRegen, strength, radius),
                RegisteredAbility.AbilityActivation.RIGHT_CLICK, 0,
                new RegisteredAbility.AbilityPowerOrbCost(),
                (player, _, _, _) -> {
                    deploy(player, itemType, tier, ownerHealing, allyHealing, healthRegen, manaRegen, strength, radius);
                    return true;
                }));
    }

    private static String description(int ownerHealing, int allyHealing, int healthRegen,
                                      double manaRegen, int strength, int radius) {
        StringBuilder description = new StringBuilder("<7>Place an orb for <a>1m <7>buffing up to <b>5 players within <a>")
                .append(radius).append(" <7>blocks.\n")
                .append("<9>Orb Buff\n<7>Heals you for <c>").append(ownerHealing)
                .append(" HP/s <7>and others for <c>").append(allyHealing)
                .append(" HP/s<7>.\n<7>Health Regen: <c>+").append(healthRegen);
        if (manaRegen > 0) {
            description.append("\n<7>Base Mana Regen: <b>+").append((int) (manaRegen * 100)).append("%");
        }
        if (strength > 0) description.append("\n<7>Strength: <c>+").append(strength);
        return description.toString();
    }

    private static void deploy(SkyBlockPlayer owner, ItemType itemType, int tier, int ownerHealing, int allyHealing, int healthRegen,
                               double manaRegen, int strength, int radius) {
        clear(owner);
        ActiveOrb orb = new ActiveOrb(owner, owner.getInstance(), owner.getPosition(), tier,
                ownerHealing, allyHealing, healthRegen, manaRegen, strength, radius);
        orb.display = new LivingEntity(EntityType.ARMOR_STAND);
        orb.display.editEntityMeta(ArmorStandMeta.class, meta -> {
            meta.setSmall(true);
            meta.setMarker(true);
            meta.setInvisible(true);
            meta.setHasNoGravity(true);
        });
        orb.display.setHelmet(new SkyBlockItem(itemType).getItemStack());
        orb.display.setInstance(orb.instance, new Pos(orb.position.x(), orb.position.y() + 0.5, orb.position.z()));
        ACTIVE_ORBS.put(owner, orb);
        orb.task = owner.scheduler().submitTask(new java.util.function.Supplier<>() {
            private int seconds = 60;

            @Override
            public TaskSchedule get() {
                if (owner.isRemoved() || owner.isDead() || owner.getInstance() != orb.instance) {
                    ACTIVE_ORBS.remove(owner);
                    orb.display.remove();
                    return TaskSchedule.stop();
                }
                List<SkyBlockPlayer> nearby = owner.getInstance().getPlayers().stream()
                        .filter(SkyBlockPlayer.class::isInstance)
                        .map(SkyBlockPlayer.class::cast)
                        .filter(player -> player.getPosition().distance(orb.position) <= radius)
                        .sorted(Comparator.comparingDouble(player -> player.getPosition().distance(orb.position)))
                        .limit(5).toList();
                for (SkyBlockPlayer player : nearby) {
                    if (strongestOrb(player) == orb) {
                        apply(player, player == owner ? ownerHealing : allyHealing,
                                healthRegen, manaRegen, strength);
                    }
                }
                if (--seconds == 0) {
                    ACTIVE_ORBS.remove(owner, orb);
                    orb.display.remove();
                    return TaskSchedule.stop();
                }
                return TaskSchedule.tick(20);
            }
        });
    }

    private static void apply(SkyBlockPlayer player, int healing, int healthRegen, double manaRegen, int strength) {
        player.setHealth(Math.min(player.getMaxHealth(), player.getHealth() + healing));
        ItemStatistics.Builder stats = ItemStatistics.builder()
                .withBase(ItemStatistic.HEALTH_REGENERATION, (double) healthRegen);
        if (strength > 0) stats.withBase(ItemStatistic.STRENGTH, (double) strength);
        player.getStatistics().boostStatistic(TemporaryStatistic.builder()
                .withStatistics(stats.build()).withExpirationInMs(1_000)
                .withDisplayName("Power Orb").build());
        if (manaRegen > 0) player.getStatistics().boostManaRegeneration(manaRegen, 20);
    }

    public static void clear(SkyBlockPlayer owner) {
        ActiveOrb orb = ACTIVE_ORBS.remove(owner);
        if (orb != null) {
            if (orb.task != null) orb.task.cancel();
            orb.display.remove();
        }
    }

    private static ActiveOrb strongestOrb(SkyBlockPlayer player) {
        return ACTIVE_ORBS.values().stream()
                .filter(orb -> targets(orb).contains(player))
                .max(Comparator.comparingInt(orb -> orb.tier)).orElse(null);
    }

    private static List<SkyBlockPlayer> targets(ActiveOrb orb) {
        if (orb.owner.isRemoved() || orb.owner.isDead() || orb.owner.getInstance() != orb.instance) return List.of();
        return orb.instance.getPlayers().stream()
                .filter(SkyBlockPlayer.class::isInstance)
                .map(SkyBlockPlayer.class::cast)
                .filter(player -> player.getPosition().distance(orb.position) <= orb.radius)
                .sorted(Comparator.comparingDouble(player -> player.getPosition().distance(orb.position)))
                .limit(5).toList();
    }

    private static final class ActiveOrb {
        private final SkyBlockPlayer owner;
        private final Instance instance;
        private final Point position;
        private final int tier;
        private final int ownerHealing;
        private final int allyHealing;
        private final int healthRegen;
        private final double manaRegen;
        private final int strength;
        private final int radius;
        private Task task;
        private LivingEntity display;

        private ActiveOrb(SkyBlockPlayer owner, Instance instance, Point position, int tier,
                          int ownerHealing, int allyHealing, int healthRegen,
                          double manaRegen, int strength, int radius) {
            this.owner = owner;
            this.instance = instance;
            this.position = position;
            this.tier = tier;
            this.ownerHealing = ownerHealing;
            this.allyHealing = allyHealing;
            this.healthRegen = healthRegen;
            this.manaRegen = manaRegen;
            this.strength = strength;
            this.radius = radius;
        }
    }
}
