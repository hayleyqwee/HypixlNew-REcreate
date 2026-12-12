package net.swofty.type.skyblockgeneric.data;

import net.minestom.server.MinecraftServer;
import net.swofty.DataAPI;
import net.swofty.PlayerField;
import net.swofty.LinkedField;
import net.swofty.commons.data.SwoftyData;
import net.swofty.commons.skyblock.item.attribute.ItemAttribute;
import net.swofty.type.generic.data.DataWriteQueue;
import net.swofty.type.generic.data.mongodb.UserDatabase;
import org.junit.jupiter.api.*;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.jupiter.api.Assertions.*;

class ProfileCreationPersistenceTest {
    private Object previousAccount;
    private Object previousProfile;

    @BeforeAll static void initialize() {
        MinecraftServer.init();
        if (ItemAttribute.getPossibleAttributes().isEmpty()) ItemAttribute.registerItemAttributes();
    }

    @AfterAll static void stop() { MinecraftServer.stopCleanly(); }

    @BeforeEach void installStorage() throws Exception {
        Map<String, Object> storage = new ConcurrentHashMap<>();
        DataAPI api = (DataAPI) Proxy.newProxyInstance(DataAPI.class.getClassLoader(), new Class<?>[]{DataAPI.class},
                (_, method, args) -> {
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
        field("account").set(null, api);
        field("profile").set(null, api);
    }

    @AfterEach void restoreStorage() throws Exception {
        DataWriteQueue.drainAll();
        field("account").set(null, previousAccount);
        field("profile").set(null, previousProfile);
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
