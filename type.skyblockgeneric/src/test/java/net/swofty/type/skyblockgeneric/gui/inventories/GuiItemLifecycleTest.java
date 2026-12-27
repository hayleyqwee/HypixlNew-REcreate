package net.swofty.type.skyblockgeneric.gui.inventories;

import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.event.EventListener;
import net.minestom.server.event.inventory.InventoryCloseEvent;
import net.minestom.server.event.inventory.InventoryPreClickEvent;
import net.minestom.server.event.item.ItemDropEvent;
import net.minestom.server.event.player.PlayerDisconnectEvent;
import net.minestom.server.inventory.Inventory;
import net.minestom.server.inventory.InventoryType;
import net.minestom.server.inventory.click.Click;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.network.packet.server.SendablePacket;
import net.minestom.server.network.player.GameProfile;
import net.minestom.server.network.player.PlayerConnection;
import net.swofty.commons.ServerType;
import net.swofty.commons.skyblock.item.ItemType;
import net.swofty.commons.skyblock.item.attribute.ItemAttribute;
import net.swofty.commons.skyblock.item.attribute.attributes.ItemAttributeUniqueTrackedID;
import net.swofty.commons.text.Text;
import net.swofty.type.generic.data.domain.PlayerDataService;
import net.swofty.type.generic.event.actions.gui.ActionPlayerInventoryClick;
import net.swofty.type.generic.event.actions.gui.ActionPlayerInventoryClose;
import net.swofty.type.generic.gui.inventory.HypixelInventoryGUI;
import net.swofty.type.generic.gui.inventory.item.GUIClickableItem;
import net.swofty.type.generic.gui.v2.ViewNavigator;
import net.swofty.type.generic.gui.v2.event.ActionInventoryClose;
import net.swofty.type.generic.user.HypixelPlayer;
import net.swofty.type.generic.user.categories.Rank;
import net.swofty.type.skyblockgeneric.data.SkyBlockDataHandler;
import net.swofty.type.skyblockgeneric.data.SkyBlockDomain;
import net.swofty.type.skyblockgeneric.data.datapoints.DatapointInventory;
import net.swofty.type.skyblockgeneric.data.datapoints.DatapointStash;
import net.swofty.type.skyblockgeneric.data.datapoints.DatapointStorage;
import net.swofty.type.skyblockgeneric.event.actions.item.ActionItemDrop;
import net.swofty.type.skyblockgeneric.event.actions.player.gui.ActionPlayerCloseVanillaCrafting;
import net.swofty.type.skyblockgeneric.gui.inventories.sbmenu.GUICrafting;
import net.swofty.type.skyblockgeneric.gui.inventories.sbmenu.storage.GUIStoragePage;
import net.swofty.type.skyblockgeneric.item.ConfigurableSkyBlockItem;
import net.swofty.type.skyblockgeneric.item.SkyBlockItem;
import net.swofty.type.skyblockgeneric.item.components.LoreUpdateComponent;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;
import org.junit.jupiter.api.*;

import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static net.swofty.type.skyblockgeneric.data.SkyBlockDataHandler.Data.INVENTORY;
import static net.swofty.type.skyblockgeneric.data.SkyBlockDataHandler.Data.STASH;
import static net.swofty.type.skyblockgeneric.data.SkyBlockDataHandler.Data.STORAGE;
import static org.junit.jupiter.api.Assertions.*;

class GuiItemLifecycleTest {
    private static ConfigurableSkyBlockItem previous;
    private SkyBlockPlayer player;
    private SkyBlockDataHandler profile;
    private SkyBlockDataHandler restored;

