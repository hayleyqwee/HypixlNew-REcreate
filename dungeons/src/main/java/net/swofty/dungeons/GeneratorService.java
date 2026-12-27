package net.swofty.dungeons;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ThreadLocalRandom;

@RequiredArgsConstructor
public class GeneratorService {
    private static final int MAX_LAYOUT_ATTEMPTS = 128;

    private final DungeonsData data;
    @Getter
    private volatile GenerationStage currentStage = GenerationStage.INITIALIZATION;
    @Getter
    private volatile long generationStartTime;

    public CompletableFuture<CatacombsDungeon> generate() {
        generationStartTime = System.currentTimeMillis();
        currentStage = GenerationStage.INITIALIZATION;
        return CompletableFuture.supplyAsync(this::generateLayout);
    }

    private CatacombsDungeon generateLayout() {
        int width = data.getWidth();
        int height = data.getHeight();
        if (width < 3 || height < 3) {
            throw new IllegalArgumentException("Dungeon must have an interior fairy room");
        }
        Random random = ThreadLocalRandom.current();
        Map<DungeonRoomType, Integer> amounts = roomAmounts(random);
        int specialRoomCount = amounts.values().stream().mapToInt(Integer::intValue).sum();
        if (specialRoomCount > width * height - 3) {
            throw new IllegalArgumentException("Too many special rooms for the dungeon grid");
        }

        for (int attempt = 0; attempt < MAX_LAYOUT_ATTEMPTS; attempt++) {
            currentStage = GenerationStage.CRITICAL_PATH;
            int[] entrance = {random.nextInt(width), 0};
            int[] exit = {random.nextInt(width), height - 1};
            List<int[]> interior = new ArrayList<>();
            List<int[]> fairyCandidates = new ArrayList<>();
            for (int x = 1; x < width - 1; x++) {
                for (int y = 1; y < height - 1; y++) {
                    int[] cell = {x, y};
                    interior.add(cell);
                    if (!touches(cell, entrance) && !touches(cell, exit)) fairyCandidates.add(cell);
                }
            }
            if (fairyCandidates.isEmpty()) continue;
            int[] fairy = fairyCandidates.get(random.nextInt(fairyCandidates.size()));
            interior.remove(fairy);
            int[] waypoint = interior.isEmpty() ? fairy : interior.get(random.nextInt(interior.size()));

            List<int[]> path = new ArrayList<>();
            if (waypoint != fairy && !appendPath(path, entrance, waypoint, 1, fairy, exit)) continue;
            if (!appendPath(path, waypoint == fairy ? entrance : waypoint, fairy, 2, exit)) continue;
            if (!appendPath(path, fairy, exit, 3)) continue;

            var dungeon = new CatacombsDungeon();
            DungeonUtilities.loopOverDungeonRooms(data).forEach(cell ->
                    dungeon.setRoom(cell.getKey(), cell.getValue(), CatacombsDungeon.DungeonRoom.ofBase()));
            dungeon.getRoom(entrance[0], entrance[1]).setRoomType(DungeonRoomType.ENTRANCE);
            dungeon.getRoom(fairy[0], fairy[1]).setRoomType(DungeonRoomType.FAIRY);
            dungeon.getRoom(exit[0], exit[1]).setRoomType(DungeonRoomType.EXIT);
            for (int i = 0; i < path.size(); i++) {
                int[] cell = path.get(i);
                var room = dungeon.getRoom(cell[0], cell[1]);
                room.setCritical(true);
                room.setStage(cell[2]);
                if (i > 0) {
                    int[] previous = path.get(i - 1);
                    dungeon.connectRooms(previous[0], previous[1], cell[0], cell[1]);
                }
            }

            currentStage = GenerationStage.SIDE_PATHS;
            if (!addSidePaths(dungeon, path)) continue;
            currentStage = GenerationStage.ROOM_ASSIGNMENT;
            List<CatacombsDungeon.DungeonRoom> leaves = specialRoomCandidates(dungeon);
            if (leaves.size() < specialRoomCount) continue;
            placeSpecialRooms(amounts, leaves, random);

            currentStage = GenerationStage.CORRIDOR_ASSIGNMENT;
            assignCorridors(dungeon);
            currentStage = GenerationStage.FINAL_TOUCHES;
            addOptionalDoors(dungeon, random);
            return dungeon;
        }
        throw new IllegalStateException("Could not generate a dungeon with enough connected rooms");
    }

