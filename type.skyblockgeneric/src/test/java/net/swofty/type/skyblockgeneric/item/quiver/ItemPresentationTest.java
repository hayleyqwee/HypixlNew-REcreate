package net.swofty.type.skyblockgeneric.item.quiver;

import net.minestom.server.MinecraftServer;
import net.minestom.server.event.inventory.InventoryPreClickEvent;
import net.minestom.server.event.player.PlayerChangeHeldSlotEvent;
import net.minestom.server.event.player.PlayerPacketOutEvent;
import net.minestom.server.inventory.click.Click;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.network.packet.server.SendablePacket;
import net.minestom.server.network.packet.server.play.SetPlayerInventorySlotPacket;
import net.minestom.server.network.player.GameProfile;
import net.minestom.server.network.player.PlayerConnection;
import net.minestom.server.tag.Tag;
import net.minestom.server.utils.inventory.PlayerInventoryUtils;
import net.swofty.commons.ServerType;
import net.swofty.commons.YamlFileUtils;
import net.swofty.commons.skyblock.item.ItemType;
import net.swofty.commons.skyblock.item.attribute.ItemAttribute;
import net.swofty.commons.skyblock.item.attribute.attributes.ItemAttributeStatistics;
import net.swofty.commons.skyblock.statistics.ItemStatistic;
import net.swofty.commons.skyblock.statistics.ItemStatistics;
import net.swofty.commons.text.Text;
import net.swofty.type.generic.HypixelConst;
import net.swofty.type.generic.HypixelTypeLoader;
import net.swofty.type.generic.gui.v2.ViewNavigator;
import net.swofty.type.generic.gui.v2.ViewSession;
import net.swofty.type.skyblockgeneric.collection.CustomCollectionAward;
import net.swofty.type.skyblockgeneric.data.SkyBlockDataHandler;
import net.swofty.type.skyblockgeneric.data.datapoints.DatapointQuiver;
import net.swofty.type.skyblockgeneric.event.actions.player.ActionPlayerChangeHypixelMenuDisplay;
import net.swofty.type.skyblockgeneric.event.actions.player.gui.ActionPlayerClickItem;
import net.swofty.type.skyblockgeneric.gui.inventories.sbmenu.bags.GUIQuiver;
import net.swofty.type.skyblockgeneric.item.ItemConfigParser;
import net.swofty.type.skyblockgeneric.item.SkyBlockItem;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.lang.reflect.Proxy;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ItemPresentationTest {
    private static HypixelTypeLoader previousLoader;

    @BeforeAll
    @SuppressWarnings("unchecked")
    static void initialize() throws Exception {
        MinecraftServer.init();
        previousLoader = HypixelConst.getTypeLoader();
        HypixelConst.setTypeLoader((HypixelTypeLoader) Proxy.newProxyInstance(
                HypixelTypeLoader.class.getClassLoader(), new Class<?>[]{HypixelTypeLoader.class},
                (_, method, _) -> method.getName().equals("getType") ? ServerType.SKYBLOCK_HUB : null));
        Text.translationKeyLookup("gui_sbmenu.bags.quiver.locked_slot.lore.1"::equals);
        if (ItemAttribute.getPossibleAttributes().isEmpty()) ItemAttribute.registerItemAttributes();
        for (String file : List.of("arrows", "weapons")) {
            var config = YamlFileUtils.loadYaml(new File("configuration/skyblock/items/" + file + ".yml"));
            ((List<Map<String, Object>>) config.get("items")).stream()
                    .filter(item -> List.of("FLINT_ARROW", "HURRICANE_BOW").contains(item.get("id")))
                    .map(ItemConfigParser::parseItem).forEach(item -> item.register());
        }
    }

    @AfterAll
    static void stop() {
        HypixelConst.setTypeLoader(previousLoader);
        Text.translationKeyLookup(_ -> false);
        MinecraftServer.stopCleanly();
    }

    @Test
    void consumesExactlyOneArrowFromTheChosenLateSlot() {
        var player = new TestPlayer();
        var arrows = new SkyBlockItem(Material.ARROW);
        arrows.setAmount(3);
        player.getQuiver().getQuiverMap().put(40, arrows);

        assertEquals(1, player.getAndConsumeArrow().getAmount());
        assertEquals(2, player.getQuiver().getInSlot(40).getAmount());
        assertNull(player.getQuiver().getInSlot(0));
        assertEquals(1, player.getAndConsumeArrow().getAmount());
        assertEquals(1, player.getAndConsumeArrow().getAmount());
        assertFalse(player.getQuiver().getQuiverMap().containsKey(40));
        assertNull(player.getAndConsumeArrow());
        assertTrue(DatapointQuiver.serializer.clone(player.getQuiver()).isEmpty());
    }

    @Test
    void preservesInventoryPriorityThenSelectsTheStrongestQuiverArrow() {
        var player = new TestPlayer();
        player.getInventory().setItemStack(1, ItemStack.of(Material.ARROW, 2));
        var feathers = new SkyBlockItem(Material.FEATHER);
        feathers.setAmount(2);
        player.getQuiver().getQuiverMap().put(0, feathers);
        player.getQuiver().getQuiverMap().put(1, new SkyBlockItem(Material.ARROW));
        var stronger = new SkyBlockItem(Material.SPECTRAL_ARROW);
        ((ItemAttributeStatistics) stronger.getAttribute("statistics")).setValue(
                ItemStatistics.builder().withBase(ItemStatistic.DAMAGE, 20D).build());
        player.getQuiver().getQuiverMap().put(35, stronger);

        assertEquals(Material.ARROW, player.getArrow().getMaterial());
        assertEquals(Material.ARROW, player.getAndConsumeArrow().getMaterial());
        assertEquals(1, player.getInventory().getItemStack(1).amount());
        assertNotNull(player.getAndConsumeArrow());
        assertTrue(player.getInventory().getItemStack(1).isAir());
        assertEquals(Material.SPECTRAL_ARROW, player.getArrow().getMaterial());
        assertEquals(Material.SPECTRAL_ARROW, player.getAndConsumeArrow().getMaterial());
        assertEquals(Material.ARROW, player.getAndConsumeArrow().getMaterial());
        assertEquals(2, player.getQuiver().getInSlot(0).getAmount());
        assertNull(player.getArrow());
    }

    @Test
    void displaysQuiverClientSideWithoutReplacingOrOpeningTheMenu() {
        List<SendablePacket> packets = new ArrayList<>();
        var player = new TestPlayer(packets);
        var menu = ItemStack.of(Material.NETHER_STAR).withTag(Tag.String("item_type"), "SKYBLOCK_MENU");
        player.getInventory().setItemStack(8, menu);
        player.getInventory().setItemStack(1, new SkyBlockItem(ItemType.HURRICANE_BOW).getItemStack());
        player.getQuiver().getQuiverMap().put(0, new SkyBlockItem(ItemType.FLINT_ARROW));
        var action = new ActionPlayerChangeHypixelMenuDisplay();
        packets.clear();

        action.run(new PlayerChangeHeldSlotEvent(player, (byte) 0, (byte) 1));
        var display = assertInstanceOf(SetPlayerInventorySlotPacket.class, packets.getLast());
        assertEquals(Material.ARROW, display.itemStack().material());
        assertEquals(menu, player.getInventory().getItemStack(8));

        var refresh = new PlayerPacketOutEvent(player, new SetPlayerInventorySlotPacket(display.slot(), menu));
        action.onInventoryPacket(refresh);
        assertTrue(refresh.isCancelled());
        assertEquals(display, packets.getLast());

        var click = new InventoryPreClickEvent(player.getInventory(), player, new Click.Left(8));
        new ActionPlayerClickItem().run(click);
        assertTrue(click.isCancelled());
        assertNull(player.getOpenInventory());

        action.run(new PlayerChangeHeldSlotEvent(player, (byte) 1, (byte) 0));
        var restored = assertInstanceOf(SetPlayerInventorySlotPacket.class, packets.getLast());
        assertEquals(menu, restored.itemStack());
    }

    @Test
    void rejectsNonArrowInsertionsBeforeClickAndLeavesPlayerInventoryUsable() {
        var player = new TestPlayer();
        var session = player.openView(new GUIQuiver());
        var inventory = player.getInventory();
        var quiver = session.inventory();
        var dirt = ItemStack.of(Material.DIRT);
        try {
            inventory.setCursorItem(dirt);
            inventory.setItemStack(1, dirt);
            inventory.setItemStack(PlayerInventoryUtils.OFFHAND_SLOT, dirt);
            for (Click attempt : List.of(new Click.Left(0), new Click.Right(1),
                    new Click.LeftDrag(List.of(0, 1)), new Click.HotbarSwap(1, 0), new Click.OffhandSwap(0))) {
                var event = new InventoryPreClickEvent(quiver, player, attempt);
                session.onPreClickEvent(event);
                assertTrue(event.isCancelled(), attempt.toString());
            }
            inventory.setCursorItem(ItemStack.AIR);
            var shift = new InventoryPreClickEvent(inventory, player, new Click.LeftShift(1));
            session.onPreClickEvent(shift);
            assertTrue(shift.isCancelled());
            var rearrange = new InventoryPreClickEvent(inventory, player, new Click.Left(1));
            session.onPreClickEvent(rearrange);
            assertFalse(rearrange.isCancelled());

            inventory.setCursorItem(ItemStack.of(Material.ARROW, 2));
            var allowed = new InventoryPreClickEvent(quiver, player, new Click.Left(0));
            session.onPreClickEvent(allowed);
            assertFalse(allowed.isCancelled());

            inventory.setItemStack(1, ItemStack.of(Material.ARROW, 2));
            var arrowShift = new InventoryPreClickEvent(inventory, player, new Click.LeftShift(1));
            session.onPreClickEvent(arrowShift);
            assertFalse(arrowShift.isCancelled());

            quiver.setItemStack(0, ItemStack.of(Material.ARROW, 2));
            session.close(ViewSession.CloseReason.PLAYER_EXITED);
            assertEquals(ItemType.FLINT_ARROW, player.getQuiver().getInSlot(0).getItemType());
            assertEquals(2, player.getQuiver().getInSlot(0).getAmount());
            assertNull(player.getQuiver().getInSlot(1));
        } finally {
            ViewNavigator.remove(player);
        }
    }

    private static final class TestPlayer extends SkyBlockPlayer {
        private final SkyBlockDataHandler profile = SkyBlockDataHandler.initUserWithDefaultData(getUuid(), UUID.randomUUID());

        private TestPlayer() {
            this(new ArrayList<>());
        }

        private TestPlayer(List<SendablePacket> packets) {
            super(new GameProfile(UUID.randomUUID(), "QuiverTest"), new PlayerConnection() {
                @Override public void sendPacket(SendablePacket packet) { packets.add(packet); }
                @Override public SocketAddress getRemoteAddress() { return new InetSocketAddress("localhost", 25565); }
            });
        }

        @Override public SkyBlockDataHandler getSkyblockDataHandler() { return profile; }
        @Override public boolean hasCustomCollectionAward(CustomCollectionAward award) { return award == CustomCollectionAward.QUIVER; }
    }
}
