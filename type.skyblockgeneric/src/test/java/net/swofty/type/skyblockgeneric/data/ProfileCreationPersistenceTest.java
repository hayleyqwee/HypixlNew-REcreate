package net.swofty.type.skyblockgeneric.data;

import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.minestom.server.MinecraftServer;
import net.minestom.server.network.packet.server.SendablePacket;
import net.minestom.server.network.packet.server.play.BossBarPacket;
import net.swofty.DataAPI;
import net.swofty.PlayerField;
import net.swofty.LinkedField;
import net.swofty.commons.data.SwoftyData;
import net.swofty.commons.skyblock.item.ItemType;
import net.swofty.commons.skyblock.item.attribute.ItemAttribute;
import net.swofty.type.generic.data.DataWriteQueue;
import net.swofty.type.generic.data.mongodb.UserDatabase;
import net.swofty.type.skyblockgeneric.data.datapoints.DatapointPetData;
import net.swofty.type.skyblockgeneric.item.ItemConfigParser;
import net.swofty.type.skyblockgeneric.item.SkyBlockItem;
import net.swofty.type.skyblockgeneric.mission.MissionData;
import net.swofty.type.skyblockgeneric.mission.missions.MissionBreakLog;
import net.swofty.type.skyblockgeneric.mission.missions.MissionCraftWorkbench;
import org.junit.jupiter.api.*;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

class ProfileCreationPersistenceTest {
    private Object previousAccount;
    private Object previousProfile;
    private Object previousPool;
    private volatile UUID linkedProfile;
    private final java.util.Set<UUID> releasedLinks = ConcurrentHashMap.newKeySet();
    private volatile boolean rejectNewProfileFlush;
    private final java.util.concurrent.CountDownLatch creationReleased = new java.util.concurrent.CountDownLatch(1);

    @BeforeAll static void initialize() {
        MinecraftServer.init();
        if (ItemAttribute.getPossibleAttributes().isEmpty()) ItemAttribute.registerItemAttributes();
        net.swofty.commons.text.Text.translationKeyLookup(key -> key.endsWith(".1"));
    }

    @AfterAll static void stop() { MinecraftServer.stopCleanly(); }

    @BeforeEach void installStorage() throws Exception {
        Map<String, Object> storage = new ConcurrentHashMap<>();
        DataAPI api = (DataAPI) Proxy.newProxyInstance(DataAPI.class.getClassLoader(), new Class<?>[]{DataAPI.class},
                (_, method, args) -> {
                    if (method.getName().equals("link")) { linkedProfile = (UUID) args[0]; return null; }
                    if (method.getName().equals("unloadLink")) {
                        releasedLinks.add((UUID) args[1]);
                        creationReleased.countDown();
                        return null;
                    }
                    if (method.getName().equals("flush") && rejectNewProfileFlush && args[0].equals(linkedProfile)) {
                        throw new IllegalStateException("New profile storage unavailable");
                    }
                    if (method.getName().equals("get") || method.getName().equals("set")) {
                        String key = args[0] + ":" + (args[1] instanceof PlayerField<?> field
                                ? field.fullKey() : ((LinkedField<?, ?>) args[1]).fullKey());
                        if (method.getName().equals("get")) return storage.get(key);
                        if (args[2] == null) storage.remove(key); else storage.put(key, args[2]);
                        return null;
                    }
                    if (method.getName().equals("load") || method.getName().equals("flush")
                            || method.getName().equals("unload")) return null;
                    throw new UnsupportedOperationException(method.toString());
                });
        previousAccount = field("account").get(null);
        previousProfile = field("profile").get(null);
        previousPool = field("pool").get(null);
        field("account").set(null, api);
        field("profile").set(null, api);
        field("pool").set(null, new redis.clients.jedis.JedisPool() {
            @Override public redis.clients.jedis.Jedis getResource() {
                return new redis.clients.jedis.Jedis() {
                    @Override public String hget(String key, String name) { return null; }
                    @Override public void close() {}
                };
            }
        });
    }

    @AfterEach void restoreStorage() throws Exception {
        rejectNewProfileFlush = false;
        DataWriteQueue.drainAll();
        field("account").set(null, previousAccount);
        field("profile").set(null, previousProfile);
        field("pool").set(null, previousPool);
    }

    @Test void failedCreationReleasesItsCoopLinkAndKeepsTheSelectedProfile() throws Exception {
        var player = new CreationPlayer();
        UUID selected = UUID.randomUUID();
        var database = new UserDatabase(player.getUuid());
        var profiles = database.getProfiles();
        profiles.addProfile(selected);
        profiles.setCurrentlySelected(selected);
        database.saveProfiles(profiles);
        rejectNewProfileFlush = true;
        player.openView(new net.swofty.type.skyblockgeneric.gui.inventories.sbmenu.profiles.GUIProfileCreate(
                net.swofty.type.skyblockgeneric.user.ProfileMode.CLASSIC));
        var click = new net.minestom.server.event.inventory.InventoryPreClickEvent(
                player.getOpenInventory(), player, new net.minestom.server.inventory.click.Click.Left(11));
        new net.swofty.type.generic.gui.v2.event.ActionInventoryPreClick().onActionPlayerInventoryPreClick(click);
        assertTrue(click.isCancelled());
        assertTrue(player.failed.await(10, java.util.concurrent.TimeUnit.SECONDS));
        assertNotNull(linkedProfile);
        assertTrue(releasedLinks.contains(linkedProfile), "Failed creation must release its temporary coop link");
        assertEquals(selected, database.getProfiles().getCurrentlySelected());
        assertEquals(java.util.List.of(selected), database.getProfiles().getProfiles());
        net.swofty.type.generic.gui.v2.ViewNavigator.remove(player);
    }

