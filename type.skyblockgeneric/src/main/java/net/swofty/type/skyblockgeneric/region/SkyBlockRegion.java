package net.swofty.type.skyblockgeneric.region;

import lombok.Getter;
import lombok.Setter;
import net.minestom.server.coordinate.Point;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Entity;
import net.minestom.server.instance.Instance;
import net.swofty.commons.ServerType;
import net.swofty.type.generic.HypixelConst;
import net.swofty.type.skyblockgeneric.data.regions.RegionCatalog;
import net.swofty.type.skyblockgeneric.entity.mob.SkyBlockMob;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

@Getter
@Setter
public class SkyBlockRegion {
    private static final Map<String, SkyBlockRegion> REGION_CACHE = new HashMap<>();

    private final String name;
    private Pos firstLocation;
    private Pos secondLocation;
    private RegionType type;
    private ServerType serverType;

    public SkyBlockRegion(String name, Pos firstLocation, Pos secondLocation, RegionType type, ServerType serverType) {
        this.name = name.toLowerCase();
        this.firstLocation = firstLocation;
        this.secondLocation = secondLocation;
        this.type = type;
        this.serverType = serverType;
    }

    public void save() {
        RegionCatalog.save(this);
        REGION_CACHE.put(name, this);
    }

    public Pos getRandomPosition() {
        List<Integer> bounds = getBounds();

        int xMin = bounds.get(0), xMax = bounds.get(1);
        int yMin = bounds.get(2), yMax = bounds.get(3);
        int zMin = bounds.get(4), zMax = bounds.get(5);

        Random random = new Random();

        int x = xMax > xMin ? random.nextInt(xMax - xMin) + xMin : xMin;
        int y = yMax > yMin ? random.nextInt(yMax - yMin) + yMin : yMin;
        int z = zMax > zMin ? random.nextInt(zMax - zMin) + zMin : zMin;

        return new Pos(x, y, z);
    }

    /**
     * Gets a random position for an entity to spawn in the region
     *
     * @param instance The instance to check if the position is valid in
     * @return A random position in the region, or null if there is no valid position
     * @see SkyBlockMob#spawn()
     * @see SkyBlockMob#setInstance(Instance, Pos)
     */
    public @Nullable Pos getRandomPositionForEntity(Instance instance) {
        List<Integer> bounds = getBounds();
        int yMin = bounds.get(2);
        int yMax = bounds.get(3);
        boolean requireCave = (this.type == RegionType.SPIDERS_DEN);
        boolean isEndSurface = (this.type == RegionType.THE_END || this.type == RegionType.THE_END_NEST);

        for (int tries = 0; tries < (requireCave ? 80 : 30); tries++) {
            Pos randomPosition = getRandomPosition();
            if (!instance.isChunkLoaded(randomPosition)) continue;

            int x = randomPosition.blockX();
            int z = randomPosition.blockZ();
            int startY = randomPosition.blockY();
            int span = Math.max(1, yMax - yMin + 1);

            for (int step = 0; step < span; step++) {
                int y = yMin + ((startY - yMin + step) % span);
                if (y <= yMin || y >= yMax) continue;
                if (isEndSurface && (y < 36 || y > 105)) continue;

                Pos pos = new Pos(x + 0.5, y, z + 0.5);
                Pos above = new Pos(x + 0.5, y + 1, z + 0.5);
                Pos belowPos = new Pos(x + 0.5, y - 1, z + 0.5);

                if (!instance.getBlock(pos).air() || !instance.getBlock(above).air()) continue;

                var below = instance.getBlock(belowPos);
                if (below.air()) continue;

                String name = below.name().toLowerCase();
                if (name.contains("leaves") || name.contains("log") || name.contains("wood")
                    || name.contains("planks") || name.contains("stairs") || name.contains("slab")
                    || name.contains("fence") || name.contains("wall") || name.contains("glass")
                    || name.contains("wool") || name.contains("carpet") || name.contains("trapdoor")
                    || name.contains("door") || name.contains("gate") || name.contains("barrier")
                    || name.contains("hay") || name.contains("water") || name.contains("lava")
                    || name.contains("short_grass") || name.contains("tall_grass") || name.contains("flower")
                    || name.contains("torch") || name.contains("vine") || name.contains("web") || (isEndSurface && (name.contains("obsidian") || name.contains("bedrock") || name.contains("portal") || name.contains("glass")))) {
                    continue;
                }

                if (requireCave) {
                    if (name.contains("grass_block")) continue;
                    int roofBlocks = 0;
                    for (int cy = y + 2; cy <= Math.min(y + 40, 145); cy++) {
                        var rb = instance.getBlock(new Pos(x + 0.5, cy, z + 0.5));
                        if (!rb.air()) {
                            String rn = rb.name().toLowerCase();
                            if (!rn.contains("leaves") && !rn.contains("log") && !rn.contains("wood")
                                && !rn.contains("glass") && !rn.contains("barrier") && !rn.contains("web")
                                && !rn.contains("vine") && !rn.contains("torch")) {
                                roofBlocks++;
                                if (roofBlocks >= 4) break;
                            }
                        }
                    }
                    if (roofBlocks < 4) continue;
                }

                return pos;
            }
        }
        return null;
    }

