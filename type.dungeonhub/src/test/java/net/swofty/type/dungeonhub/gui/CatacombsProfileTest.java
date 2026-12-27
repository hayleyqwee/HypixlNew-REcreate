package net.swofty.type.dungeonhub.gui;

import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.swofty.dungeons.catacombs.CatacombsAPI;
import net.swofty.dungeons.catacombs.CatacombsFloor;
import net.swofty.dungeons.catacombs.CatacombsMode;
import net.swofty.dungeons.catacombs.classes.DungeonClassType;
import net.swofty.dungeons.catacombs.run.CatacombsRunConfig;
import net.swofty.type.dungeonhub.progression.CatacombsProgressionService;
import net.minestom.server.MinecraftServer;
import net.minestom.server.component.DataComponents;
import net.minestom.server.entity.PlayerHand;
import net.minestom.server.event.inventory.InventoryPreClickEvent;
import net.minestom.server.inventory.click.Click;
import net.minestom.server.item.Material;
import net.minestom.server.network.packet.server.SendablePacket;
import net.minestom.server.network.player.GameProfile;
import net.minestom.server.network.player.PlayerConnection;
import net.swofty.commons.skyblock.item.attribute.ItemAttribute;
import net.swofty.commons.text.Text;
import net.swofty.type.dungeonhub.npcs.NPCMort;
import net.swofty.type.generic.data.HypixelDataHandler;
import net.swofty.type.generic.event.custom.NPCInteractEvent;
import net.swofty.type.generic.gui.v2.ViewNavigator;
import net.swofty.type.generic.gui.v2.ViewSession;
import net.swofty.type.generic.user.categories.Rank;
import net.swofty.type.skyblockgeneric.data.SkyBlockDataHandler;
import net.swofty.type.skyblockgeneric.data.datapoints.DatapointCatacombs;
import net.swofty.type.skyblockgeneric.skill.SkillCategories;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.util.Optional;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CatacombsProfileTest {
    private TestPlayer player;

    @BeforeAll static void start() {
        MinecraftServer.init();
        Text.translationKeyLookup(key -> key.endsWith(".1"));
        if (ItemAttribute.getPossibleAttributes().isEmpty()) ItemAttribute.registerItemAttributes();
    }
    @AfterAll static void stop() { MinecraftServer.stopCleanly(); }
    @BeforeEach void createPlayer() { player = new TestPlayer(); }
    @AfterEach void closeView() {
        if (player != null) ViewNavigator.remove(player);
    }

    @Test
    void changingClassPreservesLegacyProgressAndOnlyChangesTheCurrentProfile() {
        var current = new DatapointCatacombs("catacombs");
        current.deserializeValue("{\"level\":24,\"completedFloors\":[1,7]}");
        var other = new DatapointCatacombs("catacombs");

        assertNull(current.getValue().selectedClass());
        current.setValue(current.getValue().withSelectedClass("ARCHER"));

        var reloaded = new DatapointCatacombs("catacombs");
        reloaded.deserializeValue(current.getSerializedValue());
        assertEquals("ARCHER", reloaded.getValue().selectedClass());
        assertEquals(24, reloaded.getValue().level());
        assertEquals(Set.of(1, 7), reloaded.getValue().completedFloors());
        assertNull(other.getValue().selectedClass());
    }

    @Test
    void completedRunRecordsFloorAndLevelForItsPartyMember() {
        var run = CatacombsAPI.startRun(new CatacombsRunConfig(
                CatacombsAPI.floor(CatacombsFloor.FLOOR_ONE, CatacombsMode.NORMAL),
                Map.of(player.getUuid(), DungeonClassType.MAGE,
                        UUID.randomUUID(), DungeonClassType.TANK), 1, 0)).complete();

        assertTrue(CatacombsProgressionService.recordCompletedRun(player, run, 4));
        assertEquals(4, profile().getValue().level());
        assertEquals(Set.of(1), profile().getValue().completedFloors());

        var saved = player.data.toProfileDocument();
        player.data = SkyBlockDataHandler.initUserWithDefaultData(player.getUuid(), UUID.randomUUID());
        player.data = SkyBlockDataHandler.createFromProfileOnly(saved);
        assertEquals(4, profile().getValue().level());
        assertEquals(Set.of(1), profile().getValue().completedFloors());
    }

    @Test
    void failedRunOrNonPartyPlayerCannotGainCatacombsProgress() {
        var run = CatacombsAPI.startRun(new CatacombsRunConfig(
                CatacombsAPI.floor(CatacombsFloor.FLOOR_ONE, CatacombsMode.NORMAL),
                Map.of(UUID.randomUUID(), DungeonClassType.MAGE,
                        UUID.randomUUID(), DungeonClassType.TANK), 1, 0));

        assertTrue(!CatacombsProgressionService.recordCompletedRun(player, run, 4));
        assertEquals(0, profile().getValue().level());
        assertTrue(profile().getValue().completedFloors().isEmpty());
    }

    @Test
    void mortMenuRendersTheNormalAndMasterFloorRequirements() {
        openMort();
        assertEquals(Material.RED_STAINED_GLASS_PANE, currentView().inventory().getItemStack(11).material());

        player.getSkills().getSkills().put(SkillCategories.COMBAT, 1_000_000_000D);
        profile().setValue(new DatapointCatacombs.Progress(24, Set.of()));
        openMort();
        assertEquals(Material.WITHER_SKELETON_SKULL, currentView().inventory().getItemStack(11).material());
        assertEquals(Material.WITHER_SKELETON_SKULL, currentView().inventory().getItemStack(23).material());
        click(40);
        assertEquals(Material.BLACK_STAINED_GLASS_PANE, currentView().inventory().getItemStack(11).material());
        assertEquals(Material.RED_STAINED_GLASS_PANE, currentView().inventory().getItemStack(12).material());

        profile().setValue(new DatapointCatacombs.Progress(24, Set.of(7)));
        click(40);
        click(40);
        assertEquals(Material.WITHER_SKELETON_SKULL, currentView().inventory().getItemStack(12).material());
        assertEquals(Material.RED_STAINED_GLASS_PANE, currentView().inventory().getItemStack(13).material());
    }

    @Test
    void selectingAClassThroughMortWritesToTheCurrentProfileAndReturnsToTheGate() {
        openMort();
        click(45);
        assertEquals(Material.BOW, currentView().inventory().getItemStack(14).material());
        click(14);

        assertEquals("ARCHER", profile().getValue().selectedClass());
        var lore = currentView().inventory().getItemStack(45).get(DataComponents.LORE);
        assertTrue(lore.stream().anyMatch(line -> PlainTextComponentSerializer.plainText().serialize(line).contains("Archer")));
        var saved = player.data.toProfileDocument();
        player.data = SkyBlockDataHandler.initUserWithDefaultData(player.getUuid(), UUID.randomUUID());
        assertNull(profile().getValue().selectedClass());
        player.data = SkyBlockDataHandler.createFromProfileOnly(saved);
        assertEquals("ARCHER", profile().getValue().selectedClass());
    }

    private DatapointCatacombs profile() {
        return player.data.get(SkyBlockDataHandler.Data.CATACOMBS, DatapointCatacombs.class);
    }

    private void openMort() {
        var mort = new NPCMort();
        mort.onClick(new NPCInteractEvent(player, PlayerHand.MAIN, mort));
    }

    private ViewSession<?> currentView() {
        return ViewNavigator.get(player).getCurrentSession();
    }

    private void click(int slot) {
        var session = currentView();
        var event = new InventoryPreClickEvent(session.inventory(), player, new Click.Left(slot));
        session.onPreClickEvent(event);
        assertTrue(event.isCancelled());
    }

    private static final class TestPlayer extends SkyBlockPlayer {
        private SkyBlockDataHandler data;
        private final HypixelDataHandler account;

        private TestPlayer() {
            super(new GameProfile(UUID.randomUUID(), "CatacombsTest"), new PlayerConnection() {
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
    }
}
