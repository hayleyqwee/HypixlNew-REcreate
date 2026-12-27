package net.swofty.type.skyblockgeneric.data;

import net.minestom.server.MinecraftServer;
import net.minestom.server.network.player.PlayerConnection;
import net.minestom.server.network.packet.server.SendablePacket;
import net.minestom.server.network.player.GameProfile;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;
import net.swofty.type.skyblockgeneric.loadout.LoadoutManager;
import net.minestom.server.event.inventory.InventoryPreClickEvent;
import net.minestom.server.inventory.click.Click;
import net.swofty.commons.text.Text;
import net.swofty.type.generic.gui.v2.ViewNavigator;
import net.swofty.type.generic.user.categories.Rank;
import net.swofty.type.skyblockgeneric.gui.inventories.sbmenu.GUITuning;
import net.swofty.DataAPI;
import net.swofty.PlayerField;
import net.swofty.LinkedField;
import net.swofty.commons.data.ProfileIndexes;
import net.swofty.commons.data.SwoftyData;
import net.swofty.commons.skyblock.item.ItemType;
import net.swofty.commons.skyblock.statistics.ItemStatistic;
import net.swofty.commons.skyblock.item.attribute.ItemAttribute;
import net.swofty.type.generic.data.DataWriteQueue;
import net.swofty.type.generic.data.datapoints.DatapointDouble;
import net.swofty.type.generic.data.datapoints.DatapointString;
import net.swofty.type.generic.data.mongodb.ProfilesDatabase;
import net.swofty.type.generic.data.mongodb.UserDatabase;
import net.swofty.type.skyblockgeneric.data.datapoints.DatapointInventory;
import net.swofty.type.skyblockgeneric.data.datapoints.*;
import net.swofty.type.skyblockgeneric.skill.SkillCategories;
import net.swofty.type.skyblockgeneric.item.SkyBlockItem;
import net.swofty.type.skyblockgeneric.user.statistics.AccessoryPower;
import org.junit.jupiter.api.*;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.jupiter.api.Assertions.*;

class ProfilePersistenceTest {
    private final Map<String, Object> storage = new ConcurrentHashMap<>();
    private Object previousAccount;
    private Object previousProfile;
    private String rejectedField;

    @BeforeAll
    static void initialize() {
        MinecraftServer.init();
        Text.translationKeyLookup(key -> key.endsWith(".1"));
        if (ItemAttribute.getPossibleAttributes().isEmpty()) ItemAttribute.registerItemAttributes();
    }

    @AfterAll
    static void stop() {
        MinecraftServer.stopCleanly();
    }

    @BeforeEach
    void installStorage() throws Exception {
        DataAPI store = (DataAPI) Proxy.newProxyInstance(DataAPI.class.getClassLoader(), new Class<?>[]{DataAPI.class},
                (_, method, args) -> {
                    if (method.getName().equals("get") || method.getName().equals("set")) {
                        String field = args[1] instanceof PlayerField<?> f ? f.fullKey() : ((LinkedField<?, ?>) args[1]).fullKey();
                        String key = args[0] + ":" + field;
                        if (method.getName().equals("get")) return storage.get(key);
                        if (field.equals(rejectedField)) throw new IllegalStateException("Storage unavailable");
                        if (args[2] == null) storage.remove(key); else storage.put(key, args[2]);
                        return null;
                    }
                    if (method.getName().equals("load") || method.getName().equals("flush") || method.getName().equals("unload")) return null;
                    throw new UnsupportedOperationException(method.toString());
                });
        previousAccount = field("account").get(null);
        previousProfile = field("profile").get(null);
        field("account").set(null, store);
        field("profile").set(null, store);
    }

    @AfterEach
    void restoreStorage() throws Exception {
        DataWriteQueue.drainAll();
        field("account").set(null, previousAccount);
        field("profile").set(null, previousProfile);
    }