    private Map<DungeonRoomType, Integer> roomAmounts(Random random) {
        Map<DungeonRoomType, Integer> amounts = new EnumMap<>(DungeonRoomType.class);
        for (DungeonRoomType room : DungeonRoomType.values()) {
            DungeonsData.RoomData range = data.getDataForOrNull(room);
            if (range == null || !room.isAutomaticallyPlace()) continue;
            int min = range.minimumAmount();
            int max = range.maximumAmount();
            if (min < 0 || max < min) throw new IllegalArgumentException("Invalid room count for " + room);
            amounts.put(room, min == max ? min : random.nextInt(min, max));
        }
        return amounts;
    }

    private static boolean touches(int[] first, int[] second) {
        return Math.abs(first[0] - second[0]) <= 1 && Math.abs(first[1] - second[1]) <= 1;
    }

    private boolean appendPath(List<int[]> path, int[] start, int[] end, int stage, int[]... reserved) {
        List<int[]> blocked = new ArrayList<>(path);
        Collections.addAll(blocked, reserved);
        List<int[]> segment = DungeonUtilities.aStar(blocked,
                start[0], start[1], end[0], end[1], data.getWidth(), data.getHeight());
        if (segment.isEmpty()) return false;
        if (!path.isEmpty()) path.removeLast();
        for (int[] cell : segment) path.add(new int[]{cell[0], cell[1], stage});
        return true;
    }

    private boolean addSidePaths(CatacombsDungeon dungeon, List<int[]> path) {
        List<int[]> frontier = new ArrayList<>(path.subList(1, path.size() - 1));
        int filled = path.size();
        for (int cycle = 1; !frontier.isEmpty(); cycle++) {
            List<int[]> next = new ArrayList<>();
            for (int[] cell : frontier) {
                if (cell[2] > cycle) {
                    next.add(cell);
                    continue;
                }
                for (int[] neighbor : DungeonUtilities.getFreeNeighbours(cell[0], cell[1], dungeon, data)) {
                    dungeon.connectRooms(cell[0], cell[1], neighbor[0], neighbor[1]);
                    dungeon.getRoom(neighbor[0], neighbor[1]).setStage(cell[2]);
                    next.add(new int[]{neighbor[0], neighbor[1], cell[2]});
                    filled++;
                }
            }
            frontier = next;
        }
        return filled == data.getWidth() * data.getHeight();
    }

    public void assignRoomsAsync(Map<DungeonRoomType, Integer> roomAmounts, CatacombsDungeon dungeon) {
        placeSpecialRooms(roomAmounts, specialRoomCandidates(dungeon), ThreadLocalRandom.current());
    }

    private List<CatacombsDungeon.DungeonRoom> specialRoomCandidates(CatacombsDungeon dungeon) {
        List<CatacombsDungeon.DungeonRoom> leaves = new ArrayList<>();
        for (int y = 0; y < data.getHeight(); y++) {
            for (int x = 0; x < data.getWidth(); x++) {
                var room = dungeon.getRoom(x, y);
                if (room.getRoomType() == DungeonRoomType.BASE && !room.isCritical()
                        && dungeon.getDoors(x, y).size() == 1) leaves.add(room);
            }
        }
        return leaves;
    }

