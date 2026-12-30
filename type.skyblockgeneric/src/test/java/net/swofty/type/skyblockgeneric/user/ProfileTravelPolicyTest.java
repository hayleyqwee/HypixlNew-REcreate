package net.swofty.type.skyblockgeneric.user;

import net.swofty.commons.ServerType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProfileTravelPolicyTest {
    @Test
    void strandedCannotTravelAcrossLocations() {
        assertFalse(ProfileTravelPolicy.allowsCrossLocationTravel(ProfileMode.STRANDED, ServerType.SKYBLOCK_HUB));
    }

    @Test
    void classicKeepsExistingTravel() {
        assertTrue(ProfileTravelPolicy.allowsCrossLocationTravel(ProfileMode.CLASSIC, ServerType.SKYBLOCK_HUB));
    }
}
