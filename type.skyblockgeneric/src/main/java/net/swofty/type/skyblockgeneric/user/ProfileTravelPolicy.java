package net.swofty.type.skyblockgeneric.user;

import net.swofty.commons.ServerType;

public final class ProfileTravelPolicy {
    private ProfileTravelPolicy() {}

    public static boolean allowsCrossLocationTravel(ProfileMode mode, ServerType destination) {
        return mode != ProfileMode.STRANDED || destination == ServerType.SKYBLOCK_ISLAND
                || destination == ServerType.SKYBLOCK_GARDEN || !destination.isSkyBlock();
    }
}
