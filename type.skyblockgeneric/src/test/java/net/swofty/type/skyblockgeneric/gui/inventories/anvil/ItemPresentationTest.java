package net.swofty.type.skyblockgeneric.gui.inventories.anvil;

import net.minestom.server.MinecraftServer;
import net.minestom.server.event.inventory.InventoryClickEvent;
import net.minestom.server.event.inventory.InventoryCloseEvent;
import net.minestom.server.event.inventory.InventoryPreClickEvent;
import net.minestom.server.inventory.Inventory;
import net.minestom.server.inventory.click.Click;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.network.packet.server.SendablePacket;
import net.minestom.server.network.player.GameProfile;
import net.minestom.server.network.player.PlayerConnection;
import net.swofty.commons.YamlFileUtils;
import net.swofty.commons.skyblock.item.ItemType;
import net.swofty.commons.skyblock.item.attribute.ItemAttribute;
import net.swofty.commons.text.Text;
import net.swofty.type.generic.event.actions.gui.ActionPlayerInventoryClick;
import net.swofty.type.generic.event.actions.gui.ActionPlayerInventoryClose;
import net.swofty.type.generic.event.actions.gui.ActionPlayerInventoryPostClick;
import net.swofty.type.generic.gui.inventory.HypixelInventoryGUI;
import net.swofty.type.generic.user.categories.Rank;
import net.swofty.type.skyblockgeneric.data.SkyBlockDataHandler;
import net.swofty.type.skyblockgeneric.data.datapoints.DatapointInventory;
import net.swofty.type.skyblockgeneric.gui.inventories.GUIAnvil;
import net.swofty.type.skyblockgeneric.item.ConfigurableSkyBlockItem;
import net.swofty.type.skyblockgeneric.item.ItemConfigParser;
import net.swofty.type.skyblockgeneric.item.SkyBlockItem;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.nio.file.Path;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static net.swofty.commons.skyblock.item.ItemType.IMPLOSION_SCROLL;
import static net.swofty.commons.skyblock.item.ItemType.NECRON_BLADE;
import static org.junit.jupiter.api.Assertions.*;

class ItemPresentationTest {
    private static final int RESULT = 13;
    private static final int COMBINE = 22;
    private static final int BLADE = 29;
    private static final int SACRIFICE = 33;
    private static final Map<String, ConfigurableSkyBlockItem> previousItems = new HashMap<>();

    @BeforeAll static void initialize() throws IOException {
        MinecraftServer.init();
        Text.translationKeyLookup(key -> key.endsWith(".1"));
        var events = MinecraftServer.getGlobalEventHandler();
        events.addListener(InventoryClickEvent.class, new ActionPlayerInventoryPostClick()::run);
        events.addListener(InventoryCloseEvent.class, new ActionPlayerInventoryClose()::run);
        if (ItemAttribute.getPossibleAttributes().isEmpty()) ItemAttribute.registerItemAttributes();
        loadItem(NECRON_BLADE, "weapons.yml");
        loadItem(IMPLOSION_SCROLL, "miscellaneous/dungeon.yml");
    }

    @AfterAll static void stop() {
        Text.translationKeyLookup(_ -> false);
        previousItems.forEach((id, item) -> {
            if (item == null) ConfigurableSkyBlockItem.getIDs().remove(id);
            else item.register();
        });
        MinecraftServer.stopCleanly();
    }

    @SuppressWarnings("unchecked")
    private static void loadItem(ItemType type, String file) throws IOException {
        var path = Path.of("configuration/skyblock/items").resolve(file);
        var entries = (List<Map<String, Object>>) YamlFileUtils.loadYaml(path.toFile()).get("items");
        var entry = entries.stream().filter(item -> type.name().equals(item.get("id"))).findFirst().orElseThrow();
        previousItems.put(type.name(), ConfigurableSkyBlockItem.getFromID(type.name()));
        assertNotNull(ItemConfigParser.parseItem(entry), type.name());
    }

