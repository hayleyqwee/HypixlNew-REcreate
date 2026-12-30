package net.swofty.type.skyblockgeneric.gui.inventories.sbmenu.storage;

import net.minestom.server.MinecraftServer;
import net.minestom.server.event.inventory.InventoryClickEvent;
import net.minestom.server.event.inventory.InventoryPreClickEvent;
import net.minestom.server.inventory.click.Click;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.listener.WindowListener;
import net.minestom.server.network.packet.client.play.ClientClickWindowPacket;
import net.minestom.server.network.packet.client.play.ClientClickWindowPacket.ClickType;
import net.minestom.server.network.packet.server.SendablePacket;
import net.minestom.server.network.player.GameProfile;
import net.minestom.server.network.player.PlayerConnection;
import net.swofty.commons.skyblock.item.ItemType;
import net.swofty.commons.skyblock.item.attribute.ItemAttribute;
import net.swofty.commons.skyblock.item.attribute.attributes.ItemAttributeUniqueTrackedID;
import net.swofty.commons.text.Text;
import net.swofty.type.generic.event.actions.gui.ActionPlayerInventoryClick;
import net.swofty.type.generic.gui.v2.DefaultState;
import net.swofty.type.generic.gui.v2.ViewNavigator;
import net.swofty.type.generic.gui.v2.ViewSession;
import net.swofty.type.generic.gui.v2.event.ActionInventoryPostClick;
import net.swofty.type.generic.gui.v2.event.ActionInventoryPreClick;
import net.swofty.type.generic.user.categories.Rank;
import net.swofty.type.skyblockgeneric.collection.CustomCollectionAward;
import net.swofty.type.skyblockgeneric.data.SkyBlockDataHandler;
import net.swofty.type.skyblockgeneric.data.datapoints.DatapointBackpacks;
import net.swofty.type.skyblockgeneric.data.datapoints.DatapointItemsInSacks;
import net.swofty.type.skyblockgeneric.data.datapoints.DatapointSackOfSacks;
import net.swofty.type.skyblockgeneric.data.datapoints.DatapointStorage;
import net.swofty.type.skyblockgeneric.event.actions.player.gui.ActionPlayerClickItem;
import net.swofty.type.skyblockgeneric.gui.ShopView;
import net.swofty.type.skyblockgeneric.gui.inventories.sbmenu.bags.GUISack;
import net.swofty.type.skyblockgeneric.gui.inventories.sbmenu.bags.GUISackOfSacks;
import net.swofty.type.skyblockgeneric.item.ConfigurableSkyBlockItem;
import net.swofty.type.skyblockgeneric.item.SkyBlockItem;
import net.swofty.type.skyblockgeneric.item.SkyBlockItemComponent;
import net.swofty.type.skyblockgeneric.item.components.*;
import net.swofty.type.skyblockgeneric.item.updater.PlayerItemUpdater;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static net.minestom.server.network.packet.client.play.ClientClickWindowPacket.ClickType.*;
import static net.minestom.server.utils.inventory.PlayerInventoryUtils.OFFHAND_SLOT;
import static net.swofty.type.skyblockgeneric.data.SkyBlockDataHandler.Data.*;
import static org.junit.jupiter.api.Assertions.*;

class FullStorageTest {
    private static final Map<String, ConfigurableSkyBlockItem> previous = new HashMap<>();
    private static final int CAPACITY = 2240;
    private SkyBlockPlayer player;
    private SkyBlockDataHandler profile;
    private boolean useCollectionProgress;

    @BeforeAll static void initialize() {
        MinecraftServer.init();
        var events = MinecraftServer.getGlobalEventHandler();
        events.addListener(InventoryPreClickEvent.class, new ActionPlayerInventoryClick()::run);
        events.addListener(InventoryPreClickEvent.class, new ActionPlayerClickItem()::run);
        events.addListener(InventoryPreClickEvent.class, new ActionInventoryPreClick()::onActionPlayerInventoryPreClick);
        events.addListener(InventoryClickEvent.class, new ActionInventoryPostClick()::onInventoryPostClick);
        Text.translationKeyLookup(key -> key.endsWith(".1"));
        if (ItemAttribute.getPossibleAttributes().isEmpty()) ItemAttribute.registerItemAttributes();
        register(ItemType.COAL);
        register(ItemType.DIAMOND, new SellableComponent(1));
        register(ItemType.SKYBLOCK_MENU);
        register(ItemType.SMALL_BACKPACK, new BackpackComponent(1, "a".repeat(64)));
        register(ItemType.SMALL_MINING_SACK, new SackComponent(List.of("COAL"), CAPACITY));
    }