    @BeforeAll static void initialize() {
        MinecraftServer.init();
        MinecraftServer.getGlobalEventHandler().addListener(InventoryCloseEvent.class,
                new ActionInventoryClose()::onPlayerInventoryClose);
        MinecraftServer.getGlobalEventHandler().addListener(InventoryCloseEvent.class,
                new ActionPlayerCloseVanillaCrafting()::run);
        MinecraftServer.getGlobalEventHandler().addListener(InventoryCloseEvent.class,
                new ActionPlayerInventoryClose()::run);
        MinecraftServer.getGlobalEventHandler().addListener(ItemDropEvent.class, event -> {
            if (event.getPlayer().getOpenInventory() != null) new ActionItemDrop().run(event);
        });
        Text.translationKeyLookup(key -> key.endsWith(".1"));
        if (ItemAttribute.getPossibleAttributes().isEmpty()) ItemAttribute.registerItemAttributes();
        previous = ConfigurableSkyBlockItem.getFromID("DIAMOND");
        var diamond = new ConfigurableSkyBlockItem("DIAMOND", Material.DIAMOND, List.of(), "Diamond", Map.of());
        diamond.addComponent(new LoreUpdateComponent(List.of("Diamond"), true), true);
        diamond.register();
    }

    @AfterAll static void stop() {
        if (previous == null) ConfigurableSkyBlockItem.getIDs().remove("DIAMOND");
        else previous.register();
        MinecraftServer.stopCleanly();
    }

    @BeforeEach void createPlayer() {
        player = new SkyBlockPlayer(new GameProfile(UUID.randomUUID(), "ItemLifecycle"), new PlayerConnection() {
            @Override public void sendPacket(SendablePacket packet) {}
            @Override public SocketAddress getRemoteAddress() { return new InetSocketAddress("localhost", 25565); }
        }) {
            @Override public Rank getRank() { return Rank.DEFAULT; }
            @Override public SkyBlockDataHandler getSkyblockDataHandler() { return profile; }
        };
        profile = SkyBlockDataHandler.initUserWithDefaultData(player.getUuid(), UUID.randomUUID());
    }

    @AfterEach void closeMenu() {
        HypixelInventoryGUI.GUI_MAP.remove(player.getUuid());
        ViewNavigator.remove(player);
    }

    @Test void replacingCraftingMenuReturnsCursorOnce() {
        player.openView(new GUICrafting());
        var cursor = upgradedDiamond();
        player.getInventory().setCursorItem(cursor.getItemStack());
        player.openView(new GUICrafting());
        player.closeInventory();
        saveProfile();
        assertSaved(cursor);
    }

    @Test void legacyNavigationDoesNotGiveTheCursorTwice() {
        var inventory = new Inventory(InventoryType.CHEST_5_ROW, "Reforge");
        var gui = new GUIReforge();
        gui.set(new GUIClickableItem(0) {
            @Override public ItemStack.Builder getItem(HypixelPlayer player) { return ItemStack.builder(Material.ARROW); }
            @Override public void run(InventoryPreClickEvent event, HypixelPlayer player) { player.openView(new GUICrafting()); }
        });
        player.openInventory(inventory);
        HypixelInventoryGUI.GUI_MAP.put(player.getUuid(), gui);
        var cursor = upgradedDiamond();
        var input = upgradedDiamond();
        inventory.setItemStack(13, input.getItemStack());
        player.getInventory().setCursorItem(cursor.getItemStack());
        new ActionPlayerInventoryClick().handle(new InventoryPreClickEvent(inventory, player, new Click.Left(0)), player);
        assertFalse(HypixelInventoryGUI.GUI_MAP.containsKey(player.getUuid()));
        player.closeInventory();
        saveProfile();
        assertSaved(cursor, input);
    }

    @Test void disconnectWithVanillaCraftingReturnsInputsAndCursorButNotTheResultPreview() {
        var cursor = upgradedDiamond();
        var input = upgradedDiamond();
        player.getInventory().setCursorItem(cursor.getItemStack());
        player.getInventory().setItemStack(37, input.getItemStack());
        player.getInventory().setItemStack(36, upgradedDiamond().getItemStack());
        disconnect();
        assertSaved(cursor, input);
    }

