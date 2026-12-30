package net.swofty.type.skyblockgeneric.user.island;

import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;
import net.swofty.type.skyblockgeneric.user.ProfileMode;

import java.util.List;
import java.util.UUID;

public record IslandLifecycleContext(
        SkyBlockIsland island,
        boolean coop,
        List<SkyBlockPlayer> onlineMembers,
        List<UUID> memberProfiles) {
    public UUID profileId() {
        return island.getProfileID();
    }

    public ProfileMode profileMode() {
        return island.getProfileMode();
    }
}