    @Test
    void bitsAndBuffTimersSurviveReloadWithoutCrossingProfiles() {
        UUID owner = UUID.randomUUID();
        UUID firstId = UUID.randomUUID();
        UUID secondId = UUID.randomUUID();
        var first = SkyBlockDataHandler.initUserWithDefaultData(owner, firstId);
        var second = SkyBlockDataHandler.initUserWithDefaultData(owner, secondId);
        first.get(SkyBlockDataHandler.Data.BITS).deserializeValue("4800");
        first.get(SkyBlockDataHandler.Data.BOOSTER_COOKIE_EXPIRATION_DATE).deserializeValue("1900000000000");
        first.get(SkyBlockDataHandler.Data.GOD_POTION_EXPIRATION_DATE).deserializeValue("1800000000000");
        first.saveToApi();
        second.saveToApi();

        var restoredFirst = SkyBlockDataHandler.initUserWithDefaultData(owner, firstId);
        var restoredSecond = SkyBlockDataHandler.initUserWithDefaultData(owner, secondId);
        restoredFirst.loadFromApi();
        restoredSecond.loadFromApi();
        assertEquals(4800, restoredFirst.get(SkyBlockDataHandler.Data.BITS).getValue());
        assertEquals(1900000000000L, restoredFirst.get(SkyBlockDataHandler.Data.BOOSTER_COOKIE_EXPIRATION_DATE).getValue());
        assertEquals(1800000000000L, restoredFirst.get(SkyBlockDataHandler.Data.GOD_POTION_EXPIRATION_DATE).getValue());
        assertEquals(0, restoredSecond.get(SkyBlockDataHandler.Data.BITS).getValue());
        assertEquals(1L, restoredSecond.get(SkyBlockDataHandler.Data.BOOSTER_COOKIE_EXPIRATION_DATE).getValue());
        assertEquals(0L, restoredSecond.get(SkyBlockDataHandler.Data.GOD_POTION_EXPIRATION_DATE).getValue());
    }

    @Test
    void documentOnlyProfilesRestoreTheirProgress() {
        UUID owner = UUID.randomUUID();
        UUID id = UUID.randomUUID();
        var source = SkyBlockDataHandler.initUserWithDefaultData(owner, id);
        source.get(SkyBlockDataHandler.Data.COINS, DatapointDouble.class).deserializeValue("12345.0");
        source.get(SkyBlockDataHandler.Data.PROFILE_NAME, DatapointString.class).deserializeValue("\"Apple\"");
        new ProfilesDatabase(id.toString()).saveDocument(source.toProfileDocument());

        var restored = SkyBlockDataHandler.initUserWithDefaultData(owner, id);
        restored.loadFromApi();
        assertEquals(12345, restored.get(SkyBlockDataHandler.Data.COINS, DatapointDouble.class).getValue());
        assertEquals("Apple", restored.get(SkyBlockDataHandler.Data.PROFILE_NAME, DatapointString.class).getValue());
    }

    @Test
    void failedSaveDoesNotPublishAnUpdatedProfileDocument() {
        UUID profile = UUID.randomUUID();
        var handler = SkyBlockDataHandler.initUserWithDefaultData(UUID.randomUUID(), profile);
        String original = handler.toProfileDocument().toJson();
        SwoftyData.profile().set(profile, ProfilesDatabase.DOCUMENT, original);
        handler.get(SkyBlockDataHandler.Data.COINS, DatapointDouble.class).deserializeValue("17");
        rejectedField = SkyBlockDataHandler.Data.COINS.profileField().fullKey();

        assertThrows(IllegalStateException.class, handler::saveToApi);
        assertEquals(original, SwoftyData.profile().get(profile, ProfilesDatabase.DOCUMENT));
        rejectedField = null;
        handler.saveToApi();
        var restored = SkyBlockDataHandler.initUserWithDefaultData(handler.getUuid(), profile);
        restored.loadFromApi();
        assertEquals(17, restored.get(SkyBlockDataHandler.Data.COINS, DatapointDouble.class).getValue());
    }

    @Test
    void currentFieldValuesOverrideOlderDocumentWithoutCrossingProfiles() {
        UUID owner = UUID.randomUUID();
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        var one = SkyBlockDataHandler.initUserWithDefaultData(owner, first);
        var two = SkyBlockDataHandler.initUserWithDefaultData(owner, second);
        new ProfilesDatabase(first.toString()).saveDocument(one.toProfileDocument());
        new ProfilesDatabase(second.toString()).saveDocument(two.toProfileDocument());
        SwoftyData.profile().set(first, SkyBlockDataHandler.Data.COINS.profileField(), "17.0");
        SwoftyData.profile().set(second, SkyBlockDataHandler.Data.COINS.profileField(), "82.0");
        one.loadFromApi();
        two.loadFromApi();
        assertEquals(17, one.get(SkyBlockDataHandler.Data.COINS, DatapointDouble.class).getValue());
        assertEquals(82, two.get(SkyBlockDataHandler.Data.COINS, DatapointDouble.class).getValue());
    }

