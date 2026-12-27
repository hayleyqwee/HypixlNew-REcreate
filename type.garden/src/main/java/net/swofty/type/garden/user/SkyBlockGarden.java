package net.swofty.type.garden.user;

import lombok.Getter;
import lombok.Setter;
import net.hollowcube.polar.PolarLoader;
import net.hollowcube.polar.PolarReader;
import net.hollowcube.polar.PolarWorld;
import net.hollowcube.polar.PolarWriter;
import net.kyori.adventure.key.Key;
import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.Point;
import net.minestom.server.instance.InstanceContainer;
import net.minestom.server.instance.InstanceManager;
import net.minestom.server.instance.SharedInstance;
import net.minestom.server.registry.RegistryKey;
import net.minestom.server.timer.ExecutionType;
import net.minestom.server.timer.Scheduler;
import net.minestom.server.timer.TaskSchedule;
import net.minestom.server.world.DimensionType;
import net.swofty.type.garden.plot.GardenPlotService;
import net.swofty.type.garden.world.GardenAssetRegistry;
import net.swofty.type.skyblockgeneric.SkyBlockGenericLoader;
import net.swofty.type.skyblockgeneric.data.SkyBlockDataHandler;
import net.swofty.type.skyblockgeneric.data.datapoints.DatapointGardenCore;
import net.swofty.type.skyblockgeneric.data.monogdb.CoopDatabase;
import net.swofty.type.skyblockgeneric.data.monogdb.GardenDatabase;
import net.swofty.type.skyblockgeneric.garden.GardenData;
import net.swofty.type.skyblockgeneric.garden.SkyBlockGardenHandle;
import net.swofty.type.skyblockgeneric.garden.WorldBuildLimits;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;
import org.bson.types.Binary;
import org.jetbrains.annotations.Nullable;
import org.tinylog.Logger;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

@Getter
public class SkyBlockGarden implements SkyBlockGardenHandle {
    public static final int CURRENT_GARDEN_VERSION = 1;
    private static final WorldBuildLimits BUILD_LIMITS = new WorldBuildLimits(-240, 239, -240, 239);
    private static final Map<UUID, SkyBlockGarden> LOADED_GARDENS = new ConcurrentHashMap<>();
    private static final AtomicBoolean SHUTDOWN_HOOK_REGISTERED = new AtomicBoolean();

    private final GardenDatabase database;
    private final CoopDatabase.Coop coop;
    private final UUID profileId;
    private final GardenPlotService plotService;

    private boolean created = false;
    private SharedInstance gardenInstance;
    private CompletableFuture<SharedInstance> instanceLoad;
    private int pendingArrivals;
    private PolarWorld world;
    @Setter
    private boolean barnSwapInProgress = false;
    @Setter
    private long lastSaved = 0;
    @Setter
    private int gardenVersion = CURRENT_GARDEN_VERSION;

    public SkyBlockGarden(UUID profileId) {
        this.profileId = profileId;
        this.database = new GardenDatabase(profileId.toString());
        this.coop = CoopDatabase.getFromMemberProfile(profileId);
        this.plotService = new GardenPlotService(this);
        LOADED_GARDENS.putIfAbsent(profileId, this);
    }

    @Override
    public void switchProfile(SkyBlockPlayer player) {
        UUID targetProfileId = player.getSkyblockDataHandler().getCurrentProfileId();
        SkyBlockGarden target = getOrCreate(targetProfileId);
        target.teleport(player).join();
        if (target != this) runVacantCheck();
    }

    public synchronized CompletableFuture<Void> teleport(SkyBlockPlayer player) {
        pendingArrivals++;
        return getSharedInstance().thenCompose(instance -> {
            player.setSkyBlockGarden(this);
            return player.setInstance(instance, player.getRespawnPoint())
                    .thenCompose(_ -> player.teleport(player.getRespawnPoint()));
        }).whenComplete((_, _) -> {
            synchronized (this) {
                pendingArrivals--;
            }
        });
    }

