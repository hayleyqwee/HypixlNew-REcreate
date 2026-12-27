package net.swofty.type.skyblockgeneric.item.handlers.ability;

import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.coordinate.Point;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Entity;
import net.minestom.server.entity.damage.Damage;
import net.minestom.server.entity.damage.DamageType;
import net.swofty.commons.skyblock.statistics.ItemStatistic;
import net.swofty.commons.skyblock.statistics.ItemStatistics;
import net.swofty.type.generic.event.EventNodes;
import net.swofty.type.skyblockgeneric.entity.mob.SkyBlockMob;
import net.swofty.type.skyblockgeneric.event.custom.CustomBlockBreakEvent;
import net.swofty.type.skyblockgeneric.item.handlers.ability.abilities.BonemerangAbility;
import net.swofty.type.skyblockgeneric.item.handlers.ability.abilities.BuildersWandAbility;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;
import net.swofty.type.skyblockgeneric.user.statistics.TemporaryStatistic;
import net.swofty.type.skyblockgeneric.item.handlers.ability.abilities.PowerOrbAbility;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AbilityRegistry {
    private static final double WITHER_EXPLOSION_BASE_DAMAGE = 10_000.0;
    private static final double WITHER_EXPLOSION_INTELLIGENCE_SCALING = 0.3;
    private static final Map<String, RegisteredAbility> REGISTERED_ABILITIES = new HashMap<>();

    static {
        registerHealingWand("SMALL_HEAL", "Small Heal", 60, 5);
        registerHealingWand("MEDIUM_HEAL", "Medium Heal", 80, 5);
        registerHealingWand("BIG_HEAL", "Big Heal", 100, 6);
        registerHealingWand("HUGE_HEAL", "Huge Heal", 120, 6);
        PowerOrbAbility.registerAll(AbilityRegistry::register);

        register(new RegisteredAbility(
                "DRAGON_RAGE",
                "Dragon Rage",
                (_, _) -> "<7>All Monsters in front of you take <a>12,000 <7>damage. Hit monsters take large knockback.",
                RegisteredAbility.AbilityActivation.RIGHT_CLICK,
                0,
                new RegisteredAbility.AbilityManaCost(100),
                (player, _, _, _) -> {
                    for (Entity entity : player.getInstance().getNearbyEntities(player.getPosition(), 6)) {
                        if (!(entity instanceof SkyBlockMob mob)) continue;
                        mob.damage(new Damage(DamageType.MAGIC, player, player, player.getPosition(), 12000));
                        mob.setVelocity(mob.getPosition().sub(player.getPosition()).asVec().normalize().mul(14).withY(7));
                    }
                    return true;
                }
        ));

        register(new RegisteredAbility(
                "PARLEY",
                "Parley",
                (_, _) -> "<7>Channel your inner Jerry.",
                RegisteredAbility.AbilityActivation.RIGHT_CLICK,
                20,
                new RegisteredAbility.AbilityManaCost(10),
                (player, _, _, _) -> {
                    player.sendMessage("<a>Jerry!");
                    return true;
                }
        ));

        register(new RegisteredAbility(
            "IMPLOSION",
            "Implosion",
            (_, _) -> "<7>Deals <c>10000 <7>damage to nearby enemies.",
            RegisteredAbility.AbilityActivation.RIGHT_CLICK,
            200,
            new RegisteredAbility.AbilityManaCost(300),
            (player, _, _, _) -> {
                explode(player, player.getPosition(), "Implosion");
                return true;
            }
        ));

        register(new RegisteredAbility(
            "SHADOW_WARP",
            "Shadow Warp",
            (_, _) -> "<7>Creates a distortion <a>10 <7>blocks ahead, pulling nearby enemies. Right-click again within <a>5 <7>seconds to detonate it.",
            RegisteredAbility.AbilityActivation.RIGHT_CLICK,
            200,
            new RegisteredAbility.AbilityManaCost(300),
            (player, _, _, _) -> {
                Pos position = player.getPosition();
                Point center = position.add(position.direction().mul(10));
                if (!player.getInstance().isChunkLoaded(center)) return false;
                player.getAbilityHandler().startShadowWarp(center);
                for (Entity entity : player.getInstance().getNearbyEntities(center, 6)) {
                    if (!(entity instanceof SkyBlockMob mob)) continue;
                    var offset = center.sub(mob.getPosition()).asVec();
                    if (offset.lengthSquared() > 0) mob.setVelocity(offset.normalize().mul(14));
                }
                return true;
            }
        ));

        register(new RegisteredAbility(
            "WITHER_SHIELD",
            "Wither Shield",
            (_, _) -> "<7>Spends <a>50 Vitality <7>to take <a>10% <7>less damage and grants an absorption shield for <e>5 <7>seconds.",
            RegisteredAbility.AbilityActivation.RIGHT_CLICK,
            200,
            new RegisteredAbility.AbilityManaCost(150),
            (player, _, _, _) -> player.activateWitherShield()
        ));

        register(new RegisteredAbility(
            "WITHER_IMPACT",
            "Wither Impact",
            (player, item) -> "<7>Teleports <a>10 Blocks <7>ahead of you. Then implode dealing <c>10000 <7>damage to nearby enemies. Also reduces damage taken by <a>10% <7>and grants an absorption shield for <e>5 <7>seconds.",
            RegisteredAbility.AbilityActivation.RIGHT_CLICK,
            3,
            new RegisteredAbility.AbilityManaCost(300),
            (player, _, _, _) -> {
                Pos cur = player.getPosition();
                var dir = cur.direction();
                Pos best = cur;
                for (int step = 1; step <= 10; step++) {
                    Pos candidate = cur.add(dir.mul(step));
                    if (!player.getInstance().isChunkLoaded(candidate)) break;
                    BlockVec bv = candidate.asBlockVec();
                    if (!player.getInstance().getBlock(bv).air() || !player.getInstance().getBlock(bv.add(0, 1, 0)).air()) break;
                    best = new Pos(candidate.x(), candidate.y(), candidate.z(), cur.yaw(), cur.pitch());
                }
                player.teleport(best);
                player.activateWitherShield();
                explode(player, best, "Implosion");
                return true;
            }
        ));

        register(new RegisteredAbility(
            "INSTANT_TRANSMISSION",
            "Instant Transmission",
            (player, item) -> "<7>Teleports <a>8 Blocks <7>ahead of you and gain <a>+50 <f>Speed for <a>3 seconds<7>.",
            RegisteredAbility.AbilityActivation.RIGHT_CLICK,
            5,
            new RegisteredAbility.AbilityManaCost(50),
            (player, _, _, _) -> {
                Pos cur = player.getPosition();
                var dir = cur.direction();
                Pos best = cur;
                for (int step = 1; step <= 8; step++) {
                    Pos candidate = cur.add(dir.mul(step));
                    if (!player.getInstance().isChunkLoaded(candidate)) break;
                    BlockVec bv = candidate.asBlockVec();
                    if (!player.getInstance().getBlock(bv).air() || !player.getInstance().getBlock(bv.add(0, 1, 0)).air()) break;
                    best = new Pos(candidate.x(), candidate.y(), candidate.z(), cur.yaw(), cur.pitch());
                }
                player.teleport(best);
                ItemStatistics speedStats = ItemStatistics.builder().withBase(ItemStatistic.SPEED, 50.0).build();
                TemporaryStatistic speedBoost = TemporaryStatistic.builder().withStatistics(speedStats).withExpirationInMs(3000).withDisplayName("Instant Transmission").build();
                player.getStatistics().boostStatistic(speedBoost);
                return true;
            }
        ));

        register(new RegisteredAbility(
            "ETHER_TRANSMISSION",
            "Ether Transmission",
            (_, _) -> "<7>Teleport to your targeted block up to <a>57 <7>blocks away.",
            RegisteredAbility.AbilityActivation.SNEAK_RIGHT_CLICK,
            5,
            new RegisteredAbility.AbilityManaSoulflowCost(180, 1),
            (player, _, _, _) -> {
                // TODO: should not be able to go through 1 block holes.
                Point targetedBlock = player.getTargetBlockPosition(57);
                if (targetedBlock == null) return false;
                BlockVec tpPos = targetedBlock.asBlockVec();
                if (!player.getInstance().getBlock(tpPos.add(0, 1, 0)).air() || !player.getInstance().getBlock(tpPos.add(0, 2, 0)).air())
                    return false;
                player.teleport(tpPos.add(0, 1, 0).asPos(player.getPosition().yaw(), player.getPosition().pitch()));
                return true;
            }
        ));

        register(new RegisteredAbility(
            "TRUE_DWARTH",
            "True Dwarth",
            (_, _) -> "<7>Shows the way towards the nearest <6>Emissary <7>while in the <2>Dwarven Mines<7>.",
            RegisteredAbility.AbilityActivation.RIGHT_CLICK,
            20 * 3,
            new RegisteredAbility.NoAbilityCost(),
            (player, _, _, _) -> {
                player.sendMessage("<a>Emissary & King <7>are located in the <2>Dwarven Mines <7>(Royal Palace: <e>129, 196, 194<7>)!");
                return false;
            }
        ));

        register(new RegisteredAbility(
            "SPEED_BOOST",
            "Speed Boost",
            (_, _) -> "<7>Grants <7>+100 Speed",
            RegisteredAbility.AbilityActivation.RIGHT_CLICK,
            20 * 5,
            new RegisteredAbility.AbilityManaCost(50),
            (player, _, _, _) -> {
                ItemStatistics speedStats = ItemStatistics.builder().withBase(ItemStatistic.SPEED, 100.0).build();
                TemporaryStatistic speedBoost = TemporaryStatistic.builder().withStatistics(speedStats).withExpirationInMs(30000).withDisplayName("Speed Boost").build();
                player.getStatistics().boostStatistic(speedBoost);
                return true;
            }
        ));

        register(new RegisteredPassiveAbility(
            "STORED_POTENTIAL",
            "Stored Potential",
            (_, item) -> {
                int blocksMined = item.getAttributeHandler().getStoredPotential();
                int miningSpeed = Math.min((blocksMined / 100) * 10, 250);
                return """
                    <7>Grants <6>+10⸕ Mining Speed <7>for every
                    100 blocks mined.
                    <8>(Max +250⸕ Mining Speed)

                    <7>Blocks Mined: <a>%d
                    <7>Current Bonus: <a>%d""".formatted(blocksMined, miningSpeed);
            },
            List.of(new RegisteredPassiveAbility.Action<>(
                CustomBlockBreakEvent.class,
                EventNodes.CUSTOM,
                event -> {
                    SkyBlockPlayer player = event.getPlayer();
                    player.updateItemInSlot(player.getHeldSlot(), (item) -> {
                        item.getAttributeHandler().setStoredPotential(item.getAttributeHandler().getStoredPotential() + 1);
                        item.getAttributeHandler().setExtraDynamicStatistics(
                            ItemStatistics.builder().withAdditive(
                                ItemStatistic.MINING_SPEED, (double) Math.min((item.getAttributeHandler().getStoredPotential() / 100) * 10, 250)
                            ).build()
                        );
                    });
                },
                RegisteredPassiveAbility.Action.createDefaultCondition("STORED_POTENTIAL")
            ))
        ));

//		register(new RegisteredPassiveAbility(
//				"BEJEWELED_BLADE",
//				"Bejeweled Blade",
//				"<7>Deals <a>+150% <7>damage to mobs on <b>Mining Islands.",
//				List.of(new RegisteredPassiveAbility.Action<>(
//
//				))
//		));

        register(new BuildersWandAbility());
        register(new BonemerangAbility());
    }

    public static void detonateShadowWarp(SkyBlockPlayer player, Point center) {
        explode(player, center, "Shadow Warp");
    }

    private static void explode(SkyBlockPlayer player, Point center, String ability) {
        player.sendPacket(new net.minestom.server.network.packet.server.play.ParticlePacket(
                net.minestom.server.particle.Particle.EXPLOSION, false, false,
                (float) center.x(), (float) center.y() + 1f, (float) center.z(),
                0.5f, 0.5f, 0.5f, 0f, 6));
        player.playSound(net.kyori.adventure.sound.Sound.sound(
                net.kyori.adventure.key.Key.key("entity.generic.explode"),
                net.kyori.adventure.sound.Sound.Source.PLAYER, 1f, 1f));
        ItemStatistics stats = player.getStatistics().allStatistics();
        double intelligence = Math.max(0.0, stats.getOverall(ItemStatistic.INTELLIGENCE));
        double abilityDamage = stats.getOverall(ItemStatistic.ABILITY_DAMAGE);
        float damage = (float) (WITHER_EXPLOSION_BASE_DAMAGE
                * (1.0 + intelligence / 100.0 * WITHER_EXPLOSION_INTELLIGENCE_SCALING)
                * (1.0 + abilityDamage / 100.0));
        int hits = 0;
        for (Entity entity : player.getInstance().getNearbyEntities(center, 6)) {
            if (entity instanceof SkyBlockMob mob &&
                    mob.damage(new Damage(DamageType.MAGIC, player, player, center, damage))) hits++;
        }
        if (hits > 0) {
            player.sendMessage("<7>Your {} hit <c>{} <7>enemy(ies) for <c>{} <7>damage.", ability, hits, Math.round(damage * hits));
        }
    }

    private static void registerHealingWand(String id, String name, int healthPerSecond, int seconds) {
        register(new RegisteredAbility(id, name,
                (_, _) -> "<7>Heal <c>" + healthPerSecond + "\u2764 <7>per second for " + seconds
                        + "s.\n\n<8>Wand heals don't stack.",
                RegisteredAbility.AbilityActivation.RIGHT_CLICK, 20,
                new RegisteredAbility.AbilityVitalityCost(25),
                (player, _, _, _) -> {
                    if (player.isDead() || player.isRemoved()) return false;
                    player.startHealingWand(healthPerSecond, seconds);
                    return true;
                }));
    }

    public static void register(RegisteredAbility ability) {
        REGISTERED_ABILITIES.put(ability.getId(), ability);
    }

    public static RegisteredAbility getAbility(String id) {
        return REGISTERED_ABILITIES.get(id);
    }

    public static Map<String, RegisteredAbility> getRegisteredAbilities() {
        return REGISTERED_ABILITIES;
    }

}
