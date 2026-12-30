package net.swofty.type.skyblockgeneric.event.actions.player;

import net.kyori.adventure.sound.Sound;
import net.minestom.server.MinecraftServer;
import net.minestom.server.event.player.PlayerMoveEvent;
import net.minestom.server.instance.block.Block;
import net.minestom.server.sound.SoundEventKeys;
import net.swofty.commons.ServerType;
import net.swofty.type.generic.HypixelConst;
import net.swofty.type.generic.event.EventNodes;
import net.swofty.type.generic.event.HypixelEventClass;
import net.swofty.type.generic.event.phase.EventPhase;
import net.swofty.type.generic.event.phase.PhasedEvent;
import net.swofty.type.skyblockgeneric.mission.MissionData;
import net.swofty.type.skyblockgeneric.mission.MissionSet;
import net.swofty.type.skyblockgeneric.mission.missions.MissionUseTeleporter;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;
import net.swofty.type.skyblockgeneric.user.ProfileTravelPolicy;
import net.swofty.type.skyblockgeneric.utility.WarpPortal;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class ActionPlayerTravel implements HypixelEventClass {
    public static List<UUID> delay = new ArrayList<>();

    @PhasedEvent(node = EventNodes.PLAYER, requireDataLoaded = true, phase = EventPhase.GAMEPLAY)
    public void run(PlayerMoveEvent event) {
        final SkyBlockPlayer player = (SkyBlockPlayer) event.getPlayer();

        if (event.isCancelled() || delay.contains(player.getUuid())) return;
        var destination = event.getNewPosition();
        var instance = player.getInstance();
        if (instance == null || !instance.isChunkLoaded(destination)) return;

        Block block = instance.getBlock(destination);
        if (block.compare(Block.NETHER_PORTAL)) {
            ServerType target = HypixelConst.getTypeLoader().getType() == ServerType.SKYBLOCK_HUB
                    ? ServerType.SKYBLOCK_DUNGEON_HUB : ServerType.SKYBLOCK_HUB;
            if (!ProfileTravelPolicy.allowsCrossLocationTravel(player.getProfileMode(), target)) {
                event.setCancelled(true);
                return;
            }
            startDelay(player.getUuid());
            MissionData data = player.getMissionData();

            if (!MissionSet.GETTING_STARTED.hasCompleted(player)
                    && !data.isCurrentlyActive(MissionUseTeleporter.class)
            ) {
                player.sendMessage("<c>You must complete your starting missions!");
                return;
            }

            player.sendTo(target);
            return;
        }

        if (block.compare(Block.END_PORTAL)) {
            startDelay(player.getUuid());
            player.sendTo(ServerType.SKYBLOCK_ISLAND);
            return;
        }

        for (var warp : WarpPortal.getWarpPortals()) {
            if (destination.distanceSquared(warp.vector().asPos()) < 2) {
                startDelay(player.getUuid());
                player.teleport(warp.pos());
                player.playSound(
                        Sound.sound(
                                SoundEventKeys.ENTITY_ENDERMAN_TELEPORT.key(),
                                Sound.Source.PLAYER,
                                1f, 1f
                        )
                );
                player.sendMessage("<d>Warped to <b>{}<d>!", warp.text());
                return;
            }
        }
    }

    private static void startDelay(UUID playerId) {
        delay.add(playerId);
        MinecraftServer.getSchedulerManager().buildTask(() -> delay.remove(playerId))
                .delay(Duration.ofMillis(500))
                .schedule();
    }
}
