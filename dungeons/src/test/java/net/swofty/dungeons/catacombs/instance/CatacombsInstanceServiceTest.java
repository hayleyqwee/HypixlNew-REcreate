package net.swofty.dungeons.catacombs.instance;

import net.swofty.dungeons.catacombs.CatacombsAPI;
import net.swofty.dungeons.catacombs.CatacombsFloor;
import net.swofty.dungeons.catacombs.CatacombsMode;
import net.swofty.dungeons.catacombs.classes.DungeonClassType;
import net.swofty.dungeons.catacombs.mob.DungeonMobRole;
import net.swofty.dungeons.catacombs.run.DungeonRunPhase;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class CatacombsInstanceServiceTest {
    @Test
    void bindsEncountersAndRunRoomIdsToTheirGridCoordinates() throws Exception {
        var floor = CatacombsAPI.floor(CatacombsFloor.FLOOR_FIVE, CatacombsMode.NORMAL);
        var player = UUID.randomUUID();
        var ally = UUID.randomUUID();
        var kits = Map.of(player, CatacombsAPI.kit("ARCHER_STARTER"), ally, CatacombsAPI.kit("TANK_STARTER"));

        var instance = CatacombsAPI.instances().create(floor, kits, null);

        assertEquals(DungeonRunPhase.START_ROOM, instance.runState().phase());
        assertEquals(Map.of(player, DungeonClassType.ARCHER, ally, DungeonClassType.TANK),
                instance.runState().config().partyClasses());
        assertEquals(instance.dungeon().getRoomCount(), instance.runState().rooms().size());
        int width = floor.floor().dungeonSize().width();
        instance.dungeon().getRooms().forEach((cell, room) -> {
            int roomId = cell.getValue() * width + cell.getKey();
            assertTrue(instance.runState().rooms().containsKey(roomId));
            var role = switch (room.getRoomType()) {
                case BASE -> DungeonMobRole.STARRED;
                case MINI_BOSS -> DungeonMobRole.MINIBOSS;
                case PUZZLE -> DungeonMobRole.PUZZLE;
                case BLOOD -> DungeonMobRole.BLOOD;
                default -> null;
            };
            var encounter = instance.encounters().get(roomId);
            if (role == null) {
                assertNull(encounter);
            } else {
                assertNotNull(encounter);
                assertEquals(roomId, encounter.roomId());
                assertFalse(encounter.mobs().isEmpty());
                assertTrue(encounter.mobs().stream().allMatch(mob -> mob.definition().role() == role));
            }
        });
    }
}
