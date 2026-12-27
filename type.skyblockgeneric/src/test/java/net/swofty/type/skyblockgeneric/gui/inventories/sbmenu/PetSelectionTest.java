package net.swofty.type.skyblockgeneric.gui.inventories.sbmenu;

import net.minestom.server.MinecraftServer;
import net.minestom.server.event.inventory.InventoryPreClickEvent;
import net.minestom.server.instance.Instance;
import net.minestom.server.inventory.click.Click;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.network.packet.server.SendablePacket;
import net.minestom.server.network.player.GameProfile;
import net.minestom.server.network.player.PlayerConnection;
import net.swofty.commons.skyblock.item.ItemType;
import net.swofty.commons.skyblock.item.Rarity;
import net.swofty.commons.skyblock.item.attribute.ItemAttribute;
import net.swofty.commons.skyblock.item.attribute.attributes.ItemAttributeUniqueTrackedID;
import net.swofty.commons.skyblock.statistics.ItemStatistics;
import net.swofty.commons.text.Text;
import net.swofty.type.generic.gui.v2.ViewNavigator;
import net.swofty.type.generic.gui.v2.ViewSession;
import net.swofty.type.generic.gui.v2.context.ClickContext;
import net.swofty.type.generic.user.categories.Rank;
import net.swofty.type.skyblockgeneric.data.SkyBlockDataHandler;
import net.swofty.type.skyblockgeneric.data.datapoints.DatapointLoadouts;
import net.swofty.type.skyblockgeneric.data.datapoints.DatapointPetData;
import net.swofty.type.skyblockgeneric.item.ConfigurableSkyBlockItem;
import net.swofty.type.skyblockgeneric.item.SkyBlockItem;
import net.swofty.type.skyblockgeneric.item.components.InteractableComponent;
import net.swofty.type.skyblockgeneric.item.components.LoreUpdateComponent;
import net.swofty.type.skyblockgeneric.item.components.PetComponent;
import net.swofty.type.skyblockgeneric.item.components.TrackedUniqueComponent;
import net.swofty.type.skyblockgeneric.loadout.LoadoutManager;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;
import net.swofty.type.skyblockgeneric.utility.RarityValue;
import org.json.JSONObject;
import org.junit.jupiter.api.*;

