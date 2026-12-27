package net.swofty.type.skyblockgeneric.mission;

import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.event.player.PlayerMoveEvent;
import net.minestom.server.instance.Instance;
import net.minestom.server.item.Material;
import net.minestom.server.network.packet.server.SendablePacket;
import net.minestom.server.network.player.GameProfile;
import net.minestom.server.network.player.PlayerConnection;
import net.swofty.commons.ServerType;
import net.swofty.commons.skyblock.item.ItemType;
import net.swofty.commons.skyblock.item.attribute.ItemAttribute;
import net.swofty.type.generic.HypixelConst;
import net.swofty.type.generic.HypixelTypeLoader;
import net.swofty.type.generic.data.domain.DomainKey;
import net.swofty.type.generic.data.domain.PlayerDataDomain;
import net.swofty.type.generic.data.domain.PlayerDataService;
import net.swofty.type.generic.user.HypixelPlayer;
import net.swofty.type.skyblockgeneric.data.SkyBlockDataHandler;
import net.swofty.type.skyblockgeneric.data.datapoints.DatapointMissionData;
import net.swofty.type.skyblockgeneric.event.actions.player.ActionPlayerTravel;
import net.swofty.type.skyblockgeneric.event.custom.CustomBlockBreakEvent;
import net.swofty.type.skyblockgeneric.event.custom.ItemCraftEvent;
import net.swofty.type.skyblockgeneric.event.custom.JerryClickedEvent;
import net.swofty.type.skyblockgeneric.event.custom.PlayerRegionChangeEvent;
import net.swofty.type.skyblockgeneric.item.SkyBlockItem;
import net.swofty.type.skyblockgeneric.levels.SkyBlockLevelCause;
import net.swofty.type.skyblockgeneric.levels.causes.MissionLevelCause;
import net.swofty.type.skyblockgeneric.mission.missions.*;
import net.swofty.type.skyblockgeneric.region.RegionType;
import net.swofty.type.skyblockgeneric.structure.structures.IslandPortal;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;
import org.junit.jupiter.api.*;

