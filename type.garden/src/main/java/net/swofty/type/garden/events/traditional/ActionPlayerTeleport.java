package net.swofty.type.garden.events.traditional;

import net.minestom.server.event.player.PlayerSpawnEvent;
import net.swofty.commons.ServerType;
import net.swofty.type.garden.user.SkyBlockGarden;
import net.swofty.type.generic.event.EventNodes;
import net.swofty.type.generic.event.HypixelEventClass;
import net.swofty.type.generic.event.phase.EventPhase;
import net.swofty.type.generic.event.phase.PhasedEvent;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;
import org.tinylog.Logger;

import java.util.UUID;

public class ActionPlayerTeleport implements HypixelEventClass {
    @PhasedEvent(node = EventNodes.PLAYER, requireDataLoaded = false, phase = EventPhase.POST_SPAWN)
    public void run(PlayerSpawnEvent event) {
        SkyBlockPlayer player = (SkyBlockPlayer) event.getPlayer();
        if (!event.isFirstSpawn()) {
            return;
        }
        UUID profileId = player.getSkyblockDataHandler().getCurrentProfileId();
        SkyBlockGarden garden = SkyBlockGarden.getOrCreate(profileId);
        garden.teleport(player).exceptionally(throwable -> {
            Logger.error(throwable, "Failed to enter Garden for {}", player.getUuid());
            if (player.isOnline() && player.getSkyblockDataHandler() != null
                    && profileId.equals(player.getSkyblockDataHandler().getCurrentProfileId())) {
                player.sendTo(ServerType.SKYBLOCK_ISLAND);
            }
            return null;
        });
    }
}