    @Test
    void rejectsDocumentFromAnotherOwner() {
        UUID id = UUID.randomUUID();
        var source = SkyBlockDataHandler.initUserWithDefaultData(UUID.randomUUID(), id);
        new ProfilesDatabase(id.toString()).saveDocument(source.toProfileDocument());
        var other = SkyBlockDataHandler.initUserWithDefaultData(UUID.randomUUID(), id);
        assertThrows(IllegalStateException.class, other::loadFromApi);
    }

    @Test
    void rejectsStaleTransferDataFromADifferentProfile() {
        UUID owner = UUID.randomUUID();
        var previous = SkyBlockDataHandler.initUserWithDefaultData(owner, UUID.randomUUID());
        UUID selected = UUID.randomUUID();
        var target = SkyBlockDataHandler.initUserWithDefaultData(owner, selected);
        assertThrows(IllegalStateException.class, () -> target.loadFromTransferDocument(previous.toProfileDocument()));
        assertEquals(selected, target.getCurrentProfileId());
    }

    @Test
    void clonedInventoryMapsDoNotShareSlots() {
        UUID owner = UUID.randomUUID();
        var one = SkyBlockDataHandler.initUserWithDefaultData(owner, UUID.randomUUID());
        var two = SkyBlockDataHandler.initUserWithDefaultData(owner, UUID.randomUUID());
        var first = one.get(SkyBlockDataHandler.Data.INVENTORY, DatapointInventory.class);
        var copy = (DatapointInventory) first.deepClone();
        copy.getValue().getItems().put(0, new SkyBlockItem(ItemType.DIAMOND).toUnderstandable());
        assertTrue(first.getValue().getItems().isEmpty());
        assertTrue(two.get(SkyBlockDataHandler.Data.INVENTORY, DatapointInventory.class).getValue().getItems().isEmpty());
    }

    @Test
    void petSkillsAndBackpackProgressStayOnTheirOwnProfile() {
        UUID owner = UUID.randomUUID();
        var one = SkyBlockDataHandler.initUserWithDefaultData(owner, UUID.randomUUID());
        var two = SkyBlockDataHandler.initUserWithDefaultData(owner, UUID.randomUUID());
        one.get(SkyBlockDataHandler.Data.SKILLS, DatapointSkills.class).getValue().getSkills().put(SkillCategories.COMBAT, 1234.0);
        assertEquals(0, two.get(SkyBlockDataHandler.Data.SKILLS, DatapointSkills.class).getValue().getSkills().get(SkillCategories.COMBAT));
        one.get(SkyBlockDataHandler.Data.PET_DATA, DatapointPetData.class).getValue().addPet(new SkyBlockItem(ItemType.BEE_PET));
        assertTrue(two.get(SkyBlockDataHandler.Data.PET_DATA, DatapointPetData.class).getValue().getPetsMap().isEmpty());
        one.get(SkyBlockDataHandler.Data.BACKPACKS, DatapointBackpacks.class).getValue().getBackpacks()
                .put(0, new SkyBlockItem(ItemType.DIAMOND).toUnderstandable());
        assertTrue(two.get(SkyBlockDataHandler.Data.BACKPACKS, DatapointBackpacks.class).getValue().getBackpacks().isEmpty());
    }

    @Test
    void nonEmptyQuiverSurvivesSaveAndItsCloneIsIndependent() throws Exception {
        var source = new DatapointQuiver("quiver");
        source.getValue().getQuiverMap().put(0, new SkyBlockItem(ItemType.FLINT_ARROW, 32));
        var restored = new DatapointQuiver("quiver");
        restored.deserializeValue(source.getSerializedValue());
        assertEquals(32, restored.getValue().getInSlot(0).getAmount());
        var clone = (DatapointQuiver) source.deepClone();
        clone.getValue().getInSlot(0).setAmount(1);
        assertEquals(32, source.getValue().getInSlot(0).getAmount());
    }

