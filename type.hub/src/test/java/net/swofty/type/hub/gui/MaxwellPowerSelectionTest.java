package net.swofty.type.hub.gui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.minestom.server.MinecraftServer;
import net.minestom.server.component.DataComponents;
import net.minestom.server.entity.PlayerHand;
import net.minestom.server.event.inventory.InventoryPreClickEvent;
import net.minestom.server.inventory.click.Click;
import net.minestom.server.item.ItemStack;
import net.minestom.server.network.packet.server.SendablePacket;
import net.minestom.server.network.player.GameProfile;
import net.minestom.server.network.player.PlayerConnection;
import net.swofty.commons.YamlFileUtils;
import net.swofty.commons.skyblock.item.ItemType;
import net.swofty.commons.skyblock.item.attribute.ItemAttribute;
import net.swofty.commons.skyblock.statistics.ItemStatistic;
import net.swofty.commons.text.Text;
import net.swofty.type.generic.data.HypixelDataHandler;
import net.swofty.type.generic.event.actions.gui.ActionPlayerInventoryClick;
import net.swofty.type.generic.event.custom.NPCInteractEvent;
import net.swofty.type.generic.gui.inventory.HypixelInventoryGUI;
import net.swofty.type.generic.gui.v2.ViewNavigator;
import net.swofty.type.generic.gui.v2.ViewSession;
import net.swofty.type.generic.user.categories.Rank;
import net.swofty.type.hub.npcs.NPCMaxwell;
import net.swofty.type.skyblockgeneric.data.SkyBlockDataHandler;
import net.swofty.type.skyblockgeneric.gui.inventories.sbmenu.GUIPowerSelection;
import net.swofty.type.skyblockgeneric.gui.inventories.sbmenu.GUITuning;
import net.swofty.type.skyblockgeneric.item.ItemConfigParser;
import net.swofty.type.skyblockgeneric.item.SkyBlockItem;
import net.swofty.type.skyblockgeneric.loadout.LoadoutManager;
import net.swofty.type.skyblockgeneric.skill.SkillCategories;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;
import net.swofty.type.skyblockgeneric.user.statistics.AccessoryPower;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class MaxwellPowerSelectionTest {
    private TestPlayer player;

    @BeforeAll
    static void initialize() throws Exception {
        MinecraftServer.init();
        Text.translationKeyLookup(key -> key.endsWith(".1"));
        if (ItemAttribute.getPossibleAttributes().isEmpty()) ItemAttribute.registerItemAttributes();
        var file = Path.of("../configuration/skyblock/items/accessories/speed.yml").toFile();
        if (!file.exists()) file = Path.of("configuration/skyblock/items/accessories/speed.yml").toFile();
        for (var entry : (List<Map<String, Object>>) YamlFileUtils.loadYaml(file).get("items")) {
            ItemConfigParser.parseItem(entry).register();
        }
        file = Path.of("configuration/skyblock/items/miscellaneous/miscellaneous.yml").toFile();
        for (var entry : (List<Map<String, Object>>) YamlFileUtils.loadYaml(file).get("items")) {
            if ("LUXURIOUS_SPOOL".equals(entry.get("id"))) ItemConfigParser.parseItem(entry).register();
        }
    }

    @AfterAll
    static void stop() {
        MinecraftServer.stopCleanly();
    }

    @BeforeEach
    void createPlayer() {
        player = new TestPlayer();
        player.getAccessoryBag().setInSlot(0, new SkyBlockItem(ItemType.SPEED_TALISMAN));
        assertEquals(3, player.getMagicalPower());
    }

    @AfterEach
    void closeMenu() {
        if (player != null) {
            ViewNavigator.remove(player);
            HypixelInventoryGUI.GUI_MAP.remove(player.getUuid());
        }
    }

    @Test
    void powerMenuShowsTheSameMagicalPowerAndStatisticsThatSelectionApplies() throws Exception {
        var session = openFromMaxwell();
        var lore = session.inventory().getItemStack(10 + AccessoryPower.PRETTY.ordinal())
                .get(DataComponents.LORE).stream().map(MaxwellPowerSelectionTest::plain).toList();
        assertTrue(lore.stream().anyMatch(line -> line.contains("3 Magical Power")), lore.toString());
        assertTrue(lore.stream().anyMatch(line -> line.contains("Intelligence") && line.contains("0.7")), lore.toString());
    }

    @Test
    void noPowerChoiceRemovesPowerBonusesAndPersistsOnTheProfile() throws Exception {
        var noPower = Arrays.stream(AccessoryPower.values())
                .filter(power -> power.displayName().equals("No Power")).findFirst().orElse(null);
        assertNotNull(noPower, "Maxwell must offer No Power");
        assertTrue(LoadoutManager.powerStatistics(player).getOverall(ItemStatistic.STRENGTH) > 0);
        var session = openFromMaxwell();
        click(session, 10 + noPower.ordinal());
        assertEquals(noPower, LoadoutManager.accessoryPower(player));
        for (ItemStatistic statistic : ItemStatistic.values()) {
            assertEquals(0D, LoadoutManager.powerStatistics(player).getOverall(statistic));
        }
        player.data = SkyBlockDataHandler.createFromProfileOnly(player.data.toProfileDocument());
        assertEquals(noPower, LoadoutManager.accessoryPower(player));
        assertEquals(3, player.getMagicalPower());
    }

    @Test
    void maxwellOpensTuningForTheCurrentProfile() throws Exception {
        var session = openMenuFromMaxwell(31, GUITuning.class);
        assertTrue(session.inventory().getItemStack(4).get(DataComponents.LORE).stream()
                .map(MaxwellPowerSelectionTest::plain).anyMatch(line -> line.contains("Magical Power") && line.contains("3")));
    }

    @Test
    void tuningBackButtonReopensMaxwell() throws Exception {
        var session = openMenuFromMaxwell(31, GUITuning.class);
        click(session, 36);
        assertNotNull(HypixelInventoryGUI.GUI_MAP.get(player.getUuid()), "Back must reopen Maxwell");
        assertEquals(HypixelInventoryGUI.GUI_MAP.get(player.getUuid()).getInventory(), player.getOpenInventory());
    }

    @Test
    void learningSilkyConsumesNineStonesOnceAndPersistsOnOnlyThatProfile() throws Exception {
        player.getSkills().getSkills().put(SkillCategories.COMBAT, 1_000_000_000D);
        var session = openLearningFromMaxwell();
        for (int slot : learningSlots()) session.inventory().setItemStack(slot, new SkyBlockItem(ItemType.LUXURIOUS_SPOOL).getItemStack().withAmount(2));
        click(session, 23);
        for (int slot : learningSlots()) assertEquals(1, session.inventory().getItemStack(slot).amount());
        var silky = Arrays.stream(AccessoryPower.values()).filter(power -> power.displayName().equals("Silky")).findFirst().orElseThrow();
        assertTrue(LoadoutManager.canUsePower(player, silky));
        assertEquals(AccessoryPower.FORTUITOUS, LoadoutManager.accessoryPower(player));
        click(session, 23);
        for (int slot : learningSlots()) assertEquals(1, session.inventory().getItemStack(slot).amount());
        ViewNavigator.remove(player);
        assertEquals(9, player.getAmountInInventory(ItemType.LUXURIOUS_SPOOL));

        var saved = player.data.toProfileDocument();
        player.data = SkyBlockDataHandler.initUserWithDefaultData(player.getUuid(), UUID.randomUUID());
        player.getSkills().getSkills().put(SkillCategories.COMBAT, 1_000_000_000D);
        assertFalse(LoadoutManager.canUsePower(player, silky));
        player.data = SkyBlockDataHandler.createFromProfileOnly(saved);
        assertTrue(LoadoutManager.canUsePower(player, silky));
        session = player.openView(new GUIPowerSelection(-1));
        assertEquals(silky.material(), session.inventory().getItemStack(10 + silky.ordinal()).material());
        click(session, 10 + silky.ordinal());
        assertEquals(silky, LoadoutManager.accessoryPower(player));
        assertEquals(5D, LoadoutManager.powerStatistics(player).getOverall(ItemStatistic.BONUS_ATTACK_SPEED));
        assertEquals(219.84D, silky.statistics(250).getOverall(ItemStatistic.CRITICAL_DAMAGE), 0.000001D);
        assertEquals(5.79D, silky.statistics(250).getOverall(ItemStatistic.SPEED), 0.000001D);
    }

    @Test
    void learningNeedsCombatFifteenAndNineMatchingStonesAndReturnsUnspentItems() throws Exception {
        var session = openLearningFromMaxwell();
        for (int slot : learningSlots()) session.inventory().setItemStack(slot, new SkyBlockItem(ItemType.LUXURIOUS_SPOOL).getItemStack());
        click(session, 23);
        for (int slot : learningSlots()) assertEquals(1, session.inventory().getItemStack(slot).amount());
        player.getSkills().getSkills().put(SkillCategories.COMBAT, 1_000_000_000D);
        session.inventory().setItemStack(30, ItemStack.AIR);
        click(session, 23);
        assertEquals(8, Arrays.stream(learningSlots()).map(slot -> session.inventory().getItemStack(slot).amount()).sum());
        session.inventory().setItemStack(30, new SkyBlockItem(ItemType.SPEED_TALISMAN).getItemStack());
        click(session, 23);
        assertEquals(1, session.inventory().getItemStack(30).amount());
        ViewNavigator.remove(player);
        assertEquals(8, player.getAmountInInventory(ItemType.LUXURIOUS_SPOOL));
        assertEquals(1, player.getAmountInInventory(ItemType.SPEED_TALISMAN));
    }

    @Test
    void unlearnedSavedPowerCannotGrantCombatStatistics() {
        player.getSkills().getSkills().put(SkillCategories.COMBAT, 1_000_000_000D);
        LoadoutManager.data(player).setAccessoryPower("SILKY");
        assertEquals(0D, LoadoutManager.powerStatistics(player).getOverall(ItemStatistic.BONUS_ATTACK_SPEED));
        assertTrue(LoadoutManager.powerStatistics(player).getOverall(ItemStatistic.STRENGTH) > 0D);
    }

    @Test
    void powerAndLearningBackButtonsReopenMaxwellAndReturnUnspentStones() throws Exception {
        var session = openFromMaxwell();
        click(session, 48);
        assertNotNull(HypixelInventoryGUI.GUI_MAP.get(player.getUuid()), "Back must reopen Maxwell");
        assertEquals(HypixelInventoryGUI.GUI_MAP.get(player.getUuid()).getInventory(), player.getOpenInventory());
        session = openLearningFromMaxwell();
        for (int slot : learningSlots()) session.inventory().setItemStack(slot, new SkyBlockItem(ItemType.LUXURIOUS_SPOOL).getItemStack());
        click(session, 48);
        assertNotNull(HypixelInventoryGUI.GUI_MAP.get(player.getUuid()), "Back must reopen Maxwell");
        assertEquals(HypixelInventoryGUI.GUI_MAP.get(player.getUuid()).getInventory(), player.getOpenInventory());
        assertEquals(9, player.getAmountInInventory(ItemType.LUXURIOUS_SPOOL));
    }

    @Test
    void clickingMaxwellChangesCombatStatisticsAndPersistsOnlyOnTheSelectedProfile() throws Exception {
        var first = player.data;
        var originalInventory = player.getInventory().getItemStacks().clone();
        double before = player.getStatistics().allNonPetStatistics(null, null).getOverall(ItemStatistic.STRENGTH);
        var session = openFromMaxwell();
        click(session, 10 + AccessoryPower.SIMPLE.ordinal());
        double expectedChange = AccessoryPower.SIMPLE.statistics(3).getOverall(ItemStatistic.STRENGTH)
                - AccessoryPower.FORTUITOUS.statistics(3).getOverall(ItemStatistic.STRENGTH);
        assertEquals(before + expectedChange, player.getStatistics().allNonPetStatistics(null, null)
                .getOverall(ItemStatistic.STRENGTH), 0.000001D);
        assertEquals(AccessoryPower.SIMPLE, LoadoutManager.accessoryPower(player));
        assertArrayEquals(originalInventory, player.getInventory().getItemStacks());
        var saved = first.toProfileDocument();

        player.data = SkyBlockDataHandler.initUserWithDefaultData(player.getUuid(), UUID.randomUUID());
        assertEquals(AccessoryPower.FORTUITOUS, LoadoutManager.accessoryPower(player));
        player.data = SkyBlockDataHandler.createFromProfileOnly(saved);
        assertEquals(AccessoryPower.SIMPLE, LoadoutManager.accessoryPower(player));
        assertEquals(3, player.getMagicalPower());

        session = player.openView(new GUIPowerSelection(-1));
        click(session, 10 + AccessoryPower.FORTUITOUS.ordinal());
        assertEquals(before, player.getStatistics().allNonPetStatistics(null, null)
                .getOverall(ItemStatistic.STRENGTH), 0.000001D);
    }

    @Test
    void lockedPowerCannotBeSelectedFromItsMenuAndBecomesAvailableAtCombatFifteen() {
        var session = player.openView(new GUIPowerSelection(-1));
        click(session, 10 + AccessoryPower.COMMANDO.ordinal());
        assertEquals(AccessoryPower.FORTUITOUS, LoadoutManager.accessoryPower(player));
        assertTrue(player.messages.stream().anyMatch(message -> message.contains("Combat Level 15")));

        player.getSkills().getSkills().put(SkillCategories.COMBAT, 1_000_000_000D);
        session = player.openView(new GUIPowerSelection(-1));
        click(session, 10 + AccessoryPower.COMMANDO.ordinal());
        assertEquals(AccessoryPower.COMMANDO, LoadoutManager.accessoryPower(player));
    }

    @Test
    void accessoryBagChangesScaleTheSelectedPowerWithoutReselectingIt() {
        var session = player.openView(new GUIPowerSelection(-1));
        click(session, 10 + AccessoryPower.SIMPLE.ordinal());
        double atThree = LoadoutManager.powerStatistics(player).getOverall(ItemStatistic.STRENGTH);
        player.getAccessoryBag().setInSlot(0, new SkyBlockItem(ItemType.SPEED_RING));
        assertEquals(5, player.getMagicalPower());
        double atFive = LoadoutManager.powerStatistics(player).getOverall(ItemStatistic.STRENGTH);
        assertTrue(atFive > atThree);
        player.getAccessoryBag().removeFromSlot(0);
        assertEquals(0D, LoadoutManager.powerStatistics(player).getOverall(ItemStatistic.STRENGTH));
    }

    private ViewSession<?> openFromMaxwell() throws Exception {
        return openMenuFromMaxwell(13, GUIPowerSelection.class);
    }

    private ViewSession<?> openLearningFromMaxwell() throws Exception {
        var session = openMenuFromMaxwell(30, Object.class);
        assertEquals("GUIPowerStoneLearning", session.view().getClass().getSimpleName());
        return session;
    }

    private int[] learningSlots() {
        return new int[]{10, 11, 12, 19, 20, 21, 28, 29, 30};
    }

    private ViewSession<?> openMenuFromMaxwell(int slot, Class<?> expectedView) throws Exception {
        new NPCMaxwell().onClick(new NPCInteractEvent(player, PlayerHand.MAIN, new NPCMaxwell()));
        var menu = HypixelInventoryGUI.GUI_MAP.get(player.getUuid());
        assertInstanceOf(GUIMaxwell.class, menu);
        long deadline = System.nanoTime() + 5_000_000_000L;
        while (!menu.isHasFinishedLoading() && System.nanoTime() < deadline) Thread.sleep(5);
        assertTrue(menu.isHasFinishedLoading(), "Maxwell menu did not finish loading");
        var event = new InventoryPreClickEvent(menu.getInventory(), player, new Click.Left(slot));
        new ActionPlayerInventoryClick().handle(event, player);
        assertTrue(event.isCancelled());
        var session = ViewNavigator.get(player).getCurrentSession();
        assertNotNull(session);
        assertInstanceOf(expectedView, session.view());
        return session;
    }

    private void click(ViewSession<?> session, int slot) {
        var event = new InventoryPreClickEvent(session.inventory(), player, new Click.Left(slot));
        session.onPreClickEvent(event);
        assertTrue(event.isCancelled());
    }

    private static String plain(Component component) {
        return PlainTextComponentSerializer.plainText().serialize(component);
    }

    private static final class TestPlayer extends SkyBlockPlayer {
        private SkyBlockDataHandler data;
        private final HypixelDataHandler account;
        private final List<String> messages = new ArrayList<>();

        private TestPlayer() {
            super(new GameProfile(UUID.randomUUID(), "MaxwellPower"), new PlayerConnection() {
                @Override public void sendPacket(SendablePacket packet) {}
                @Override public SocketAddress getRemoteAddress() { return new InetSocketAddress("localhost", 25565); }
            });
            data = SkyBlockDataHandler.initUserWithDefaultData(getUuid(), UUID.randomUUID());
            account = HypixelDataHandler.initUserWithDefaultData(getUuid());
        }

        @Override public SkyBlockDataHandler getSkyblockDataHandler() { return data; }
        @Override public HypixelDataHandler getDataHandler() { return account; }
        @Override public Optional<HypixelDataHandler> getOptionalDataHandler() { return Optional.of(account); }
        @Override public Rank getRank() { return Rank.DEFAULT; }
        @Override public void sendMessage(Component message) { messages.add(plain(message)); }
    }
}