    public void delete() {
        REGION_CACHE.remove(name);
        RegionCatalog.delete(name);
    }

    public static List<SkyBlockRegion> getRegions() {
        return new ArrayList<>(REGION_CACHE.values());
    }

    public static SkyBlockRegion getFromID(String id) {
        if (REGION_CACHE.containsKey(id.toLowerCase()))
            return REGION_CACHE.get(id.toLowerCase());
        return null;
    }

    public static SkyBlockRegion getRegionOfEntity(Entity entity) {
        return getRegionOfPosition(entity.getPosition());
    }

    public static List<SkyBlockMob> getMobsInRegion(RegionType region) {
        List<SkyBlockMob> mobs = new ArrayList<>();
        for (SkyBlockMob mob : SkyBlockMob.getMobs()) {
            SkyBlockRegion regionOfEntity = getRegionOfEntity(mob);

            if (regionOfEntity != null && regionOfEntity.getType() == region)
                mobs.add(mob);
        }

        return mobs;
    }

    public static SkyBlockRegion getRegionOfPosition(Point point) {
        return getRegionOfPosition(point.asPos());
    }

    public static SkyBlockRegion getRandomRegionOfType(RegionType type) {
        List<SkyBlockRegion> regions = new ArrayList<>();
        for (SkyBlockRegion region : getRegions()) {
            if (region.getType() == type)
                regions.add(region);
        }
        if (regions.isEmpty()) return null;
        double random = Math.random();
        int index = (int) (random * regions.size());
        return regions.get(index);
    }

    private long cachedVolume = -1;

    public long getVolume() {
        if (cachedVolume == -1) {
            List<Integer> bounds = getBounds();
            long x = (long) bounds.get(1) - bounds.get(0) + 1;
            long y = (long) bounds.get(3) - bounds.get(2) + 1;
            long z = (long) bounds.get(5) - bounds.get(4) + 1;
            cachedVolume = x * y * z;
        }
        return cachedVolume;
    }

    public static SkyBlockRegion getRegionOfPosition(Pos position) {
        SkyBlockRegion smallest = null;
        long smallestVolume = Long.MAX_VALUE;

        for (SkyBlockRegion region : getRegions()) {
            if (!region.insideRegion(position))
                continue;

            long volume = region.getVolume();
            if (volume < smallestVolume) {
                smallestVolume = volume;
                smallest = region;
            }
        }

        return smallest;
    }

    public boolean insideRegion(Entity entity) {
        return insideRegion(entity.getPosition());
    }

    public boolean insideRegion(Pos location) {
        List<Integer> bounds = getBounds();
        double x = location.x();
        double y = location.y();
        double z = location.z();
        if (firstLocation == null)
            return false;
        return x >= (double) bounds.get(0) && x <= (double) bounds.get(1) &&
            y >= (double) bounds.get(2) && y <= (double) bounds.get(3) &&
            z >= (double) bounds.get(4) && z <= (double) bounds.get(5);
    }

    public List<Integer> getBounds() {
        int sx = Math.min(firstLocation.blockX(), secondLocation.blockX()),
            ex = Math.max(firstLocation.blockX(), secondLocation.blockX()),
            sy = Math.min(firstLocation.blockY(), secondLocation.blockY()),
            ey = Math.max(firstLocation.blockY(), secondLocation.blockY()),
            sz = Math.min(firstLocation.blockZ(), secondLocation.blockZ()),
            ez = Math.max(firstLocation.blockZ(), secondLocation.blockZ());
        return Arrays.asList(sx, ex, sy, ey, sz, ez);
    }