    @Test
    void accessoryBagsAndDiscoveryHistoryAreIndependentAcrossProfiles() throws Exception {
        UUID owner = UUID.randomUUID();
        var first = SkyBlockDataHandler.initUserWithDefaultData(owner, UUID.randomUUID());
        var second = SkyBlockDataHandler.initUserWithDefaultData(owner, UUID.randomUUID());
        var bag = first.get(SkyBlockDataHandler.Data.ACCESSORY_BAG, DatapointAccessoryBag.class);
        bag.getValue().setInSlot(0, new SkyBlockItem(ItemType.DIAMOND));
        bag.getValue().addDiscoveredAccessory(ItemType.EMERALD);
        var other = second.get(SkyBlockDataHandler.Data.ACCESSORY_BAG, DatapointAccessoryBag.class);
        assertTrue(other.getValue().getAccessoryMap().isEmpty());
        assertTrue(other.getValue().getDiscoveredAccessories().isEmpty());

        var copy = (DatapointAccessoryBag) bag.deepClone();
        copy.getValue().getInSlot(0).setAmount(7);
        copy.getValue().addDiscoveredAccessory(ItemType.GOLD_INGOT);
        assertEquals(1, bag.getValue().getInSlot(0).getAmount());
        assertFalse(bag.getValue().hasDiscoveredAccessory(ItemType.GOLD_INGOT));

        var restored = new DatapointAccessoryBag("accessory_bag");
        restored.deserializeValue(bag.getSerializedValue());
        assertTrue(restored.getValue().hasDiscoveredAccessory(ItemType.EMERALD));
        assertEquals(ItemType.DIAMOND, restored.getValue().getInSlot(0).getAttributeHandler().getPotentialType());
    }

    @Test
    void legacyAccessoryHistoryKeepsTheBagAndRecoversDiscoveriesFromItsItems() {
        var legacy = new org.json.JSONObject();
        legacy.put("0", new SkyBlockItem(ItemType.DIAMOND).toUnderstandable().serialize());
        legacy.put("discoveredAccessories", "{\"empty\":false}");
        var restored = new DatapointAccessoryBag("accessory_bag");
        restored.deserializeValue(legacy.toString());
        assertTrue(restored.getValue().hasDiscoveredAccessory(ItemType.DIAMOND));
        assertNotNull(restored.getValue().getInSlot(0));
    }

    @Test
    void tuningAllocationSurvivesLoadoutSerializationAndClone() {
        var source = new DatapointLoadouts("loadouts");
        source.getValue().getLoadouts()[0].setTuningIntelligence(17);
        source.getValue().getLoadouts()[0].setAccessoryPower("INSPIRED");
        source.getValue().setAccessoryPower("INSPIRED");
        source.getValue().setTuningIntelligence(17);

        var restored = new DatapointLoadouts("loadouts");
        restored.deserializeValue(source.getSerializedValue());
        assertEquals(17, restored.getValue().getLoadouts()[0].getTuningIntelligence());
        assertEquals("INSPIRED", restored.getValue().getLoadouts()[0].getAccessoryPower());
        assertEquals("INSPIRED", restored.getValue().getAccessoryPower());
        assertEquals(17, restored.getValue().getTuningIntelligence());

        var clone = (DatapointLoadouts) source.deepClone();
        clone.getValue().getLoadouts()[0].setTuningIntelligence(3);
        assertEquals(17, source.getValue().getLoadouts()[0].getTuningIntelligence());
    }

    @Test
    void tuningPointsScaleWithMagicalPowerAndApplyToEquippedLoadout() {
        var player = new TuningTestPlayer();
        var data = player.getSkyblockDataHandler().get(SkyBlockDataHandler.Data.LOADOUTS, DatapointLoadouts.class).getValue();
        data.getLoadouts()[0].setTuningIntelligence(41);
        data.setEquipped(0);
        data.setTuningIntelligence(41);

        assertEquals(42, LoadoutManager.tuningPoints(player));
        assertTrue(LoadoutManager.changeTuningIntelligence(player, 0, 1));
        assertEquals(42, LoadoutManager.data(player).getLoadouts()[0].getTuningIntelligence());
        assertEquals(84D, LoadoutManager.tuningStatistics(player).getOverall(ItemStatistic.INTELLIGENCE));
        assertFalse(LoadoutManager.changeTuningIntelligence(player, 0, 1));
    }

