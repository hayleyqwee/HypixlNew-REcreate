package net.swofty.type.skyblockgeneric.user.island;

import lombok.Getter;
import lombok.Setter;
import net.hollowcube.polar.PolarLoader;
import net.hollowcube.polar.PolarWorld;
import net.kyori.adventure.key.Key;
import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.instance.InstanceContainer;
import net.minestom.server.instance.SharedInstance;
import net.minestom.server.registry.RegistryKey;
import net.minestom.server.timer.ExecutionType;
import net.minestom.server.timer.Scheduler;
import net.minestom.server.timer.TaskSchedule;
import net.minestom.server.world.DimensionType;
import net.swofty.commons.text.Text;
import net.swofty.type.generic.HypixelConst;
import net.swofty.type.generic.user.HypixelPlayer;
import net.swofty.type.generic.utility.MathUtility;
import net.swofty.type.skyblockgeneric.SkyBlockGenericLoader;
import net.swofty.type.skyblockgeneric.data.monogdb.CoopDatabase;
import net.swofty.type.skyblockgeneric.data.monogdb.IslandDatabase;
import net.swofty.type.skyblockgeneric.furniture.IslandFurnitureManager;
import net.swofty.type.skyblockgeneric.garden.SkyBlockEditableWorldHandle;
import net.swofty.type.skyblockgeneric.garden.WorldBuildLimits;
import net.swofty.type.skyblockgeneric.minion.IslandMinionData;
import net.swofty.type.skyblockgeneric.user.ProfileMode;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;
import net.swofty.type.skyblockgeneric.utility.JerryInformation;
import org.jetbrains.annotations.Nullable;
import org.tinylog.Logger;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

@Getter
public class SkyBlockIsland implements SkyBlockEditableWorldHandle {
    private static final WorldBuildLimits BUILD_LIMITS = new WorldBuildLimits(-80, 80, -80, 80);
    private static final Map<UUID, SkyBlockIsland> loadedIslands = new ConcurrentHashMap<>();
    private static final AtomicBoolean shutdownHookRegistered = new AtomicBoolean();

    private final IslandDatabase database;
    private final CoopDatabase.Coop coop;
    private final UUID islandID;
    private final UUID profileID;
    private final ProfileMode profileMode;
    private final IslandFurnitureManager furnitureManager;
    private volatile Boolean created = false;
    private CompletableFuture<SharedInstance> instanceLoad;
    private CompletableFuture<Void> unloadCompletion;
    private int pendingArrivals;
    private boolean unloading;
    private volatile boolean discarded = false;
    private volatile SharedInstance islandInstance;
    private PolarWorld world;

    @Setter
    private JerryInformation jerryInformation = null;
    @Setter
    private Pos samPosition;
    @Setter
    private IslandMinionData minionData = null;
    @Setter
    private long lastSaved = 0;
    @Setter
    private Integer islandVersion;

    @Override
    public WorldBuildLimits getBuildLimits() {
        return BUILD_LIMITS;
    }

    public SkyBlockIsland(UUID islandID, UUID profileID) {
        this(islandID, profileID, ProfileMode.CLASSIC);
    }

    public SkyBlockIsland(UUID islandID, UUID profileID, ProfileMode profileMode) {
        this.islandID = islandID;
        this.profileID = profileID;
        this.profileMode = profileMode == null ? ProfileMode.CLASSIC : profileMode;
        this.database = new IslandDatabase(islandID.toString());
        this.coop = CoopDatabase.getFromMemberProfile(profileID);
        this.furnitureManager = new IslandFurnitureManager(this);

        loadedIslands.putIfAbsent(islandID, this);
    }

    public synchronized CompletableFuture<SharedInstance> getSharedInstance() {
        if (instanceLoad != null) return instanceLoad;
        CompletableFuture<SharedInstance> future = new CompletableFuture<>();
        instanceLoad = future;

        Thread.startVirtualThread(() -> {
            try {
                Logger.info("[{}] Starting island instance load", islandID);
                loadedIslands.putIfAbsent(islandID, this);

                InstanceContainer temporaryInstance = createInstanceContainer();
                islandInstance = MinecraftServer.getInstanceManager().createSharedInstance(temporaryInstance);

                IslandWorldStorage.LoadedIslandWorld loadedWorld = IslandWorldStorage.load(database);
                world = loadedWorld.world();
                islandVersion = loadedWorld.version();
                lastSaved = loadedWorld.lastSaved();
                temporaryInstance.setChunkLoader(new PolarLoader(world));
                temporaryInstance.loadChunk(0, 2).join();
                temporaryInstance.loadChunk(0, 3).join();
                IslandLifecycleContext context = lifecycleContext();

                if (loadedWorld.firstCreated()) {
                    IslandLifecycle.run(IslandLifecyclePhase.CREATE, context);
                }

                migrateIfNeeded();
                IslandLifecycle.run(IslandLifecyclePhase.LOAD, context);
                if (loadedWorld.firstCreated()) {
                    IslandLifecycle.run(IslandLifecyclePhase.INITIALIZE, context);
                }
                furnitureManager.restore(islandInstance);

                this.created = true;
                context.onlineMembers().forEach(HypixelPlayer::setReadyForEvents);
                future.complete(islandInstance);
                Logger.info("[{}] Completed island instance load", islandID);
            } catch (Throwable throwable) {
                Logger.error(throwable, "[{}] Failed island instance load", islandID);
                synchronized (this) {
                    this.created = false;
                    furnitureManager.clearRuntime();
                    if (islandInstance != null) {
                        islandInstance.getChunks().forEach(islandInstance::unloadChunk);
                    }
                    islandInstance = null;
                    world = null;
                    instanceLoad = null;
                }
                future.completeExceptionally(throwable);
            }
        });

        return future;
    }

