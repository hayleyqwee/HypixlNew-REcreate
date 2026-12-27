package net.swofty.type.skyblockgeneric.event.actions.item;

import net.minestom.server.entity.GameMode;
import net.minestom.server.entity.PlayerHand;
import net.minestom.server.event.item.PlayerBeginItemUseEvent;
import net.minestom.server.event.player.PlayerHandAnimationEvent;
import net.minestom.server.event.player.PlayerUseItemEvent;
import net.minestom.server.instance.block.Block;
import net.minestom.server.item.ItemAnimation;
import net.minestom.server.item.Material;
import net.minestom.server.tag.Tag;
import net.swofty.commons.skyblock.item.ItemType;
import net.swofty.commons.skyblock.statistics.ItemStatistic;
import net.swofty.type.generic.data.datapoints.DatapointInteger;
import net.swofty.type.generic.event.EventNodes;
import net.swofty.type.generic.event.HypixelEventClass;
import net.swofty.type.generic.event.phase.EventPhase;
import net.swofty.type.generic.event.phase.PhasedEvent;
import net.swofty.type.generic.raycast.Ray;
import net.swofty.type.skyblockgeneric.data.SkyBlockDataHandler;
import net.swofty.type.skyblockgeneric.entity.mob.SkyBlockMob;
import net.swofty.type.skyblockgeneric.hunting.AttributeEffectService;
import net.swofty.type.skyblockgeneric.item.SkyBlockItem;
import net.swofty.type.skyblockgeneric.item.components.ItemRequirementsComponent;
import net.swofty.type.skyblockgeneric.item.components.ShortBowComponent;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;
import net.swofty.type.skyblockgeneric.user.statistics.PlayerStatistics;
import net.swofty.type.skyblockgeneric.utility.AttackService;

import java.util.UUID;

public class ActionUseShortBow implements HypixelEventClass {
    private static final Tag<Long> NEXT_SHOT_TICK = Tag.Long("skyblock-shortbow-next-shot-tick");
    private static final Tag<UUID> SALVATION_PROFILE = Tag.UUID("salvation-profile");
    private static final Tag<Integer> SALVATION_HITS = Tag.Integer("salvation-hits").defaultValue(0);
    private static final Tag<Long> NEXT_SALVATION_TICK = Tag.Long("salvation-next-tick").defaultValue(0L);
    private static final int SALVATION_REQUIRED_HITS = 3;
    private static final int SALVATION_COOLDOWN_TICKS = 5;
    private static final double SALVATION_RANGE = 32;
    private static final int SALVATION_TARGET_LIMIT = 5;

    public static boolean isShortbow(SkyBlockItem item) {
        if (item.hasComponent(ShortBowComponent.class)) return true;
        ItemType type = item.getAttributeHandler().getPotentialType();
        if (type == null) return false;
        String n = type.name();
        return n.contains("SHORTBOW") || n.equals("TERMINATOR") || n.equals("MOSQUITO_BOW") || n.equals("SCORPION_BOW");
    }

    @PhasedEvent(node = EventNodes.PLAYER, requireDataLoaded = true, phase = EventPhase.GAMEPLAY)
    public void onRightClick(PlayerUseItemEvent event) {
        SkyBlockPlayer player = (SkyBlockPlayer) event.getPlayer();
        if (event.getItemStack().material() != Material.BOW) return;
        SkyBlockItem item = new SkyBlockItem(event.getItemStack());
        if (item.hasComponent(ItemRequirementsComponent.class)
                && !item.getComponent(ItemRequirementsComponent.class).ensureCanUse(player)) {
            event.setCancelled(true);
            return;
        }
        if (isShortbow(item)) {
            fireShortbow(player, item);
            event.setCancelled(true);
        } else if (player.getGameMode() != GameMode.CREATIVE && player.getArrow() == null) {
            player.sendMessage("<c>You don't have any arrows in your inventory or quiver!");
            event.setCancelled(true);
        }
    }

    @PhasedEvent(node = EventNodes.PLAYER, requireDataLoaded = true, phase = EventPhase.GAMEPLAY)
    public void onBegin(PlayerBeginItemUseEvent event) {
        if (!event.getAnimation().equals(ItemAnimation.BOW)) return;
        SkyBlockPlayer player = (SkyBlockPlayer) event.getPlayer();
        SkyBlockItem item = new SkyBlockItem(event.getItemStack());
        if (item.hasComponent(ItemRequirementsComponent.class)
                && !item.getComponent(ItemRequirementsComponent.class).ensureCanUse(player)) {
            event.setCancelled(true);
            return;
        }
        if (isShortbow(item)) {
            fireShortbow(player, item);
            event.setCancelled(true);
        }
    }