    public synchronized CompletableFuture<SharedInstance> getSharedInstance() {
        if (instanceLoad != null) return instanceLoad;
        InstanceManager manager = MinecraftServer.getInstanceManager();
        CompletableFuture<SharedInstance> future = new CompletableFuture<>();
        instanceLoad = future;

        new Thread(() -> {
            try {
                if (created) {
                    future.complete(gardenInstance);
                    return;
                }

                RegistryKey<DimensionType> dimensionTypeKey = MinecraftServer.getDimensionTypeRegistry().getKey(
                    Key.key("skyblock:island")
                );
                InstanceContainer temporaryInstance = manager.createInstanceContainer(dimensionTypeKey);
                gardenInstance = manager.createSharedInstance(temporaryInstance);

                List<SkyBlockPlayer> onlinePlayers;
                if (coop != null) {
                    onlinePlayers = coop.getOnlineMembers().stream()
                        .filter(player -> player.getSkyblockDataHandler() != null)
                        .filter(player -> profileId.equals(player.getSkyblockDataHandler().getCurrentProfileId()))
                        .toList();
                } else {
                    onlinePlayers = SkyBlockGenericLoader.getLoadedPlayers().stream()
                        .filter(player -> player.getSkyblockDataHandler() != null)
                        .filter(player -> profileId.equals(player.getSkyblockDataHandler().getCurrentProfileId()))
                        .toList();
                }

                boolean newGarden = !database.exists() || !database.has("polar_blob");
                if (newGarden) {
                    gardenVersion = CURRENT_GARDEN_VERSION;
                    try {
                        world = PolarReader.read(Files.readAllBytes(GardenAssetRegistry.getGardenSeed()));
                    } catch (NoSuchFileException missingSeed) {
                        world = new PolarWorld();
                    } catch (IOException e) {
                        Logger.error(e, "Failed to create Garden world");
                        throw new RuntimeException("Failed to create Garden world", e);
                    }
                    lastSaved = System.currentTimeMillis();
                } else {
                    if (database.has("version")) {
                        gardenVersion = (int) database.get("version", Integer.class);
                    }
                    world = PolarReader.read(((Binary) database.get("polar_blob", Binary.class)).getData());
                    lastSaved = (long) database.get("last_saved", Long.class);
                    if (gardenVersion < CURRENT_GARDEN_VERSION) {
                        gardenVersion = CURRENT_GARDEN_VERSION;
                    }
                }

                temporaryInstance.setChunkLoader(new PolarLoader(world));
                if (newGarden) buildStarterGardenIfEmpty(temporaryInstance);
                created = true;

                future.complete(gardenInstance);
                onlinePlayers.forEach(SkyBlockPlayer::setReadyForEvents);
            } catch (Throwable throwable) {
                synchronized (this) {
                    created = false;
                    if (gardenInstance != null) {
                        InstanceContainer container = gardenInstance.getInstanceContainer();
                        manager.unregisterInstance(gardenInstance);
                        manager.unregisterInstance(container);
                    }
                    gardenInstance = null;
                    world = null;
                    instanceLoad = null;
                }
                future.completeExceptionally(throwable);
            }
        }).start();

        return future;
    }

    private void buildStarterGardenIfEmpty(InstanceContainer inst) {
        try {
            inst.loadChunk(0, 0).join();
            boolean hasFloor = false;
            for (int y = 50; y <= 110; y++) {
                if (!inst.getBlock(0, y, 0).compare(net.minestom.server.instance.block.Block.AIR, net.minestom.server.instance.block.Block.Comparator.ID)) { hasFloor = true; break; }
            }
            if (hasFloor) return;
            for (int cx = -2; cx <= 2; cx++)
                for (int cz = -2; cz <= 2; cz++)
                    inst.loadChunk(cx, cz).join();
            var bGrass = net.minestom.server.instance.block.Block.GRASS_BLOCK;
            var bDirt = net.minestom.server.instance.block.Block.DIRT;
            var bStone = net.minestom.server.instance.block.Block.STONE_BRICKS;
            var bFarm = net.minestom.server.instance.block.Block.FARMLAND.withProperty("moisture", "7");
            var bWater = net.minestom.server.instance.block.Block.WATER;
            for (int x = -24; x <= 24; x++) {
                for (int z = -24; z <= 24; z++) {
                    inst.setBlock(x, 68, z, bDirt);
                    inst.setBlock(x, 69, z, bDirt);
                    boolean path = Math.abs(x) <= 2 || Math.abs(z) <= 2;
                    inst.setBlock(x, 70, z, path ? bStone : bGrass);
                }
            }
            for (int x = 5; x <= 18; x++) {
                for (int z = 5; z <= 18; z++) {
                    if (z == 11) { inst.setBlock(x, 70, z, bWater); continue; }
                    inst.setBlock(x, 70, z, bFarm);
                    inst.setBlock(x, 71, z, net.minestom.server.instance.block.Block.WHEAT.withProperty("age", "7"));
                }
            }
            for (int x = -18; x <= -5; x++) {
                for (int z = 5; z <= 18; z++) {
                    if (z == 11) { inst.setBlock(x, 70, z, bWater); continue; }
                    inst.setBlock(x, 70, z, bFarm);
                    inst.setBlock(x, 71, z, net.minestom.server.instance.block.Block.CARROTS.withProperty("age", "7"));
                }
            }
            for (int x = 5; x <= 18; x++) {
                for (int z = -18; z <= -5; z++) {
                    if (z == -11) { inst.setBlock(x, 70, z, bWater); continue; }
                    inst.setBlock(x, 70, z, bFarm);
                    inst.setBlock(x, 71, z, net.minestom.server.instance.block.Block.POTATOES.withProperty("age", "7"));
                }
            }
            for (int x = -18; x <= -5; x++) {
                for (int z = -18; z <= -5; z++) {
                    inst.setBlock(x, 70, z, net.minestom.server.instance.block.Block.SOUL_SAND);
                    inst.setBlock(x, 71, z, net.minestom.server.instance.block.Block.NETHER_WART.withProperty("age", "3"));
                }
            }
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to build starter garden", ex);
        }
    }

