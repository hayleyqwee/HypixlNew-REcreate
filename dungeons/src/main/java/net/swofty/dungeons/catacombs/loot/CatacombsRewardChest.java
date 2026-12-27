package net.swofty.dungeons.catacombs.loot;

import net.swofty.dungeons.catacombs.CatacombsFloor;
import net.swofty.dungeons.catacombs.CatacombsMode;
import net.swofty.dungeons.catacombs.run.DungeonRunPhase;

import java.util.Arrays;
import java.util.List;

public enum CatacombsRewardChest {
    WOOD(0),
    GOLD(0),
    DIAMOND(0),
    EMERALD(230),
    OBSIDIAN(270),
    BEDROCK(300);

    private final int requiredScore;

    CatacombsRewardChest(int requiredScore) {
        this.requiredScore = requiredScore;
    }

    public boolean available(CatacombsFloor floor, int score, int classMilestone) {
        return classMilestone >= 2 && unlocked(floor, CatacombsMode.NORMAL, DungeonRunPhase.COMPLETED, 0, score);
    }

    private boolean unlocked(CatacombsFloor floor, CatacombsMode mode, DungeonRunPhase outcome,
                             int reachedBossPhase, int score) {
        if (floor == CatacombsFloor.ENTRANCE) return false;
        if (outcome == DungeonRunPhase.FAILED) {
            return floor == CatacombsFloor.FLOOR_SEVEN && mode == CatacombsMode.MASTER
                    && reachedBossPhase >= 5 && this != BEDROCK;
        }
        if (outcome != DungeonRunPhase.COMPLETED) return false;
        if (floor == CatacombsFloor.FLOOR_SEVEN && mode == CatacombsMode.MASTER) return true;
        return score >= requiredScore && (this != BEDROCK || floor.ordinal() >= CatacombsFloor.FLOOR_FIVE.ordinal());
    }

    public int baseCost(CatacombsFloor floor) {
        int bracket = floor == CatacombsFloor.FLOOR_ONE ? 0
                : floor == CatacombsFloor.FLOOR_TWO ? 1 : 2;
        return switch (this) {
            case WOOD -> 0;
            case GOLD -> new int[]{25_000, 50_000, 100_000}[bracket];
            case DIAMOND -> new int[]{50_000, 100_000, 250_000}[bracket];
            case EMERALD -> new int[]{100_000, 250_000, 500_000}[bracket];
            case OBSIDIAN -> new int[]{250_000, 500_000, 1_000_000}[bracket];
            case BEDROCK -> 2_000_000;
        };
    }

    public static List<CatacombsRewardChest> availableChests(CatacombsFloor floor, int score, int classMilestone) {
        return availableChests(floor, CatacombsMode.NORMAL, DungeonRunPhase.COMPLETED, 0, score, classMilestone);
    }

    public static List<CatacombsRewardChest> availableChests(CatacombsFloor floor, CatacombsMode mode,
                                                            DungeonRunPhase outcome, int reachedBossPhase,
                                                            int score, int classMilestone) {
        if (classMilestone < 2) return List.of();
        return Arrays.stream(values())
                .filter(chest -> chest.unlocked(floor, mode, outcome, reachedBossPhase, score))
                .toList();
    }
}