import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class PetSelectionTest {
    private static ConfigurableSkyBlockItem previousBee;
    private final DatapointPetData pets = new DatapointPetData("pet_data");
    private SkyBlockPlayer player;
    private Instance world;
    private SkyBlockDataHandler profile;

    @BeforeAll static void initialize() {
        MinecraftServer.init();
        Text.translationKeyLookup(key -> key.endsWith(".1"));
        if (ItemAttribute.getPossibleAttributes().isEmpty()) ItemAttribute.registerItemAttributes();
        previousBee = ConfigurableSkyBlockItem.getFromID("BEE_PET");
        var bee = new ConfigurableSkyBlockItem("BEE_PET", Material.PLAYER_HEAD, List.of(), "Bee", Map.of());
        var pet = new PetComponent("Bee", RarityValue.zeroInteger(), null, ItemStatistics.empty(),
                null, null, "FARMING", "bee", "BEE", false);
        // The standalone GUI fixture has neither an item tracker nor the server's skill lore files.
        pet.getInheritedComponents().removeIf(TrackedUniqueComponent.class::isInstance);
        bee.addComponent(new LoreUpdateComponent(List.of("Bee"), true), true);
        bee.addComponent(pet, true);
        bee.register();
    }

    @AfterAll static void stop() {
        if (previousBee == null) ConfigurableSkyBlockItem.getIDs().remove("BEE_PET");
        else previousBee.register();
        MinecraftServer.stopCleanly();
    }

    @BeforeEach void createPlayer() {
        player = new SkyBlockPlayer(new GameProfile(UUID.randomUUID(), "PetSelection"), new PlayerConnection() {
            @Override public void sendPacket(SendablePacket packet) {}
            @Override public SocketAddress getRemoteAddress() { return new InetSocketAddress("localhost", 25565); }
        }) {
            @Override public DatapointPetData.UserPetData getPetData() { return pets.getValue(); }
            @Override public Instance getInstance() { return world; }
            @Override public SkyBlockDataHandler getSkyblockDataHandler() { return profile; }
            @Override public Rank getRank() { return Rank.DEFAULT; }
        };
    }

    @AfterEach void closeMenu() {
        ViewNavigator.remove(player);
        if (world != null) {
            pets.getValue().updatePetEntityImpl(null);
            MinecraftServer.getInstanceManager().unregisterInstance(world);
        }
    }

    @Test void sortedMenuSwitchesTheSpawnedPetThenPicksItUpAndClearsItsEntity() {
        world = MinecraftServer.getInstanceManager().createInstanceContainer();
        world.loadChunk(0, 0).join();
        var first = bee(Rarity.COMMON, 25);
        var second = bee(Rarity.EPIC, 12345);
        pets.getValue().addPet(first);
        pets.getValue().addPet(second);
        var session = player.openView(new GUIPets(), GUIPets.createInitialState(player));
        clickSlot(session, 11);
        var original = pets.getValue().getEnabledPetEntityImpl();
        assertSame(first, original.getPet());
        clickSlot(session, 10);
        assertTrue(original.isRemoved());
        var selected = pets.getValue().getEnabledPetEntityImpl();
        assertSame(second, selected.getPet());
        assertEquals(1, world.getEntities().size());
        clickSlot(session, 47);
        clickSlot(session, 10);
        assertTrue(selected.isRemoved());
        assertTrue(world.getEntities().isEmpty());
        assertSame(first, pets.getValue().getPet(ItemType.BEE_PET));
        assertNull(pets.getValue().getEnabledPet());
        assertEquals(id(second), id(new SkyBlockItem(player.getInventory().getItemStack(0))));
    }

    @Test void loadoutMenuOpensTheCurrentProfilesPetSelection() {
        profile = SkyBlockDataHandler.initUserWithDefaultData(player.getUuid(), UUID.randomUUID());
        var pet = bee(Rarity.COMMON, 25);
        pets.getValue().addPet(pet);
        var loadouts = player.openView(new GUILoadouts());
        clickSlot(loadouts, 21);
        var current = ViewNavigator.get(player).getCurrentSession();
        var state = assertInstanceOf(GUIPets.PetsState.class, current.state());
        assertEquals(List.of(pet), state.items());
    }

    @Test void twoClicksOnTheSameSlotCannotPickUpTheNextPet() {
        var first = bee(Rarity.COMMON, 25);
        var second = bee(Rarity.EPIC, 12345);
        pets.getValue().addPet(first);
        pets.getValue().addPet(second);
        var session = player.openView(new GUIPets(), GUIPets.createInitialState(player));
        clickSlot(session, 47);
        clickSlot(session, 10);
        clickSlot(session, 10);
        assertEquals(1, player.getAmountInInventory(ItemType.BEE_PET));
        assertSame(first, pets.getValue().getPet(ItemType.BEE_PET));
        assertTrue(session.inventory().getItemStack(10).isAir());
        assertFalse(session.inventory().getItemStack(11).isAir());
        clickSlot(session, 47);
        assertEquals(List.of(first), session.state().items());
        assertFalse(session.inventory().getItemStack(10).isAir());
        assertTrue(session.inventory().getItemStack(11).isAir());
    }

    @Test void legacyPetsReceiveDistinctPersistentIdsWithoutLosingSelection() {
        var first = bee(Rarity.COMMON, 25);
        var second = bee(Rarity.EPIC, 12345);
        pets.deserializeValue(new JSONObject()
                .put(first.toUnderstandable().serialize(), false)
                .put(second.toUnderstandable().serialize(), true).toString());

        var ids = pets.getValue().getPetsMap().keySet().stream().map(PetSelectionTest::id).toList();
        assertTrue(ids.stream().allMatch(id -> id != null && UUID.fromString(id).toString().equals(id)));
        assertNotEquals(ids.getFirst(), ids.getLast());
        String selected = id(pets.getValue().getEnabledPet());
        pets.deserializeValue(pets.getSerializedValue());
        assertEquals(2, pets.getValue().getPetsMap().size());
        assertEquals(selected, id(pets.getValue().getEnabledPet()));
        assertEquals(Rarity.EPIC, pets.getValue().getEnabledPet().getAttributeHandler().getRarity());
        assertEquals(12345, xp(pets.getValue().getEnabledPet()));
    }

    @Test void damagedIdsDoNotCollapseDifferentSavedPets() {
        var first = bee(Rarity.COMMON, 25);
        var second = bee(Rarity.EPIC, 12345);
        var third = bee(Rarity.RARE, 250);
        String sharedId = UUID.randomUUID().toString();
        ((ItemAttributeUniqueTrackedID) first.getAttribute("unique-tracked-id")).setValue(sharedId);
        ((ItemAttributeUniqueTrackedID) second.getAttribute("unique-tracked-id")).setValue(sharedId);
        ((ItemAttributeUniqueTrackedID) third.getAttribute("unique-tracked-id")).setValue("bad-id");
        pets.deserializeValue(new JSONObject()
                .put(first.toUnderstandable().serialize(), false)
                .put(second.toUnderstandable().serialize(), true)
                .put(third.toUnderstandable().serialize(), false).toString());
        var ids = pets.getValue().getPetsMap().keySet().stream().map(PetSelectionTest::id).distinct().toList();
        assertEquals(3, ids.size());
        assertTrue(ids.contains(sharedId));
        assertTrue(ids.stream().allMatch(id -> UUID.fromString(id).toString().equals(id)));
        assertEquals(12345, xp(pets.getValue().getEnabledPet()));
    }

    @Test void selectingByInstanceAfterReloadUsesCurrentPetAndKeepsTheOtherIndependent() {
        var first = bee(Rarity.COMMON, 25);
        var second = bee(Rarity.EPIC, 12345);
        pets.getValue().addPet(first);
        pets.getValue().addPet(second);
        pets.getValue().setEnabled(first, true);
        var loadout = new DatapointLoadouts.Loadout("Epic");
        loadout.setPet(second);
        pets.deserializeValue(pets.getSerializedValue());

        var restored = pets.getValue();
        restored.setEnabled(second, true);
        assertSame(LoadoutManager.selectedPet(player, loadout), restored.getEnabledPet());
        assertEquals(12345, xp(restored.getEnabledPet()));
        restored.setEnabled(first, false);
        assertEquals(id(second), id(restored.getEnabledPet()));
        restored.setEnabled(first, true);
        assertEquals(id(first), id(restored.getEnabledPet()));
        restored.removePet(second);
        assertNull(LoadoutManager.selectedPet(player, loadout));
        assertEquals(1, restored.getPetsMap().size());
        assertEquals(25, xp(restored.getEnabledPet()));
    }

    @Test void addingTheSameTrackedItemTwiceDoesNotCreateAnotherPetOrResetSelection() {
        var pet = bee(Rarity.EPIC, 12345);
        pets.getValue().addPet(pet);
        pets.getValue().setEnabled(pet, true);
        pets.getValue().addPet(new SkyBlockItem(pet.getItemStack()));
        pets.getValue().addPet(pet);
        assertEquals(1, pets.getValue().getPetsMap().size());
        assertSame(pet, pets.getValue().getEnabledPet());
    }

    @Test void repeatedAddDoesNotConsumeTheNextHeldItem() {
        var pet = bee(Rarity.EPIC, 12345);
        ((ItemAttributeUniqueTrackedID) pet.getAttribute("unique-tracked-id")).setValue(UUID.randomUUID().toString());
        player.setItemInMainHand(pet.getItemStack());
        var interact = pet.getComponent(InteractableComponent.class);
        interact.onRightClick(player, pet);
        assertTrue(player.getItemInMainHand().isAir());
        player.setItemInMainHand(ItemStack.of(Material.DIAMOND));
        interact.onRightClick(player, new SkyBlockItem(pet.getItemStack()));
        assertEquals(Material.DIAMOND, player.getItemInMainHand().material());
        assertEquals(1, pets.getValue().getPetsMap().size());
    }

    @Test void aTypeAloneCannotChangeOrRemoveAnArbitrarySibling() {
        var first = bee(Rarity.COMMON, 25);
        var second = bee(Rarity.EPIC, 12345);
        pets.getValue().addPet(first);
        pets.getValue().addPet(second);
        pets.getValue().setEnabled(ItemType.BEE_PET, true);
        pets.getValue().removePet(ItemType.BEE_PET);
        assertNull(pets.getValue().getEnabledPet());
        assertEquals(2, pets.getValue().getPetsMap().size());
        pets.getValue().removePet(second);
        pets.getValue().setEnabled(ItemType.BEE_PET, true);
        assertSame(first, pets.getValue().getEnabledPet());
    }

    @Test void disablingAnInactiveSiblingLeavesTheSelectedPetEnabled() {
        var first = bee(Rarity.COMMON, 25);
        var second = bee(Rarity.EPIC, 12345);
        pets.getValue().addPet(first);
        pets.getValue().addPet(second);
        pets.getValue().setEnabled(second, true);
        pets.getValue().setEnabled(first, false);
        assertSame(second, pets.getValue().getEnabledPet());
    }

    @Test void fullInventoryKeepsPetDataAndSelectionUntilSpaceIsAvailable() {
        var pet = bee(Rarity.EPIC, 12345);
        pets.getValue().addPet(pet);
        pets.getValue().setEnabled(pet, true);
        for (int slot = 0; slot < 36; slot++) player.getInventory().setItemStack(slot, ItemStack.of(Material.STONE, 64));
        var pickup = pickupClick(pet);
        pickup.run();
        assertSame(pet, pets.getValue().getEnabledPet());
        player.getInventory().setItemStack(0, ItemStack.AIR);
        pickup.run();
        assertEquals(id(pet), id(new SkyBlockItem(player.getInventory().getItemStack(0))));
        assertTrue(pets.getValue().getPetsMap().isEmpty());
    }

    @Test void convertingTheSelectedPetOnlyGivesThatInstance() {
        var first = bee(Rarity.COMMON, 25);
        var second = bee(Rarity.EPIC, 12345);
        pets.getValue().addPet(first);
        pets.getValue().addPet(second);
        pets.getValue().setEnabled(second, true);

        pickupClick(second).run();
        assertEquals(1, player.getAmountInInventory(ItemType.BEE_PET));
        var received = new SkyBlockItem(player.getInventory().getItemStack(0));
        assertEquals(id(second), id(received));
        assertEquals(Rarity.EPIC, received.getAttributeHandler().getRarity());
        assertEquals(12345, xp(received));
        assertNull(pets.getValue().getEnabledPet());
        assertEquals(1, pets.getValue().getPetsMap().size());
        assertTrue(pets.getValue().getPetsMap().containsKey(first));
    }

    @Test void repeatingPickupDoesNotIssueAnExtraItemOrRemoveTheActiveSibling() {
        var first = bee(Rarity.COMMON, 25);
        var second = bee(Rarity.EPIC, 12345);
        pets.getValue().addPet(first);
        pets.getValue().addPet(second);
        pets.getValue().setEnabled(first, true);
        var pickup = pickupClick(second);
        pickup.run();
        pickup.run();
        assertEquals(1, player.getAmountInInventory(ItemType.BEE_PET));
        assertSame(first, pets.getValue().getEnabledPet());
        assertEquals(1, pets.getValue().getPetsMap().size());
    }

    @Test void concurrentPickupIssuesOnePet() throws Exception {
        var pet = bee(Rarity.EPIC, 12345);
        pets.getValue().addPet(pet);
        var pickup = pickupClick(pet);
        var start = new CountDownLatch(1);
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            var first = executor.submit(() -> { start.await(); pickup.run(); return null; });
            var second = executor.submit(() -> { start.await(); pickup.run(); return null; });
            start.countDown();
            first.get(5, TimeUnit.SECONDS);
            second.get(5, TimeUnit.SECONDS);
        }
        assertEquals(1, player.getAmountInInventory(ItemType.BEE_PET));
        assertTrue(pets.getValue().getPetsMap().isEmpty());
    }

    @Test void stalePickupCannotClaimThePetAgainAfterItWasReturnedToTheMenu() {
        var pet = bee(Rarity.EPIC, 12345);
        pets.getValue().addPet(pet);
        var pickup = pickupClick(pet);
        pickup.run();
        var returned = new SkyBlockItem(player.getInventory().getItemStack(0));
        player.getInventory().setItemStack(0, ItemStack.AIR);
        pets.getValue().addPet(returned);
        pickup.run();
        assertEquals(0, player.getAmountInInventory(ItemType.BEE_PET));
        assertTrue(pets.getValue().getPetsMap().containsKey(returned));
        assertEquals(id(pet), id(returned));
    }

    private Runnable pickupClick(SkyBlockItem pet) {
        var menu = new GUIPets();
        var state = GUIPets.createInitialState(player).withSortType(GUIPets.SortType.RARITY).withConvertToItem(true);
        var session = player.openView(menu, state);
        var click = new ClickContext<>(10, new Click.Left(10), player, state);
        return () -> menu.onItemClick(click, session.context(), pet, 0);
    }

    private void clickSlot(ViewSession<?> session, int slot) {
        var event = new InventoryPreClickEvent(session.inventory(), player, new Click.Left(slot));
        session.onPreClickEvent(event);
        assertTrue(event.isCancelled());
    }

    private static SkyBlockItem bee(Rarity rarity, double experience) {
        var pet = new SkyBlockItem(ItemType.BEE_PET);
        pet.getAttributeHandler().setRarity(rarity);
        pet.getAttributeHandler().getPetData().setExperience(experience);
        return pet;
    }

    private static double xp(SkyBlockItem pet) {
        return pet.getAttributeHandler().getPetData().getExperience();
    }

    private static String id(SkyBlockItem pet) {
        return pet.getAttributeHandler().getUniqueTrackedID();
    }
}