    @Test void clientCloseReturnsCursorAndGridOnceAndIgnoresStaleWindow() {
        var menu = player.openView(new GUICrafting());
        var cursor = upgradedDiamond();
        var input = upgradedDiamond();
        player.getInventory().setCursorItem(cursor.getItemStack());
        menu.inventory().setItemStack(10, input.getItemStack());
        byte window = menu.inventory().getWindowId();
        player.closeInventory(true, (byte) (window + 1));
        assertFalse(menu.isClosed());
        assertEquals(cursor.getItemStack(), player.getInventory().getCursorItem());
        player.closeInventory(true, window);
        player.closeInventory(true, window);
        assertTrue(menu.isClosed());
        saveProfile();
        assertSaved(cursor, input);
    }

    @Test void fullInventoryStashesTheUpgradedInstanceWithoutConvertingItToMaterials() throws Exception {
        player.openView(new GUICrafting());
        for (int i = 0; i < 36; i++) player.getInventory().setItemStack(i, ItemStack.of(Material.STONE, 64));
        var cursor = upgradedDiamond();
        player.getInventory().setCursorItem(cursor.getItemStack());
        player.closeInventory();
        assertTrue(player.getInventory().getCursorItem().isAir());
        var stash = profile.get(STASH, DatapointStash.class);
        stash.deserializeValue(stash.getSerializedValue());
        assertEquals(0, player.getStash().getMaterialStashCount());
        assertEquals(1, player.getStash().getItemStashCount());
        assertItems(player.getStash().getItemStash(), cursor);
    }

    @Test void onlyTheRemainderOfAPlainStackGoesToTheMaterialStash() {
        player.openView(new GUICrafting());
        var inventory = player.getInventory();
        for (int i = 1; i < 36; i++) inventory.setItemStack(i, ItemStack.of(Material.STONE, 64));
        inventory.setItemStack(0, new SkyBlockItem(ItemType.DIAMOND, 62).getItemStack());
        inventory.setCursorItem(new SkyBlockItem(ItemType.DIAMOND, 5).getItemStack());
        player.closeInventory();
        saveProfile();
        assertTrue(inventory.getCursorItem().isAir());
        assertEquals(64, inventory.getItemStack(0).amount());
        var stash = restored.get(STASH, DatapointStash.class).getValue();
        assertEquals(3, stash.getMaterialStashCount());
        assertEquals(0, stash.getItemStashCount());
    }

    @Test void teleportClosesMenuAndReturnsBothItemsBeforeMoving() {
        var instance = MinecraftServer.getInstanceManager().createInstanceContainer();
        try {
            instance.loadChunk(0, 0).join();
            instance.enableAutoChunkLoad(false);
            player.setInstance(instance, new Pos(0, 70, 0)).join();
            var menu = player.openView(new GUICrafting());
            var cursor = upgradedDiamond();
            var input = upgradedDiamond();
            player.getInventory().setCursorItem(cursor.getItemStack());
            menu.inventory().setItemStack(10, input.getItemStack());
            var destination = new Pos(5, 72, 6);
            player.teleport(destination).join();
            assertEquals(destination, player.getPosition());
            assertTrue(menu.isClosed());
            saveProfile();
            assertSaved(cursor, input);

            var vanillaCursor = upgradedDiamond();
            player.getInventory().setCursorItem(vanillaCursor.getItemStack());
            player.teleport(new Pos(6, 72, 7)).join();
            saveProfile();
            assertSaved(cursor, input, vanillaCursor);

            var vanillaInput = upgradedDiamond();
            player.getInventory().setItemStack(40, vanillaInput.getItemStack());
            player.teleport(new Pos(7, 72, 8)).join();
            saveProfile();
            assertSaved(cursor, input, vanillaCursor, vanillaInput);
        } finally {
            player.remove();
            MinecraftServer.getInstanceManager().unregisterInstance(instance);
        }
    }