    @Test void confirmationPersistsAnIndependentIronmanBeforeRequestingSwitch() throws Exception {
        var previousLoader = net.swofty.type.generic.HypixelConst.getTypeLoader();
        net.swofty.type.generic.HypixelConst.setTypeLoader((net.swofty.type.generic.HypixelTypeLoader) Proxy.newProxyInstance(
                net.swofty.type.generic.HypixelTypeLoader.class.getClassLoader(),
                new Class<?>[]{net.swofty.type.generic.HypixelTypeLoader.class},
                (_, method, _) -> method.getName().equals("getType") ? net.swofty.commons.ServerType.SKYBLOCK_HUB : null));
        var registered = net.swofty.type.generic.data.domain.PlayerDataService.class.getDeclaredField("registered");
        registered.setAccessible(true);
        @SuppressWarnings("unchecked")
        var domains = (java.util.List<Object>) registered.get(null);
        var domain = new SkyBlockDomain();
        domains.add(domain);
        var player = new CreationPlayer();
        try {
            UUID selected = UUID.randomUUID();
            var original = SkyBlockDataHandler.initUserWithDefaultData(player.getUuid(), selected);
            original.get(SkyBlockDataHandler.Data.COINS).deserializeValue("123.0");
            original.saveToApi();
            var database = new UserDatabase(player.getUuid());
            var profiles = database.getProfiles();
            profiles.addProfile(selected);
            profiles.setCurrentlySelected(selected);
            database.saveProfiles(profiles);
            player.openView(new net.swofty.type.skyblockgeneric.gui.inventories.sbmenu.profiles.GUIProfileCreate(
                    net.swofty.type.skyblockgeneric.user.ProfileMode.IRONMAN));
            var click = new net.minestom.server.event.inventory.InventoryPreClickEvent(
                    player.getOpenInventory(), player, new net.minestom.server.inventory.click.Click.Left(11));
            new net.swofty.type.generic.gui.v2.event.ActionInventoryPreClick().onActionPlayerInventoryPreClick(click);
            assertTrue(creationReleased.await(10, java.util.concurrent.TimeUnit.SECONDS));
            assertTrue(player.switchChecked.await(10, java.util.concurrent.TimeUnit.SECONDS));
            net.swofty.type.generic.data.domain.PlayerDataService.runLifecycleTransition(player.getUuid(), () -> {});
            assertTrue(click.isCancelled());
            assertEquals(java.util.List.of(selected, linkedProfile), database.getProfiles().getProfiles());
            var created = SkyBlockDataHandler.initUserWithDefaultData(player.getUuid(), linkedProfile);
            created.loadFromApi();
            assertEquals("IRONMAN", created.get(SkyBlockDataHandler.Data.PROFILE_MODE).getValue());
            assertEquals(linkedProfile, created.get(SkyBlockDataHandler.Data.ISLAND_UUID).getValue());
            assertEquals(0.0, created.get(SkyBlockDataHandler.Data.COINS).getValue());
            original.loadFromApi();
            assertEquals(123.0, original.get(SkyBlockDataHandler.Data.COINS).getValue());
            assertTrue(releasedLinks.contains(linkedProfile));
        } finally {
            domains.remove(domain);
            net.swofty.type.generic.HypixelConst.setTypeLoader(previousLoader);
            net.swofty.type.generic.gui.v2.ViewNavigator.remove(player);
        }
    }

    private static class CreationPlayer extends net.swofty.type.skyblockgeneric.user.SkyBlockPlayer {
        private final java.util.concurrent.CountDownLatch failed = new java.util.concurrent.CountDownLatch(1);
        private final java.util.concurrent.CountDownLatch switchChecked = new java.util.concurrent.CountDownLatch(1);
        private int onlineChecks;
        private CreationPlayer() {
            super(new net.minestom.server.network.player.GameProfile(UUID.randomUUID(), "CreationTest"),
                    new net.minestom.server.network.player.PlayerConnection() {
                        @Override public void sendPacket(net.minestom.server.network.packet.server.SendablePacket packet) {}
                        @Override public java.net.SocketAddress getRemoteAddress() {
                            return new java.net.InetSocketAddress("localhost", 25565);
                        }
                    });
        }
        @Override public boolean isOnline() {
            if (++onlineChecks == 1) return true;
            switchChecked.countDown();
            return false;
        }
        @Override public void sendMessage(String message) {
            if (message.contains("Failed to create profile")) failed.countDown();
        }
    }