    private static void register(ItemType type, SkyBlockItemComponent... components) {
        previous.put(type.name(), ConfigurableSkyBlockItem.getFromID(type.name()));
        var item = new ConfigurableSkyBlockItem(type.name(), type.material, List.of(), type.name(), Map.of());
        item.addComponent(new LoreUpdateComponent(List.of(type.name()), true), true);
        for (var component : components) {
            component.getInheritedComponents().removeIf(TrackedUniqueComponent.class::isInstance);
            item.addComponent(component, true);
        }
        item.register();
    }

    @AfterAll static void stop() {
        previous.forEach((id, item) -> {
            if (item == null) ConfigurableSkyBlockItem.getIDs().remove(id);
            else item.register();
        });
        MinecraftServer.stopCleanly();
    }

    @BeforeEach void createPlayer() {
        player = new SkyBlockPlayer(new GameProfile(UUID.randomUUID(), "FullStorage"), new PlayerConnection() {
            @Override public void sendPacket(SendablePacket packet) {}
            @Override public SocketAddress getRemoteAddress() { return new InetSocketAddress("localhost", 25565); }
        }) {
            @Override public Rank getRank() { return Rank.DEFAULT; }
            @Override public SkyBlockDataHandler getSkyblockDataHandler() { return profile; }
            @Override public boolean hasCustomCollectionAward(CustomCollectionAward award) {
                if (useCollectionProgress) return super.hasCustomCollectionAward(award);
                return award == CustomCollectionAward.SACK_OF_SACKS;
            }
        };
        profile = SkyBlockDataHandler.initUserWithDefaultData(player.getUuid(), UUID.randomUUID());
    }

    @AfterEach void closeMenu() {
        ViewNavigator.remove(player);
    }

    @ParameterizedTest @ValueSource(ints = {0, 1})
    void shiftTransfersTheSameUpgradedItemBothWaysAcrossSave(int button) throws Exception {
        var storage = profile.get(STORAGE, DatapointStorage.class);
        var page = openStorage();
        var item = unique(ItemType.DIAMOND);
        var menu = new SkyBlockItem(ItemType.SKYBLOCK_MENU).getItemStack();
        player.getInventory().setItemStack(8, menu);
        player.getInventory().setItemStack(9, item.getItemStack());
        packet(QUICK_MOVE, page.inventory().getSize(), button);
        assertTrue(player.getInventory().getItemStack(9).isAir());
        assertEquals(item.getItemStack(), page.inventory().getItemStack(9));
        page.close(ViewSession.CloseReason.PLAYER_EXITED);
        storage.deserializeValue(storage.getSerializedValue());
        var reopened = player.openView(new GUIStoragePage(1));
        packet(QUICK_MOVE, 9, button);
        assertTrue(reopened.inventory().getItemStack(9).isAir());
        var restored = new SkyBlockItem(player.getInventory().getItemStack(7));
        assertEquals(id(item), id(restored));
        assertTrue(restored.getAttributeHandler().isRecombobulated());
        assertEquals(1, restored.getAmount());
        assertEquals(menu, player.getInventory().getItemStack(8));
        assertTrue(player.getInventory().getCursorItem().isAir());
    }

    @ParameterizedTest @ValueSource(ints = {0, 1})
    void shiftWithdrawalDoesNotRestoreTheItemOnSharedRefresh(int button) {
        profile.get(STORAGE, DatapointStorage.class).getValue().addPage(1);
        var page = ViewNavigator.get(player).pushShared(new GUIStoragePage(1), UUID.randomUUID().toString(), new DefaultState());
        var stored = unique(ItemType.DIAMOND).getItemStack();
        page.sharedContext().setSlotItem(9, stored);
        packet(QUICK_MOVE, 9, button);
        MinecraftServer.getSchedulerManager().processTick();
        page.refresh();
        assertEquals(stored, player.getInventory().getItemStack(8));
        assertTrue(page.inventory().getItemStack(9).isAir());
        assertTrue(page.sharedContext().getSlotItem(9).isAir());
    }

