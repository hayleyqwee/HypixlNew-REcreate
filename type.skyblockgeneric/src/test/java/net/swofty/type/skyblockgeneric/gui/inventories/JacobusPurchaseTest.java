package net.swofty.type.skyblockgeneric.gui.inventories;

import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.event.inventory.InventoryPreClickEvent;
import net.minestom.server.inventory.click.Click;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.network.packet.server.SendablePacket;
import net.minestom.server.network.player.GameProfile;
import net.minestom.server.network.player.PlayerConnection;
import net.swofty.commons.ServerType;
import net.swofty.commons.YamlFileUtils;
import net.swofty.commons.skyblock.item.ItemType;
import net.swofty.commons.skyblock.item.Rarity;
import net.swofty.commons.skyblock.item.attribute.ItemAttribute;
import net.swofty.commons.skyblock.statistics.ItemStatistic;
import net.swofty.commons.text.Text;
import net.swofty.type.generic.HypixelConst;
import net.swofty.type.generic.HypixelTypeLoader;
import net.swofty.type.generic.entity.npc.HypixelNPC;
import net.swofty.type.generic.event.custom.NPCInteractEvent;
import net.swofty.type.generic.gui.v2.ViewNavigator;
import net.swofty.type.generic.gui.v2.ViewSession;
import net.swofty.type.generic.user.categories.Rank;
import net.swofty.type.skyblockgeneric.collection.CustomCollectionAward;
import net.swofty.type.skyblockgeneric.data.SkyBlockDataHandler;
import net.swofty.type.skyblockgeneric.data.datapoints.DatapointAccessoryBag;
import net.swofty.type.skyblockgeneric.gui.inventories.sbmenu.bags.GUIAccessoryBag;
import net.swofty.type.skyblockgeneric.gui.inventories.sbmenu.bags.GUIYourBags;
import net.swofty.type.skyblockgeneric.item.ConfigurableSkyBlockItem;
import net.swofty.type.skyblockgeneric.item.ItemConfigParser;
import net.swofty.type.skyblockgeneric.item.SkyBlockItem;
import net.swofty.type.skyblockgeneric.item.components.AccessoryComponent;
import net.swofty.type.skyblockgeneric.item.components.DefaultSoulboundComponent;
import net.swofty.type.skyblockgeneric.npc.NPCHandlerRegistry;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;
import org.junit.jupiter.api.*;

import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.*;

class JacobusPurchaseTest {
    private static HypixelTypeLoader previousLoader;
    private static ConfigurableSkyBlockItem previousRegister;
    private TestPlayer player;

    @BeforeAll static void initialize() throws Exception {
        MinecraftServer.init();
        Text.translationKeyLookup(key -> key.endsWith(".1"));
        previousLoader = HypixelConst.getTypeLoader();
        HypixelConst.setTypeLoader((HypixelTypeLoader) java.lang.reflect.Proxy.newProxyInstance(
                HypixelTypeLoader.class.getClassLoader(), new Class<?>[]{HypixelTypeLoader.class},
                (_, method, _) -> method.getName().equals("getType") ? ServerType.SKYBLOCK_HUB : null));
        if (ItemAttribute.getPossibleAttributes().isEmpty()) ItemAttribute.registerItemAttributes();
        previousRegister = ConfigurableSkyBlockItem.getFromID("JACOBUS_REGISTER");
        var config = YamlFileUtils.loadYaml(Path.of("configuration/skyblock/items/accessories/jacobus.yml").toFile());
        ((List<Map<String, Object>>) config.get("items")).forEach(item -> ItemConfigParser.parseItem(item).register());
    }

    @AfterAll static void stop() {
        if (previousRegister == null) ConfigurableSkyBlockItem.getIDs().remove("JACOBUS_REGISTER");
        else previousRegister.register();
        HypixelConst.setTypeLoader(previousLoader);
        MinecraftServer.stopCleanly();
    }

    @BeforeEach void createPlayer() {
        player = new TestPlayer();
        player.setCoins(1_000_000_000);
    }

    @AfterEach void closeMenu() { ViewNavigator.remove(player); }

    @Test void everyPriceChargesExactlyOnceAndStopsAt198SlotsWithoutSlotExperience() {
        int[] prices = {100_000, 250_000, 500_000, 1_000_000, 1_500_000, 2_000_000,
                2_500_000, 3_000_000, 3_500_000, 4_000_000, 4_500_000, 5_000_000, 5_500_000,
                6_000_000, 6_500_000, 7_000_000, 7_500_000, 8_000_000, 8_500_000, 9_000_000, 9_500_000};
        int initialSlots = GUIAccessoryBag.getTotalSlots(player);
        long total = 0;
        for (int i = 0; i < 99; i++) {
            int price = i < prices.length ? prices[i] : 10_000_000;
            assertEquals(price, GUIJacobus.getUpgradeCost(i), "purchase " + (i + 1));
            assertTrue(buy(i));
            total += price;
            assertEquals(1_000_000_000D - total, player.getCoins());
            assertEquals(initialSlots + (i + 1) * 2, GUIAccessoryBag.getTotalSlots(player));
            assertFalse(buy(i), "replayed purchase " + (i + 1));
        }
        assertEquals(875_350_000L, total);
        assertFalse(buy(99));
        assertEquals(1, player.getAmountInInventory(ItemType.JACOBUS_REGISTER));
        assertTrue(player.getSkyBlockExperience().getCompletedExperienceCauses().isEmpty());
    }

