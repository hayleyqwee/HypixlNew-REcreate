package net.swofty.dungeons.catacombs.run;

import net.swofty.dungeons.catacombs.CatacombsAPI;
import net.swofty.dungeons.catacombs.CatacombsFloor;
import net.swofty.dungeons.catacombs.CatacombsMode;
import net.swofty.dungeons.catacombs.classes.DungeonClassType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CatacombsRunStateTest {
    @ParameterizedTest
    @CsvSource({
            "FLOOR_ONE, NORMAL, 30", "FLOOR_TWO, NORMAL, 40", "FLOOR_THREE, NORMAL, 50",
            "FLOOR_FOUR, NORMAL, 60", "FLOOR_FIVE, NORMAL, 70", "FLOOR_SIX, NORMAL, 85",
            "FLOOR_SEVEN, NORMAL, 100", "FLOOR_ONE, MASTER, 100"
    })
    void secretPointsMaxOutAtTheFloorThreshold(CatacombsFloor floor, CatacombsMode mode, int threshold) {
        var run = startRun(floor, mode, 5, 100);
        run.markRoom(0, DungeonRoomState.COMPLETED);
        for (int found = 1; found < threshold; found++) run.recordSecret();

        assertEquals(threshold == 30 ? 50 : 51, run.score().exploration());
        run.recordSecret();
        assertEquals(52, run.score().exploration());
        for (int found = threshold; found < 100; found++) run.recordSecret();
        assertEquals(52, run.score().exploration());
    }

    @Test
    void scoreUsesCompletedRoomsAndRoundsExploreComponentsSeparately() {
        var run = startRun(CatacombsFloor.FLOOR_SEVEN, CatacombsMode.NORMAL, 7, 7);
        assertEquals(20, run.score().skill());
        run.markRoom(0, DungeonRoomState.COMPLETED).recordSecret();

        assertEquals(31, run.score().skill());
        assertEquals(13, run.score().exploration());
    }

    @Test
    void spiritReducesOnlyTheFirstDeathPenalty() {
        var run = startRun(CatacombsFloor.FLOOR_ONE, CatacombsMode.NORMAL, 5, 10);
        for (int room = 0; room < 4; room++) run.markRoom(room, DungeonRoomState.COMPLETED);
        run.failPuzzle(4).recordDeath(false).recordDeath(true);
        assertEquals(70, run.score().skill());

        var spiritFirst = startRun(CatacombsFloor.FLOOR_ONE, CatacombsMode.NORMAL, 5, 10);
        for (int room = 0; room < 4; room++) spiritFirst.markRoom(room, DungeonRoomState.COMPLETED);
        spiritFirst.failPuzzle(4).recordDeath(true).recordDeath(true);
        assertEquals(71, spiritFirst.score().skill());
    }

    @Test
    void secretsDoNotAwardBonusPointsAndCryptsAreCappedAtFive() {
        var run = startRun(CatacombsFloor.FLOOR_SEVEN, CatacombsMode.NORMAL, 5, 10);
        for (int i = 0; i < 10; i++) run.recordSecret();
        assertEquals(0, run.score().bonus());
        for (int i = 0; i < 6; i++) run.recordCrypt();
        assertEquals(5, run.score().bonus());
    }

    @ParameterizedTest
    @CsvSource({
            "FLOOR_ONE, NORMAL, 600", "FLOOR_FOUR, NORMAL, 720", "FLOOR_FIVE, NORMAL, 600",
            "FLOOR_SIX, NORMAL, 720", "FLOOR_SEVEN, NORMAL, 840", "FLOOR_ONE, MASTER, 480",
            "FLOOR_FIVE, MASTER, 480", "FLOOR_SIX, MASTER, 600", "FLOOR_SEVEN, MASTER, 840"
    })
    void fullSpeedScoreTimeLimitMatchesEachFloor(CatacombsFloor floor, CatacombsMode mode, int seconds) {
        assertEquals(seconds, CatacombsAPI.floor(floor, mode).rules().speedScoreSeconds());
    }

    @ParameterizedTest
    @CsvSource({"600, 100", "611, 100", "612, 99", "670, 95", "720, 90", "840, 85", "901, 83", "1002, 81"})
    void speedPenaltyUsesFullStepsInEachBand(int seconds, int speedScore) {
        var clock = new AtomicReference<>(Instant.EPOCH);
        var run = CatacombsRunState.start(config(CatacombsFloor.FLOOR_ONE, CatacombsMode.NORMAL, 5, 10),
                clock::get);
        clock.set(Instant.EPOCH.plusSeconds(seconds));
        run.complete();
        clock.set(Instant.EPOCH.plusSeconds(seconds + 120));
        assertEquals(speedScore, run.score().speed());
    }

    private static CatacombsRunState startRun(CatacombsFloor floor, CatacombsMode mode, int rooms, int secrets) {
        return CatacombsAPI.startRun(config(floor, mode, rooms, secrets));
    }

    private static CatacombsRunConfig config(CatacombsFloor floor, CatacombsMode mode, int rooms, int secrets) {
        return new CatacombsRunConfig(CatacombsAPI.floor(floor, mode),
                Map.of(UUID.randomUUID(), DungeonClassType.MAGE, UUID.randomUUID(), DungeonClassType.TANK),
                rooms, secrets);
    }
}