    public synchronized CompletableFuture<Void> teleport(SkyBlockPlayer player) {
        if (unloading || loadedIslands.get(islandID) != this) {
            return getOrCreate(islandID, profileID, profileMode).teleport(player);
        }
        pendingArrivals++;
        return getSharedInstance().thenCompose(instance -> {
            if (player.getInstance() == instance) return CompletableFuture.completedFuture(null);
            return player.setInstance(instance, player.getRespawnPoint())
                    .thenCompose(_ -> player.teleport(player.getRespawnPoint()));
        }).whenComplete((_, _) -> {
            synchronized (this) {
                pendingArrivals--;
            }
        });
    }

    public synchronized void runVacantCheck() {
        if (pendingArrivals > 0 || (instanceLoad != null && !instanceLoad.isDone())) return;
        if (!created || islandInstance == null) {
            if (discarded) loadedIslands.remove(islandID, this);
            return;
        }
        if (!islandInstance.getPlayers().isEmpty()) return;

        unloading = true;
        unloadCompletion = new CompletableFuture<>();
        try {
            if (!discarded) {
                IslandLifecycle.run(IslandLifecyclePhase.SAVE, lifecycleContext());
                save();
            }
            furnitureManager.clearRuntime();
            SharedInstance previousInstance = islandInstance;
            previousInstance.getChunks().forEach(previousInstance::unloadChunk);
            this.created = false;
            this.instanceLoad = null;
            this.islandInstance = null;
            this.world = null;
            loadedIslands.remove(islandID, this);
            unloading = false;
            unloadCompletion.complete(null);
            unloadCompletion = null;
        } catch (RuntimeException | Error exception) {
            unloading = false;
            unloadCompletion.complete(null);
            unloadCompletion = null;
            throw exception;
        }
    }

    private synchronized void flush() {
        if (discarded || !created || islandInstance == null || world == null) return;

        IslandLifecycle.run(IslandLifecyclePhase.SAVE, lifecycleContext());
        save();
    }

    private void save() {
        new PolarLoader(world).saveInstance(islandInstance);
        IslandWorldStorage.save(database, world, islandVersion);
    }

    private InstanceContainer createInstanceContainer() {
        RegistryKey<DimensionType> dimensionTypeKey = MinecraftServer.getDimensionTypeRegistry().getKey(
                Key.key("skyblock:island")
        );
        return MinecraftServer.getInstanceManager().createInstanceContainer(dimensionTypeKey);
    }

    private IslandLifecycleContext lifecycleContext() {
        List<SkyBlockPlayer> onlineMembers = IslandMembers.onlineMembers(profileID, coop);
        List<UUID> memberProfiles = IslandMembers.memberProfiles(profileID, coop);
        return new IslandLifecycleContext(this, coop != null, onlineMembers, memberProfiles);
    }

    private void migrateIfNeeded() {
        int oldVersion = islandVersion;
        if (islandVersion >= HypixelConst.getCurrentIslandVersion()) return;

        MathUtility.delay(() -> SkyBlockGenericLoader.getLoadedPlayers().stream()
                .filter(player -> player.getSkyBlockIsland().getIslandID() == islandID)
                .forEach(player -> player.getLogHandler().debug(Text.of("Your island was migrated from version <c>{} <f>to <a>{}<f>!",
                        oldVersion, HypixelConst.getCurrentIslandVersion()))), 20);

        islandVersion = HypixelConst.getCurrentIslandVersion();
    }

    public static boolean hasIsland(UUID islandID) {
        return loadedIslands.containsKey(islandID);
    }

    public static SkyBlockIsland getOrCreate(UUID islandID, UUID profileID) {
        return getOrCreate(islandID, profileID, ProfileMode.CLASSIC);
    }

    public static SkyBlockIsland getOrCreate(UUID islandID, UUID profileID, ProfileMode profileMode) {
        while (true) {
            SkyBlockIsland existing = loadedIslands.get(islandID);
            if (existing == null) {
                SkyBlockIsland created = new SkyBlockIsland(islandID, profileID, profileMode);
                existing = loadedIslands.get(islandID);
                if (existing == created) return created;
                continue;
            }

            CompletableFuture<Void> unloading = existing.getUnloadCompletion();
            if (unloading != null) unloading.join();
            if (loadedIslands.get(islandID) == existing && unloading == null) return existing;
        }
    }

    private synchronized CompletableFuture<Void> getUnloadCompletion() {
        return unloading ? unloadCompletion : null;
    }

    public static @Nullable SkyBlockIsland getIsland(UUID islandID) {
        if (!loadedIslands.containsKey(islandID)) return null;
        return loadedIslands.get(islandID);
    }

    public static boolean discard(UUID islandID) {
        SkyBlockIsland island = loadedIslands.get(islandID);
        if (island == null) return false;
        island.discarded = true;
        return true;
    }

    public static void runVacantLoop(Scheduler scheduler) {
        registerShutdownHook();

        scheduler.submitTask(() -> {
            loadedIslands.values().forEach(SkyBlockIsland::runVacantCheck);
            return TaskSchedule.tick(4);
        }, ExecutionType.TICK_END);
    }

    private static void registerShutdownHook() {
        if (!shutdownHookRegistered.compareAndSet(false, true)) return;

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            Logger.info("Saving {} loaded SkyBlock island(s) before shutdown", loadedIslands.size());
            loadedIslands.values().forEach(island -> {
                try {
                    island.flush();
                } catch (Throwable throwable) {
                    Logger.error(throwable, "[{}] Failed to save island during shutdown", island.islandID);
                }
            });
        }, "skyblock-island-shutdown-save"));
    }
}
