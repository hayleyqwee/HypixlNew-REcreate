package net.swofty.dungeons;

import net.swofty.dungeons.catacombs.CatacombsRegistry;
import net.swofty.dungeons.catacombs.generation.CatacombsGenerator;
import org.junit.jupiter.api.Test;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class GeneratorServiceTest {
    @Test
    void rejectsGridWithoutAnInteriorInsteadOfLeavingGenerationPending() {
        var generator = new GeneratorService(new DungeonsData(2, 4));

        var exception = assertThrows(ExecutionException.class,
                () -> generator.generate().get(1, TimeUnit.SECONDS));
        assertInstanceOf(IllegalArgumentException.class, exception.getCause());
    }

    @Test
    void everyFloorGeneratesConnectedLayoutsWithItsConfiguredRoomCounts() throws Exception {
        for (var floors : CatacombsRegistry.defaults().floors().values()) {
            for (var definition : floors.values()) {
                for (int attempt = 0; attempt < 10; attempt++) {
                    var dungeon = CatacombsGenerator.generator(definition).generate().get(2, TimeUnit.SECONDS);
                    var size = definition.floor().dungeonSize();
                    var rooms = dungeon.getRooms();
                    assertEquals(size.width() * size.height(), rooms.size());
                    assertEquals(definition.puzzleRooms(), countRooms(rooms, DungeonRoomType.PUZZLE));
                    assertEquals(definition.minibossRooms(), countRooms(rooms, DungeonRoomType.MINI_BOSS));
                    assertEquals(definition.trapRooms(), countRooms(rooms, DungeonRoomType.TRAP));

                    var entrance = uniqueRoom(rooms, DungeonRoomType.ENTRANCE);
                    var fairy = uniqueRoom(rooms, DungeonRoomType.FAIRY);
                    var exit = uniqueRoom(rooms, DungeonRoomType.EXIT);
                    assertEquals(0, entrance.getValue());
                    assertEquals(size.height() - 1, exit.getValue());
                    assertTrue(fairy.getKey() > 0 && fairy.getKey() < size.width() - 1);
                    assertTrue(fairy.getValue() > 0 && fairy.getValue() < size.height() - 1);
                    assertFalse(touches(fairy, entrance));
                    assertFalse(touches(fairy, exit));
                    assertEquals(1, dungeon.getDoors(entrance.getKey(), entrance.getValue()).size());
                    assertEquals(1, dungeon.getDoors(exit.getKey(), exit.getValue()).size());

                    var seenDoors = new HashSet<Set<Map.Entry<Integer, Integer>>>();
                    for (var door : dungeon.getDoorConnections()) {
                        var first = Map.entry(door.x1(), door.y1());
                        var second = Map.entry(door.x2(), door.y2());
                        assertEquals(1, Math.abs(door.x1() - door.x2()) + Math.abs(door.y1() - door.y2()));
                        assertTrue(rooms.containsKey(first) && rooms.containsKey(second));
                        assertTrue(seenDoors.add(Set.of(first, second)), "duplicate door");
                    }
                    assertEquals(rooms.keySet(), reachable(dungeon, entrance, null));
                    assertFalse(reachable(dungeon, entrance, fairy).contains(exit), "fairy can be bypassed");
                    for (var cell : rooms.entrySet()) {
                        var room = cell.getValue();
                        assertTrue(room.getStage() > 0);
                        switch (room.getRoomType()) {
                            case PUZZLE, MINI_BOSS, TRAP -> {
                                assertFalse(room.isCritical());
                                assertEquals(1, dungeon.getDoors(cell.getKey().getKey(), cell.getKey().getValue()).size());
                            }
                            default -> { }
                        }
                    }
                }
            }
        }
    }

    private static long countRooms(Map<?, CatacombsDungeon.DungeonRoom> rooms, DungeonRoomType type) {
        return rooms.values().stream().filter(room -> room.getRoomType() == type).count();
    }

    private static Map.Entry<Integer, Integer> uniqueRoom(
            Map<Map.Entry<Integer, Integer>, CatacombsDungeon.DungeonRoom> rooms, DungeonRoomType type) {
        assertEquals(1, countRooms(rooms, type));
        return rooms.entrySet().stream().filter(entry -> entry.getValue().getRoomType() == type)
                .findFirst().orElseThrow().getKey();
    }

    private static boolean touches(Map.Entry<Integer, Integer> a, Map.Entry<Integer, Integer> b) {
        return Math.abs(a.getKey() - b.getKey()) <= 1 && Math.abs(a.getValue() - b.getValue()) <= 1;
    }

    private static Set<Map.Entry<Integer, Integer>> reachable(CatacombsDungeon dungeon,
                                                              Map.Entry<Integer, Integer> start,
                                                              Map.Entry<Integer, Integer> excluded) {
        var visited = new HashSet<Map.Entry<Integer, Integer>>();
        var queued = new ArrayDeque<Map.Entry<Integer, Integer>>();
        visited.add(start);
        queued.add(start);
        while (!queued.isEmpty()) {
            var room = queued.remove();
            for (int[] door : dungeon.getDoors(room.getKey(), room.getValue())) {
                var neighbor = Map.entry(door[0], door[1]);
                if (!neighbor.equals(excluded) && visited.add(neighbor)) queued.add(neighbor);
            }
        }
        return visited;
    }
}
