package net.swofty.type.skyblockgeneric.item;

import net.minestom.server.MinecraftServer;
import net.minestom.server.event.inventory.InventoryCloseEvent;
import net.minestom.server.event.inventory.InventoryPreClickEvent;
import net.minestom.server.inventory.click.Click;
import net.minestom.server.item.Material;
import net.minestom.server.network.packet.server.SendablePacket;
import net.minestom.server.network.player.GameProfile;
import net.minestom.server.network.player.PlayerConnection;
import net.swofty.commons.skyblock.item.ItemType;
import net.swofty.commons.skyblock.item.attribute.ItemAttribute;
import net.swofty.commons.skyblock.item.reforge.ReforgeLoader;
import net.swofty.commons.skyblock.item.reforge.ReforgeType;
import net.swofty.commons.text.Text;
import net.swofty.type.generic.gui.inventory.HypixelInventoryGUI;
import net.swofty.type.generic.gui.inventory.item.GUIClickableItem;
import net.swofty.type.skyblockgeneric.data.SkyBlockDataHandler;
import net.swofty.type.skyblockgeneric.gui.inventories.GUIReforge;
import net.swofty.type.skyblockgeneric.item.components.ReforgableComponent;
import net.swofty.type.skyblockgeneric.mission.MissionData;
import net.swofty.type.skyblockgeneric.mission.missions.blacksmith.MissionTalkToBlacksmithAgain;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;
import org.junit.jupiter.api.*;

import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class ReforgeTest {
    @BeforeAll static void initialize() {
        MinecraftServer.init();
        Text.translationKeyLookup(key -> key.endsWith(".1"));
        if (ItemAttribute.getPossibleAttributes().isEmpty()) ItemAttribute.registerItemAttributes();
        ReforgeLoader.loadAllReforges();
        var sword = new ConfigurableSkyBlockItem("WOODEN_SWORD", Material.WOODEN_SWORD, List.of(), Map.of());
        sword.addComponent(new ReforgableComponent(ReforgeType.SWORDS), true);
        sword.register();
        MissionData.registerMission(MissionTalkToBlacksmithAgain.class);
    }
    @AfterAll static void stop() { MinecraftServer.stopCleanly(); }

    @Test void firstReforgeUsesTenCoalThenChargesCoinsAndPersistsTheDiscount() throws Exception {
        var player = new TestPlayer();
        var mission = new MissionData.ActiveMission("talk_to_blacksmith_again", 0, false);
        player.getMissionData().getCompletedMissions().add(mission);
        player.getInventory().setItemStack(0, new SkyBlockItem(ItemType.COAL).getItemStack().withAmount(14));
        var gui = open(player);
        var sword = new SkyBlockItem(ItemType.WOODEN_SWORD);
        gui.updateFromItem(sword);
        click(gui, player);
        assertEquals(4, player.getAmountInInventory(ItemType.COAL));
        assertEquals(1000, player.getCoins());
        assertNotNull(sword.getAttributeHandler().getReforge());
        assertEquals(true, mission.getCustomData().get("firstReforge"));

        click(gui, player);
        assertEquals(4, player.getAmountInInventory(ItemType.COAL));
        assertEquals(750, player.getCoins());
        var restored = new net.swofty.type.skyblockgeneric.data.datapoints.DatapointMissionData("missions");
        restored.deserializeValue(player.data.get(SkyBlockDataHandler.Data.MISSION_DATA).getSerializedValue());
        assertEquals(true, restored.getValue().getMission(MissionTalkToBlacksmithAgain.class)
                .getKey().getCustomData().get("firstReforge"));
    }

    @Test void insufficientCoalDoesNotReforgeOrChargeThePlayer() throws Exception {
        var player = new TestPlayer();
        player.getMissionData().getCompletedMissions().add(
                new MissionData.ActiveMission("talk_to_blacksmith_again", 0, false));
        player.getInventory().setItemStack(0, new SkyBlockItem(ItemType.COAL).getItemStack().withAmount(9));
        var gui = open(player);
        var sword = new SkyBlockItem(ItemType.WOODEN_SWORD);
        gui.updateFromItem(sword);
        click(gui, player);
        assertEquals(9, player.getAmountInInventory(ItemType.COAL));
        assertEquals(1000, player.getCoins());
        assertNull(sword.getAttributeHandler().getReforge());
    }

    @Test void duplicateCloseReturnsTheInsertedItemOnlyOnce() throws Exception {
        var player = new TestPlayer();
        var gui = open(player);
        gui.getInventory().setItemStack(13, new SkyBlockItem(ItemType.WOODEN_SWORD).getItemStack());
        gui.onClose(new InventoryCloseEvent(gui.getInventory(), player, false), HypixelInventoryGUI.CloseReason.PLAYER_EXITED);
        gui.suddenlyQuit(gui.getInventory(), player);
        assertEquals(1, player.returned);
        assertTrue(gui.getInventory().getItemStack(13).isAir());
    }

    private static GUIReforge open(TestPlayer player) throws Exception {
        var ready = new java.util.concurrent.CountDownLatch(1);
        var gui = new GUIReforge() {
            @Override public void onOpen(InventoryGUIOpenEvent event) {
                super.onOpen(event);
                ready.countDown();
            }
        };
        gui.open(player);
        assertTrue(ready.await(10, TimeUnit.SECONDS), "Reforge menu failed to open");
        return gui;
    }

    private static void click(GUIReforge gui, TestPlayer player) {
        ((GUIClickableItem) gui.get(22)).run(new InventoryPreClickEvent(gui.getInventory(), player, new Click.Left(22)), player);
    }

    private static final class TestPlayer extends SkyBlockPlayer {
        private final SkyBlockDataHandler data;
        private int returned;
        private TestPlayer() {
            super(new GameProfile(UUID.randomUUID(), "ReforgeTest"), new PlayerConnection() {
                @Override public void sendPacket(SendablePacket packet) {}
                @Override public SocketAddress getRemoteAddress() { return new InetSocketAddress("localhost", 25565); }
            });
            data = SkyBlockDataHandler.initUserWithDefaultData(getUuid(), UUID.randomUUID());
            data.get(SkyBlockDataHandler.Data.COINS).setUser(null);
            addCoins(1000);
        }
        @Override public SkyBlockDataHandler getSkyblockDataHandler() { return data; }
        @Override public void addAndUpdateItem(SkyBlockItem item) { returned++; }
    }
}