    @ParameterizedTest @ValueSource(ints = {0, 4})
    void dragCanSpanStorageAndThePlayerInventory(int button) {
        var inventory = openStorage().inventory();
        var stack = new SkyBlockItem(ItemType.COAL, 6).getItemStack();
        player.getInventory().setCursorItem(stack);
        drag(button, inventory.getSize(), 9);
        int amount = button == 0 ? 3 : 1;
        assertEquals(stack.withAmount(amount), inventory.getItemStack(9));
        assertEquals(stack.withAmount(amount), player.getInventory().getItemStack(9));
        assertEquals(stack.withAmount(6 - 2 * amount), player.getInventory().getCursorItem());
    }

    @ParameterizedTest @ValueSource(ints = {0, 4})
    void dragSplitsOnlyBetweenEditableSlotsAndKeepsTheRemainder(int button) {
        var inventory = openStorage().inventory();
        var coal = new SkyBlockItem(ItemType.COAL, 7);
        coal.getAttributeHandler().setRecombobulated(true);
        var stack = coal.getItemStack();
        player.getInventory().setCursorItem(stack);
        var header = inventory.getItemStack(2);
        drag(button, 9, 2);
        assertEquals(stack, player.getInventory().getCursorItem());
        assertTrue(inventory.getItemStack(9).isAir());
        assertEquals(header, inventory.getItemStack(2));

        drag(button, 9, 10);
        int amount = button == 0 ? 3 : 1;
        assertEquals(stack.withAmount(amount), inventory.getItemStack(9));
        assertEquals(stack.withAmount(amount), inventory.getItemStack(10));
        assertEquals(stack.withAmount(7 - 2 * amount), player.getInventory().getCursorItem());
        var tracked = unique(ItemType.COAL).getItemStack();
        player.getInventory().setCursorItem(tracked);
        drag(button, 11, 12);
        assertEquals(tracked, player.getInventory().getCursorItem());
        assertTrue(inventory.getItemStack(11).isAir());
        assertTrue(inventory.getItemStack(12).isAir());
    }

    @Test void doubleClickCollectsMatchingStacksAcrossInventoriesAndLeavesUpgradedInstancesAlone() {
        var inventory = openStorage().inventory();
        var coal = new SkyBlockItem(ItemType.COAL).getItemStack();
        var tracked = unique(ItemType.COAL).getItemStack();
        var upgraded = new SkyBlockItem(ItemType.COAL);
        upgraded.getAttributeHandler().setRecombobulated(true);
        inventory.setItemStack(10, coal.withAmount(5));
        inventory.setItemStack(11, tracked);
        player.getInventory().setItemStack(0, coal.withAmount(9));
        player.getInventory().setItemStack(1, upgraded.getItemStack());
        player.getInventory().setCursorItem(coal);
        packet(PICKUP_ALL, 9, 0);
        assertEquals(coal.withAmount(15), player.getInventory().getCursorItem());
        assertTrue(inventory.getItemStack(10).isAir());
        assertTrue(player.getInventory().getItemStack(0).isAir());
        assertEquals(tracked, inventory.getItemStack(11));
        assertEquals(upgraded.getItemStack(), player.getInventory().getItemStack(1));
    }

    @Test void doubleClickCannotCollectMenuDecorations() {
        var inventory = openStorage().inventory();
        var pane = inventory.getItemStack(2);
        player.getInventory().setCursorItem(pane);
        packet(PICKUP_ALL, inventory.getSize(), 0);
        assertEquals(pane, player.getInventory().getCursorItem());
        assertEquals(pane, inventory.getItemStack(2));
    }