    @Test
    void tuningUsesAllEightStatValuesAndTenPowerBoundaries() {
        var player = new TuningTestPlayer();
        for (int magicalPower : new int[]{0, 9, 10, 19, 20, 425}) {
            player.magicalPower = magicalPower;
            assertEquals(magicalPower / 10, LoadoutManager.tuningPoints(player));
        }
        var expectedValues = java.util.Map.of(
                ItemStatistic.HEALTH, 5D, ItemStatistic.DEFENSE, 1D,
                ItemStatistic.SPEED, 1.5D, ItemStatistic.STRENGTH, 1D,
                ItemStatistic.CRITICAL_CHANCE, 0.2D, ItemStatistic.CRITICAL_DAMAGE, 1D,
                ItemStatistic.BONUS_ATTACK_SPEED, 0.3D, ItemStatistic.INTELLIGENCE, 2D);
        for (var entry : expectedValues.entrySet()) {
            assertTrue(LoadoutManager.changeTuning(player, -1, entry.getKey(), 2));
        }
        var stats = LoadoutManager.tuningStatistics(player);
        for (var entry : expectedValues.entrySet()) {
            assertEquals(2 * entry.getValue(), stats.getOverall(entry.getKey()), 0.000001D, entry.getKey().name());
        }
        assertFalse(LoadoutManager.changeTuning(player, -1, ItemStatistic.MAGIC_FIND, 1));
    }

    @Test
    void activeTuningCanBeChangedWithoutEquippingOrChangingAPreset() {
        var player = new TuningTestPlayer();
        var data = LoadoutManager.data(player);
        data.getLoadouts()[0].setTuningIntelligence(17);

        assertTrue(LoadoutManager.changeTuning(player, -1, ItemStatistic.STRENGTH, 2));
        assertEquals(2D, LoadoutManager.tuningStatistics(player).getOverall(ItemStatistic.STRENGTH));
        assertEquals(17, data.getLoadouts()[0].getTuningIntelligence());
        assertEquals(-1, data.getEquipped());

        var restored = new DatapointLoadouts("loadouts");
        restored.deserializeValue(player.getSkyblockDataHandler()
                .get(SkyBlockDataHandler.Data.LOADOUTS, DatapointLoadouts.class).getSerializedValue());
        assertEquals(2, restored.getValue().getTuningDistribution().get("STRENGTH"));
        assertEquals(17, restored.getValue().getLoadouts()[0].getTuningIntelligence());
        assertTrue(LoadoutManager.data(new TuningTestPlayer()).getTuningDistribution().isEmpty());
    }

    @Test
    void loweringMagicalPowerStillAllowsRemovingExcessPresetTuning() {
        var player = new TuningTestPlayer();
        var data = LoadoutManager.data(player);
        data.setEquipped(0);
        data.getLoadouts()[0].setTuningIntelligence(42);
        data.setTuningIntelligence(42);
        player.magicalPower = 100;

        assertFalse(LoadoutManager.changeTuning(player, 0, ItemStatistic.INTELLIGENCE, 1));
        assertTrue(LoadoutManager.changeTuning(player, 0, ItemStatistic.INTELLIGENCE, -1));
        assertEquals(41, data.getLoadouts()[0].getTuningIntelligence());
        assertEquals(41, data.getTuningIntelligence());
        assertEquals(20D, LoadoutManager.tuningStatistics(player).getOverall(ItemStatistic.INTELLIGENCE));
    }

