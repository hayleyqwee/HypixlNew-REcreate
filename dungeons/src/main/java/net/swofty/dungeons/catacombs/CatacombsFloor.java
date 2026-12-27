package net.swofty.dungeons.catacombs;

import java.util.Arrays;

public enum CatacombsFloor {
    ENTRANCE("Entrance", "The Watcher", CatacombsDungeonSize.TINY, 0, -1),
    FLOOR_ONE("Floor I", "Bonzo", CatacombsDungeonSize.TINY, 1, 24),
    FLOOR_TWO("Floor II", "Scarf", CatacombsDungeonSize.SMALL, 3, 26),
    FLOOR_THREE("Floor III", "The Professor", CatacombsDungeonSize.SMALL, 5, 28),
    FLOOR_FOUR("Floor IV", "Thorn", CatacombsDungeonSize.SMALL, 9, 30),
    FLOOR_FIVE("Floor V", "Livid", CatacombsDungeonSize.MEDIUM_TALL, 14, 32),
    FLOOR_SIX("Floor VI", "Sadan", CatacombsDungeonSize.MEDIUM, 19, 34),
    FLOOR_SEVEN("Floor VII", "The Wither Lords", CatacombsDungeonSize.LARGE, 24, 36);

    public static final int REQUIRED_COMBAT_LEVEL = 15;

    private final String displayName;
    private final String bossName;
    private final CatacombsDungeonSize dungeonSize;
    private final int normalRequirement;
    private final int masterRequirement;

    CatacombsFloor(String displayName, String bossName, CatacombsDungeonSize dungeonSize,
                   int normalRequirement, int masterRequirement) {
        this.displayName = displayName;
        this.bossName = bossName;
        this.dungeonSize = dungeonSize;
        this.normalRequirement = normalRequirement;
        this.masterRequirement = masterRequirement;
    }

    public String displayName() {
        return displayName;
    }

    public String bossName() {
        return bossName;
    }

    public CatacombsDungeonSize dungeonSize() {
        return dungeonSize;
    }

    public int normalRequirement() {
        return normalRequirement;
    }

    public int masterRequirement() {
        return masterRequirement;
    }

    public boolean supports(CatacombsMode mode) {
        return mode == CatacombsMode.NORMAL || masterRequirement >= 0;
    }

    public int requirement(CatacombsMode mode) {
        if (mode == CatacombsMode.MASTER && masterRequirement < 0) {
            throw new IllegalArgumentException(displayName + " does not support Master Mode");
        }
        return mode == CatacombsMode.MASTER ? masterRequirement : normalRequirement;
    }

    public boolean meetsProgressionRequirements(CatacombsMode mode, int combatLevel, int catacombsLevel,
                                                 boolean completedNormalFloorSeven) {
        return supports(mode) && combatLevel >= REQUIRED_COMBAT_LEVEL && catacombsLevel >= requirement(mode)
                && (mode != CatacombsMode.MASTER || completedNormalFloorSeven);
    }

    public int secretScoreThresholdPercent(CatacombsMode mode) {
        if (mode == CatacombsMode.MASTER) return 100;
        return switch (this) {
            case FLOOR_ONE -> 30;
            case FLOOR_TWO -> 40;
            case FLOOR_THREE -> 50;
            case FLOOR_FOUR -> 60;
            case FLOOR_FIVE -> 70;
            case FLOOR_SIX -> 85;
            case ENTRANCE, FLOOR_SEVEN -> 100;
        };
    }

    public static CatacombsFloor byNumber(int floor) {
        return Arrays.stream(values())
                .filter(value -> value.ordinal() == floor)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown Catacombs floor " + floor));
    }
}
