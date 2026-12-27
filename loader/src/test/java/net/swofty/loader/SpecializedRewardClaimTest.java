package net.swofty.loader;

import net.minestom.server.MinecraftServer;
import net.minestom.server.event.inventory.InventoryPreClickEvent;
import net.minestom.server.inventory.click.Click;
import net.minestom.server.network.packet.server.SendablePacket;
import net.minestom.server.network.player.GameProfile;
import net.minestom.server.network.player.PlayerConnection;
import net.swofty.commons.skyblock.item.ItemType;
import net.swofty.commons.skyblock.item.attribute.ItemAttribute;
import net.swofty.commons.skyblock.statistics.ItemStatistics;
import net.swofty.commons.text.Text;
import net.swofty.type.dwarvenmines.commission.Commissions;
import net.swofty.type.dwarvenmines.gui.GUICommisions;
import net.swofty.type.dwarvenmines.gui.GUICommissionMilestones;
import net.swofty.type.generic.data.HypixelDataHandler;
import net.swofty.type.generic.gui.inventory.HypixelInventoryGUI;
import net.swofty.type.generic.gui.inventory.item.GUIClickableItem;
import net.swofty.type.generic.gui.v2.ViewNavigator;
import net.swofty.type.generic.gui.v2.ViewSession;
import net.swofty.type.generic.user.categories.Rank;
import net.swofty.type.hub.gui.GUIJamie;
import net.swofty.type.skyblockgeneric.data.SkyBlockDataHandler;
import net.swofty.type.skyblockgeneric.data.datapoints.DatapointCommissions.ActiveCommission;
import net.swofty.type.skyblockgeneric.data.datapoints.DatapointExperimentation;
import net.swofty.type.skyblockgeneric.data.datapoints.DatapointExperimentation.PendingResult;
import net.swofty.type.skyblockgeneric.data.datapoints.DatapointExperimentation.PendingReward;
import net.swofty.type.skyblockgeneric.data.datapoints.DatapointHOTM;
import net.swofty.type.skyblockgeneric.data.datapoints.DatapointHunting.PlacedHuntrap;
import net.swofty.type.skyblockgeneric.entity.mob.MobRegistry;
import net.swofty.type.skyblockgeneric.entity.mob.mobs.spidersden.MobWeaverSpider;
import net.swofty.type.skyblockgeneric.gui.inventories.experiments.GUIExperimentOver;
import net.swofty.type.skyblockgeneric.gui.inventories.hunting.GUIHuntrap;
import net.swofty.type.skyblockgeneric.item.ConfigurableSkyBlockItem;
import net.swofty.type.skyblockgeneric.item.components.LoreUpdateComponent;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;
import net.swofty.type.skyblockgeneric.user.statistics.PlayerStatistics;
import net.swofty.type.spidersden.gui.GUICollectedMobTypes;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.util.*;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static net.swofty.type.skyblockgeneric.data.SkyBlockDataHandler.Data.*;
import static net.swofty.type.skyblockgeneric.skill.SkillCategories.COMBAT;
import static net.swofty.type.skyblockgeneric.skill.SkillCategories.ENCHANTING;
import static net.swofty.type.skyblockgeneric.skill.SkillCategories.MINING;
import static org.junit.jupiter.api.Assertions.*;

class SpecializedRewardClaimTest {
    private static final Map<String, ConfigurableSkyBlockItem> previous = new HashMap<>();
    private SkyBlockPlayer player;
    private SkyBlockDataHandler profile;
    private HypixelDataHandler account;

    @BeforeAll static void initialize() {
        MinecraftServer.init();
        Text.translationKeyLookup(key -> key.endsWith(".1"));
        if (ItemAttribute.getPossibleAttributes().isEmpty()) ItemAttribute.registerItemAttributes();
        for (var type : List.of(ItemType.ROGUE_SWORD, ItemType.ROYAL_COMPASS, ItemType.ROYAL_PIGEON,
                ItemType.RETIA_BASICA, ItemType.EXPERIENCE_BOTTLE)) {
            previous.put(type.name(), ConfigurableSkyBlockItem.getFromID(type.name()));
            var item = new ConfigurableSkyBlockItem(type.name(), type.material, List.of(), type.name(), Map.of());
            item.addComponent(new LoreUpdateComponent(List.of(type.name()), true), true);
            item.register();
        }
    }