    private void placeSpecialRooms(Map<DungeonRoomType, Integer> amounts,
                                   List<CatacombsDungeon.DungeonRoom> leaves, Random random) {
        if (amounts.values().stream().mapToInt(Integer::intValue).sum() > leaves.size()) {
            throw new IllegalArgumentException("Not enough side-path leaves for special rooms");
        }
        Collections.shuffle(leaves, random);
        Iterator<CatacombsDungeon.DungeonRoom> rooms = leaves.iterator();
        amounts.forEach((type, count) -> {
            for (int i = 0; i < count; i++) rooms.next().setRoomType(type);
        });
    }

    private void addOptionalDoors(CatacombsDungeon dungeon, Random random) {
        for (int y = 0; y < data.getHeight(); y++) {
            for (int x = 0; x < data.getWidth(); x++) {
                var room = dungeon.getRoom(x, y);
                if (room.getRoomType() != DungeonRoomType.BASE) continue;
                for (int[] adjacent : DungeonUtilities.getAdjacentBaseRooms(x, y, dungeon, data)) {
                    int ax = adjacent[0];
                    int ay = adjacent[1];
                    if ((ax < x || ay < y) || dungeon.getRoom(ax, ay).getStage() != room.getStage()) continue;
                    if (!dungeon.isConnected(x, y, ax, ay) && random.nextBoolean()) {
                        dungeon.connectRooms(x, y, ax, ay);
                    }
                }
            }
        }
    }

    public void assignCorridors(CatacombsDungeon dungeon) {
        Random random = new Random();
        int corridorID = 1;
        boolean[][] visited = new boolean[data.getWidth()][data.getHeight()]; // Track visited rooms

        for (int y = 0; y < data.getHeight(); y++) {
            for (int x = 0; x < data.getWidth(); x++) {
                CatacombsDungeon.DungeonRoom initialRoom = dungeon.getRoom(x, y);
                if (!visited[x][y] && initialRoom.getRoomType() == DungeonRoomType.BASE) {
                    List<int[]> potentialCorridorSet = new ArrayList<>();
                    Queue<int[]> queue = new LinkedList<>();
                    queue.offer(new int[]{x, y});
                    int currentStage = initialRoom.getStage(); // Ensure same stage for corridor consistency

                    while (!queue.isEmpty() && potentialCorridorSet.size() < 3) {
                        int[] current = queue.poll();
                        int curX = current[0], curY = current[1];

                        if (visited[curX][curY]) continue;
                        visited[curX][curY] = true;

                        CatacombsDungeon.DungeonRoom currentRoom = dungeon.getRoom(curX, curY);
                        if (currentRoom.getRoomType() == DungeonRoomType.BASE && currentRoom.getStage() == currentStage) {
                            potentialCorridorSet.add(current);

                            // Check adjacent base rooms of the same stage for potential inclusion
                            List<int[]> adjacents = DungeonUtilities.getAdjacentBaseRooms(curX, curY, dungeon, data);
                            for (int[] adj : adjacents) {
                                CatacombsDungeon.DungeonRoom adjRoom = dungeon.getRoom(adj[0], adj[1]);
                                if (!visited[adj[0]][adj[1]] && adjRoom.getStage() == currentStage && random.nextBoolean()) {
                                    queue.offer(adj);
                                }
                            }
                        }
                    }

                    // Validate and assign corridor ID only if the set connects two or more rooms
                    if (potentialCorridorSet.size() > 1) {
                        for (int[] coords : potentialCorridorSet) {
                            CatacombsDungeon.DungeonRoom room = dungeon.getRoom(coords[0], coords[1]);
                            room.setCorridorNumber(corridorID); // Assign corridor ID
                            dungeon.setRoom(coords[0], coords[1], room);
                        }
                        corridorID++; // Increment corridor ID for the next valid set
                    }
                }
            }
        }
    }

    public enum GenerationStage {
        INITIALIZATION,
        CRITICAL_PATH,
        SIDE_PATHS,
        ROOM_ASSIGNMENT,
        CORRIDOR_ASSIGNMENT,
        FINAL_TOUCHES
    }
}