    @ParameterizedTest @EnumSource(value = ClickType.class, names = {"QUICK_CRAFT", "SWAP", "PICKUP_ALL"})
    void movingItemsInTheShopNeverSellsTheItemInThePlayersSlot(ClickType action) {
        var shop = player.openView(new ShopView("Shop", ShopView.DEFAULT) {
            @Override public void initializeShopItems() {}
        });
        var held = unique(ItemType.DIAMOND).getItemStack();
        var cursor = new SkyBlockItem(ItemType.COAL, 3).getItemStack();
        player.getInventory().setItemStack(9, held);
        player.getInventory().setCursorItem(cursor);
        int slot = shop.inventory().getSize();
        if (action == QUICK_CRAFT) {
            drag(0, slot, 10);
            drag(0, slot, slot + 1);
        } else {
            packet(action, slot, 0);
        }
        assertEquals(held, player.getInventory().getItemStack(9));
        assertEquals(cursor, player.getInventory().getCursorItem());
        assertFalse(player.getShoppingData().hasAnythingToBuyback());
        player.getInventory().setCursorItem(ItemStack.AIR);
        packet(PICKUP, slot, 0);
        assertTrue(player.getInventory().getItemStack(9).isAir());
        assertTrue(player.getShoppingData().hasAnythingToBuyback());
    }

    @Test void hotbarSwapExchangesBothInstancesButCannotMoveTheSkyBlockMenu() {
        var inventory = openStorage().inventory();
        var stored = unique(ItemType.DIAMOND).getItemStack();
        var held = unique(ItemType.DIAMOND).getItemStack();
        var menu = new SkyBlockItem(ItemType.SKYBLOCK_MENU).getItemStack();
        inventory.setItemStack(9, stored);
        player.getInventory().setItemStack(0, held);
        player.getInventory().setItemStack(8, menu);
        packet(SWAP, 9, 0);
        assertEquals(stored, player.getInventory().getItemStack(0));
        assertEquals(held, inventory.getItemStack(9));
        packet(SWAP, 9, 8);
        assertEquals(menu, player.getInventory().getItemStack(8));
        assertEquals(held, inventory.getItemStack(9));
        assertTrue(player.getInventory().getCursorItem().isAir());
    }

    @Test void offhandSwapLeavesStorageAndPlayerItemsAtTheirOriginalSlots() {
        var inventory = openStorage().inventory();
        var stored = unique(ItemType.COAL).getItemStack();
        var held = unique(ItemType.COAL).getItemStack();
        inventory.setItemStack(9, stored);
        player.getInventory().setItemStack(9, held);
        packet(SWAP, 9, 40);
        packet(SWAP, inventory.getSize(), 40);
        assertEquals(stored, inventory.getItemStack(9));
        assertEquals(held, player.getInventory().getItemStack(9));
        assertTrue(player.getInventory().getItemStack(OFFHAND_SLOT).isAir());
    }

    @Test void offhandCannotReceiveItemsFromAPlayerInventoryDrag() {
        var held = unique(ItemType.DIAMOND).getItemStack();
        player.getInventory().setCursorItem(held);
        drag(4, OFFHAND_SLOT);
        assertTrue(player.getInventory().getItemStack(OFFHAND_SLOT).isAir());
        assertEquals(held, player.getInventory().getCursorItem());
    }

    @ParameterizedTest @EnumSource(value = ClickType.class, names = {"SWAP", "PICKUP_ALL"})
    void hotbarAndDoubleClickDoNotTriggerMenuButtons(ClickType action) {
        var inventory = openStorage().inventory();
        var held = unique(ItemType.COAL).getItemStack();
        player.getInventory().setItemStack(0, held);
        packet(action, 1, 0);
        assertSame(inventory, player.getOpenInventory());
        assertEquals(held, player.getInventory().getItemStack(0));
    }

    @Test void hotbarAndDragRespectSackOnlySlots() {
        var inventory = player.openView(new GUISackOfSacks()).inventory();
        var special = unique(ItemType.DIAMOND).getItemStack();
        player.getInventory().setItemStack(3, special);
        packet(SWAP, 0, 3);
        assertEquals(special, player.getInventory().getItemStack(3));
        assertTrue(inventory.getItemStack(0).isAir());
        var coal = new SkyBlockItem(ItemType.COAL, 4).getItemStack();
        player.getInventory().setCursorItem(coal);
        drag(0, 0, 1);
        assertEquals(coal, player.getInventory().getCursorItem());
        assertTrue(inventory.getItemStack(0).isAir());
        assertTrue(inventory.getItemStack(1).isAir());
    }