    @AfterAll static void stop() {
        previous.forEach((id, item) -> {
            if (item == null) ConfigurableSkyBlockItem.getIDs().remove(id);
            else item.register();
        });
        MinecraftServer.stopCleanly();
    }

    @BeforeEach void createPlayer() {
        player = new SkyBlockPlayer(new GameProfile(UUID.randomUUID(), "Rewards"), new PlayerConnection() {
            @Override public void sendPacket(SendablePacket packet) {}
            @Override public SocketAddress getRemoteAddress() { return new InetSocketAddress("localhost", 25565); }
        }) {
            @Override public Rank getRank() { return Rank.DEFAULT; }
            @Override public HypixelDataHandler getDataHandler() { return account; }
            @Override public SkyBlockDataHandler getSkyblockDataHandler() { return profile; }
            @Override public PlayerStatistics getStatistics() {
                return new PlayerStatistics(this) {
                    @Override public ItemStatistics allStatistics() { return ItemStatistics.empty(); }
                };
            }
        };
        account = HypixelDataHandler.initUserWithDefaultData(player.getUuid());
        profile = SkyBlockDataHandler.initUserWithDefaultData(player.getUuid(), UUID.randomUUID());
    }

    @AfterEach void closeMenu() throws Exception {
        ViewNavigator.remove(player);
        var menu = HypixelInventoryGUI.GUI_MAP.remove(player.getUuid());
        if (menu != null) awaitMenu(menu);
    }

    @Test void jamieRepeatedAndConcurrentClicksGiveOneSword() throws Exception {
        var claim = open(new GUIJamie(), 22);
        race(claim, claim);
        claim.run();
        assertEquals(1, player.getAmountInInventory(ItemType.ROGUE_SWORD));
    }

    @Test void commissionClaimReplacesOneSlotAndConsumesOneDailyBonus() throws Exception {
        var data = Commissions.getCommissionData(player);
        var ready = new ActiveCommission("Mithril Miner", 350, true, false);
        var other = new ActiveCommission("Goblin Raid");
        data.getActiveCommissions().addAll(List.of(ready, other));
        var claim = open(new GUICommisions(), 12);
        race(claim, claim);
        claim.run();
        assertEquals(1, data.getTotalCompleted());
        assertEquals(1, data.getDailyCompletedCount());
        assertNotSame(ready, data.getActiveCommissions().getFirst());
        assertSame(other, data.getActiveCommissions().getLast());
        var hotm = profile.get(HOTM, DatapointHOTM.class).getValue();
        assertEquals(1_000, hotm.getExperience());
        assertTrue(hotm.getMithrilPowder() >= 100 && hotm.getMithrilPowder() <= 200);
        double xp = player.getSkills().getRaw(MINING);
        assertTrue(xp >= 50_000 && xp <= 100_000);
    }

    @Test void commissionStaleButtonCannotCollectFromAReplacedSlot() throws Exception {
        var data = Commissions.getCommissionData(player);
        data.getActiveCommissions().add(new ActiveCommission("Mithril Miner", 350, true, false));
        data.getActiveCommissions().add(new ActiveCommission("Goblin Raid"));
        var claim = open(new GUICommisions(), 12);
        var next = new ActiveCommission("Mithril Miner", 350, true, false);
        data.getActiveCommissions().set(0, next);
        claim.run();
        assertSame(next, data.getActiveCommissions().getFirst());
        assertEquals(0, data.getTotalCompleted());
        assertEquals(0, player.getSkills().getRaw(MINING));
    }