    @Test void switchLoadsTargetAndRestoresOriginalWhenTargetLoadFails() throws Exception {
        var previousLoader = net.swofty.type.generic.HypixelConst.getTypeLoader();
        var tablist = new net.swofty.type.generic.tab.TablistManager() {
            @Override public java.util.List<net.swofty.type.generic.tab.TablistModule> getModules() { return java.util.List.of(); }
        };
        net.swofty.type.generic.HypixelConst.setTypeLoader((net.swofty.type.generic.HypixelTypeLoader) Proxy.newProxyInstance(
                net.swofty.type.generic.HypixelTypeLoader.class.getClassLoader(),
                new Class<?>[]{net.swofty.type.generic.HypixelTypeLoader.class},
                (_, method, _) -> switch (method.getName()) {
                    case "getType" -> net.swofty.commons.ServerType.SKYBLOCK_HUB;
                    case "getTablistManager" -> tablist;
                    default -> null;
                }));
        var player = new CreationPlayer() { @Override public boolean isOnline() { return true; } };
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        var database = new UserDatabase(player.getUuid());
        var profiles = database.getProfiles();
        for (UUID id : java.util.List.of(first, second)) {
            var handler = SkyBlockDataHandler.initUserWithDefaultData(player.getUuid(), id);
            handler.get(SkyBlockDataHandler.Data.COINS).deserializeValue(id.equals(first) ? "123.0" : "456.0");
            handler.saveToApi();
            profiles.addProfile(id);
        }
        profiles.setCurrentlySelected(first);
        database.saveProfiles(profiles);
        var failTarget = new java.util.concurrent.atomic.AtomicReference<UUID>();
        var applied = new java.util.concurrent.atomic.AtomicReference<UUID>();
        var service = net.swofty.type.generic.data.domain.PlayerDataService.class;
        var registered = service.getDeclaredField("registered");
        registered.setAccessible(true);
        @SuppressWarnings("unchecked") var domains = (java.util.List<Object>) registered.get(null);
        var domain = (net.swofty.type.generic.data.domain.PlayerDataDomain<?>) Proxy.newProxyInstance(
                service.getClassLoader(), new Class<?>[]{net.swofty.type.generic.data.domain.PlayerDataDomain.class},
                (_, method, _) -> {
                    switch (method.getName()) {
                        case "key": return SkyBlockDomain.KEY;
                        case "load": {
                            UUID selected = database.getProfiles().getCurrentlySelected();
                            if (selected.equals(failTarget.get())) throw new IllegalStateException("Target load failed");
                            var handler = SkyBlockDataHandler.initUserWithDefaultData(player.getUuid(), selected);
                            handler.loadFromApi();
                            net.swofty.type.generic.data.domain.PlayerDataService.store(SkyBlockDomain.KEY, player.getUuid(), handler);
                            break;
                        }
                        case "save": SkyBlockDataHandler.getUser(player).saveToApi(); break;
                        case "unload": net.swofty.type.generic.data.domain.PlayerDataService.evict(SkyBlockDomain.KEY, player.getUuid()); break;
                        case "applyToPlayer": applied.set(SkyBlockDataHandler.getUser(player).getCurrentProfileId()); break;
                    }
                    return null;
                });
        domains.add(0, domain);
        try {
            domain.load(player.getUuid());
            assertEquals(ProfileSwitcher.Result.SWITCHED, ProfileSwitcher.switchTo(player, second).get(10, java.util.concurrent.TimeUnit.SECONDS));
            assertEquals(second, applied.get());
            assertEquals(second, database.getProfiles().getCurrentlySelected());
            assertEquals(456.0, SkyBlockDataHandler.getUser(player).get(SkyBlockDataHandler.Data.COINS).getValue());
            failTarget.set(first);
            assertEquals(ProfileSwitcher.Result.FAILED, ProfileSwitcher.switchTo(player, first).get(10, java.util.concurrent.TimeUnit.SECONDS));
            assertEquals(second, database.getProfiles().getCurrentlySelected());
            assertEquals(second, SkyBlockDataHandler.getUser(player).getCurrentProfileId());
            assertEquals(second, applied.get());
            assertFalse(player.isDataTransitioning());
        } finally {
            domains.removeIf(candidate -> candidate == domain);
            net.swofty.type.generic.data.domain.PlayerDataService.evict(SkyBlockDomain.KEY, player.getUuid());
            net.swofty.type.generic.HypixelConst.setTypeLoader(previousLoader);
        }
    }