    @Test void disconnectReturnsBothItemsBeforeTheProfileSnapshot() {
        var menu = player.openView(new GUICrafting());
        var cursor = upgradedDiamond();
        var input = upgradedDiamond();
        player.getInventory().setCursorItem(cursor.getItemStack());
        menu.inventory().setItemStack(10, input.getItemStack());
        disconnect();
        assertSaved(cursor, input);
        assertTrue(menu.isClosed());
    }

    @Test void transferSavesTheStoragePageAndWithdrawnCursorBeforeSuppressingDisconnectSave() throws Exception {
        var storage = profile.get(STORAGE, DatapointStorage.class).getValue();
        storage.addPage(1);
        var cursor = upgradedDiamond();
        var deposited = upgradedDiamond();
        storage.getPage(1).getItems()[1] = cursor;
        var page = player.openView(new GUIStoragePage(1));
        page.inventory().setItemStack(9, deposited.getItemStack());
        assertTrue(page.inventory().leftClick(player, 10));
        assertFalse(player.getInventory().getCursorItem().isAir());

        var domain = new SkyBlockDomain();
        var recording = new SkyBlockDataHandler(player.getUuid(), profile.getCurrentProfileId()) {
            @Override public void saveToApi() { restored = SkyBlockDataHandler.createFromProfileOnly(toProfileDocument()); }
        };
        recording.getDatapoints().putAll(profile.getDatapoints());
        PlayerDataService.register(domain);
        PlayerDataService.store(SkyBlockDomain.KEY, player.getUuid(), recording);
        try {
            PlayerDataService.flushForTransfer(ServerType.SKYBLOCK_HUB, player);
            assertTrue(PlayerDataService.isSaveSuppressed(player.getUuid()));
            assertSaved(cursor);
            var slots = restored.get(STORAGE, DatapointStorage.class).getValue().getPage(1).getItems();
            assertItems(List.of(slots[0]), deposited);
            assertTrue(slots[1].isAir());
        } finally {
            PlayerDataService.clearHandoff(player.getUuid());
            PlayerDataService.evict(SkyBlockDomain.KEY, player.getUuid());
            var domains = PlayerDataService.class.getDeclaredField("registered");
            domains.setAccessible(true);
            ((List<?>) domains.get(null)).remove(domain);
        }
    }

    private void disconnect() {
        var listener = EventListener.of(PlayerDisconnectEvent.class, event -> {
            if (event.getPlayer() == player) saveProfile();
        });
        var events = MinecraftServer.getGlobalEventHandler();
        events.addListener(listener);
        try {
            player.remove();
        } finally {
            events.removeListener(listener);
        }
    }

    private void saveProfile() {
        profile.runOnSave(player);
        restored = SkyBlockDataHandler.createFromProfileOnly(profile.toProfileDocument());
    }

    private SkyBlockItem upgradedDiamond() {
        var item = new SkyBlockItem(ItemType.DIAMOND);
        ((ItemAttributeUniqueTrackedID) item.getAttribute("unique-tracked-id")).setValue(UUID.randomUUID().toString());
        item.getAttributeHandler().setRecombobulated(true);
        return item;
    }

    private void assertSaved(SkyBlockItem... expected) {
        assertNotNull(restored);
        var inventory = restored.get(INVENTORY, DatapointInventory.class).getValue();
        assertItems(inventory.getItems().values().stream().map(SkyBlockItem::new).toList(), expected);
        assertNull(player.getOpenInventory());
        assertTrue(player.getInventory().getCursorItem().isAir());
    }

    private void assertItems(List<SkyBlockItem> items, SkyBlockItem... expected) {
        assertEquals(expected.length, items.size());
        for (var item : expected) {
            String id = item.getAttributeHandler().getUniqueTrackedID();
            var matches = items.stream().filter(stored -> id.equals(stored.getAttributeHandler().getUniqueTrackedID())).toList();
            assertEquals(1, matches.size(), id);
            var stored = matches.getFirst();
            assertEquals(ItemType.DIAMOND, stored.getItemType());
            assertEquals(1, stored.getAmount());
            assertTrue(stored.getAttributeHandler().isRecombobulated());
        }
    }
}
