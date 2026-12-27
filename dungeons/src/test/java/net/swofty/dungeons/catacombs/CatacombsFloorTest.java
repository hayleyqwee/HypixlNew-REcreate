package net.swofty.dungeons.catacombs;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CatacombsFloorTest {
    @Test
    void entranceIsUnlockedAtCombatFifteenOnlyInNormalMode() {
        assertFalse(CatacombsFloor.ENTRANCE.meetsProgressionRequirements(CatacombsMode.NORMAL, 14, 50, true));
        assertTrue(CatacombsFloor.ENTRANCE.meetsProgressionRequirements(CatacombsMode.NORMAL, 15, 0, false));
        assertFalse(CatacombsFloor.ENTRANCE.meetsProgressionRequirements(CatacombsMode.MASTER, 60, 50, true));
    }

    @ParameterizedTest
    @EnumSource(value = CatacombsFloor.class, names = "ENTRANCE", mode = EnumSource.Mode.EXCLUDE)
    void regularFloorRequiresCombatAndItsListedCatacombsLevel(CatacombsFloor floor) {
        int level = floor.normalRequirement();
        assertFalse(floor.meetsProgressionRequirements(CatacombsMode.NORMAL, 14, level, false));
        assertFalse(floor.meetsProgressionRequirements(CatacombsMode.NORMAL, 15, level - 1, false));
        assertTrue(floor.meetsProgressionRequirements(CatacombsMode.NORMAL, 15, level, false));
    }

    @ParameterizedTest
    @EnumSource(value = CatacombsFloor.class, names = "ENTRANCE", mode = EnumSource.Mode.EXCLUDE)
    void masterFloorAlsoRequiresNormalFloorSevenCompletion(CatacombsFloor floor) {
        int level = floor.masterRequirement();
        assertFalse(floor.meetsProgressionRequirements(CatacombsMode.MASTER, 14, level, true));
        assertFalse(floor.meetsProgressionRequirements(CatacombsMode.MASTER, 15, level - 1, true));
        assertFalse(floor.meetsProgressionRequirements(CatacombsMode.MASTER, 15, level, false));
        assertTrue(floor.meetsProgressionRequirements(CatacombsMode.MASTER, 15, level, true));
    }
}
