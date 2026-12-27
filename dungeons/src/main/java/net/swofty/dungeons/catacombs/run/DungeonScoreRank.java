package net.swofty.dungeons.catacombs.run;

public enum DungeonScoreRank {
    S_PLUS("S+", 300),
    S("S", 270),
    A("A", 230),
    B("B", 160),
    C("C", 100),
    D("D", 0),
    NONE("", 0);

    private final String displayName;
    private final int minimumScore;

    DungeonScoreRank(String displayName, int minimumScore) {
        this.displayName = displayName;
        this.minimumScore = minimumScore;
    }

    public String displayName() {
        return displayName;
    }

    public int minimumScore() {
        return minimumScore;
    }

    public static DungeonScoreRank fromScore(int score) {
        for (DungeonScoreRank rank : values()) {
            if (score >= rank.minimumScore) return rank;
        }
        return NONE;
    }
}