    @Test void openingCommissionsRetainsAllCompletedUnclaimedTasks() throws Exception {
        var data = Commissions.getCommissionData(player);
        var ready = new ActiveCommission("Mithril Miner", 350, true, false);
        var other = new ActiveCommission("Goblin Raid", 1, true, false);
        data.getActiveCommissions().addAll(List.of(ready, other));
        var claim = open(new GUICommisions(), 12);
        assertEquals(List.of(ready, other), data.getActiveCommissions());
        claim.run();
        assertSame(other, data.getActiveCommissions().getLast());
        assertEquals(1, data.getTotalCompleted());
    }

    @Test void milestoneCanBeClaimedOnceAcrossCompetingClicksAndReload() throws Exception {
        var data = Commissions.getCommissionData(player);
        var claim = open(new GUICommissionMilestones(), 19);
        claim.run();
        assertFalse(data.isMilestoneClaimed(1));
        data.setTotalCompleted(5);
        race(claim, claim);
        claim.run();
        assertEquals(List.of(1), data.getClaimedMilestones());
        reload(COMMISSIONS);
        open(new GUICommissionMilestones(), 19).run();
        assertEquals(1, player.getAmountInInventory(ItemType.ROYAL_COMPASS));
        assertEquals(1_000_000, player.getSkills().getRaw(MINING));
        assertEquals(20, player.getExperienceHandler().getExperience());
    }

    @Test void collectedMobTypePaysOnceAfterUnlockAndSurvivesReload() throws Exception {
        var spider = new MobRegistry(MobWeaverSpider.class);
        MobRegistry.REGISTERED_MOBS.add(spider);
        try {
            var claim = open(new GUICollectedMobTypes(), 14);
            claim.run();
            assertEquals(0, player.getCoins());
            player.getBestiaryData().getMobs().put(((MobWeaverSpider) spider.getMobCache()).getMobID(), 1);
            race(claim, claim);
            claim.run();
            reload(COLLECTED_MOB_TYPE_REWARDS);
            open(new GUICollectedMobTypes(), 14).run();
            assertEquals(List.of("ARTHROPOD"), player.getCollectedMobTypesData().getCollectedMobTypes());
            assertEquals(1_000, player.getCoins());
            assertEquals(10_000, player.getSkills().getRaw(COMBAT));
        } finally {
            MobRegistry.REGISTERED_MOBS.remove(spider);
        }
    }

    @ParameterizedTest @ValueSource(ints = {22, 50})
    void competingShardClaimAndPickupOnlyReturnOneTrap(int slot) throws Exception {
        var trap = trap(1, "C1");
        var menu = player.openView(new GUIHuntrap(), new GUIHuntrap.State(trap));
        race(() -> click(menu, 22), () -> click(menu, slot));
        click(menu, 22);
        reload(HUNTING);
        assertTrue(player.getHuntingData().getTraps().isEmpty());
        assertEquals(1, player.getHuntingData().shardCount("C1"));
        assertEquals(1, player.getAmountInInventory(ItemType.RETIA_BASICA));
    }

    @Test void competingEmptyTrapPickupsReturnOneTrap() throws Exception {
        var menu = player.openView(new GUIHuntrap(), new GUIHuntrap.State(trap(1, null)));
        race(() -> click(menu, 50), () -> click(menu, 50));
        assertTrue(player.getHuntingData().getTraps().isEmpty());
        assertEquals(1, player.getAmountInInventory(ItemType.RETIA_BASICA));
    }

    @ParameterizedTest @ValueSource(ints = {22, 50})
    void staleTrapButtonCannotRemoveAnotherPlacementAtTheSamePosition(int slot) {
        var old = trap(1, "C1");
        var menu = player.openView(new GUIHuntrap(), new GUIHuntrap.State(old));
        player.getHuntingData().getTraps().remove(old);
        var replacement = trap(2, "C1");
        click(menu, slot);
        assertEquals(List.of(replacement), player.getHuntingData().getTraps());
        assertEquals(0, player.getHuntingData().shardCount("C1"));
        assertEquals(0, player.getAmountInInventory(ItemType.RETIA_BASICA));
    }

