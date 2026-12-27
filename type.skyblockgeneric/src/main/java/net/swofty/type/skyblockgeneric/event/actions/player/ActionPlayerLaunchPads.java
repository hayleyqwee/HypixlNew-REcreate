package net.swofty.type.skyblockgeneric.event.actions.player;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.entity.EntityType;
import net.minestom.server.entity.LivingEntity;
import net.minestom.server.event.player.PlayerMoveEvent;
import net.minestom.server.network.packet.server.play.ParticlePacket;
import net.minestom.server.particle.Particle;
import net.minestom.server.timer.TaskSchedule;
import net.swofty.commons.ServerType;
import net.swofty.commons.StringUtility;
import net.swofty.commons.UnderstandableProxyServer;
import net.swofty.commons.text.Text;
import net.swofty.proxyapi.ProxyInformation;
import net.swofty.type.generic.event.EventNodes;
import net.swofty.type.generic.event.HypixelEventClass;
import net.swofty.type.generic.event.phase.EventPhase;
import net.swofty.type.generic.event.phase.PhasedEvent;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;
import net.swofty.type.skyblockgeneric.utility.LaunchPads;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

public class ActionPlayerLaunchPads implements HypixelEventClass {
    private static final Set<UUID> notifiedPlayers = ConcurrentHashMap.newKeySet();

    @PhasedEvent(node = EventNodes.PLAYER, requireDataLoaded = true, isAsync = true, phase = EventPhase.GAMEPLAY)
    public void run(PlayerMoveEvent event) {
        SkyBlockPlayer player = (SkyBlockPlayer) event.getPlayer();

        LaunchPads pad;
        try {
            pad = LaunchPads.getLaunchPadInRange(player.getPosition(), 2);
        } catch (ExceptionInInitializerError err) {
            return;
        }

        if (pad == null) {
            notifiedPlayers.remove(player.getUuid());
            return;
        }

        if (player.isInLaunchpad()) return;
        player.setInLaunchpad(true);

        boolean accepted = pad.getShouldAllow().apply(player);
        Text rejectionMessage = Text.parse(pad.getRejectionMessage());
        if (!accepted && player.getRank().isStaff()) {
            accepted = true;
            player.getLogHandler().debug("As a staff member, you have bypassed the launchpad requirement.");
        }

        player.sendPacket(new ParticlePacket(
                Particle.EXPLOSION, false, false,
                (float) player.getPosition().x(), (float) player.getPosition().y(), (float) player.getPosition().z(),
                0, 0, 0, 0, 1
        ));
        player.playSound(Sound.sound(Key.key("entity.generic.explode"), Sound.Source.PLAYER, 1, 1));

        ServerType targetServerType = pad.getTargetServerType();
        if (pad.getServerType() != targetServerType) {
            ProxyInformation proxyInfo = new ProxyInformation();
            List<UnderstandableProxyServer> informations = proxyInfo.getServerInformation(targetServerType).join();
            if (informations.isEmpty()) {
                accepted = false;
                rejectionMessage = Text.of("<c>There are no {} servers available at the moment. Please try again later.",
                        StringUtility.toNormalCase(targetServerType.name()));
            }
        }

        if (!accepted) {
            player.setVelocity(player.getPosition().direction().mul(-30).withY(5));
            player.sendMessage(rejectionMessage);
            player.setInLaunchpad(false);
            return;
        }

        Pos start = player.getPosition();
        Pos dest = pad.getDestination();
        player.playSound(Sound.sound(Key.key("entity.firework_rocket.launch"), Sound.Source.PLAYER, 1, 1));

        double dist = start.distance(dest);
        int steps = Math.max(20, Math.min(45, (int) Math.round(dist * 0.7)));
        double arcHeight = Math.max(6.0, Math.min(18.0, dist * 0.25));
        double peakY = Math.max(start.y(), dest.y()) + arcHeight;

        List<Pos> path = new ArrayList<>(steps + 1);
        for (int i = 0; i <= steps; i++) {
            double t = (double) i / steps;
            double oneMinusT = 1.0 - t;
            double x = start.x() + (dest.x() - start.x()) * t;
            double z = start.z() + (dest.z() - start.z()) * t;
            double midY = peakY * 2.0 - 0.5 * (start.y() + dest.y());
            double y = oneMinusT * oneMinusT * start.y() + 2 * oneMinusT * t * midY + t * t * dest.y();
            path.add(new Pos(x, y, z, start.yaw(), start.pitch()));
        }

        var inst = player.getInstance();
        if (inst == null) {
            player.setInLaunchpad(false);
            return;
        }

        LivingEntity armorStand = new LivingEntity(EntityType.ARMOR_STAND);
        armorStand.getEntityMeta().setInvisible(true);
        armorStand.setNoGravity(true);
        armorStand.setHasPhysics(false);

        MinecraftServer.getSchedulerManager().scheduleNextTick(() -> {
            if (!player.isOnline() || player.getInstance() != inst) {
                player.setInLaunchpad(false);
                return;
            }
            armorStand.setInstance(inst, start).join();
            armorStand.addPassenger(player);

            AtomicInteger index = new AtomicInteger(1);
            MinecraftServer.getSchedulerManager().submitTask(() -> {
                if (!player.isOnline() || player.getInstance() != inst) {
                    try { armorStand.remove(); } catch (Exception ignored) {}
                    player.setInLaunchpad(false);
                    return TaskSchedule.stop();
                }

                int i = index.getAndIncrement();
                if (i >= path.size()) {
                    try { armorStand.removePassenger(player); } catch (Exception ignored) {}
                    notifiedPlayers.remove(player.getUuid());

                    if (pad.getServerType() == targetServerType) {
                        try { armorStand.remove(); } catch (Exception ignored) {}
                        Pos landing = dest.withView(player.getPosition().yaw(), player.getPosition().pitch());
                        player.setVelocity(Vec.ZERO);
                        player.teleport(landing);
                        MinecraftServer.getSchedulerManager().buildTask(() -> {
                            if (player.isOnline()) player.setInLaunchpad(false);
                        }).delay(TaskSchedule.tick(15)).schedule();
                    } else {
                        player.setInLaunchpad(false);
                        pad.getAfterFinished().accept(player);
                        MinecraftServer.getSchedulerManager().buildTask(() -> {
                            if (player.isOnline() && player.getInstance() == inst) {
                                player.teleport(start);
                                player.sendMessage("<c>Failed to connect to the server. You have been teleported back.");
                            }
                            try { armorStand.remove(); } catch (Exception ignored) {}
                        }).delay(TaskSchedule.seconds(2)).schedule();
                    }
                    return TaskSchedule.stop();
                }

                armorStand.teleport(path.get(i));
                return TaskSchedule.tick(1);
            });
        });
    }
}