    @Test
    void tuningMenuChangesLiveAllocationAndRemovesItWithoutEditingAPreset() {
        var player = new TuningTestPlayer();
        var session = player.openView(new GUITuning(-1));
        try {
            var add = new InventoryPreClickEvent(session.inventory(), player, new Click.Left(13));
            session.onPreClickEvent(add);
            assertTrue(add.isCancelled());
            assertEquals(1D, LoadoutManager.tuningStatistics(player).getOverall(ItemStatistic.STRENGTH));
            assertTrue(LoadoutManager.data(player).getLoadouts()[0].getTuningDistribution().isEmpty());

            var remove = new InventoryPreClickEvent(session.inventory(), player, new Click.Right(13));
            session.onPreClickEvent(remove);
            assertTrue(remove.isCancelled());
            assertEquals(0D, LoadoutManager.tuningStatistics(player).getOverall(ItemStatistic.STRENGTH));
            assertTrue(LoadoutManager.data(player).getTuningDistribution().isEmpty());
        } finally {
            ViewNavigator.remove(player);
        }
    }

    @Test
    void editingInactiveTuningPresetPreservesActiveValuesAndOtherPresets() {
        var player = new TuningTestPlayer();
        var data = LoadoutManager.data(player);
        data.setEquipped(0);
        data.getLoadouts()[0].setTuningIntelligence(3);
        data.setTuningIntelligence(3);
        assertTrue(LoadoutManager.changeTuning(player, 1, ItemStatistic.STRENGTH, 7));
        assertTrue(LoadoutManager.changeTuning(player, 1, ItemStatistic.SPEED, 2));
        assertEquals(0D, LoadoutManager.tuningStatistics(player).getOverall(ItemStatistic.STRENGTH));
        assertEquals(6D, LoadoutManager.tuningStatistics(player).getOverall(ItemStatistic.INTELLIGENCE));

        var restored = new DatapointLoadouts("loadouts");
        restored.deserializeValue(player.getSkyblockDataHandler()
                .get(SkyBlockDataHandler.Data.LOADOUTS, DatapointLoadouts.class).getSerializedValue());
        assertEquals(7, restored.getValue().getLoadouts()[1].getTuningDistribution().get("STRENGTH"));
        assertEquals(2, restored.getValue().getLoadouts()[1].getTuningDistribution().get("SPEED"));
        assertEquals(3, restored.getValue().getTuningIntelligence());
        var clone = (DatapointLoadouts) restored.deepClone();
        clone.getValue().getLoadouts()[1].setTuning("STRENGTH", 1);
        assertEquals(7, restored.getValue().getLoadouts()[1].getTuningDistribution().get("STRENGTH"));
    }

    @Test
    void tuningMenuResetClearsOnlyTheEditedDistributionAndPersistsIt() {
        var player = new TuningTestPlayer();
        var data = LoadoutManager.data(player);
        data.setEquipped(0);
        data.getLoadouts()[0].setTuning("STRENGTH", 4);
        data.getLoadouts()[0].setTuning("INTELLIGENCE", 2);
        data.setTuningDistribution(new java.util.HashMap<>(data.getLoadouts()[0].getTuningDistribution()));
        data.getLoadouts()[1].setTuning("SPEED", 3);
        var session = player.openView(new GUITuning(-1));
        try {
            session.onPreClickEvent(new InventoryPreClickEvent(session.inventory(), player, new Click.Left(42)));
            assertTrue(data.getTuningDistribution().isEmpty());
            assertTrue(data.getLoadouts()[0].getTuningDistribution().isEmpty());
            assertEquals(3, data.getLoadouts()[1].getTuningDistribution().get("SPEED"));
            assertEquals(0D, LoadoutManager.tuningStatistics(player).getOverall(ItemStatistic.STRENGTH));

            data.getLoadouts()[0].setTuning("STRENGTH", 5);
            data.setTuningDistribution(new java.util.HashMap<>(data.getLoadouts()[0].getTuningDistribution()));
            LoadoutManager.resetTuning(player, 1);
            assertEquals(5, data.getTuningDistribution().get("STRENGTH"));
            assertEquals(5, data.getLoadouts()[0].getTuningDistribution().get("STRENGTH"));
            assertTrue(data.getLoadouts()[1].getTuningDistribution().isEmpty());

            var restored = new DatapointLoadouts("loadouts");
            restored.deserializeValue(player.getSkyblockDataHandler()
                    .get(SkyBlockDataHandler.Data.LOADOUTS, DatapointLoadouts.class).getSerializedValue());
            assertEquals(5, restored.getValue().getTuningDistribution().get("STRENGTH"));
            assertTrue(restored.getValue().getLoadouts()[1].getTuningDistribution().isEmpty());
        } finally {
            ViewNavigator.remove(player);
        }
    }