    @PhasedEvent(node = EventNodes.PLAYER, requireDataLoaded = true, phase = EventPhase.GAMEPLAY)
    public void onSwing(PlayerHandAnimationEvent event) {
        SkyBlockPlayer player = (SkyBlockPlayer) event.getPlayer();
        if (player.getItemInMainHand().material() != Material.BOW) return;
        SkyBlockItem item = new SkyBlockItem(player.getItemInMainHand());
        if (!isShortbow(item)) return;
        if (item.hasComponent(ItemRequirementsComponent.class)
                && !item.getComponent(ItemRequirementsComponent.class).ensureCanUse(player)) return;
        if (item.getAttributeHandler().getPotentialType() == ItemType.TERMINATOR) {
            if (event.getHand() == PlayerHand.MAIN) castSalvation(player);
            return;
        }
        fireShortbow(player, item);
    }

    private void fireShortbow(SkyBlockPlayer player, SkyBlockItem item) {
        long now = player.getAliveTicks();
        Long nextShot = player.getTag(NEXT_SHOT_TICK);
        if (nextShot != null && now < nextShot) return;

        float baseSeconds = item.hasComponent(ShortBowComponent.class)
                ? item.getComponent(ShortBowComponent.class).getCooldown()
                : switch (item.getAttributeHandler().getTypeAsString()) {
                    case "JUJU_SHORTBOW", "TERMINATOR" -> 0.5f;
                    default -> 0.25f;
                };
        double attackSpeed = player.getStatistics().allStatistics().getOverall(ItemStatistic.BONUS_ATTACK_SPEED);
        player.setTag(NEXT_SHOT_TICK, now + ShortBowComponent.shotCooldownTicks(baseSeconds, attackSpeed));
        ActionUseBow.shootWithSpread(player, item, 1.0);
    }

    public static void creditSalvationHit(SkyBlockPlayer player, UUID firedProfile) {
        if (!firedProfile.equals(player.getSkyblockDataHandler().getCurrentProfileId())) return;
        if (!firedProfile.equals(player.getTag(SALVATION_PROFILE))) {
            player.setTag(SALVATION_PROFILE, firedProfile);
            player.setTag(SALVATION_HITS, 0);
            player.setTag(NEXT_SALVATION_TICK, 0L);
        }
        int hits = player.getTag(SALVATION_HITS);
        if (hits < SALVATION_REQUIRED_HITS) player.setTag(SALVATION_HITS, hits + 1);
    }

    private static void castSalvation(SkyBlockPlayer player) {
        var instance = player.getInstance();
        if (instance == null) return;
        var profile = player.getSkyblockDataHandler();
        long tick = player.getAliveTicks();
        if (!profile.getCurrentProfileId().equals(player.getTag(SALVATION_PROFILE))
                || player.getTag(SALVATION_HITS) < SALVATION_REQUIRED_HITS
                || tick < player.getTag(NEXT_SALVATION_TICK)) return;
        var soulflow = profile.get(SkyBlockDataHandler.Data.SOULFLOW, DatapointInteger.class);
        if (soulflow.getValue() < 1) return;

        soulflow.setValue(soulflow.getValue() - 1);
        player.setTag(SALVATION_HITS, 0);
        player.setTag(NEXT_SALVATION_TICK, tick + SALVATION_COOLDOWN_TICKS);

        var eyes = player.getPosition().add(0, player.getEyeHeight(), 0);
        var ray = new Ray(eyes, eyes.direction().mul(SALVATION_RANGE));
        var wall = ray.findBlocks((x, y, z, condition) -> instance.isChunkLoaded(x >> 4, z >> 4)
                ? instance.getBlock(x, y, z, condition) : Block.STONE).nextClosest();
        double reach = wall == null ? SALVATION_RANGE : Math.max(0, wall.distance());
        if (reach == 0) return;

        var beam = reach == SALVATION_RANGE ? ray : new Ray(eyes, eyes.direction().mul(reach));
        var nearby = instance.getNearbyEntities(eyes.add(beam.direction().mul(reach / 2)), reach / 2 + 2);
        int hits = 0;
        for (var collision : beam.entitiesSorted(nearby)) {
            if (!(collision.object() instanceof SkyBlockMob mob) || mob.isDead() || mob.isRemoved()) continue;
            var stats = player.getStatistics().allStatistics(player, mob);
            var hit = PlayerStatistics.runPrimaryDamageFormula(stats, mob.getStatistics(), 100D);
            float damage = (float) (hit.getKey() * AttributeEffectService.outgoingDamageMultiplier(player.getHuntingData(), mob, true));
            AttackService.applyHit(player, mob, damage, true);
            if (++hits == SALVATION_TARGET_LIMIT) break;
        }
    }
}
