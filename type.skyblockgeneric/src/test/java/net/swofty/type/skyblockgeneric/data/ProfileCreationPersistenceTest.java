package net.swofty.type.skyblockgeneric.data;

import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Entity;
import net.minestom.server.entity.EntityType;
import net.minestom.server.entity.PlayerHand;
import net.minestom.server.entity.PlayerSkin;
import net.minestom.server.event.inventory.InventoryPreClickEvent;
import net.minestom.server.event.player.PlayerEntityInteractEvent;
import net.minestom.server.event.player.PlayerMoveEvent;
import net.minestom.server.inventory.click.Click;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.network.packet.server.SendablePacket;
import net.minestom.server.network.packet.server.play.BossBarPacket;
import net.swofty.DataAPI;
import net.swofty.PlayerField;
import net.swofty.LinkedField;
import net.swofty.commons.ServerType;
import net.swofty.commons.YamlFileUtils;
import net.swofty.commons.data.SwoftyData;
import net.swofty.commons.skyblock.item.ItemType;
import net.swofty.type.skyblockgeneric.item.handlers.interactable.InteractableRegistry;
import net.swofty.commons.skyblock.item.attribute.ItemAttribute;
import net.swofty.commons.skyblock.item.attribute.attributes.ItemAttributeUniqueTrackedID;
import net.swofty.type.generic.data.DataWriteQueue;
import net.swofty.type.generic.HypixelConst;
import net.swofty.type.generic.HypixelTypeLoader;
import net.swofty.type.generic.data.HypixelDataHandler;
import net.swofty.type.generic.data.domain.AccountDomain;
import net.swofty.type.generic.data.domain.PlayerDataService;
import net.swofty.type.generic.data.mongodb.UserDatabase;
import net.swofty.type.generic.event.HypixelEventHandler;
import net.swofty.type.generic.gui.v2.ViewNavigator;
import net.swofty.type.generic.gui.v2.event.ActionInventoryPreClick;
import net.swofty.type.island.events.traditional.ActionPlayerClickedJerryNPC;
import net.swofty.type.skyblockgeneric.SkyBlockGenericLoader;
import net.swofty.type.skyblockgeneric.data.datapoints.DatapointPetData;
import net.swofty.type.skyblockgeneric.data.datapoints.DatapointWardrobe;
import net.swofty.type.skyblockgeneric.event.actions.custom.collection.ActionCollectionAdd;
import net.swofty.type.skyblockgeneric.event.actions.custom.skill.ActionSkillMiningHandler;
import net.swofty.type.skyblockgeneric.data.datapoints.DatapointInventory;
import net.swofty.type.skyblockgeneric.event.actions.player.ActionPlayerTravel;
import net.swofty.type.skyblockgeneric.event.custom.CustomBlockBreakEvent;
import net.swofty.type.skyblockgeneric.event.custom.PlayerRegionChangeEvent;
import net.swofty.type.skyblockgeneric.gui.inventories.sbmenu.GUICrafting;
import net.swofty.type.skyblockgeneric.item.ItemConfigParser;
import net.swofty.type.skyblockgeneric.item.SkyBlockItem;
import net.swofty.type.skyblockgeneric.item.crafting.ShapedRecipe;
import net.swofty.type.skyblockgeneric.item.crafting.ShapelessRecipe;
import net.swofty.type.skyblockgeneric.item.crafting.SkyBlockRecipe;
import net.swofty.type.skyblockgeneric.item.set.ArmorSetEffectDispatcher;
import net.swofty.type.skyblockgeneric.levels.SkyBlockLevelCause;
import net.swofty.type.skyblockgeneric.loadout.LoadoutManager;
import net.swofty.type.skyblockgeneric.mission.MissionData;
import net.swofty.type.skyblockgeneric.mission.MissionSet;
import net.swofty.type.skyblockgeneric.mission.missions.MissionBreakLog;
import net.swofty.type.skyblockgeneric.mission.missions.MissionCraftWorkbench;
import net.swofty.type.skyblockgeneric.mission.missions.MissionCraftWoodenPickaxe;
import net.swofty.type.skyblockgeneric.mission.missions.MissionTalkJerry;
import net.swofty.type.skyblockgeneric.mission.missions.MissionUseTeleporter;
import net.swofty.type.skyblockgeneric.region.RegionType;
import net.swofty.type.skyblockgeneric.skill.SkillCategories;
import net.swofty.type.skyblockgeneric.slayer.SlayerRegistry;
import net.swofty.type.skyblockgeneric.structure.structures.IslandPortal;
import net.swofty.type.skyblockgeneric.user.ProfileMode;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;
import net.swofty.type.skyblockgeneric.user.island.SkyBlockIsland;
import net.swofty.type.skyblockgeneric.utility.JerryInformation;
import net.swofty.type.skyblockgeneric.utility.LaunchPads;
import net.swofty.type.skyblockgeneric.utility.PlayerInventoryCrafting;
import net.swofty.type.skyblockgeneric.wardrobe.WardrobeService;
import net.swofty.type.skyblockgeneric.warps.TravelScrollIslands;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.nio.file.Path;
import java.util.List;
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

    @Test void strandedModeRoundTripsFromPersistedValue() {
        assertEquals(ProfileMode.STRANDED, ProfileMode.fromStored("STRANDED"));
        assertEquals(ProfileMode.CLASSIC, ProfileMode.fromStored("UNKNOWN_MODE"));
    }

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
                    @Override public byte[] hget(byte[] key, byte[] name) { return null; }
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

    @ParameterizedTest
    @EnumSource(value = ProfileMode.class, names = {"IRONMAN", "STRANDED"})
    void confirmationPersistsAnIndependentSpecialModeBeforeRequestingSwitch(ProfileMode mode) throws Exception {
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
            player.openView(new net.swofty.type.skyblockgeneric.gui.inventories.sbmenu.profiles.GUIProfileSelectSpecialMode());
            var selection = new net.minestom.server.event.inventory.InventoryPreClickEvent(
                    player.getOpenInventory(), player, new net.minestom.server.inventory.click.Click.Left(
                            mode == ProfileMode.IRONMAN ? 12 : 14));
            new net.swofty.type.generic.gui.v2.event.ActionInventoryPreClick().onActionPlayerInventoryPreClick(selection);
            assertTrue(selection.isCancelled());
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
            assertEquals(mode.name(), created.get(SkyBlockDataHandler.Data.PROFILE_MODE).getValue());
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
        var saving = new java.util.concurrent.CountDownLatch(1);
        var resume = new java.util.concurrent.CountDownLatch(1);
        var saves = new java.util.concurrent.atomic.AtomicInteger();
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
                        case "save": {
                            saves.incrementAndGet();
                            saving.countDown();
                            if (!resume.await(10, java.util.concurrent.TimeUnit.SECONDS)) throw new IllegalStateException("Save timed out");
                            SkyBlockDataHandler.getUser(player).saveToApi();
                            break;
                        }
                        case "unload": net.swofty.type.generic.data.domain.PlayerDataService.evict(SkyBlockDomain.KEY, player.getUuid()); break;
                        case "applyToPlayer": applied.set(SkyBlockDataHandler.getUser(player).getCurrentProfileId()); break;
                    }
                    return null;
                });
        domains.add(0, domain);
        try {
            domain.load(player.getUuid());
            var switching = ProfileSwitcher.switchTo(player, second);
            assertTrue(saving.await(10, java.util.concurrent.TimeUnit.SECONDS));
            assertEquals(ProfileSwitcher.Result.REFUSED, ProfileSwitcher.switchTo(player, second).get(2, java.util.concurrent.TimeUnit.SECONDS));
            var next = switching.thenCompose(result -> {
                assertEquals(ProfileSwitcher.Result.SWITCHED, result);
                assertEquals(1, saves.get());
                assertEquals(second, applied.get());
                assertEquals(second, database.getProfiles().getCurrentlySelected());
                assertEquals(456.0, SkyBlockDataHandler.getUser(player).get(SkyBlockDataHandler.Data.COINS).getValue());
                failTarget.set(first);
                return ProfileSwitcher.switchTo(player, first);
            });
            resume.countDown();
            assertEquals(ProfileSwitcher.Result.FAILED, next.get(10, java.util.concurrent.TimeUnit.SECONDS));
            assertEquals(2, saves.get());
            assertEquals(ProfileSwitcher.Result.REFUSED, ProfileSwitcher.switchTo(player, second).get(2, java.util.concurrent.TimeUnit.SECONDS));
            assertEquals(2, saves.get());
            assertEquals(second, applied.get());
            assertEquals(second, database.getProfiles().getCurrentlySelected());
            assertEquals(456.0, SkyBlockDataHandler.getUser(player).get(SkyBlockDataHandler.Data.COINS).getValue());
            assertEquals(second, SkyBlockDataHandler.getUser(player).getCurrentProfileId());
            assertFalse(player.isDataTransitioning());
        } finally {
            resume.countDown();
            domains.removeIf(candidate -> candidate == domain);
            net.swofty.type.generic.data.domain.PlayerDataService.evict(SkyBlockDomain.KEY, player.getUuid());
            net.swofty.type.generic.HypixelConst.setTypeLoader(previousLoader);
        }
    }

    @Test void gardenCommandRegistersBothAdvertisedLabels() {
        var garden = new net.swofty.type.skyblockgeneric.commands.GardenCommand();
        assertEquals("garden", garden.getName());
        assertArrayEquals(new String[]{"gar"}, garden.getCommand().getAliases());
    }

    @Test void refreshingPersistentEffectsDoesNotStackStatisticsOrResetOtherBuffs() {
        var previousLoader = net.swofty.type.generic.HypixelConst.getTypeLoader();
        net.swofty.type.generic.HypixelConst.setTypeLoader((net.swofty.type.generic.HypixelTypeLoader) Proxy.newProxyInstance(
                net.swofty.type.generic.HypixelTypeLoader.class.getClassLoader(),
                new Class<?>[]{net.swofty.type.generic.HypixelTypeLoader.class},
                (_, method, _) -> method.getName().equals("getType") ? net.swofty.commons.ServerType.SKYBLOCK_GARDEN : null));
        var player = new CreationPlayer() {
            private final SkyBlockDataHandler profile = SkyBlockDataHandler.initUserWithDefaultData(getUuid(), UUID.randomUUID());
            @Override public SkyBlockDataHandler getSkyblockDataHandler() { return profile; }
        };
        try {
            var data = player.getSkyblockDataHandler();
            var stats = player.getStatistics();
            var unrelated = net.swofty.type.skyblockgeneric.user.statistics.TemporaryStatistic.builder()
                    .withStatistics(net.swofty.commons.skyblock.statistics.ItemStatistics.empty())
                    .withDisplayName("Other").withExpirationInMs(60000).build();
            stats.boostStatistic(unrelated);
            long until = System.currentTimeMillis() + 60000;
            data.get(SkyBlockDataHandler.Data.GOD_POTION_EXPIRATION_DATE).deserializeValue(Long.toString(until));
            InteractableRegistry.reapplyPersistentBuffs(player);
            int potionCount = stats.getDisplayableActiveEffects().size();
            assertTrue(potionCount > 1);
            assertFalse(player.isAllowFlying());
            InteractableRegistry.reapplyPersistentBuffs(player);
            assertEquals(potionCount, stats.getDisplayableActiveEffects().size());
            player.setBoosterCookieExpirationDate(until);
            InteractableRegistry.reapplyPersistentBuffs(player);
            assertTrue(player.isAllowFlying());
            int bothCount = stats.getDisplayableActiveEffects().size();
            assertTrue(bothCount > potionCount);
            player.setBoosterCookieExpirationDate(until + 60000);
            InteractableRegistry.reapplyPersistentBuffs(player);
            assertEquals(bothCount, stats.getDisplayableActiveEffects().size());
            assertTrue(stats.getDisplayableActiveEffects().contains(unrelated));
            assertEquals(0, player.getBits());
            var speed = net.minestom.server.potion.PotionEffect.SPEED;
            player.addEffect(new net.minestom.server.potion.Potion(speed, (byte) 6, 1200));
            var independentSpeed = player.getEffect(speed);
            long before = player.getBoosterCookieExpirationDate();
            InteractableRegistry.getHandler("BOOSTER_COOKIE_INTERACT").onRightClick(player, null);
            assertEquals(before + TimeUnit.DAYS.toMillis(4), player.getBoosterCookieExpirationDate());
            assertEquals(4800, player.getBits());
            InteractableRegistry.reapplyPersistentBuffs(player);
            assertEquals(4800, player.getBits());
            assertEquals(bothCount, stats.getDisplayableActiveEffects().size());
            assertSame(independentSpeed, player.getEffect(speed));
            player.setBoosterCookieExpirationDate(1);
            InteractableRegistry.reapplyPersistentBuffs(player);
            assertFalse(player.isAllowFlying());
            assertEquals(potionCount, stats.getDisplayableActiveEffects().size());
            data.get(SkyBlockDataHandler.Data.GOD_POTION_EXPIRATION_DATE).deserializeValue("1");
            InteractableRegistry.reapplyPersistentBuffs(player);
            assertEquals(java.util.List.of(unrelated), stats.getDisplayableActiveEffects());
            assertSame(independentSpeed, player.getEffect(speed));
            assertEquals(1, player.getActiveEffects().size());
            player.setAllowFlying(true);
            player.setBoosterCookieExpirationDate(until);
            InteractableRegistry.reapplyPersistentBuffs(player);
            player.setBoosterCookieExpirationDate(1);
            InteractableRegistry.reapplyPersistentBuffs(player);
            assertTrue(player.isAllowFlying());
        } finally {
            net.swofty.type.generic.HypixelConst.setTypeLoader(previousLoader);
        }
    }

    @Test void separateProfilesKeepDifferentUpgradesInTheSameSlotAfterReload() {
        UUID owner = UUID.randomUUID();
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        for (var id : java.util.List.of(first, second)) {
            var handler = SkyBlockDataHandler.initUserWithDefaultData(owner, id);
            var sword = new SkyBlockItem(ItemType.HYPERION);
            sword.getAttributeHandler().setUpgradeLevel(id.equals(first) ? 5 : 3);
            if (id.equals(first)) sword.getAttributeHandler().setMasterStars(2);
            handler.get(SkyBlockDataHandler.Data.INVENTORY, DatapointInventory.class).getValue()
                    .getItems().put(1, sword.toUnderstandable());
            handler.saveToApi();
        }
        for (var id : java.util.List.of(second, first)) {
            var restored = SkyBlockDataHandler.initUserWithDefaultData(owner, id);
            restored.loadFromApi();
            var sword = new SkyBlockItem(restored.get(SkyBlockDataHandler.Data.INVENTORY, DatapointInventory.class)
                    .getValue().getItems().get(1));
            assertEquals(ItemType.HYPERION, sword.getItemType());
            assertEquals(id.equals(first) ? 5 : 3, sword.getAttributeHandler().getUpgradeLevel());
            assertEquals(id.equals(first) ? 2 : 0, sword.getAttributeHandler().getMasterStars());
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
            var wardrobe = player.getSkyblockDataHandler().get(SkyBlockDataHandler.Data.WARDROBE, DatapointWardrobe.class).getValue();
            var helmet = new SkyBlockItem(ItemType.WISE_DRAGON_HELMET);
            var necklace = new SkyBlockItem(ItemType.ENDER_NECKLACE);
            String helmetId = UUID.randomUUID().toString();
            String necklaceId = UUID.randomUUID().toString();
            ((ItemAttributeUniqueTrackedID) helmet.getAttribute("unique-tracked-id")).setValue(helmetId);
            ((ItemAttributeUniqueTrackedID) necklace.getAttribute("unique-tracked-id")).setValue(necklaceId);
            wardrobe.getSets()[0].setPieces(new SkyBlockItem[]{helmet, new SkyBlockItem(ItemType.WISE_DRAGON_CHESTPLATE),
                    new SkyBlockItem(ItemType.WISE_DRAGON_LEGGINGS), new SkyBlockItem(ItemType.WISE_DRAGON_BOOTS)});
            var loadouts = LoadoutManager.data(player);
            loadouts.getEquipmentSets()[0].getPieces()[0] = necklace;
            loadouts.getLoadouts()[0].setArmorSet(0);
            loadouts.getLoadouts()[0].getEquipmentSlots()[0] = 0;
            assertTrue(LoadoutManager.equip(player, 0));
            assertEquals(60, ArmorSetEffectDispatcher.modifyManaCost(player, 90));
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
            assertTrue(player.getHelmet().isAir());
            assertTrue(LoadoutManager.currentEquipment(player, 0).isAir());
            assertEquals(-1, LoadoutManager.data(player).getEquipped());
            assertEquals(-1, LoadoutManager.data(player).getEquippedEquipmentSets()[0]);
            assertEquals(-1, player.getSkyblockDataHandler().get(SkyBlockDataHandler.Data.WARDROBE,
                    DatapointWardrobe.class).getValue().getEquippedSlot());
            assertEquals(90, ArmorSetEffectDispatcher.modifyManaCost(player, 90));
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
            var restoredWardrobe = player.getSkyblockDataHandler().get(SkyBlockDataHandler.Data.WARDROBE,
                    DatapointWardrobe.class).getValue();
            var restoredLoadouts = LoadoutManager.data(player);
            assertEquals(0, restoredWardrobe.getEquippedSlot());
            assertEquals(0, restoredLoadouts.getEquipped());
            assertEquals(0, restoredLoadouts.getLoadouts()[0].getArmorSet());
            assertEquals(0, restoredLoadouts.getLoadouts()[0].getEquipmentSlots()[0]);
            assertEquals(0, restoredLoadouts.getEquippedEquipmentSets()[0]);
            assertEquals(helmetId, LoadoutManager.currentArmor(player, 0).getAttributeHandler().getUniqueTrackedID());
            assertEquals(necklaceId, LoadoutManager.currentEquipment(player, 0).getAttributeHandler().getUniqueTrackedID());
            assertTrue(restoredWardrobe.getSets()[0].isEmpty());
            assertNull(restoredLoadouts.getEquipmentSets()[0].getPieces()[0]);
            assertEquals(60, ArmorSetEffectDispatcher.modifyManaCost(player, 90));
            assertTrue(WardrobeService.setEquippedSlot(player, -1));
            assertEquals(helmetId, restoredWardrobe.getSets()[0].getPieces()[0].getAttributeHandler().getUniqueTrackedID());
            assertEquals(90, ArmorSetEffectDispatcher.modifyManaCost(player, 90));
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

    private static void loadRecipes() throws IOException {
        for (var file : YamlFileUtils.getYamlFiles(Path.of("configuration/skyblock/items").toFile())) {
            @SuppressWarnings("unchecked") var entries = (List<Map<String, Object>>) YamlFileUtils.loadYaml(file).get("items");
            for (var entry : entries) ItemConfigParser.parseItem(entry).register();
        }
        ShapedRecipe.CACHED_RECIPES.clear();
        ShapelessRecipe.CACHED_RECIPES.clear();
        SkyBlockGenericLoader.initializeItemRecipes();
        SlayerRegistry.loadAll();
    }

    @Test void strandedBlocksPublicWarpsAndNetherPortalButCanReturnHome() {
        var previousLoader = HypixelConst.getTypeLoader();
        var world = MinecraftServer.getInstanceManager().createInstanceContainer();
        var player = new CreationPlayer() {
            ServerType sentTo;
            @Override public ProfileMode getProfileMode() { return ProfileMode.STRANDED; }
            @Override public void sendTo(ServerType type) { sentTo = type; }
            void enter() { instance = world; }
            void leave() { instance = null; }
        };
        HypixelConst.setTypeLoader((HypixelTypeLoader) Proxy.newProxyInstance(HypixelTypeLoader.class.getClassLoader(),
                new Class<?>[]{HypixelTypeLoader.class}, (_, method, _) -> method.getName().equals("getType") ? ServerType.SKYBLOCK_ISLAND : null));
        try {
            assertFalse(TravelScrollIslands.SKYBLOCK_HUB.ensureCanAccess(player));
            assertFalse(TravelScrollIslands.SKYBLOCK_HUB.isWarpUnlocked(player));
            assertTrue(TravelScrollIslands.PRIVATE_ISLAND.ensureCanAccess(player));
            assertTrue(TravelScrollIslands.PRIVATE_ISLAND.isWarpUnlocked(player));
            var portal = new Pos(6.5, 100, 43.5);
            world.loadChunk(portal).join();
            player.enter();
            var travel = new ActionPlayerTravel();
            world.setBlock(portal, net.minestom.server.instance.block.Block.NETHER_PORTAL);
            var blocked = new PlayerMoveEvent(player, portal, true);
            travel.run(blocked);
            assertTrue(blocked.isCancelled());
            assertNull(player.sentTo);
            assertFalse(ActionPlayerTravel.delay.contains(player.getUuid()));
            world.setBlock(portal, net.minestom.server.instance.block.Block.END_PORTAL);
            travel.run(new PlayerMoveEvent(player, portal, true));
            assertEquals(ServerType.SKYBLOCK_ISLAND, player.sentTo);
        } finally {
            player.leave();
            ActionPlayerTravel.delay.remove(player.getUuid());
            MinecraftServer.getInstanceManager().unregisterInstance(world);
            HypixelConst.setTypeLoader(previousLoader);
        }
    }

    @Test void classicStartReachesTheFarmingIslandsAndRestoresTheCraftedArmor() throws Exception {
        var previousLoader = HypixelConst.getTypeLoader();
        var player = new CreationPlayer() {
            ServerType server = ServerType.SKYBLOCK_ISLAND;

            void enterPortal() {
                var portal = new Pos(6.5, 100, 43.5);
                var world = MinecraftServer.getInstanceManager().createInstanceContainer();
                try {
                    world.loadChunk(portal).join();
                    new IslandPortal(0, 6, 100, 43).setBlocks(world);
                    instance = world;
                    position = portal.sub(0, 0, 0.6);
                    MinecraftServer.getGlobalEventHandler().call(new PlayerMoveEvent(this, portal, true));
                } finally {
                    instance = null;
                    ActionPlayerTravel.delay.remove(getUuid());
                    MinecraftServer.getInstanceManager().unregisterInstance(world);
                }
            }

            @Override public void sendTo(ServerType type) { server = type; }
            @Override public PlayerSkin getSkin() { return new PlayerSkin("", ""); }
            @Override public boolean isOnline() { return true; }
        };
        var domain = new SkyBlockDomain();
        PlayerDataService.store(AccountDomain.KEY, player.getUuid(), HypixelDataHandler.initUserWithDefaultData(player.getUuid()));
        HypixelConst.setTypeLoader((HypixelTypeLoader) Proxy.newProxyInstance(HypixelTypeLoader.class.getClassLoader(),
                new Class<?>[]{HypixelTypeLoader.class}, (_, method, _) -> method.getName().equals("getType") ? player.server : null));
        try {
            loadRecipes();
            for (var type : MissionSet.GETTING_STARTED.getMissions()) {
                MissionData.registerMission(type);
                HypixelEventHandler.registerEventMethods(type.getDeclaredConstructor().newInstance());
            }
            SkyBlockLevelCause.initializeCauses();
            HypixelEventHandler.registerEventMethods(new ActionCollectionAdd());
            HypixelEventHandler.registerEventMethods(new ActionSkillMiningHandler());
            HypixelEventHandler.registerEventMethods(new ActionPlayerClickedJerryNPC());
            HypixelEventHandler.registerEventMethods(new ActionPlayerTravel());
            HypixelEventHandler.registerEventMethods(new ActionInventoryPreClick());
            var events = MinecraftServer.getGlobalEventHandler();
            HypixelEventHandler.register(events);
            domain.load(player.getUuid());
            domain.attach(player);
            domain.applyToPlayer(player);
            player.setReadyForEvents();
            var profileId = player.getSkyblockDataHandler().getCurrentProfileId();
            assertEquals(ProfileMode.CLASSIC, player.getProfileMode());

            assertTrue(player.getMissionData().isCurrentlyActive(MissionBreakLog.class));
            for (int i = 0; i < 3; i++) collect(player, Material.OAK_LOG);
            assertEquals(3, player.getCollection().get(ItemType.OAK_LOG));
            assertTrue(player.getMissionData().isCurrentlyActive(MissionCraftWorkbench.class));
            var inventory = player.getInventory();
            assertEquals(3, player.countItem(ItemType.OAK_LOG));
            inventory.setItemStack(37, takeIngredient(player, ItemType.OAK_LOG, 3));
            PlayerInventoryCrafting.craft(player, new Click.LeftShift(36));
            assertEquals(12, player.countItem(ItemType.OAK_PLANKS));
            for (int slot = 37; slot <= 40; slot++) inventory.setItemStack(slot, takeIngredient(player, ItemType.OAK_PLANKS, 1));
            PlayerInventoryCrafting.craft(player, new Click.LeftShift(36));
            assertEquals(1, player.countItem(ItemType.CRAFTING_TABLE));
            assertTrue(player.getMissionData().isCurrentlyActive(MissionCraftWoodenPickaxe.class));
            inventory.setItemStack(37, takeIngredient(player, ItemType.OAK_PLANKS, 1));
            inventory.setItemStack(39, takeIngredient(player, ItemType.OAK_PLANKS, 1));
            PlayerInventoryCrafting.craft(player, new Click.LeftShift(36));
            assertEquals(4, player.countItem(ItemType.STICK));
            var bench = player.openView(new GUICrafting());
            for (int slot : List.of(10, 11, 12)) bench.inventory().setItemStack(slot, takeIngredient(player, ItemType.OAK_PLANKS, 1));
            for (int slot : List.of(20, 29)) bench.inventory().setItemStack(slot, takeIngredient(player, ItemType.STICK, 1));
            events.call(new InventoryPreClickEvent(bench.inventory(), player, new Click.Left(23)));
            assertEquals(Material.WOODEN_PICKAXE, inventory.getCursorItem().material());
            inventory.setCursorItem(ItemStack.AIR);
            assertTrue(player.getMissionData().isCurrentlyActive(MissionTalkJerry.class));
            ViewNavigator.remove(player);

            var jerry = new Entity(EntityType.VILLAGER);
            player.getSkyBlockIsland().setJerryInformation(new JerryInformation(jerry, Pos.ZERO, null));
            events.call(new PlayerEntityInteractEvent(player, new Entity(EntityType.VILLAGER), PlayerHand.MAIN, Pos.ZERO));
            for (int tick = 0; tick < 65; tick++) MinecraftServer.getSchedulerManager().processTick();
            assertTrue(player.getMissionData().isCurrentlyActive(MissionTalkJerry.class), "Only Jerry should start his dialogue");
            events.call(new PlayerEntityInteractEvent(player, jerry, PlayerHand.MAIN, Pos.ZERO));
            for (int tick = 0; tick < 65; tick++) MinecraftServer.getSchedulerManager().processTick();
            assertTrue(player.getMissionData().isCurrentlyActive(MissionUseTeleporter.class));

            player.enterPortal();
            assertEquals(ServerType.SKYBLOCK_HUB, player.server);
            reloadProfile(domain, player);
            var arrival = new PlayerRegionChangeEvent(player, null, RegionType.VILLAGE);
            HypixelEventHandler.callCustomEvent(arrival);
            HypixelEventHandler.callCustomEvent(arrival);
            assertTrue(MissionSet.GETTING_STARTED.hasCompleted(player));
            assertEquals(1000, player.getCoins());

            assertFalse(LaunchPads.VILLAGE_TO_FARMING.getShouldAllow().apply(player));
            assertFalse(TravelScrollIslands.THE_FARMING_ISLANDS.isWarpUnlocked(player));
            for (int i = 0; i < 249; i++) collect(player, Material.WHEAT);
            assertEquals(249, player.getCollection().get(ItemType.WHEAT));
            var armor = List.of(ItemType.FARM_SUIT_HELMET, ItemType.FARM_SUIT_CHESTPLATE,
                    ItemType.FARM_SUIT_LEGGINGS, ItemType.FARM_SUIT_BOOTS);
            for (var part : armor) assertFalse(SkyBlockRecipe.getFromType(part).getFirst().getCanCraft().apply(player).allowed());
            collect(player, Material.WHEAT);
            assertEquals(250, player.getCollection().get(ItemType.WHEAT));
            assertEquals(250, player.countItem(ItemType.WHEAT));
            player.setHelmet(craftFarmSuit(player, ItemType.FARM_SUIT_HELMET, 10, 11, 12, 19, 21));
            player.setChestplate(craftFarmSuit(player, ItemType.FARM_SUIT_CHESTPLATE, 10, 12, 19, 20, 21, 28, 29, 30));
            player.setLeggings(craftFarmSuit(player, ItemType.FARM_SUIT_LEGGINGS, 10, 11, 12, 19, 21, 28, 30));
            player.setBoots(craftFarmSuit(player, ItemType.FARM_SUIT_BOOTS, 10, 12, 19, 21));
            assertEquals(58, player.countItem(ItemType.WHEAT));

            assertTrue(player.getSkills().getCurrentLevel(SkillCategories.FARMING) >= 1);
            assertTrue(LaunchPads.VILLAGE_TO_FARMING.getShouldAllow().apply(player));
            assertTrue(TravelScrollIslands.THE_FARMING_ISLANDS.ensureCanAccess(player));
            LaunchPads.VILLAGE_TO_FARMING.getAfterFinished().accept(player);
            assertEquals(ServerType.SKYBLOCK_THE_FARMING_ISLANDS, player.server);
            reloadProfile(domain, player);
            assertTrue(TravelScrollIslands.THE_FARMING_ISLANDS.isWarpUnlocked(player));
            LaunchPads.FARMING_TO_VILLAGE.getAfterFinished().accept(player);
            assertEquals(ServerType.SKYBLOCK_HUB, player.server);
            reloadProfile(domain, player);
            assertTrue(TravelScrollIslands.THE_FARMING_ISLANDS.isWarpUnlocked(player));
            assertTrue(player.getSkills().getCurrentLevel(SkillCategories.FARMING) >= 1);
            assertEquals(profileId, player.getSkyblockDataHandler().getCurrentProfileId());
            assertEquals(58, player.countItem(ItemType.WHEAT));
            assertEquals(3, player.countItem(ItemType.OAK_PLANKS));
            assertEquals(2, player.countItem(ItemType.STICK));
            assertEquals(1, player.countItem(ItemType.CRAFTING_TABLE));
            assertEquals(250, player.getCollection().get(ItemType.WHEAT));
            assertEquals(3, player.getCollection().get(ItemType.OAK_LOG));
            assertTrue(MissionSet.GETTING_STARTED.hasCompleted(player));
            assertEquals(1000, player.getCoins());
            assertEquals(armor, List.of(player.getHelmet(), player.getChestplate(), player.getLeggings(), player.getBoots())
                    .stream().map(stack -> new SkyBlockItem(stack).getAttributeHandler().getPotentialType()).toList());
        } finally {
            domain.cleanup(player);
            domain.unload(player.getUuid());
            if (player.getSkyBlockIsland() != null) {
                SkyBlockIsland.discard(player.getSkyBlockIsland().getIslandID());
                player.getSkyBlockIsland().runVacantCheck();
            }
            PlayerDataService.evict(AccountDomain.KEY, player.getUuid());
            HypixelConst.setTypeLoader(previousLoader);
        }
    }

    private static void collect(SkyBlockPlayer player, Material material) {
        var drop = new SkyBlockItem(material);
        HypixelEventHandler.callCustomEvent(new CustomBlockBreakEvent(player, material, Pos.ZERO, List.of(drop), false));
        player.addAndUpdateItem(drop);
    }

    private static ItemStack takeIngredient(SkyBlockPlayer player, ItemType type, int amount) {
        var items = player.takeItem(type, amount);
        assertNotNull(items, type.name());
        assertEquals(amount, items.stream().mapToInt(SkyBlockItem::getAmount).sum());
        return items.getFirst().getItemStack().withAmount(amount);
    }

    private static void reloadProfile(SkyBlockDomain domain, SkyBlockPlayer player) {
        domain.save(player);
        domain.cleanup(player);
        domain.unload(player.getUuid());
        player.getInventory().clear();
        assertTrue(player.getHelmet().isAir());
        domain.load(player.getUuid());
        domain.attach(player);
        domain.applyToPlayer(player);
    }

    private static ItemStack craftFarmSuit(SkyBlockPlayer player, ItemType part, int... slots) {
        var bench = player.openView(new GUICrafting());
        for (int slot : slots) bench.inventory().setItemStack(slot, takeIngredient(player, ItemType.WHEAT, 8));
        MinecraftServer.getGlobalEventHandler().call(new InventoryPreClickEvent(bench.inventory(), player, new Click.Left(23)));
        var output = player.getInventory().getCursorItem();
        assertEquals(part, new SkyBlockItem(output).getAttributeHandler().getPotentialType());
        for (int slot : slots) assertTrue(bench.inventory().getItemStack(slot).isAir());
        player.getInventory().setCursorItem(ItemStack.AIR);
        ViewNavigator.remove(player);
        return output;
    }

    @Test void recipeCategoryRendersUnlockedRecipesFromTheSelectedProfile() throws Exception {
        var previousLoader = net.swofty.type.generic.HypixelConst.getTypeLoader();
        net.swofty.type.generic.HypixelConst.setTypeLoader((net.swofty.type.generic.HypixelTypeLoader) Proxy.newProxyInstance(
                net.swofty.type.generic.HypixelTypeLoader.class.getClassLoader(),
                new Class<?>[]{net.swofty.type.generic.HypixelTypeLoader.class},
                (_, method, _) -> method.getName().equals("getType") ? net.swofty.commons.ServerType.SKYBLOCK_HUB : null));
        loadRecipes();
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

