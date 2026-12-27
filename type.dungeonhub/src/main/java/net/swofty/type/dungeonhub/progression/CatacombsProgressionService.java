package net.swofty.type.dungeonhub.progression;

import net.swofty.dungeons.catacombs.run.CatacombsRunState;
import net.swofty.type.skyblockgeneric.data.SkyBlockDataHandler;
import net.swofty.type.skyblockgeneric.data.datapoints.DatapointCatacombs;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;

import java.util.HashSet;

public final class CatacombsProgressionService {
    private CatacombsProgressionService() {}

    public static boolean recordCompletedRun(SkyBlockPlayer player, CatacombsRunState run, int resultingLevel) {
        if (!run.isCompleted() || resultingLevel < 0 || !run.partyClasses().containsKey(player.getUuid())) {
            return false;
        }

        int floor = run.floor().ordinal();
        if (floor <= 0) return false;

        var progressData = player.getSkyblockDataHandler()
                .get(SkyBlockDataHandler.Data.CATACOMBS, DatapointCatacombs.class);
        var current = progressData.getValue();
        var completedFloors = new HashSet<>(current.completedFloors());
        completedFloors.add(floor);
        progressData.setValue(new DatapointCatacombs.Progress(
                Math.max(current.level(), resultingLevel), completedFloors, current.selectedClass()));
        return true;
    }
}