    @Test void validSackSwapsAndSavesItsIdentity() throws Exception {
        var page = player.openView(new GUISackOfSacks());
        var sack = unique(ItemType.SMALL_MINING_SACK);
        player.getInventory().setItemStack(1, sack.getItemStack());
        packet(SWAP, 0, 1);
        assertTrue(player.getInventory().getItemStack(1).isAir());
        page.close(ViewSession.CloseReason.PLAYER_EXITED);
        var sacks = profile.get(SACK_OF_SACKS, DatapointSackOfSacks.class);
        sacks.deserializeValue(sacks.getSerializedValue());
        var restored = player.getSackOfSacks().getInSlot(0);
        assertEquals(id(sack), id(restored));
        assertTrue(restored.getAttributeHandler().isRecombobulated());
    }

    private ViewSession<?> openStorage() {
        profile.get(STORAGE, DatapointStorage.class).getValue().addPage(1);
        return player.openView(new GUIStoragePage(1));
    }

    private void drag(int button, int... slots) {
        packet(QUICK_CRAFT, -999, button);
        for (int slot : slots) packet(QUICK_CRAFT, slot, button + 1);
        packet(QUICK_CRAFT, -999, button + 2);
    }

    private void packet(ClickType action, int slot, int button) {
        var inventory = player.getOpenInventory();
        WindowListener.clickWindowListener(new ClientClickWindowPacket(inventory == null ? 0 : inventory.getWindowId(),
                0, (short) slot, (byte) button, action, Map.of(), ItemStack.Hash.AIR), player);
    }

    @Test void fullBackpackRetainsAllInstancesAndRejectsShiftInsertAndRemoval() throws Exception {
        var backpacks = profile.get(BACKPACKS, DatapointBackpacks.class);
        var backpack = unique(ItemType.SMALL_BACKPACK);
        backpacks.getValue().getBackpacks().put(1, backpack.toUnderstandable());
        var session = player.openView(new GUIStorageBackpackPage(1, backpack));
        var expected = fillAndTryOverflow(session);
        session.close(ViewSession.CloseReason.PLAYER_EXITED);
        backpacks.deserializeValue(backpacks.getSerializedValue());
        var menu = player.openView(new GUIStorage());
        click(menu, new Click.Right(27));
        assertTrue(player.getInventory().getCursorItem().isAir());
        var restored = new SkyBlockItem(backpacks.getValue().getBackpacks().get(1));
        assertEquals(id(backpack), id(restored));
        assertContents(player.openView(new GUIStorageBackpackPage(1, restored)), expected);
    }

    @Test void emptyBackpackCannotOverwriteTheItemAlreadyOnTheCursor() {
        var backpacks = profile.get(BACKPACKS, DatapointBackpacks.class);
        var backpack = unique(ItemType.SMALL_BACKPACK);
        backpacks.getValue().getBackpacks().put(1, backpack.toUnderstandable());
        var menu = player.openView(new GUIStorage());
        ItemStack cursor = unique(ItemType.DIAMOND).getItemStack();
        player.getInventory().setCursorItem(cursor);
        click(menu, new Click.Right(27));
        assertEquals(cursor, player.getInventory().getCursorItem());
        assertEquals(id(backpack), id(new SkyBlockItem(backpacks.getValue().getBackpacks().get(1))));
        player.getInventory().setCursorItem(ItemStack.AIR);
        click(menu, new Click.Right(27));
        assertEquals(id(backpack), id(new SkyBlockItem(player.getInventory().getCursorItem())));
        assertFalse(backpacks.getValue().getBackpacks().containsKey(1));
    }

    @Test void emptiedBackpackCanBeRemovedAfterItsEmptySlotsAreSaved() {
        var backpacks = profile.get(BACKPACKS, DatapointBackpacks.class);
        var backpack = unique(ItemType.SMALL_BACKPACK);
        backpacks.getValue().getBackpacks().put(1, backpack.toUnderstandable());
        var page = player.openView(new GUIStorageBackpackPage(1, backpack));
        page.close(ViewSession.CloseReason.PLAYER_EXITED);
        var menu = player.openView(new GUIStorage());
        click(menu, new Click.Right(27));
        assertEquals(id(backpack), id(new SkyBlockItem(player.getInventory().getCursorItem())));
        assertFalse(backpacks.getValue().getBackpacks().containsKey(1));
    }