    @Test void newProfilesKeepTheirIdentityAndEveryDefaultFieldAfterReload() {
        UUID owner = UUID.randomUUID();
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        var database = new UserDatabase(owner);
        var profiles = database.getProfiles();
        profiles.setCurrentlySelected(first);
        for (UUID id : java.util.List.of(first, second)) {
            var handler = SkyBlockDataHandler.initUserWithDefaultData(owner, id);
            handler.get(SkyBlockDataHandler.Data.ISLAND_UUID).deserializeValue("\"" + id + "\"");
            handler.saveToApi();
            profiles.addProfile(id);
        }
        database.saveProfiles(profiles);
        var restoredIndex = database.getProfiles();
        assertEquals(java.util.List.of(first, second), restoredIndex.getProfiles());
        assertEquals(first, restoredIndex.getCurrentlySelected());
        var one = SkyBlockDataHandler.initUserWithDefaultData(owner, first);
        var two = SkyBlockDataHandler.initUserWithDefaultData(owner, second);
        for (var data : SkyBlockDataHandler.Data.values()) {
            Object value = one.get(data).getValue();
            if (value != null && !(value instanceof String || value instanceof Number
                    || value instanceof Boolean || value instanceof Enum<?> || value instanceof UUID)) {
                assertNotSame(value, two.get(data).getValue(), data.getKey());
            }
        }
        one.loadFromApi();
        two.loadFromApi();
        assertEquals(first, one.getCurrentProfileId());
        assertEquals(second, two.getCurrentProfileId());
        assertEquals(first, one.get(SkyBlockDataHandler.Data.ISLAND_UUID).getValue());
        assertEquals(second, two.get(SkyBlockDataHandler.Data.ISLAND_UUID).getValue());
        for (var data : SkyBlockDataHandler.Data.values()) {
            assertNotNull(one.get(data), data.getKey());
            assertNotNull(two.get(data), data.getKey());
            assertNotSame(one.get(data), two.get(data), data.getKey());
            if (data != SkyBlockDataHandler.Data.ISLAND_UUID) {
                assertEquals(one.get(data).getSerializedValue(), two.get(data).getSerializedValue(), data.getKey());
            }
        }
    }