    @Test void previewDoesNotConsumeAndClaimPersistsExactlyOneAppliedScroll() {
        UUID playerId = UUID.randomUUID();
        var profile = SkyBlockDataHandler.initUserWithDefaultData(playerId, UUID.randomUUID());
        var player = new SkyBlockPlayer(new GameProfile(playerId, "AnvilScroll"), new PlayerConnection() {
            @Override public void sendPacket(SendablePacket packet) {}
            @Override public SocketAddress getRemoteAddress() { return new InetSocketAddress("localhost", 25565); }
        }) {
            @Override public Rank getRank() { return Rank.DEFAULT; }
            @Override public SkyBlockDataHandler getSkyblockDataHandler() { return profile; }
        };

        try {
            new GUIAnvil().open(player);
            var anvil = readyAnvil(player);
            var inventory = anvil.getInventory();
            var scroll = new SkyBlockItem(IMPLOSION_SCROLL).getItemStack();
            player.getInventory().setItemStack(0, scroll);
            insert(player, inventory, BLADE, new SkyBlockItem(NECRON_BLADE).getItemStack());
            insert(player, inventory, SACRIFICE, scroll);

            assertAppliedBlade(new SkyBlockItem(inventory.getItemStack(RESULT)));
            assertFalse(click(player, inventory, RESULT), "The preview cannot be claimed");
            assertTrue(new SkyBlockItem(inventory.getItemStack(BLADE)).getAttributeHandler().getWitherScrolls().isEmpty());
            assertEquals(IMPLOSION_SCROLL, new SkyBlockItem(inventory.getItemStack(SACRIFICE)).getItemType());
            assertEquals(1, inventory.getItemStack(SACRIFICE).amount());
            assertEquals(0, player.getAmountInInventory(NECRON_BLADE));
            assertTrue(player.getInventory().getCursorItem().isAir());

            assertFalse(click(player, inventory, COMBINE));
            assertTrue(inventory.getItemStack(BLADE).isAir());
            assertTrue(inventory.getItemStack(SACRIFICE).isAir());
            assertAppliedBlade(new SkyBlockItem(inventory.getItemStack(RESULT)));
            assertFalse(click(player, inventory, RESULT));

            var reopened = readyAnvil(player);
            assertNotSame(anvil, reopened);
            assertEquals(1, player.getAmountInInventory(NECRON_BLADE));
            assertEquals(1, player.getAmountInInventory(IMPLOSION_SCROLL), "Only the inserted scroll is consumed");

            profile.runOnSave(player);
            var restored = SkyBlockDataHandler.createFromProfileOnly(profile.toProfileDocument());
            var savedItems = restored.get(SkyBlockDataHandler.Data.INVENTORY, DatapointInventory.class)
                    .getValue().getItems();
            var savedBlade = savedItems.entrySet().stream()
                    .filter(entry -> new SkyBlockItem(entry.getValue()).getItemType() == NECRON_BLADE)
                    .findFirst().orElseThrow();
            assertAppliedBlade(new SkyBlockItem(savedBlade.getValue()));

            inventory = reopened.getInventory();
            insert(player, inventory, BLADE, take(player, savedBlade.getKey()));
            insert(player, inventory, SACRIFICE, take(player, 0));
            assertEquals(Material.BARRIER, inventory.getItemStack(RESULT).material(), "Duplicate scroll has no preview");
            assertFalse(click(player, inventory, COMBINE));
            assertEquals(Material.BARRIER, inventory.getItemStack(RESULT).material());
            player.closeInventory();
            assertEquals(1, player.getAmountInInventory(NECRON_BLADE));
            assertEquals(1, player.getAmountInInventory(IMPLOSION_SCROLL), "Rejected scroll is returned");
        } finally {
            HypixelInventoryGUI.GUI_MAP.remove(playerId);
        }
    }

    private static GUIAnvil readyAnvil(SkyBlockPlayer player) {
        return assertTimeoutPreemptively(Duration.ofSeconds(5), () -> {
            while (true) {
                if (HypixelInventoryGUI.GUI_MAP.get(player.getUuid()) instanceof GUIAnvil anvil
                        && anvil.isHasFinishedLoading()) return anvil;
                Thread.sleep(1);
            }
        }, "Anvil did not finish opening");
    }

    private static ItemStack take(SkyBlockPlayer player, int slot) {
        var item = player.getInventory().getItemStack(slot);
        player.getInventory().setItemStack(slot, ItemStack.AIR);
        return item;
    }

    private static void insert(SkyBlockPlayer player, Inventory inventory, int slot, ItemStack item) {
        player.getInventory().setCursorItem(item);
        assertTrue(click(player, inventory, slot));
        assertTrue(player.getInventory().getCursorItem().isAir());
    }

    private static boolean click(SkyBlockPlayer player, Inventory inventory, int slot) {
        var event = new InventoryPreClickEvent(inventory, player, new Click.Left(slot));
        new ActionPlayerInventoryClick().handle(event, player);
        return !event.isCancelled() && inventory.leftClick(player, slot);
    }

    private static void assertAppliedBlade(SkyBlockItem blade) {
        assertEquals(NECRON_BLADE, blade.getItemType());
        assertEquals(1, blade.getAmount());
        assertEquals(List.of(IMPLOSION_SCROLL), blade.getAttributeHandler().getWitherScrolls());
    }
}