    @Test void fullStoragePageSurvivesNavigationSerializationAndOverflow() throws Exception {
        var storage = profile.get(STORAGE, DatapointStorage.class);
        storage.getValue().addPage(1);
        storage.getValue().addPage(2);
        var session = player.openView(new GUIStoragePage(1));
        var expected = fillAndTryOverflow(session);
        click(session, new Click.Left(7));
        var other = ViewNavigator.get(player).getCurrentSession();
        assertTrue(other.inventory().getItemStack(9).isAir());
        other.close(ViewSession.CloseReason.PLAYER_EXITED);
        storage.deserializeValue(storage.getSerializedValue());
        assertContents(player.openView(new GUIStoragePage(1)), expected);
    }

    private List<String> fillAndTryOverflow(ViewSession<?> session) {
        var inventory = session.inventory();
        var expected = new ArrayList<String>();
        for (int slot = 9; slot < inventory.getSize(); slot++) {
            var item = unique(ItemType.DIAMOND);
            inventory.setItemStack(slot, item.getItemStack());
            expected.add(id(item));
        }
        var extra = unique(ItemType.DIAMOND).getItemStack();
        player.getInventory().setItemStack(0, extra);
        packet(QUICK_MOVE, inventory.getSize() + 27, 0);
        assertEquals(extra, player.getInventory().getItemStack(0));
        assertContents(session, expected);
        return expected;
    }

    private void assertContents(ViewSession<?> session, List<String> expected) {
        assertEquals(expected.size() + 9, session.inventory().getSize());
        for (int i = 0; i < expected.size(); i++) {
            var item = new SkyBlockItem(session.inventory().getItemStack(9 + i));
            assertEquals(expected.get(i), id(item));
            assertTrue(item.getAttributeHandler().isRecombobulated());
            assertEquals(1, item.getAmount());
        }
    }

    @Test void insertInventoryHonorsCapacityAndKeepsRemainingItemsAcrossSave() throws Exception {
        player.getSackOfSacks().setInSlot(0, unique(ItemType.SMALL_MINING_SACK));
        player.getSackItems().set(ItemType.COAL, CAPACITY - 2);
        var session = player.openView(new GUISackOfSacks());
        var stack = new SkyBlockItem(ItemType.COAL, 5).getItemStack();
        player.getInventory().setItemStack(0, stack);
        click(session, new Click.Left(38));
        click(session, new Click.Left(38));
        assertEquals(CAPACITY, player.getSackItems().getAmount(ItemType.COAL));
        assertEquals(stack.withAmount(3), player.getInventory().getItemStack(0));
        session.close(ViewSession.CloseReason.PLAYER_EXITED);
        var sacks = profile.get(ITEMS_IN_SACKS, DatapointItemsInSacks.class);
        sacks.deserializeValue(sacks.getSerializedValue());
        assertEquals(CAPACITY, player.getSackItems().getAmount(ItemType.COAL));
    }

    @Test void insertingDoesNotReduceUniqueOrUpgradedItemsToCountersOrTakeCraftingSlots() {
        player.getSackOfSacks().setInSlot(0, unique(ItemType.SMALL_MINING_SACK));
        var session = player.openView(new GUISackOfSacks());
        var special = unique(ItemType.COAL).getItemStack();
        var upgraded = new SkyBlockItem(ItemType.COAL);
        upgraded.getAttributeHandler().setRecombobulated(true);
        var tracked = unique(ItemType.COAL);
        tracked.getAttributeHandler().setRecombobulated(false);
        var crafting = new SkyBlockItem(ItemType.COAL, 5).getItemStack();
        player.getInventory().setItemStack(0, special);
        player.getInventory().setItemStack(1, upgraded.getItemStack());
        player.getInventory().setItemStack(2, tracked.getItemStack());
        player.getInventory().setItemStack(37, crafting);
        click(session, new Click.Left(38));
        assertEquals(special, player.getInventory().getItemStack(0));
        assertEquals(upgraded.getItemStack(), player.getInventory().getItemStack(1));
        assertEquals(tracked.getItemStack(), player.getInventory().getItemStack(2));
        assertEquals(crafting, player.getInventory().getItemStack(37));
        assertEquals(0, player.getSackItems().getAmount(ItemType.COAL));
    }