    @Test
    void tuningTemplatesUnlockOnceAndKeepIndependentProfileSnapshots() {
        var player = new TuningTestPlayer();
        var data = LoadoutManager.data(player);
        assertEquals(8, data.getTuningTemplates().size());
        assertEquals(java.util.Set.of(0), data.getUnlockedTuningTemplates());
        player.setBits(9_999);
        assertFalse(LoadoutManager.unlockTuningTemplate(player, 1));
        assertEquals(9_999, player.getBits());
        assertFalse(LoadoutManager.saveTuningTemplate(player, -1, 1));
        player.setBits(20_000);
        assertTrue(LoadoutManager.unlockTuningTemplate(player, 1));
        assertFalse(LoadoutManager.unlockTuningTemplate(player, 1));
        assertEquals(10_000, player.getBits());
        assertFalse(LoadoutManager.unlockTuningTemplate(player, -1));
        assertFalse(LoadoutManager.unlockTuningTemplate(player, 8));
        assertTrue(LoadoutManager.changeTuning(player, -1, ItemStatistic.STRENGTH, 7));
        assertTrue(LoadoutManager.saveTuningTemplate(player, -1, 1));
        LoadoutManager.resetTuning(player, -1);
        assertEquals(7, data.getTuningTemplates().get(1).get("STRENGTH"));
        assertTrue(LoadoutManager.loadTuningTemplate(player, -1, 1));
        assertEquals(7D, LoadoutManager.tuningStatistics(player).getOverall(ItemStatistic.STRENGTH));
        assertTrue(LoadoutManager.changeTuning(player, -1, ItemStatistic.STRENGTH, -1));
        assertEquals(7, data.getTuningTemplates().get(1).get("STRENGTH"));

        var restored = new DatapointLoadouts("loadouts");
        restored.deserializeValue(player.getSkyblockDataHandler()
                .get(SkyBlockDataHandler.Data.LOADOUTS, DatapointLoadouts.class).getSerializedValue());
        assertEquals(java.util.Set.of(0, 1), restored.getValue().getUnlockedTuningTemplates());
        assertEquals(7, restored.getValue().getTuningTemplates().get(1).get("STRENGTH"));
        var clone = (DatapointLoadouts) restored.deepClone();
        clone.getValue().getTuningTemplates().get(1).put("STRENGTH", 1);
        assertEquals(7, restored.getValue().getTuningTemplates().get(1).get("STRENGTH"));
        var other = new TuningTestPlayer();
        assertEquals(java.util.Set.of(0), LoadoutManager.data(other).getUnlockedTuningTemplates());
        assertTrue(LoadoutManager.data(other).getTuningTemplates().get(1).isEmpty());
        assertEquals(0, other.getBits());
    }

    @Test
    void tuningMenuSavesAndLoadsTheFreeTemplate() {
        var player = new TuningTestPlayer();
        assertTrue(LoadoutManager.changeTuning(player, -1, ItemStatistic.INTELLIGENCE, 6));
        var session = player.openView(new GUITuning(-1));
        try {
            session.onPreClickEvent(new InventoryPreClickEvent(session.inventory(), player, new Click.Right(28)));
            session.onPreClickEvent(new InventoryPreClickEvent(session.inventory(), player, new Click.Left(42)));
            assertTrue(LoadoutManager.data(player).getTuningDistribution().isEmpty());
            session.onPreClickEvent(new InventoryPreClickEvent(session.inventory(), player, new Click.Left(28)));
            assertEquals(12D, LoadoutManager.tuningStatistics(player).getOverall(ItemStatistic.INTELLIGENCE));
            assertEquals(0, player.getBits());
        } finally {
            ViewNavigator.remove(player);
        }
    }