    public synchronized void runVacantCheck() {
        if (pendingArrivals > 0 || (instanceLoad != null && !instanceLoad.isDone())) return;
        if (gardenInstance == null) {
            return;
        }

        if (gardenInstance.getPlayers().isEmpty()) {
            save();
            created = false;
            InstanceContainer container = gardenInstance.getInstanceContainer();
            MinecraftServer.getInstanceManager().unregisterInstance(gardenInstance);
            MinecraftServer.getInstanceManager().unregisterInstance(container);
            gardenInstance = null;
            world = null;
            instanceLoad = null;
        }
    }

    public CompletableFuture<Void> changeBarnSkin(String skinId) {
        return plotService.applyBarnSkin(skinId);
    }

    private void save() {
        if (world == null || gardenInstance == null) {
            return;
        }
        new PolarLoader(world).saveInstance(gardenInstance);
        long savedAt = System.currentTimeMillis();
        database.saveWorld(new Binary(PolarWriter.write(world)), savedAt, gardenVersion);
        lastSaved = savedAt;
    }

    private synchronized void flushForShutdown() {
        if (created && world != null && gardenInstance != null) save();
    }

    static void saveLoadedGardens() {
        LOADED_GARDENS.values().forEach(garden -> {
            try {
                garden.flushForShutdown();
            } catch (Throwable throwable) {
                Logger.error(throwable, "Failed to save Garden {} during shutdown", garden.profileId);
            }
        });
    }

    @Override
    public WorldBuildLimits getBuildLimits() {
        return BUILD_LIMITS;
    }

    @Override
    public boolean canEdit(net.minestom.server.coordinate.Point point) {
        GardenData.GardenCoreData coreData = resolveCoreData();
        return plotService.canEdit(point, coreData, barnSwapInProgress);
    }

    @Override
    public Optional<String> getDeniedBuildMessage(Point point) {
        if (!isWithinBounds(point)) {
            return SkyBlockGardenHandle.super.getDeniedBuildMessage(point);
        }
        if (plotService.isInBarnSwapRegion(point)) {
            return Optional.empty();
        }
        if (!plotService.isUnlocked(point, resolveCoreData())) {
            return Optional.of("§cYou haven't unlocked this area yet!");
        }
        return Optional.of("§cYou can't edit that part of your Garden yet!");
    }

    private GardenData.GardenCoreData resolveCoreData() {
        SkyBlockPlayer viewer = getOnlineViewer();
        if (viewer == null) {
            return new GardenData.GardenCoreData();
        }
        return viewer.getSkyblockDataHandler()
            .get(SkyBlockDataHandler.Data.GARDEN_CORE, DatapointGardenCore.class)
            .getValue();
    }

    private @Nullable SkyBlockPlayer getOnlineViewer() {
        return SkyBlockGenericLoader.getLoadedPlayers().stream()
            .filter(player -> player.getSkyblockDataHandler() != null)
            .filter(player -> profileId.equals(player.getSkyblockDataHandler().getCurrentProfileId()))
            .findFirst()
            .orElse(null);
    }

    public static @Nullable SkyBlockGarden getGarden(UUID profileId) {
        return LOADED_GARDENS.get(profileId);
    }

    public static SkyBlockGarden getOrCreate(UUID profileId) {
        SkyBlockGarden existing = getGarden(profileId);
        if (existing != null) return existing;
        new SkyBlockGarden(profileId);
        return getGarden(profileId);
    }

    public static void runVacantLoop(Scheduler scheduler) {
        registerShutdownHook();
        scheduler.submitTask(() -> {
            LOADED_GARDENS.values().forEach(SkyBlockGarden::runVacantCheck);
            return TaskSchedule.tick(4);
        }, ExecutionType.TICK_END);
    }

    private static void registerShutdownHook() {
        if (!SHUTDOWN_HOOK_REGISTERED.compareAndSet(false, true)) return;
        Runtime.getRuntime().addShutdownHook(new Thread(SkyBlockGarden::saveLoadedGardens, "skyblock-garden-shutdown-save"));
    }
}