    @Test void openingStoredSackWithRightClickKeepsItsIdentityAndLimitsRightWithdrawalsToOneStack() {
        var sack = unique(ItemType.SMALL_MINING_SACK);
        player.getSackOfSacks().setInSlot(0, sack);
        player.getSackItems().set(ItemType.COAL, CAPACITY);
        var session = player.openView(new GUISackOfSacks());
        click(session, new Click.Right(0));
        var contents = ViewNavigator.get(player).getCurrentSession();
        assertInstanceOf(GUISack.class, contents.view());
        assertEquals(id(sack), id(player.getSackOfSacks().getInSlot(0)));
        click(contents, new Click.Right(10));
        assertEquals(64, player.getAmountInInventory(ItemType.COAL));
        assertEquals(CAPACITY - 64, player.getSackItems().getAmount(ItemType.COAL));
    }

    @Test void twoSacksShareCapacityAndOnlyTakeTheMissingAmountAcrossMultipleStacks() {
        player.getSackOfSacks().setInSlot(0, unique(ItemType.SMALL_MINING_SACK));
        player.getSackOfSacks().setInSlot(1, unique(ItemType.SMALL_MINING_SACK));
        player.getSackItems().set(ItemType.COAL, 2 * CAPACITY - 7);
        var session = player.openView(new GUISackOfSacks());
        var stack = PlayerItemUpdater.playerUpdate(player, new SkyBlockItem(ItemType.COAL, 5).getItemStack(), true).build();
        player.getInventory().setItemStack(0, stack);
        player.getInventory().setItemStack(1, stack);
        click(session, new Click.Left(38));
        assertTrue(player.getInventory().getItemStack(0).isAir());
        assertEquals(stack.withAmount(3), player.getInventory().getItemStack(1));
        assertEquals(2 * CAPACITY, player.getSackItems().getAmount(ItemType.COAL));
    }

    @Test void fullSackOfSacksRoundTripsThreeDistinctUpgradeableSacks() throws Exception {
        var sacks = profile.get(SACK_OF_SACKS, DatapointSackOfSacks.class);
        var expected = new ArrayList<String>();
        for (int i = 0; i < 3; i++) {
            var sack = unique(ItemType.SMALL_MINING_SACK);
            sacks.getValue().setInSlot(i, sack);
            expected.add(id(sack));
        }
        var session = player.openView(new GUISackOfSacks());
        var extra = unique(ItemType.SMALL_MINING_SACK).getItemStack();
        player.getInventory().setItemStack(0, extra);
        packet(QUICK_MOVE, session.inventory().getSize() + 27, 0);
        assertEquals(extra, player.getInventory().getItemStack(0));
        session.close(ViewSession.CloseReason.PLAYER_EXITED);
        sacks.deserializeValue(sacks.getSerializedValue());
        for (int i = 0; i < 3; i++) {
            var item = sacks.getValue().getInSlot(i);
            assertNotNull(item);
            assertEquals(expected.get(i), id(item));
            assertTrue(item.getAttributeHandler().isRecombobulated());
        }
    }

    @Test void sackSlotsFollowCollectionProgressWithoutSavingLockedPanes() {
        var original = new HashMap<>(CustomCollectionAward.AWARD_CACHE);
        useCollectionProgress = true;
        try {
            int[] thresholds = {100, 200, 400, 800, 1600, 4000};
            for (int i = 0; i < thresholds.length; i++) {
                var award = i == 0 ? CustomCollectionAward.SACK_OF_SACKS
                        : CustomCollectionAward.valueOf("SACK_OF_SACKS_UPGRADE_" + i);
                CustomCollectionAward.AWARD_CACHE.put(award, Map.entry(ItemType.TROPICAL_FISH, thresholds[i]));
                player.getCollection().set(ItemType.TROPICAL_FISH, thresholds[i] - 1);
                var locked = player.openView(new GUISackOfSacks());
                int first = i * 3;
                assertEquals(Material.RED_STAINED_GLASS_PANE, locked.inventory().getItemStack(first).material());
                player.getCollection().set(ItemType.TROPICAL_FISH, thresholds[i]);
                locked.close(ViewSession.CloseReason.PLAYER_EXITED);
                var unlocked = player.openView(new GUISackOfSacks());
                for (int slot = first; slot < first + 3; slot++) {
                    assertNull(player.getSackOfSacks().getInSlot(slot));
                    assertTrue(unlocked.inventory().getItemStack(slot).isAir());
                }
                unlocked.close(ViewSession.CloseReason.PLAYER_EXITED);
            }
        } finally {
            CustomCollectionAward.AWARD_CACHE.clear();
            CustomCollectionAward.AWARD_CACHE.putAll(original);
        }
    }