    @Test void insufficientCoinsAndStaleProfileCannotSpendOrExpand() {
        player.setCoins(99_999);
        assertFalse(buy(0));
        assertEquals(99_999, player.getCoins());
        assertEquals(0, player.getAccessoryBag().getJacobusUpgrades());
        player.setCoins(100_000);
        assertFalse(GUIJacobus.purchase(player, UUID.randomUUID(), 0));
        assertEquals(100_000, player.getCoins());
        assertTrue(buy(0));
        assertEquals(0, player.getCoins());
    }

    @Test void fifthPurchaseAwardsOneRegisterAndTheClaimPersistsAcrossProfileReload() {
        for (int i = 0; i < 4; i++) assertTrue(buy(i));
        assertEquals(0, player.getAmountInInventory(ItemType.JACOBUS_REGISTER));
        assertFalse(player.getAccessoryBag().isJacobusRegisterClaimed());
        assertTrue(buy(4));
        assertEquals(996_650_000D, player.getCoins());
        assertEquals(1, player.getAmountInInventory(ItemType.JACOBUS_REGISTER));
        assertTrue(player.getAccessoryBag().isJacobusRegisterClaimed());
        player.data = SkyBlockDataHandler.createFromProfileOnly(player.data.toProfileDocument());
        assertEquals(5, player.getAccessoryBag().getJacobusUpgrades());
        assertTrue(player.getAccessoryBag().isJacobusRegisterClaimed());
        assertEquals(996_650_000D, player.getCoins());
        assertTrue(buy(5));
        assertEquals(1, player.getAmountInInventory(ItemType.JACOBUS_REGISTER));
    }

    @Test void competingFifthPurchasesCannotDuplicateTheRegister() throws Exception {
        player.getAccessoryBag().setJacobusUpgrades(4);
        try (var executor = Executors.newFixedThreadPool(2)) {
            var first = executor.submit(() -> buy(4));
            var second = executor.submit(() -> buy(4));
            assertNotEquals(first.get(), second.get());
        }
        assertEquals(5, player.getAccessoryBag().getJacobusUpgrades());
        assertEquals(998_500_000D, player.getCoins());
        assertEquals(1, player.getAmountInInventory(ItemType.JACOBUS_REGISTER));
    }

    @Test void fullInventoryRoutesTheMilestoneRegisterToTheExistingStash() {
        for (int slot = 0; slot < 36; slot++) player.getInventory().setItemStack(slot, ItemStack.of(Material.STONE, 64));
        player.getAccessoryBag().setJacobusUpgrades(4);
        assertTrue(buy(4));
        assertTrue(player.getAccessoryBag().isJacobusRegisterClaimed());
        assertEquals(0, player.getAmountInInventory(ItemType.JACOBUS_REGISTER));
        assertEquals(1, player.getStash().getItemStashCount());
        assertNotNull(player.getStash().getItemStash().getFirst().getAttributeHandler().getUniqueTrackedID());
        player.data = SkyBlockDataHandler.createFromProfileOnly(player.data.toProfileDocument());
        assertTrue(player.getAccessoryBag().isJacobusRegisterClaimed());
        assertEquals(1, player.getStash().getItemStashCount());
        assertNotNull(player.getStash().getItemStash().getFirst().getAttributeHandler().getUniqueTrackedID());
        assertFalse(buy(4));
        assertEquals(1, player.getStash().getItemStashCount() + player.getStash().getMaterialStashCount());
    }

    @Test void oldBagDefaultsAndNewClaimMetadataCloneIndependently() {
        var legacy = DatapointAccessoryBag.serializer.deserialize("{}");
        assertEquals(0, legacy.getJacobusUpgrades());
        assertFalse(legacy.isJacobusRegisterClaimed());
        legacy.setJacobusUpgrades(5);
        legacy.setJacobusRegisterClaimed(true);
        var clone = DatapointAccessoryBag.serializer.clone(legacy);
        assertEquals(5, clone.getJacobusUpgrades());
        assertTrue(clone.isJacobusRegisterClaimed());
        clone.setJacobusUpgrades(6);
        assertEquals(5, legacy.getJacobusUpgrades());
    }

