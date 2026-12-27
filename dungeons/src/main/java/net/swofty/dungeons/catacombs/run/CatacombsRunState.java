package net.swofty.dungeons.catacombs.run;

import net.swofty.dungeons.catacombs.blessing.BlessingSet;
import net.swofty.dungeons.catacombs.blessing.BlessingType;
import net.swofty.dungeons.catacombs.CatacombsFloor;
import net.swofty.dungeons.catacombs.CatacombsMode;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

public final class CatacombsRunState {
    private final CatacombsRunConfig config;
    private final InstantSource clock;
    private final Instant startedAt;
    private final Map<Integer, DungeonRoomState> rooms = new HashMap<>();
    private final BlessingSet blessings = new BlessingSet();
    private DungeonRunPhase phase = DungeonRunPhase.START_ROOM;
    private int deaths;
    private int crypts;
    private int completedRooms;
    private int secretsFound;
    private int failedPuzzles;
    private boolean spiritPetFirstDeathReduction;
    private Instant finishedAt;

    private CatacombsRunState(CatacombsRunConfig config, InstantSource clock) {
        this.config = config;
        this.clock = clock;
        this.startedAt = clock.instant();
        for (int room = 0; room < config.totalRooms(); room++) {
            rooms.put(room, DungeonRoomState.UNDISCOVERED);
        }
    }

    public static CatacombsRunState start(CatacombsRunConfig config) {
        return start(config, Clock.systemUTC());
    }

    static CatacombsRunState start(CatacombsRunConfig config, InstantSource clock) {
        return new CatacombsRunState(config, clock);
    }

    public CatacombsRunConfig config() {
        return config;
    }

    public DungeonRunPhase phase() {
        return phase;
    }

    public int deaths() {
        return deaths;
    }

    public int crypts() {
        return crypts;
    }

    public int completedRooms() {
        return completedRooms;
    }

    public int secretsFound() {
        return secretsFound;
    }

    public int failedPuzzles() {
        return failedPuzzles;
    }

    public Map<Integer, DungeonRoomState> rooms() {
        return Map.copyOf(rooms);
    }

    public BlessingSet blessings() {
        return blessings;
    }

    public Duration elapsed() {
        return Duration.between(startedAt, finishedAt == null ? clock.instant() : finishedAt);
    }

    public CatacombsRunState enterClearing() {
        phase = DungeonRunPhase.CLEARING;
        return this;
    }

    public CatacombsRunState enterBloodRoom() {
        phase = DungeonRunPhase.BLOOD_ROOM;
        return this;
    }

    public CatacombsRunState enterBoss() {
        phase = DungeonRunPhase.BOSS;
        return this;
    }

    public CatacombsRunState complete() {
        phase = DungeonRunPhase.COMPLETED;
        finishedAt = clock.instant();
        return this;
    }

    public CatacombsFloor floor() {
        return config.floor().floor();
    }

    public CatacombsMode mode() {
        return config.floor().mode();
    }

    public Map<java.util.UUID, net.swofty.dungeons.catacombs.classes.DungeonClassType> partyClasses() {
        return config.partyClasses();
    }

    public boolean isCompleted() {
        return phase == DungeonRunPhase.COMPLETED;
    }

    public CatacombsRunState fail() {
        phase = DungeonRunPhase.FAILED;
        finishedAt = clock.instant();
        return this;
    }

    public CatacombsRunState markRoom(int roomId, DungeonRoomState state) {
        DungeonRoomState previous = rooms.put(roomId, state);
        if (previous != DungeonRoomState.COMPLETED && state == DungeonRoomState.COMPLETED) {
            completedRooms++;
        }
        return this;
    }

    public CatacombsRunState recordDeath(boolean spiritPetReduced) {
        if (deaths == 0) spiritPetFirstDeathReduction = spiritPetReduced;
        deaths++;
        return this;
    }

    public CatacombsRunState recordCrypt() {
        crypts++;
        return this;
    }