    @Test void spendingFromSacksKeepsTheUnspentBalance() {
        var sacks = player.getSackItems();
        sacks.set(ItemType.COAL, 40);
        assertTrue(player.removeItemFromPlayer(ItemType.COAL, 3));
        assertEquals(37, sacks.getAmount(ItemType.COAL));
        assertTrue(player.removeItemFromPlayer(ItemType.COAL, 0));
        assertEquals(37, sacks.getAmount(ItemType.COAL));
        assertFalse(player.removeItemFromPlayer(ItemType.COAL, -1));
        assertEquals(37, sacks.getAmount(ItemType.COAL));
    }

    @Test void mixedPaymentChecksEveryCostBeforeUsingInventoryAndSacks() {
        var sacks = player.getSackItems();
        sacks.set(ItemType.COAL, 40);
        sacks.set(ItemType.DIAMOND, 6);
        player.getInventory().setItemStack(5, new SkyBlockItem(ItemType.COAL, 2).getItemStack());
        for (int invalid : new int[]{-1, 7}) {
            assertFalse(player.removeItemsFromPlayer(Map.of(ItemType.COAL, 5, ItemType.DIAMOND, invalid)));
            assertEquals(2, player.getAmountInInventory(ItemType.COAL));
            assertEquals(40, sacks.getAmount(ItemType.COAL));
            assertEquals(6, sacks.getAmount(ItemType.DIAMOND));
        }
        assertTrue(player.removeItemsFromPlayer(Map.of(ItemType.COAL, 5, ItemType.DIAMOND, 2)));
        assertEquals(0, player.getAmountInInventory(ItemType.COAL));
        assertEquals(37, sacks.getAmount(ItemType.COAL));
        assertEquals(4, sacks.getAmount(ItemType.DIAMOND));
    }

    @Test void withdrawalsOnlyRemoveWhatFitsInTheMainInventory() {
        player.getSackOfSacks().setInSlot(0, unique(ItemType.SMALL_MINING_SACK));
        player.getSackItems().set(ItemType.COAL, CAPACITY);
        var session = player.openView(new GUISack(ItemType.SMALL_MINING_SACK, true));
        var inventory = player.getInventory();
        for (int i = 0; i < 36; i++) inventory.setItemStack(i, ItemStack.of(Material.STONE, 64));
        click(session, new Click.Left(10));
        click(session, new Click.Right(10));
        assertEquals(CAPACITY, player.getSackItems().getAmount(ItemType.COAL));
        var coal = PlayerItemUpdater.playerUpdate(player, new SkyBlockItem(ItemType.COAL, 62).getItemStack(), true).build();
        inventory.setItemStack(5, coal);
        click(session, new Click.Right(10));
        assertEquals(CAPACITY - 2, player.getSackItems().getAmount(ItemType.COAL));
        assertEquals(coal.withAmount(64), inventory.getItemStack(5));
        inventory.setItemStack(7, ItemStack.AIR);
        inventory.setItemStack(8, ItemStack.AIR);
        click(session, new Click.Left(10));
        assertEquals(CAPACITY - 130, player.getSackItems().getAmount(ItemType.COAL));
        assertEquals(192, player.getAmountInInventory(ItemType.COAL));
    }

    private SkyBlockItem unique(ItemType type) {
        var item = new SkyBlockItem(type);
        ((ItemAttributeUniqueTrackedID) item.getAttribute("unique-tracked-id")).setValue(UUID.randomUUID().toString());
        item.getAttributeHandler().setRecombobulated(true);
        return item;
    }

    private String id(SkyBlockItem item) {
        return item.getAttributeHandler().getUniqueTrackedID();
    }

    private void click(ViewSession<?> session, Click click) {
        var event = new InventoryPreClickEvent(session.inventory(), player, click);
        session.onPreClickEvent(event);
        assertTrue(event.isCancelled());
    }
}