    public static void cacheRegions() {
        REGION_CACHE.clear();
        for (SkyBlockRegion region : RegionCatalog.getAllRegions()) {
            if (region.getType() == null || region.getType() == RegionType.PRIVATE_ISLAND || region.getType() == RegionType.THE_GARDEN) {
                continue;
            }
            ServerType typeOfRegion = region.getServerType();
            if (typeOfRegion != HypixelConst.getTypeLoader().getType())
                continue;

            REGION_CACHE.put(region.getName(), region);
        }
        REGION_CACHE.put("island", new SkyBlockRegion("island",
            new Pos(0, 0, 0),
            new Pos(0, 0, 0),
            RegionType.PRIVATE_ISLAND,
            ServerType.SKYBLOCK_ISLAND));
        if (HypixelConst.getTypeLoader().getType() == ServerType.SKYBLOCK_SPIDERS_DEN) {
            REGION_CACHE.put("spiders_den_lower", new SkyBlockRegion("spiders_den_lower",
                new Pos(-195, 30, -200),
                new Pos(-345, 95, -345),
                RegionType.SPIDERS_DEN,
                ServerType.SKYBLOCK_SPIDERS_DEN));
            REGION_CACHE.put("spiders_den_mid", new SkyBlockRegion("spiders_den_mid",
                new Pos(-215, 45, -210),
                new Pos(-345, 110, -340),
                RegionType.SPIDERS_DEN,
                ServerType.SKYBLOCK_SPIDERS_DEN));
            REGION_CACHE.put("spiders_den_caves", new SkyBlockRegion("spiders_den_caves",
                new Pos(-230, 60, -215),
                new Pos(-345, 118, -340),
                RegionType.SPIDERS_DEN,
                ServerType.SKYBLOCK_SPIDERS_DEN));
        }
        if (HypixelConst.getTypeLoader().getType() == ServerType.SKYBLOCK_THE_PARK) {
            REGION_CACHE.put("howling_cave_1", new SkyBlockRegion("howling_cave_1",
                new Pos(-395, 40, 25), new Pos(-325, 78, 105),
                RegionType.HOWLING_CAVE, ServerType.SKYBLOCK_THE_PARK));
        }
        if (HypixelConst.getTypeLoader().getType() == ServerType.SKYBLOCK_DWARVEN_MINES) {
            REGION_CACHE.put("upper_mines_1", new SkyBlockRegion("upper_mines_1",
                new Pos(-185, 155, -95), new Pos(-60, 215, 20),
                RegionType.UPPER_MINES, ServerType.SKYBLOCK_DWARVEN_MINES));
        }
        if (HypixelConst.getTypeLoader().getType() == ServerType.SKYBLOCK_THE_END) {
            REGION_CACHE.put("the_end_nest_1", new SkyBlockRegion("the_end_nest_1",
                new Pos(-540, 38, -200), new Pos(-615, 95, -295),
                RegionType.THE_END_NEST, ServerType.SKYBLOCK_THE_END));
        }
        if (HypixelConst.getTypeLoader().getType() == ServerType.SKYBLOCK_CRIMSON_ISLE) {
            REGION_CACHE.put("crimson_isle_1", new SkyBlockRegion("crimson_isle_1",
                new Pos(-620, 40, -420), new Pos(-120, 175, -1050),
                RegionType.CRIMSON_ISLE, ServerType.SKYBLOCK_CRIMSON_ISLE));
            REGION_CACHE.put("stronghold_1", new SkyBlockRegion("stronghold_1",
                new Pos(-440, 65, -530), new Pos(-300, 130, -680),
                RegionType.STRONGHOLD, ServerType.SKYBLOCK_CRIMSON_ISLE));
            REGION_CACHE.put("mystic_marsh_1", new SkyBlockRegion("mystic_marsh_1",
                new Pos(-310, 65, -640), new Pos(-140, 130, -840),
                RegionType.MYSTIC_MARSH, ServerType.SKYBLOCK_CRIMSON_ISLE));
        }
        if (HypixelConst.getTypeLoader().getType() == ServerType.SKYBLOCK_GALATEA) {
            REGION_CACHE.put("galatea_island", new SkyBlockRegion("galatea_island",
                new Pos(-760, 30, -260), new Pos(-440, 210, 220),
                RegionType.EVERGREEN_PLATEAU, ServerType.SKYBLOCK_GALATEA));
        }
        REGION_CACHE.put("the_garden", new SkyBlockRegion("the_garden",
            new Pos(0, 0, 0),
            new Pos(0, 0, 0),
            RegionType.THE_GARDEN,
            ServerType.SKYBLOCK_GARDEN));
    }

    public static SkyBlockRegion getIslandRegion() {
        return REGION_CACHE.get("island");
    }

    public static SkyBlockRegion getGardenRegion() {
        return REGION_CACHE.get("the_garden");
    }
}