    public CatacombsRunState recordSecret() {
        secretsFound++;
        return this;
    }

    public CatacombsRunState failPuzzle(int roomId) {
        failedPuzzles++;
        markRoom(roomId, DungeonRoomState.FAILED);
        return this;
    }

    public CatacombsRunState addBlessing(BlessingType type, int level) {
        blessings.add(type, level);
        return this;
    }

    public DungeonScoreBreakdown score() {
        return new DungeonScoreBreakdown(skillScore(), explorationScore(), speedScore(), bonusScore());
    }

    public Map<String, Integer> scoreTrace() {
        Map<String, Integer> trace = new HashMap<>();
        trace.put("deaths", deaths);
        trace.put("failedPuzzles", failedPuzzles);
        trace.put("completedRooms", completedRooms);
        trace.put("totalRooms", config.totalRooms());
        trace.put("secretsFound", secretsFound);
        trace.put("totalSecrets", config.totalSecrets());
        trace.put("crypts", crypts);
        trace.put("elapsedSeconds", (int) elapsed().toSeconds());
        trace.put("speedScoreSeconds", config.floor().rules().speedScoreSeconds());
        trace.put("skill", skillScore());
        trace.put("exploration", explorationScore());
        trace.put("speed", speedScore());
        trace.put("bonus", bonusScore());
        trace.put("total", score().total());
        return Map.copyOf(trace);
    }

    public Map<DungeonRunPhase, Boolean> progressionTrace() {
        Map<DungeonRunPhase, Boolean> trace = new EnumMap<>(DungeonRunPhase.class);
        for (DungeonRunPhase value : DungeonRunPhase.values()) {
            trace.put(value, hasReached(value));
        }
        return Map.copyOf(trace);
    }

    private boolean hasReached(DungeonRunPhase value) {
        if (phase == DungeonRunPhase.FAILED) {
            return value != DungeonRunPhase.COMPLETED;
        }
        return value.ordinal() <= phase.ordinal();
    }

    private int skillScore() {
        int deathPenalty = deaths * 2;
        if (spiritPetFirstDeathReduction && deaths > 0) {
            deathPenalty--;
        }
        int roomPoints = (int) Math.floor(80 * ratio(completedRooms, config.totalRooms()));
        return clamp(20 + roomPoints - deathPenalty - failedPuzzles * 10, 20, 100);
    }

    private int explorationScore() {
        int roomPoints = (int) Math.floor(60 * ratio(completedRooms, config.totalRooms()));
        int threshold = config.floor().floor().secretScoreThresholdPercent(config.floor().mode());
        int secretPoints = config.totalSecrets() <= 0 ? 40 :
                (int) Math.min(40, 4_000L * secretsFound / ((long) threshold * config.totalSecrets()));
        return roomPoints + secretPoints;
    }

    private int speedScore() {
        int target = config.floor().rules().speedScoreSeconds();
        long elapsedSeconds = elapsed().toSeconds();
        if (elapsedSeconds <= target) {
            return 100;
        }
        long percentOver = (elapsedSeconds - target) * 100 / target;
        return (int) Math.max(0, 100 - speedPenalty(percentOver));
    }

    private int bonusScore() {
        return clamp(Math.min(5, crypts), 0, config.floor().rules().bonusScoreCap());
    }

    private long speedPenalty(long percentOver) {
        return Math.min(percentOver, 20) / 2
                + speedBand(percentOver, 20, 20) / 4
                + speedBand(percentOver, 40, 10) / 5
                + speedBand(percentOver, 50, 10) / 6
                + Math.max(0, percentOver - 60) / 7;
    }

    private long speedBand(long percentOver, int bandStart, int bandSize) {
        return Math.min(bandSize, Math.max(0, percentOver - bandStart));
    }

    private double ratio(int current, int total) {
        if (total <= 0) {
            return 1;
        }
        return Math.min(1, Math.max(0, (double) current / total));
    }

    private int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