import java.lang.reflect.Proxy;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class StartingProgressionTest {
    private HypixelTypeLoader previousLoader;

    @BeforeAll
    static void initialize() {
        MinecraftServer.init();
        if (ItemAttribute.getPossibleAttributes().isEmpty()) ItemAttribute.registerItemAttributes();
        for (Class<? extends SkyBlockMission> type : MissionSet.GETTING_STARTED.getMissions()) {
            MissionData.registerMission(type);
        }
        for (String id : MissionData.getAllMissionIDs()) {
            SkyBlockLevelCause.getCauses().put("mission-" + id, new MissionLevelCause(id));
        }
    }

    @BeforeEach
    void setIslandLoader() {
        previousLoader = HypixelConst.getTypeLoader();
        HypixelConst.setTypeLoader((HypixelTypeLoader) Proxy.newProxyInstance(
                HypixelTypeLoader.class.getClassLoader(), new Class<?>[]{HypixelTypeLoader.class},
                (_, method, _) -> method.getName().equals("getType") ? ServerType.SKYBLOCK_ISLAND : null));
    }

    @AfterEach
    void restoreLoader() {
        HypixelConst.setTypeLoader(previousLoader);
    }

    @AfterAll
    static void stop() {
        MinecraftServer.stopCleanly();
    }

    @Test
    void onlyANaturalLogAdvancesTheFirstObjective() {
        TestPlayer player = new TestPlayer();
        MissionData data = player.getMissionData();
        data.startMission(MissionBreakLog.class);
        MissionBreakLog mission = new MissionBreakLog();

        mission.endMission(breakBlock(player, Material.STONE, false));
        mission.endMission(breakBlock(player, Material.OAK_LOG, true));
        assertTrue(data.isCurrentlyActive(MissionBreakLog.class));

        mission.endMission(breakBlock(player, Material.OAK_LOG, false));
        assertTrue(data.hasCompleted(MissionBreakLog.class));
        assertTrue(data.isCurrentlyActive(MissionCraftWorkbench.class));
        mission.endMission(breakBlock(player, Material.OAK_LOG, false));
        assertEquals(1, data.getCompletedMissions().size());
    }

    @Test
    void petIsCleanedBeforeProfileUnloadAndDisconnectCacheCleanupNeedsNoProfile() {
        TestPlayer player = new TestPlayer();
        AtomicInteger cleanups = new AtomicInteger();
        player.data.get(SkyBlockDataHandler.Data.PET_DATA,
                net.swofty.type.skyblockgeneric.data.datapoints.DatapointPetData.class)
                .setValue(new net.swofty.type.skyblockgeneric.data.datapoints.DatapointPetData.UserPetData() {
                    @Override public void updatePetEntityImpl(SkyBlockPlayer owner) {
                        assertNull(owner);
                        cleanups.incrementAndGet();
                    }
                });
        var key = net.swofty.type.skyblockgeneric.data.SkyBlockDomain.KEY;
        PlayerDataService.store(key, player.getUuid(), player.data);
        new net.swofty.type.skyblockgeneric.data.SkyBlockDomain().cleanup(player);
        PlayerDataService.evict(key, player.getUuid());
        assertDoesNotThrow(() -> new net.swofty.type.skyblockgeneric.event.actions.player.data.ActionPlayerClearSkyBlockCache()
                .run(new net.minestom.server.event.player.PlayerDisconnectEvent(player)));
        assertEquals(1, cleanups.get());
    }

    @Test
    void failedDisconnectSaveKeepsTheLoadedProfileUntilItCanBeSaved() {
        TestPlayer player = new TestPlayer();
        var key = new DomainKey<>("failed-disconnect-test", SkyBlockDataHandler.class);
        AtomicBoolean unavailable = new AtomicBoolean(true);
        AtomicInteger unloads = new AtomicInteger();
        PlayerDataService.register(new PlayerDataDomain<SkyBlockDataHandler>() {
            @Override public DomainKey<SkyBlockDataHandler> key() { return key; }
            @Override public boolean appliesTo(ServerType type) { return type == ServerType.SKYBLOCK_ISLAND; }
            @Override public void load(UUID uuid) { PlayerDataService.store(key, uuid, player.data); }
            @Override public void applyToPlayer(HypixelPlayer ignored) {}
            @Override public void save(HypixelPlayer saving) {
                if (saving == player && unavailable.get()) throw new IllegalStateException("Storage unavailable");
            }
            @Override public void unload(UUID uuid) {
                unloads.incrementAndGet();
                PlayerDataService.evict(key, uuid);
            }
        });
        PlayerDataService.loadAll(ServerType.SKYBLOCK_ISLAND, player.getUuid());
        assertThrows(IllegalStateException.class,
                () -> PlayerDataService.saveAndUnloadAll(ServerType.SKYBLOCK_ISLAND, player));
        assertSame(player.data, PlayerDataService.get(key, player.getUuid()));
        assertEquals(0, unloads.get());

        unavailable.set(false);
        PlayerDataService.saveAndUnloadAll(ServerType.SKYBLOCK_ISLAND, player);
        assertFalse(PlayerDataService.isLoaded(key, player.getUuid()));
        assertEquals(1, unloads.get());
    }

    @Test
    void missionSnapshotDoesNotShareNestedDataWithTheActiveProfile() throws Exception {
        DatapointMissionData original = new DatapointMissionData("missions", new MissionData());
        original.getValue().getActiveMissions().add(new MissionData.ActiveMission("talk_to_jerry", 0, false));
        var custom = original.getValue().getActiveMissions().getFirst().getCustomData();
        custom.put("nested", new ArrayList<>(List.of("original")));
        DatapointMissionData copy = (DatapointMissionData) original.deepClone();
        var cloned = copy.getValue().getActiveMissions().getFirst().getCustomData();
        ((List<String>) cloned.get("nested")).add("changed");
        cloned.put("talking", true);
        assertEquals(List.of("original"), custom.get("nested"));
        assertFalse(custom.containsKey("talking"));
    }

    @Test
    void jerryDialogueCanRestartAfterLoadingAnOldTalkingFlag() {
        TestPlayer player = new TestPlayer();
        MissionData data = player.getMissionData();
        data.startMission(MissionTalkJerry.class);
        data.getMission(MissionTalkJerry.class).getKey().getCustomData().put("talking", true);

        new MissionTalkJerry().onJerryClicked(new JerryClickedEvent(player));
        tickDialogue();

        assertTrue(data.hasCompleted(MissionTalkJerry.class));
        assertTrue(data.isCurrentlyActive(MissionUseTeleporter.class));
    }

    @Test
    void oldDialogueCannotCompleteThePreviousOrNewProfileAfterASwitch() {
        TestPlayer player = new TestPlayer();
        MissionData previous = player.getMissionData();
        previous.startMission(MissionTalkJerry.class);
        new MissionTalkJerry().onJerryClicked(new JerryClickedEvent(player));

        player.data = SkyBlockDataHandler.initUserWithDefaultData(player.getUuid(), UUID.randomUUID());
        MissionData next = player.getMissionData();
        next.startMission(MissionTalkJerry.class);
        tickDialogue();

        assertFalse(previous.hasCompleted(MissionTalkJerry.class));
        assertFalse(next.hasCompleted(MissionTalkJerry.class));
    }

    @Test
    void disconnectedDialogueLeavesTheMissionRestartable() {
        TestPlayer player = new TestPlayer();
        MissionData data = player.getMissionData();
        data.startMission(MissionTalkJerry.class);
        MissionTalkJerry mission = new MissionTalkJerry();
        mission.onJerryClicked(new JerryClickedEvent(player));
        player.online = false;
        tickDialogue();
        assertFalse(data.hasCompleted(MissionTalkJerry.class));

        player.online = true;
        mission.onJerryClicked(new JerryClickedEvent(player));
        tickDialogue();
        assertTrue(data.hasCompleted(MissionTalkJerry.class));
    }

    @Test
    void enteringThePortalAfterAnOrdinaryStepTransfersOnceOnTheFirstMovementInside() {
        var player = new TestPlayer();
        var instance = MinecraftServer.getInstanceManager().createInstanceContainer();
        var portal = new Pos(6.5, 100, 43.5);
        try {
            instance.loadChunk(portal).join();
            new IslandPortal(0, 6, 100, 43).setBlocks(instance);
            player.getMissionData().startMission(MissionUseTeleporter.class);
            var travel = new ActionPlayerTravel();
            player.standAt(instance, portal.sub(0, 0, 1));
            travel.run(new PlayerMoveEvent(player, portal.sub(0, 0, 0.6), true));
            assertTrue(player.transfers.isEmpty());
            player.standAt(instance, portal.sub(0, 0, 0.6));
            travel.run(new PlayerMoveEvent(player, portal, true));
            assertEquals(List.of(ServerType.SKYBLOCK_HUB), player.transfers);
            player.standAt(instance, portal);
            travel.run(new PlayerMoveEvent(player, portal.add(0.1, 0, 0), true));
            assertEquals(1, player.transfers.size());
        } finally {
            ActionPlayerTravel.delay.remove(player.getUuid());
            MinecraftServer.getInstanceManager().unregisterInstance(instance);
        }
    }

    @Test
    void startingChainCompletesInOrderAndPaysTheHubRewardOnce() {
        TestPlayer player = new TestPlayer();
        player.getMissionData().startMission(MissionBreakLog.class);
        new MissionBreakLog().endMission(breakBlock(player, Material.OAK_LOG, false));
        new MissionCraftWorkbench().onCraftEvent(new ItemCraftEvent(player, new SkyBlockItem(ItemType.CRAFTING_TABLE), null));
        new MissionCraftWoodenPickaxe().onCraftEvent(new ItemCraftEvent(player, new SkyBlockItem(ItemType.WOODEN_PICKAXE), null));
        new MissionTalkJerry().onJerryClicked(new JerryClickedEvent(player));
        tickDialogue();
        MissionUseTeleporter teleporter = new MissionUseTeleporter();
        var arrival = new PlayerRegionChangeEvent(player, null, RegionType.VILLAGE);
        teleporter.onRegionChange(arrival);
        teleporter.onRegionChange(arrival);

        assertTrue(MissionSet.GETTING_STARTED.hasCompleted(player));
        assertEquals(1000, player.getCoins());
        assertEquals(5, player.getMissionData().getCompletedMissions().size());

        var restored = new DatapointMissionData("missions");
        restored.deserializeValue(player.data.get(SkyBlockDataHandler.Data.MISSION_DATA).getSerializedValue());
        assertEquals(5, restored.getValue().getCompletedMissions().size());
        assertTrue(restored.getValue().getActiveMissions().isEmpty());
    }

    private static CustomBlockBreakEvent breakBlock(TestPlayer player, Material material, boolean placed) {
        return new CustomBlockBreakEvent(player, material, Pos.ZERO, List.of(), placed);
    }

    private static void tickDialogue() {
        for (int i = 0; i < 65; i++) MinecraftServer.getSchedulerManager().processTick();
    }

    private static final class TestPlayer extends SkyBlockPlayer {
        private SkyBlockDataHandler data;
        private boolean online = true;
        private final List<ServerType> transfers = new ArrayList<>();

        private TestPlayer() {
            super(new GameProfile(UUID.randomUUID(), "StartingTest"), new PlayerConnection() {
                @Override public void sendPacket(SendablePacket packet) {}
                @Override public SocketAddress getRemoteAddress() { return new InetSocketAddress("127.0.0.1", 25565); }
            });
            data = SkyBlockDataHandler.initUserWithDefaultData(getUuid(), UUID.randomUUID());
            data.get(SkyBlockDataHandler.Data.COINS).setUser(null);
        }

        private void standAt(Instance world, Pos location) {
            instance = world;
            position = location;
        }

        @Override public void sendTo(ServerType type) { transfers.add(type); }
        @Override public SkyBlockDataHandler getSkyblockDataHandler() { return data; }
        @Override public boolean isOnline() { return online; }
    }
}