    @Test
    void snapshotsDoNotShareItemsInVaultKatSacksStashOrAuctionEscrow() throws Exception {
        var vault = new DatapointBankData("bank");
        vault.getValue().getPersonalVault()[0] = new SkyBlockItem(ItemType.DIAMOND);
        var vaultCopy = (DatapointBankData) vault.deepClone();
        vaultCopy.getValue().getPersonalVault()[0].setAmount(4);
        assertEquals(1, vault.getValue().getPersonalVault()[0].getAmount());

        var kat = new DatapointKat("kat");
        kat.getValue().setKatMap(123L, new SkyBlockItem(ItemType.BEE_PET));
        var katCopy = (DatapointKat) kat.deepClone();
        katCopy.getValue().getPet().getAttributeHandler().setRecombobulated(true);
        assertFalse(kat.getValue().getPet().getAttributeHandler().isRecombobulated());

        var sacks = new DatapointSackOfSacks("sacks");
        sacks.getValue().setInSlot(0, new SkyBlockItem(ItemType.DIAMOND));
        var sacksCopy = (DatapointSackOfSacks) sacks.deepClone();
        sacksCopy.getValue().getInSlot(0).setAmount(4);
        assertEquals(1, sacks.getValue().getInSlot(0).getAmount());

        var stash = new DatapointStash("stash");
        stash.getValue().getItemStash().add(new SkyBlockItem(ItemType.DIAMOND));
        var stashCopy = (DatapointStash) stash.deepClone();
        stashCopy.getValue().getItemStash().getFirst().setAmount(4);
        assertEquals(1, stash.getValue().getItemStash().getFirst().getAmount());

        var escrow = new DatapointAuctionEscrow("escrow");
        escrow.getValue().setItem(new SkyBlockItem(ItemType.DIAMOND));
        var escrowCopy = (DatapointAuctionEscrow) escrow.deepClone();
        escrowCopy.getValue().getItem().setAmount(4);
        assertEquals(1, escrow.getValue().getItem().getAmount());
    }

    @Test
    void minionTierHistoryDoesNotChangeItsSnapshot() throws Exception {
        var original = new DatapointMinionData("minions");
        original.getValue().craftedMinions().add(Map.entry("WHEAT", new java.util.ArrayList<>(java.util.List.of(1))));
        var copy = (DatapointMinionData) original.deepClone();
        copy.getValue().craftedMinions().getFirst().getValue().add(2);
        assertEquals(java.util.List.of(1), original.getValue().craftedMinions().getFirst().getValue());
    }

    @Test
    void copyingStorageDoesNotSharePageContents() {
        var source = new DatapointStorage("storage");
        source.getValue().addPage(1);
        source.getValue().getPage(1).getItems()[0] = new SkyBlockItem(ItemType.DIAMOND, 5);
        var copy = (DatapointStorage) source.deepClone();
        copy.getValue().getPage(1).getItems()[0].setAmount(1);
        assertEquals(5, source.getValue().getPage(1).getItems()[0].getAmount());
    }

    @Test
    void repairsSelectionAndDuplicateEntriesWithoutCreatingANewProfile() {
        UUID owner = UUID.randomUUID();
        UUID id = UUID.randomUUID();
        SwoftyData.account().set(owner, ProfileIndexes.SKYBLOCK, "invalid;" + id + "," + id + ",invalid");
        var profiles = new UserDatabase(owner).getProfiles();
        assertEquals(id, profiles.getCurrentlySelected());
        assertEquals(java.util.List.of(id), profiles.getProfiles());
    }

    private static final class TuningTestPlayer extends SkyBlockPlayer {
        private final SkyBlockDataHandler data = SkyBlockDataHandler.initUserWithDefaultData(getUuid(), UUID.randomUUID());
        private int magicalPower = 425;

        private TuningTestPlayer() {
            super(new GameProfile(UUID.randomUUID(), "TuningProfile"), new PlayerConnection() {
                @Override
                public void sendPacket(SendablePacket packet) {
                }

                @Override
                public SocketAddress getRemoteAddress() {
                    return new InetSocketAddress("localhost", 25565);
                }
            });
        }

        @Override
        public SkyBlockDataHandler getSkyblockDataHandler() {
            return data;
        }

        @Override
        public Integer getMagicalPower() {
            return magicalPower;
        }

        @Override
        public Rank getRank() {
            return Rank.DEFAULT;
        }
    }

    private static Field field(String name) throws Exception {
        Field field = SwoftyData.class.getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }
}