    @Test void aFullStashKeepsTheRegisterPendingUntilTheNextJacobusInteraction() {
        for (int slot = 0; slot < 36; slot++) player.getInventory().setItemStack(slot, ItemStack.of(Material.STONE, 64));
        for (int i = 0; i < 720; i++) player.getStash().getItemStash().add(new SkyBlockItem(ItemType.JACOBUS_REGISTER));
        player.getAccessoryBag().setJacobusUpgrades(4);
        assertTrue(buy(4));
        assertFalse(player.getAccessoryBag().isJacobusRegisterClaimed());
        assertEquals(5, player.getAccessoryBag().getJacobusUpgrades());
        player.data = SkyBlockDataHandler.createFromProfileOnly(player.data.toProfileDocument());
        assertFalse(player.getAccessoryBag().isJacobusRegisterClaimed());
        player.getInventory().setItemStack(0, ItemStack.AIR);
        NPCHandlerRegistry.handle(new NPCJacobus(), player);
        NPCHandlerRegistry.handle(new NPCJacobus(), player);
        assertTrue(player.getAccessoryBag().isJacobusRegisterClaimed());
        assertEquals(1, player.getAmountInInventory(ItemType.JACOBUS_REGISTER));
        assertEquals(998_500_000D, player.getCoins());
    }

    @Test void configuredRegisterMatchesTheOfficialItemResource() {
        var register = new SkyBlockItem(ItemType.JACOBUS_REGISTER);
        assertEquals(Rarity.LEGENDARY, register.getAttributeHandler().getRarity());
        assertTrue(register.hasComponent(AccessoryComponent.class));
        assertFalse(register.getComponent(DefaultSoulboundComponent.class).isCoopAllowed());
        assertEquals(10D, register.getConfig().getDefaultStatistics().getOverall(ItemStatistic.HEALTH));
        assertEquals(1D, register.getConfig().getDefaultStatistics().getOverall(ItemStatistic.PET_LUCK));
    }

    @Test void npcMenuPurchasesAndUnlocksTheBagsMenuWithoutRedstone() {
        NPCHandlerRegistry.handle(new NPCJacobus(), player);
        var menu = ViewNavigator.get(player).getCurrentSession();
        assertInstanceOf(GUIJacobus.class, menu.view());
        click(menu, 13);
        click(menu, 13);
        assertEquals(1, player.getAccessoryBag().getJacobusUpgrades());
        assertEquals(999_900_000D, player.getCoins());
        var bags = player.openView(new GUIYourBags());
        click(bags, 24);
        assertInstanceOf(GUIAccessoryBag.class, ViewNavigator.get(player).getCurrentSession().view());
    }

    @Test void paidSlotsAreRetainedWhenChangingBagPages() {
        player.getAccessoryBag().setJacobusUpgrades(24);
        var bag = player.openView(new GUIAccessoryBag());
        bag.inventory().setItemStack(44, new SkyBlockItem(ItemType.JACOBUS_REGISTER).getItemStack());
        click(bag, 53);
        assertNotNull(player.getAccessoryBag().getInSlot(44));
        var nextPage = ViewNavigator.get(player).getCurrentSession();
        nextPage.inventory().setItemStack(0, new SkyBlockItem(ItemType.JACOBUS_REGISTER).getItemStack());
        click(nextPage, 45);
        assertNotNull(player.getAccessoryBag().getInSlot(45));
        var previousPage = ViewNavigator.get(player).getCurrentSession();
        assertEquals(ItemType.JACOBUS_REGISTER, new SkyBlockItem(previousPage.inventory().getItemStack(44)).getAttributeHandler().getPotentialType());
    }

    private boolean buy(int upgrades) { return GUIJacobus.purchase(player, player.data.getCurrentProfileId(), upgrades); }
    private static void click(ViewSession<?> session, int slot) {
        session.onPreClickEvent(new InventoryPreClickEvent(session.inventory(), session.player(), new Click.Left(slot)));
    }

    private static final class NPCJacobus extends HypixelNPC {
        private NPCJacobus() { super(_ -> Pos.ZERO); }
        @Override public void onClick(NPCInteractEvent event) {}
    }

    private static final class TestPlayer extends SkyBlockPlayer {
        private SkyBlockDataHandler data = SkyBlockDataHandler.initUserWithDefaultData(getUuid(), UUID.randomUUID());
        private TestPlayer() {
            super(new GameProfile(UUID.randomUUID(), "JacobusTest"), new PlayerConnection() {
                @Override public void sendPacket(SendablePacket packet) {}
                @Override public SocketAddress getRemoteAddress() { return new InetSocketAddress("localhost", 25565); }
            });
        }
        @Override public SkyBlockDataHandler getSkyblockDataHandler() { return data; }
        @Override public Rank getRank() { return Rank.DEFAULT; }
        @Override public boolean hasCustomCollectionAward(CustomCollectionAward award) { return false; }
    }
}