    @Test void concurrentProfileStatsShareTheSamePetAbilities() throws Exception {
        var file = java.nio.file.Path.of("configuration/skyblock/items/pets.yml").toFile();
        @SuppressWarnings("unchecked") var entries = (java.util.List<Map<String, Object>>) net.swofty.commons.YamlFileUtils.loadYaml(file).get("items");
        var fish = ItemType.FLYING_FISH_PET;
        ItemConfigParser.parseItem(entries.stream().filter(e -> fish.name().equals(e.get("id"))).findFirst().orElseThrow()).register();
        var pet = new SkyBlockItem(fish);
        var pets = new DatapointPetData.UserPetData();
        pets.addPet(pet);
        pets.setEnabled(fish, true);
        var readers = new CyclicBarrier(8);
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            var results = IntStream.range(0, readers.getParties()).mapToObj(_ -> executor.submit(() -> {
                readers.await(5, TimeUnit.SECONDS);
                return pets.getAbilities(pet);
            })).toList();
            var abilities = results.getFirst().get(10, TimeUnit.SECONDS);
            assertFalse(abilities.isEmpty());
            for (var result : results) assertSame(abilities, result.get(10, TimeUnit.SECONDS));
        }
    }

    @Test void realDomainSwitchesInventoryAndEffectsAndPersistsBothProfiles() throws Exception {
        var createdSwitch = new java.util.concurrent.CountDownLatch(1);
        var visibleBars = ConcurrentHashMap.<UUID>newKeySet();
        var previousLoader = net.swofty.type.generic.HypixelConst.getTypeLoader();
        var tablist = new net.swofty.type.generic.tab.TablistManager() {
            @Override public java.util.List<net.swofty.type.generic.tab.TablistModule> getModules() { return java.util.List.of(); }
        };
        net.swofty.type.generic.HypixelConst.setTypeLoader((net.swofty.type.generic.HypixelTypeLoader) Proxy.newProxyInstance(
                net.swofty.type.generic.HypixelTypeLoader.class.getClassLoader(),
                new Class<?>[]{net.swofty.type.generic.HypixelTypeLoader.class},
                (_, method, _) -> switch (method.getName()) {
                    case "getType" -> net.swofty.commons.ServerType.SKYBLOCK_HUB;
                    case "getTablistManager" -> tablist;
                    default -> null;
                }));
        for (var file : net.swofty.commons.YamlFileUtils.getYamlFiles(java.nio.file.Path.of("configuration/skyblock/items").toFile())) {
            @SuppressWarnings("unchecked") var entries = (java.util.List<Map<String, Object>>) net.swofty.commons.YamlFileUtils.loadYaml(file).get("items");
            for (var entry : entries) net.swofty.type.skyblockgeneric.item.ItemConfigParser.parseItem(entry).register();
        }
        var player = new CreationPlayer() {
            private final net.swofty.type.generic.data.HypixelDataHandler account =
                    net.swofty.type.generic.data.HypixelDataHandler.initUserWithDefaultData(getUuid());
            @Override public void sendPacket(SendablePacket packet) {
                if (packet instanceof BossBarPacket bar) {
                    if (bar.action() instanceof BossBarPacket.AddAction) visibleBars.add(bar.uuid());
                    if (bar.action() instanceof BossBarPacket.RemoveAction) visibleBars.remove(bar.uuid());
                }
                super.sendPacket(packet);
            }
            @Override public SkyBlockDataHandler getSkyblockDataHandler() { return SkyBlockDataHandler.getUser(this); }
            @Override public net.swofty.type.generic.user.categories.Rank getRank() {
                return net.swofty.type.generic.user.categories.Rank.DEFAULT;
            }
            @Override public net.minestom.server.entity.PlayerSkin getSkin() {
                return new net.minestom.server.entity.PlayerSkin("", "");
            }
            @Override public java.util.Optional<net.swofty.type.generic.data.HypixelDataHandler> getOptionalDataHandler() {
                return java.util.Optional.of(account);
            }
            @Override public boolean isOnline() { return true; }
            @Override public void sendMessage(String message) {
                if (message.contains("Successfully switched profile") && getProfiles().getProfiles().size() == 3) {
                    createdSwitch.countDown();
                }
            }
        };
        var registered = net.swofty.type.generic.data.domain.PlayerDataService.class.getDeclaredField("registered");
        registered.setAccessible(true);
        @SuppressWarnings("unchecked") var domains = (java.util.List<Object>) registered.get(null);
        var domain = new SkyBlockDomain();
        domains.add(0, domain);
        var islands = new java.util.ArrayList<UUID>();
        try {
            var first = SkyBlockDataHandler.initUserWithDefaultData(player.getUuid(), UUID.randomUUID());
            var second = SkyBlockDataHandler.initUserWithDefaultData(player.getUuid(), UUID.randomUUID());
            for (var handler : java.util.List.of(first, second)) {
                handler.get(SkyBlockDataHandler.Data.ISLAND_UUID).deserializeValue("\"" + handler.getCurrentProfileId() + "\"");
                islands.add(handler.getCurrentProfileId());
            }
            first.get(SkyBlockDataHandler.Data.INVENTORY, net.swofty.type.skyblockgeneric.data.datapoints.DatapointInventory.class)
                    .getValue().getItems().put(0, new net.swofty.type.skyblockgeneric.item.SkyBlockItem(
                            net.swofty.commons.skyblock.item.ItemType.DIAMOND, 3).toUnderstandable());
            first.get(SkyBlockDataHandler.Data.GOD_POTION_EXPIRATION_DATE).deserializeValue(Long.toString(System.currentTimeMillis() + 60000));
            first.get(SkyBlockDataHandler.Data.BOOSTER_COOKIE_EXPIRATION_DATE).deserializeValue(Long.toString(System.currentTimeMillis() + 60000));
            first.get(SkyBlockDataHandler.Data.BITS).deserializeValue("4800");
            first.saveToApi();
            second.saveToApi();
            var profiles = new UserDatabase(player.getUuid()).getProfiles();
            profiles.addProfile(first.getCurrentProfileId());
            profiles.addProfile(second.getCurrentProfileId());
            profiles.setCurrentlySelected(first.getCurrentProfileId());
            new UserDatabase(player.getUuid()).saveProfiles(profiles);
            domain.load(player.getUuid());
            domain.attach(player);
            MissionData.registerMission(MissionBreakLog.class);
            MissionData.registerMission(MissionCraftWorkbench.class);
            domain.applyToPlayer(player);
            assertEquals(first.getCurrentProfileId(), player.getSkyBlockIsland().getIslandID());
            assertEquals(net.minestom.server.item.Material.DIAMOND, player.getInventory().getItemStack(0).material());
            assertEquals(3, player.getInventory().getItemStack(0).amount());
            assertFalse(player.getActiveEffects().isEmpty());
            assertFalse(player.getStatistics().getDisplayableActiveEffects().isEmpty());
            assertEquals(4800, player.getBits());
            var firstPet = new net.swofty.type.skyblockgeneric.item.SkyBlockItem(net.swofty.commons.skyblock.item.ItemType.BEE_PET);
            player.getPetData().addPet(firstPet);
            player.getPetData().setEnabled(firstPet, true);
            var firstPetId = firstPet.getAttributeHandler().getUniqueTrackedID();
            net.swofty.type.skyblockgeneric.mission.MissionData.registerMission(
                    net.swofty.type.skyblockgeneric.mission.missions.blacksmith.MissionTalkToBlacksmith.class);
            net.swofty.type.skyblockgeneric.mission.MissionData.registerMission(
                    net.swofty.type.skyblockgeneric.mission.missions.blacksmith.MissionMineCoal.class);
            net.swofty.type.skyblockgeneric.levels.SkyBlockLevelCause.initializeCauses();
            assertTrue(player.getMissionData().isCurrentlyActive("break_log"));
            player.getMissionData().endMission(MissionBreakLog.class);
            assertTrue(player.getMissionData().isCurrentlyActive("craft_workbench"));
            player.getMissionData().startMission(net.swofty.type.skyblockgeneric.mission.missions.blacksmith.MissionTalkToBlacksmith.class);
            player.getMissionData().endMission(net.swofty.type.skyblockgeneric.mission.missions.blacksmith.MissionTalkToBlacksmith.class);
            player.getMissionData().getMission("mission_mine_coal").getKey().setMissionProgress(4);
            player.getMissionData().getMission("mission_mine_coal").getKey().getCustomData().put("checkpoint", 7);
            player.showBossBar(BossBar.bossBar(Component.text("Mine coal"), 0.4f, BossBar.Color.YELLOW, BossBar.Overlay.PROGRESS));
            assertEquals(1, visibleBars.size());
            assertEquals(ProfileSwitcher.Result.SWITCHED, ProfileSwitcher.switchTo(player, second.getCurrentProfileId())
                    .get(10, java.util.concurrent.TimeUnit.SECONDS));
            assertTrue(visibleBars.isEmpty(), "The client must receive a removal for the old profile's objective");
            assertEquals(second.getCurrentProfileId(), player.getSkyblockDataHandler().getCurrentProfileId());
            assertEquals(second.getCurrentProfileId(), player.getSkyBlockIsland().getIslandID());
            assertTrue(player.getInventory().getItemStack(0).isAir());
            assertTrue(player.getActiveEffects().isEmpty());
            assertTrue(player.getStatistics().getDisplayableActiveEffects().isEmpty());
            assertEquals(0, player.getBits());
            assertFalse(player.isBoosterCookieActive());
            assertFalse(player.isAllowFlying());
            assertTrue(player.getPetData().getPetsMap().isEmpty());
            assertNull(player.getPetData().getEnabledPet());
            assertNull(player.getMissionData().getMission("mission_mine_coal"));
            assertTrue(player.getMissionData().isCurrentlyActive("break_log"));
            assertNull(player.getMissionData().getMission("craft_workbench"));
            assertFalse(player.getMissionData().hasCompleted("talk_to_blacksmith"));
            var secondPet = new net.swofty.type.skyblockgeneric.item.SkyBlockItem(net.swofty.commons.skyblock.item.ItemType.BEE_PET);
            secondPet.getAttributeHandler().setRarity(net.swofty.commons.skyblock.item.Rarity.EPIC);
            secondPet.getAttributeHandler().getPetData().setLevel(50, net.swofty.commons.skyblock.item.Rarity.EPIC);
            player.getPetData().addPet(secondPet);
            player.getPetData().setEnabled(secondPet, true);
            var secondPetId = secondPet.getAttributeHandler().getUniqueTrackedID();
            player.getMissionData().startMission(net.swofty.type.skyblockgeneric.mission.missions.blacksmith.MissionMineCoal.class);
            player.getMissionData().getMission("mission_mine_coal").getKey().setMissionProgress(1);
            player.getInventory().setItemStack(0, new net.swofty.type.skyblockgeneric.item.SkyBlockItem(
                    net.swofty.commons.skyblock.item.ItemType.EMERALD, 5).getItemStack());
            player.setCoins(456);
            assertEquals(ProfileSwitcher.Result.SWITCHED, ProfileSwitcher.switchTo(player, first.getCurrentProfileId())
                    .get(10, java.util.concurrent.TimeUnit.SECONDS));
            assertEquals(first.getCurrentProfileId(), new UserDatabase(player.getUuid()).getProfiles().getCurrentlySelected());
            assertEquals(net.minestom.server.item.Material.DIAMOND, player.getInventory().getItemStack(0).material());
            assertEquals(3, player.getInventory().getItemStack(0).amount());
            assertEquals(4800, player.getBits());
            assertTrue(player.isBoosterCookieActive());
            assertFalse(player.getActiveEffects().isEmpty());
            assertFalse(player.isDataTransitioning());
            assertEquals(1, player.getPetData().getPetsMap().size());
            assertEquals(firstPetId, player.getPetData().getEnabledPet().getAttributeHandler().getUniqueTrackedID());
            assertTrue(player.getMissionData().hasCompleted("talk_to_blacksmith"));
            assertTrue(player.getMissionData().hasCompleted("break_log"));
            assertFalse(player.getMissionData().isCurrentlyActive("break_log"));
            assertTrue(player.getMissionData().isCurrentlyActive("craft_workbench"));
            assertEquals(4, player.getMissionData().getMission("mission_mine_coal").getKey().getMissionProgress());
            assertEquals(7, player.getMissionData().getMission("mission_mine_coal").getKey().getCustomData().get("checkpoint"));
            assertSame(player, player.getMissionData().getSkyBlockPlayer());
            second.loadFromApi();
            assertEquals(456.0, second.get(SkyBlockDataHandler.Data.COINS).getValue());
            var secondInventory = second.get(SkyBlockDataHandler.Data.INVENTORY,
                    net.swofty.type.skyblockgeneric.data.datapoints.DatapointInventory.class).getValue();
            var savedItem = new net.swofty.type.skyblockgeneric.item.SkyBlockItem(secondInventory.getItems().get(0));
            assertEquals(net.swofty.commons.skyblock.item.ItemType.EMERALD, savedItem.getAttributeHandler().getPotentialType());
            assertEquals(5, savedItem.getAmount());
            assertEquals(0, second.get(SkyBlockDataHandler.Data.BITS).getValue());
            var savedPets = second.get(SkyBlockDataHandler.Data.PET_DATA,
                    net.swofty.type.skyblockgeneric.data.datapoints.DatapointPetData.class).getValue();
            assertEquals(1, savedPets.getPetsMap().size());
            assertEquals(secondPetId, savedPets.getEnabledPet().getAttributeHandler().getUniqueTrackedID());
            assertNotEquals(firstPetId, secondPetId);
            assertEquals(50, savedPets.getEnabledPet().getAttributeHandler().getPetData()
                    .getAsLevel(net.swofty.commons.skyblock.item.Rarity.EPIC));
            var savedMissions = second.get(SkyBlockDataHandler.Data.MISSION_DATA,
                    net.swofty.type.skyblockgeneric.data.datapoints.DatapointMissionData.class).getValue();
            assertEquals(1, savedMissions.getMission("mission_mine_coal").getKey().getMissionProgress());
            assertFalse(savedMissions.hasCompleted("talk_to_blacksmith"));
            player.openView(new net.swofty.type.skyblockgeneric.gui.inventories.sbmenu.profiles.GUIProfileCreate(
                    net.swofty.type.skyblockgeneric.user.ProfileMode.IRONMAN));
            var click = new net.minestom.server.event.inventory.InventoryPreClickEvent(
                    player.getOpenInventory(), player, new net.minestom.server.inventory.click.Click.Left(11));
            new net.swofty.type.generic.gui.v2.event.ActionInventoryPreClick().onActionPlayerInventoryPreClick(click);
            assertTrue(createdSwitch.await(10, java.util.concurrent.TimeUnit.SECONDS));
            var createdProfiles = new UserDatabase(player.getUuid()).getProfiles();
            UUID createdId = createdProfiles.getCurrentlySelected();
            islands.add(createdId);
            assertEquals(3, createdProfiles.getProfiles().size());
            assertNotEquals(first.getCurrentProfileId(), createdId);
            assertNotEquals(second.getCurrentProfileId(), createdId);
            assertEquals(createdId, player.getSkyblockDataHandler().getCurrentProfileId());
            assertEquals(createdId, player.getSkyBlockIsland().getIslandID());
            assertEquals(net.swofty.type.skyblockgeneric.user.ProfileMode.IRONMAN, player.getProfileMode());
            assertTrue(player.getInventory().getItemStack(0).isAir());
            assertEquals(0, player.getCoins());
            assertEquals(0, player.getBits());
            assertTrue(player.getActiveEffects().isEmpty());
            assertTrue(player.getPetData().getPetsMap().isEmpty());
            assertEquals(1, player.getMissionData().getActiveMissions().size());
            assertTrue(player.getMissionData().isCurrentlyActive("break_log"));
            assertTrue(player.getMissionData().getCompletedMissions().isEmpty());
        } finally {
            domain.cleanup(player);
            domain.unload(player.getUuid());
            domains.removeIf(candidate -> candidate == domain);
            islands.forEach(net.swofty.type.skyblockgeneric.user.island.SkyBlockIsland::discard);
            net.swofty.type.generic.HypixelConst.setTypeLoader(previousLoader);
        }
    }

    @Test void recipeCategoryRendersUnlockedRecipesFromTheSelectedProfile() throws Exception {
        var previousLoader = net.swofty.type.generic.HypixelConst.getTypeLoader();
        net.swofty.type.generic.HypixelConst.setTypeLoader((net.swofty.type.generic.HypixelTypeLoader) Proxy.newProxyInstance(
                net.swofty.type.generic.HypixelTypeLoader.class.getClassLoader(),
                new Class<?>[]{net.swofty.type.generic.HypixelTypeLoader.class},
                (_, method, _) -> method.getName().equals("getType") ? net.swofty.commons.ServerType.SKYBLOCK_HUB : null));
        for (var file : net.swofty.commons.YamlFileUtils.getYamlFiles(java.nio.file.Path.of("configuration/skyblock/items").toFile())) {
            @SuppressWarnings("unchecked") var entries = (java.util.List<Map<String, Object>>) net.swofty.commons.YamlFileUtils.loadYaml(file).get("items");
            for (var entry : entries) net.swofty.type.skyblockgeneric.item.ItemConfigParser.parseItem(entry).register();
        }
        net.swofty.type.skyblockgeneric.item.crafting.ShapedRecipe.CACHED_RECIPES.clear();
        net.swofty.type.skyblockgeneric.item.crafting.ShapelessRecipe.CACHED_RECIPES.clear();
        net.swofty.type.skyblockgeneric.SkyBlockGenericLoader.initializeItemRecipes();
        net.swofty.type.skyblockgeneric.slayer.SlayerRegistry.loadAll();
        var player = new CreationPlayer() {
            private final net.swofty.type.generic.data.HypixelDataHandler account =
                    net.swofty.type.generic.data.HypixelDataHandler.initUserWithDefaultData(getUuid());
            @Override public SkyBlockDataHandler getSkyblockDataHandler() { return SkyBlockDataHandler.getUser(this); }
            @Override public java.util.Optional<net.swofty.type.generic.data.HypixelDataHandler> getOptionalDataHandler() {
                return java.util.Optional.of(account);
            }
        };
        var type = net.swofty.type.skyblockgeneric.item.crafting.SkyBlockRecipe.RecipeType.MINING;
        var unlocked = SkyBlockDataHandler.initUserWithDefaultData(player.getUuid(), UUID.randomUUID());
        var fresh = SkyBlockDataHandler.initUserWithDefaultData(player.getUuid(), UUID.randomUUID());
        try {
            net.swofty.type.generic.data.domain.PlayerDataService.store(SkyBlockDomain.KEY, player.getUuid(), unlocked);
            for (var category : net.swofty.type.skyblockgeneric.collection.CollectionCategories.getCategories()) {
                for (var collection : category.getCollections()) player.getCollection().set(collection.type(), Integer.MAX_VALUE);
            }
            var firstState = net.swofty.type.skyblockgeneric.gui.inventories.sbmenu.recipe.GUIRecipeCategory.createInitialState(player, type);
            assertTrue(firstState.items().size() > 28, "Mining category should contain the unlocked collection recipes");
            assertEquals(firstState.items().size(), firstState.items().stream()
                    .map(recipe -> recipe.getResult().getAttributeHandler().getPotentialType()).distinct().count());
            player.openView(new net.swofty.type.skyblockgeneric.gui.inventories.sbmenu.recipe.GUIRecipeCategory(type), firstState);
            var firstItem = player.getOpenInventory().getItemStack(10);
            assertFalse(firstItem.isAir());
            assertNotEquals(net.minestom.server.item.Material.GRAY_DYE, firstItem.material());
            assertEquals(net.minestom.server.item.Material.ARROW, player.getOpenInventory().getItemStack(53).material());
            net.swofty.type.generic.gui.v2.ViewNavigator.remove(player);
            net.swofty.type.generic.data.domain.PlayerDataService.store(SkyBlockDomain.KEY, player.getUuid(), fresh);
            var freshState = net.swofty.type.skyblockgeneric.gui.inventories.sbmenu.recipe.GUIRecipeCategory.createInitialState(player, type);
            assertTrue(freshState.items().size() < firstState.items().size());
            assertTrue(freshState.items().stream().allMatch(recipe -> recipe.getCanCraft().apply(player).allowed()));
            player.openView(new net.swofty.type.skyblockgeneric.gui.inventories.sbmenu.recipe.GUIRecipeCategory(type), freshState);
            assertNotEquals(firstItem, player.getOpenInventory().getItemStack(10));
            net.swofty.type.generic.gui.v2.ViewNavigator.remove(player);
            net.swofty.type.generic.data.domain.PlayerDataService.store(SkyBlockDomain.KEY, player.getUuid(), unlocked);
            var restoredState = net.swofty.type.skyblockgeneric.gui.inventories.sbmenu.recipe.GUIRecipeCategory.createInitialState(player, type);
            assertEquals(firstState.items(), restoredState.items());
        } finally {
            net.swofty.type.generic.gui.v2.ViewNavigator.remove(player);
            net.swofty.type.generic.data.domain.PlayerDataService.evict(SkyBlockDomain.KEY, player.getUuid());
            net.swofty.type.generic.HypixelConst.setTypeLoader(previousLoader);
        }
    }

    @Test void npcPurchasesAndBuybackBelongOnlyToTheProfileThatMadeThem() {
        UUID owner = UUID.randomUUID();
        var one = SkyBlockDataHandler.initUserWithDefaultData(owner, UUID.randomUUID());
        var two = SkyBlockDataHandler.initUserWithDefaultData(owner, UUID.randomUUID());
        var item = new net.swofty.type.skyblockgeneric.item.SkyBlockItem(
                net.swofty.commons.skyblock.item.ItemType.DIAMOND).toUnderstandable();
        var firstShop = one.get(SkyBlockDataHandler.Data.SHOPPING_DATA,
                net.swofty.type.skyblockgeneric.data.datapoints.DatapointShopData.class).getValue();
        var secondShop = two.get(SkyBlockDataHandler.Data.SHOPPING_DATA,
                net.swofty.type.skyblockgeneric.data.datapoints.DatapointShopData.class).getValue();
        firstShop.documentPurchase(item, 64);
        firstShop.pushBuyback(item, 4);
        assertEquals(576, firstShop.getStock(item));
        assertEquals(640, secondShop.getStock(item));
        assertFalse(secondShop.hasAnythingToBuyback());
        var snapshot = new net.swofty.commons.protocol.serializers.PlayerShopDataSerializer().clone(firstShop);
        snapshot.documentPurchase(item, 32);
        snapshot.popBuyback();
        assertEquals(576, firstShop.getStock(item));
        assertTrue(firstShop.hasAnythingToBuyback());
        one.saveToApi();
        two.saveToApi();
        one.loadFromApi();
        two.loadFromApi();
        assertTrue(one.get(SkyBlockDataHandler.Data.SHOPPING_DATA,
                net.swofty.type.skyblockgeneric.data.datapoints.DatapointShopData.class).getValue().hasAnythingToBuyback());
        assertFalse(two.get(SkyBlockDataHandler.Data.SHOPPING_DATA,
                net.swofty.type.skyblockgeneric.data.datapoints.DatapointShopData.class).getValue().hasAnythingToBuyback());
    }

    private static Field field(String name) throws Exception {
        Field field = SwoftyData.class.getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }
}

