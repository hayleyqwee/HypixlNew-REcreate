package net.swofty.type.skyblockgeneric.event.actions.player.mobdamage;

import net.minestom.server.event.entity.projectile.ProjectileCollideWithEntityEvent;
import net.swofty.commons.skyblock.statistics.ItemStatistic;
import net.swofty.commons.skyblock.statistics.ItemStatistics;
import net.swofty.type.generic.event.EventNodes;
import net.swofty.type.generic.event.HypixelEventClass;
import net.swofty.type.generic.event.phase.EventPhase;
import net.swofty.type.generic.event.phase.PhasedEvent;
import net.swofty.type.skyblockgeneric.entity.ArrowEntityImpl;
import net.swofty.type.skyblockgeneric.entity.mob.SkyBlockMob;
import net.swofty.type.skyblockgeneric.event.actions.item.ActionUseBow;
import net.swofty.type.skyblockgeneric.event.actions.item.ActionUseShortBow;
import net.swofty.type.skyblockgeneric.hunting.AttributeEffectService;
import net.swofty.type.skyblockgeneric.item.SkyBlockItem;
import net.swofty.type.skyblockgeneric.item.handlers.pet.abstr.PetEvent;
import net.swofty.type.skyblockgeneric.item.updater.PlayerItemOrigin;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;
import net.swofty.type.skyblockgeneric.user.statistics.PlayerStatistics;
import net.swofty.type.skyblockgeneric.utility.AttackService;

import java.util.Comparator;
import java.util.Map;

public class PlayerActionArrowDamageMob implements HypixelEventClass {
    private static final double JUJU_SPLASH_RADIUS = 3;
    private static final int JUJU_SECONDARY_TARGETS = 2;
    private static final double RUNAAN_SIDE_DAMAGE_MULTIPLIER = 0.4;

    @PhasedEvent(node = EventNodes.ALL, requireDataLoaded = false, phase = EventPhase.GAMEPLAY)
    public void run(ProjectileCollideWithEntityEvent event) {
        ArrowEntityImpl arrow;
        if (event.getEntity() instanceof ArrowEntityImpl arrowEntity)
            arrow = arrowEntity;
        else return;

        SkyBlockMob collidedWith;
        if (event.getTarget() instanceof SkyBlockMob mob)
            collidedWith = mob;
        else return;

        SkyBlockPlayer shooter;
        if (arrow.getShooter() instanceof SkyBlockPlayer player)
            shooter = player;
        else return;

        var instance = collidedWith.getInstance();
        var impact = collidedWith.getPosition();
        if (!damageMob(arrow, shooter, collidedWith) || !arrow.isJujuShot() || instance == null) return;

        instance.getNearbyEntities(impact, JUJU_SPLASH_RADIUS).stream()
                .filter(SkyBlockMob.class::isInstance)
                .map(SkyBlockMob.class::cast)
                .filter(target -> target != collidedWith && !target.isDead() && !target.isRemoved())
                .sorted(Comparator.comparingDouble(target -> target.getPosition().distanceSquared(impact)))
                .limit(JUJU_SECONDARY_TARGETS)
                .forEach(target -> damageMob(arrow, shooter, target));
    }

    private boolean damageMob(ArrowEntityImpl arrow, SkyBlockPlayer shooter, SkyBlockMob collidedWith) {
        SkyBlockItem arrowItem = arrow.getArrowItem();
        ItemStatistics entityStats = collidedWith.getStatistics();
        ItemStatistics playerStats = shooter.getStatistics().allStatistics(shooter, collidedWith);

        // Add the arrow's statistics to the player's statistics
        if (arrowItem != null) playerStats = ItemStatistics.add(playerStats, arrowItem.getAttributeHandler().getStatistics());

        var terminatorProfile = arrow.getTerminatorProfile();
        Map.Entry<Double, Boolean> hit = terminatorProfile == null
                ? PlayerStatistics.runPrimaryDamageFormula(playerStats, entityStats)
                : PlayerStatistics.runPrimaryDamageFormula(playerStats, entityStats,
                        playerStats.getOverall(ItemStatistic.CRITICAL_CHANCE) / 4);
        double damage = hit.getKey() * AttributeEffectService.outgoingDamageMultiplier(shooter.getHuntingData(), collidedWith, true);
        if (arrow.isRunaanSideShot()) damage *= RUNAAN_SIDE_DAMAGE_MULTIPLIER;
        boolean critical = hit.getValue();

        float damageAmount = (float) damage;
        String hurricaneBowId = arrow.getHurricaneBowId();
        boolean canCreditHurricaneKill = hurricaneBowId != null && !collidedWith.isDead();
        if (!AttackService.applyHit(shooter, collidedWith, damageAmount, critical)) return false;
        if (terminatorProfile != null) ActionUseShortBow.creditSalvationHit(shooter, terminatorProfile);
        if (canCreditHurricaneKill && collidedWith.isDead()) {
            ActionUseBow.creditHurricaneKill(shooter, hurricaneBowId);
        }

        double ferocity = playerStats.getOverall(ItemStatistic.FEROCITY);
        AttackService.scheduleExtraHits(shooter, collidedWith, damageAmount, critical, ferocity);

        SkyBlockItem mainHandItem = PlayerItemOrigin.getFromCache(shooter.getUuid()).get(PlayerItemOrigin.MAIN_HAND);
        SkyBlockItem pet = shooter.getPetData().getEnabledPet();
        shooter.getPetData().dispatch(new PetEvent.RangedDamageDealt(shooter, pet, collidedWith, mainHandItem, damageAmount));
        return true;
    }
}
