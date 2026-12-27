package net.swofty.dungeons.catacombs.loot;

import net.swofty.dungeons.catacombs.CatacombsFloor;
import net.swofty.dungeons.catacombs.CatacombsMode;
import net.swofty.dungeons.catacombs.run.DungeonRunPhase;
import net.swofty.dungeons.catacombs.run.DungeonScoreRank;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;

import static net.swofty.dungeons.catacombs.CatacombsFloor.*;
import static net.swofty.dungeons.catacombs.CatacombsMode.MASTER;
import static net.swofty.dungeons.catacombs.CatacombsMode.NORMAL;
import static net.swofty.dungeons.catacombs.loot.CatacombsRewardChest.*;
import static net.swofty.dungeons.catacombs.run.DungeonRunPhase.*;
import static org.junit.jupiter.api.Assertions.assertEquals;

class CatacombsRewardChestTest {
    private static final List<CatacombsRewardChest> ALL = List.of(CatacombsRewardChest.values());

    @ParameterizedTest
    @CsvSource({"-1,NONE", "0,D", "39,D", "99,D", "100,C", "159,C", "160,B", "229,B",
            "230,A", "269,A", "270,S", "299,S", "300,S_PLUS"})
    void ranksUseInclusiveThresholds(int score, DungeonScoreRank expected) {
        assertEquals(expected, DungeonScoreRank.fromScore(score));
    }

    @Test
    void entranceHasNoChests() {
        assertEquals(List.of(), availableChests(ENTRANCE, 305, 2));
    }

    @ParameterizedTest
    @CsvSource({"0,3", "229,3", "230,4", "269,4", "270,5", "299,5", "300,6"})
    void normalCompletionUsesScoreThresholds(int score, int chestCount) {
        assertEquals(ALL.subList(0, chestCount), availableChests(FLOOR_FIVE, score, 2));
    }

    @Test
    void bedrockRequiresAtLeastFloorFive() {
        assertEquals(ALL.subList(0, 5), availableChests(FLOOR_FOUR, 305, 2));
    }

    @Test
    void classMilestoneTwoIsRequiredToOpenChests() {
        assertEquals(List.of(), availableChests(FLOOR_FIVE, 305, 1));
        assertEquals(ALL, availableChests(FLOOR_FIVE, 305, 2));
    }

    @Test
    void otherFloorsRequireBossCompletion() {
        assertEquals(List.of(), availableChests(FLOOR_FIVE, NORMAL, BOSS, 1, 305, 2));
        assertEquals(List.of(), availableChests(FLOOR_FIVE, NORMAL, FAILED, 1, 305, 2));
    }

    @ParameterizedTest
    @CsvSource({"NORMAL,BOSS,1,305,0", "NORMAL,FAILED,0,305,0", "NORMAL,FAILED,1,305,0", "MASTER,FAILED,2,305,0",
            "NORMAL,FAILED,3,0,0", "MASTER,FAILED,4,0,0", "MASTER,FAILED,5,0,5",
            "NORMAL,COMPLETED,4,0,3", "NORMAL,COMPLETED,4,300,6", "MASTER,COMPLETED,5,0,6"})
    void floorSevenUsesReachedBossPhase(CatacombsMode mode, DungeonRunPhase outcome,
                                        int reachedBossPhase, int score, int chestCount) {
        assertEquals(ALL.subList(0, chestCount), availableChests(FLOOR_SEVEN, mode, outcome, reachedBossPhase, score, 2));
    }

    @ParameterizedTest
    @CsvSource({"FLOOR_ONE,25000,50000,100000,250000", "FLOOR_TWO,50000,100000,250000,500000",
            "FLOOR_THREE,100000,250000,500000,1000000", "FLOOR_SEVEN,100000,250000,500000,1000000"})
    void basePriceDependsOnFloor(CatacombsFloor floor, int gold, int diamond, int emerald, int obsidian) {
        assertEquals(0, WOOD.baseCost(floor));
        assertEquals(gold, GOLD.baseCost(floor));
        assertEquals(diamond, DIAMOND.baseCost(floor));
        assertEquals(emerald, EMERALD.baseCost(floor));
        assertEquals(obsidian, OBSIDIAN.baseCost(floor));
        assertEquals(2_000_000, BEDROCK.baseCost(FLOOR_FIVE));
    }
}