    @Test void superpairsPaysItemsAndEnchantingXpOnce() throws Exception {
        var result = new PendingResult("SUPERPAIRS", "BEGINNER", false, 1, 50, 0,
                List.of(new PendingReward("EXPERIENCE_BOTTLE", 10)));
        var menu = openResult(result);
        race(() -> click(menu, 11), () -> click(menu, 11));
        click(menu, 11);
        reload(EXPERIMENTATION);
        assertNull(experiments().getValue().pendingResult());
        assertEquals(10, player.getAmountInInventory(ItemType.EXPERIENCE_BOTTLE));
        assertEquals(500, player.getSkills().getRaw(ENCHANTING));
    }

    @ParameterizedTest @ValueSource(strings = {"CHRONOMATRON", "ULTRASEQUENCER"})
    void addOnAwardsOneBonusAndXpOnce(String name) throws Exception {
        var result = addOn(name);
        var menu = openResult(result);
        race(() -> click(menu, 11), () -> click(menu, 11));
        click(menu, 15);
        reload(EXPERIMENTATION);
        assertNull(experiments().getValue().pendingResult());
        assertEquals(1, experiments().getValue().superpairsBonusClicks());
        assertEquals(result.xpAward() * 10, player.getSkills().getRaw(ENCHANTING));
    }

    @ParameterizedTest @ValueSource(ints = {11, 15})
    void oldExperimentCannotClaimOrDeclineAnotherIdenticalResult(int slot) {
        var first = addOn("CHRONOMATRON");
        var menu = openResult(first);
        var next = addOn("CHRONOMATRON");
        experiments().setValue(experiments().getValue().withPendingResult(next));
        click(menu, slot);
        assertSame(next, experiments().getValue().pendingResult());
        assertEquals(0, experiments().getValue().superpairsBonusClicks());
        assertEquals(0, player.getSkills().getRaw(ENCHANTING));
    }

    private PendingResult addOn(String name) {
        return name.equals("CHRONOMATRON")
                ? new PendingResult(name, "HIGH", false, 5, 7_500, 1, List.of())
                : new PendingResult(name, "SUPREME", false, 5, 17_500, 1, List.of());
    }

    private DatapointExperimentation experiments() {
        return profile.get(EXPERIMENTATION, DatapointExperimentation.class);
    }

    private ViewSession<?> openResult(PendingResult result) {
        experiments().setValue(experiments().getValue().withPendingResult(result));
        return player.openView(GUIExperimentOver.fromPending(result));
    }

    private PlacedHuntrap trap(long placedAt, String shard) {
        var trap = new PlacedHuntrap("SKYBLOCK_THE_PARK", 1, 2, 3, "RETIA_BASICA", placedAt, 3, shard);
        player.getHuntingData().getTraps().add(trap);
        return trap;
    }

    private void reload(SkyBlockDataHandler.Data key) {
        var point = profile.get(key);
        point.deserializeValue(point.getSerializedValue());
    }

    private void click(ViewSession<?> menu, int slot) {
        menu.onPreClickEvent(new InventoryPreClickEvent(menu.inventory(), player, new Click.Left(slot)));
    }

    private Runnable open(HypixelInventoryGUI menu, int slot) throws Exception {
        var previousMenu = HypixelInventoryGUI.GUI_MAP.get(player.getUuid());
        if (previousMenu != null) awaitMenu(previousMenu);
        menu.open(player);
        awaitMenu(menu);
        var button = assertInstanceOf(GUIClickableItem.class, menu.get(slot));
        return () -> button.run(new InventoryPreClickEvent(menu.getInventory(), player, new Click.Left(slot)), player);
    }

    private static void awaitMenu(HypixelInventoryGUI menu) throws InterruptedException {
        long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (!menu.isHasFinishedLoading() && System.nanoTime() < end) Thread.sleep(1);
        assertTrue(menu.isHasFinishedLoading(), menu.getClass().getSimpleName());
    }

    private static void race(Runnable first, Runnable second) throws Exception {
        var start = new CountDownLatch(1);
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            var a = executor.submit(() -> { start.await(); first.run(); return null; });
            var b = executor.submit(() -> { start.await(); second.run(); return null; });
            start.countDown();
            a.get(5, TimeUnit.SECONDS);
            b.get(5, TimeUnit.SECONDS);
        }
    }
}
