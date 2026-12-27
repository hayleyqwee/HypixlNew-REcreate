package net.swofty.type.hub.gui;

import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.minestom.server.MinecraftServer;
import net.minestom.server.component.DataComponents;
import net.minestom.server.event.inventory.InventoryPreClickEvent;
import net.minestom.server.inventory.click.Click;
import net.minestom.server.item.Material;
import net.minestom.server.network.packet.server.SendablePacket;
import net.minestom.server.network.player.GameProfile;
import net.minestom.server.network.player.PlayerConnection;
import net.swofty.commons.YamlFileUtils;
import net.swofty.commons.skyblock.item.ItemType;
import net.swofty.commons.skyblock.item.attribute.ItemAttribute;
import net.swofty.type.generic.data.HypixelDataHandler;
import net.swofty.type.generic.gui.v2.ViewNavigator;
import net.swofty.type.generic.gui.v2.ViewSession;
import net.swofty.type.generic.user.categories.Rank;
import net.swofty.type.skyblockgeneric.collection.CustomCollectionAward;
import net.swofty.type.skyblockgeneric.data.SkyBlockDataHandler;
import net.swofty.type.skyblockgeneric.item.ItemConfigParser;
import net.swofty.type.skyblockgeneric.item.SkyBlockItem;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static net.swofty.type.skyblockgeneric.data.datapoints.DatapointArcheryPractice.TargetPracticeLevels.FIRST_LEVEL;
import static net.swofty.type.skyblockgeneric.data.datapoints.DatapointArcheryPractice.TargetPracticeLevels.SECOND_LEVEL;
import static net.swofty.type.skyblockgeneric.data.datapoints.DatapointArcheryPractice.TargetPracticeLevels.THIRD_LEVEL;
import static org.junit.jupiter.api.Assertions.*;

class GUIJaxTest {
    private static final int FLINT_SLOT = 11;
    private TestPlayer player;

    @BeforeAll
    @SuppressWarnings("unchecked")
    static void initialize() throws Exception {
        MinecraftServer.init();
        if (ItemAttribute.getPossibleAttributes().isEmpty()) ItemAttribute.registerItemAttributes();
        var file = Path.of("configuration/skyblock/items/arrows.yml").toFile();
        for (var item : (List<Map<String, Object>>) YamlFileUtils.loadYaml(file).get("items")) {
            if ("FLINT_ARROW".equals(item.get("id"))) ItemConfigParser.parseItem(item).register();
        }
    }

    @AfterAll
    static void stop() {
        MinecraftServer.stopCleanly();
    }

    @BeforeEach
    void setUp() {
        player = new TestPlayer();
        player.getArcheryPracticeData().setTargetPracticeLevel(SECOND_LEVEL);
        player.coins = 320;
    }

    @AfterEach
    void closeMenu() {
        ViewNavigator.remove(player);
    }

    @Test
    void flintPurchaseChargesExactPriceAndStacksIntoQuiverNotInventory() {
        player.getQuiver().getQuiverMap().put(3, flint(63));
        var shop = openShop();
        var icon = shop.inventory().getItemStack(FLINT_SLOT);
        assertEquals(Material.ARROW, icon.material());
        assertEquals(64, icon.amount());

        click(shop, FLINT_SLOT);

        assertEquals(0, player.coins);
        assertEquals(127, player.getQuiver().getAmountOfArrows(ItemType.FLINT_ARROW));
        assertEquals(64, player.getQuiver().getInSlot(3).getAmount());
        assertEquals(63, player.getQuiver().getInSlot(0).getAmount());
        assertEquals(0, player.getAmountInInventory(ItemType.FLINT_ARROW));
    }

    @Test
    void flintPurchaseRequiresPracticeOneAndEnoughCoins() {
        player.getArcheryPracticeData().setTargetPracticeLevel(FIRST_LEVEL);
        var shop = openShop();
        assertEquals(Material.BARRIER, shop.inventory().getItemStack(FLINT_SLOT).material());
        click(shop, FLINT_SLOT);
        assertEquals(320, player.coins);
        assertTrue(player.getQuiver().isEmpty());

        player.getArcheryPracticeData().setTargetPracticeLevel(SECOND_LEVEL);
        player.coins = 319;
        shop.refresh();
        click(shop, FLINT_SLOT);
        assertEquals(319, player.coins);
        assertTrue(player.getQuiver().isEmpty());
    }

    @Test
    void doesNotChargeForAFullPackWhenOnlyLockedSlotsHaveSpace() {
        for (int slot = 0; slot < 18; slot++) {
            player.getQuiver().getQuiverMap().put(slot, flint(slot == 0 ? 63 : 64));
        }

        click(openShop(), FLINT_SLOT);

        assertEquals(320, player.coins);
        assertEquals(63, player.getQuiver().getInSlot(0).getAmount());
        assertNull(player.getQuiver().getInSlot(18));
    }

    @Test
    void catalogDisplaysSpecialArrowRequirementsAndUnavailableItemsCannotCharge() {
        player.coins = 1000;
        var shop = openShop();
        assertTrue(lore(shop, 16).contains("Requires Target Practice II completion"));
        assertTrue(lore(shop, 16).contains("Requires Combat XX"));
        assertTrue(lore(shop, 16).contains("Collection VII"));
        assertTrue(lore(shop, 22).contains("Requires Spider Slayer III"));
        assertTrue(lore(shop, 22).contains("Requires Target Practice III completion"));

        player.getArcheryPracticeData().setTargetPracticeLevel(THIRD_LEVEL);
        shop.refresh();
        assertFalse(lore(shop, 16).contains("Requires Target Practice II completion"));
        assertTrue(lore(shop, 22).contains("Requires Target Practice III completion"));

        click(shop, 10);

        assertEquals(1000, player.coins);
        assertTrue(player.getQuiver().isEmpty());
    }

    private ViewSession<?> openShop() {
        return ViewNavigator.get(player).push(new GUIJax());
    }

    private void click(ViewSession<?> shop, int slot) {
        var event = new InventoryPreClickEvent(shop.inventory(), player, new Click.Left(slot));
        shop.onPreClickEvent(event);
        assertTrue(event.isCancelled());
    }

    private static String lore(ViewSession<?> shop, int slot) {
        return PlainTextComponentSerializer.plainText().serialize(
                net.kyori.adventure.text.Component.join(net.kyori.adventure.text.JoinConfiguration.newlines(),
                        shop.inventory().getItemStack(slot).get(DataComponents.LORE)));
    }

    private static SkyBlockItem flint(int amount) {
        var flint = new SkyBlockItem(ItemType.FLINT_ARROW);
        flint.setAmount(amount);
        return flint;
    }

    private static final class TestPlayer extends SkyBlockPlayer {
        private final SkyBlockDataHandler data;
        private final HypixelDataHandler account;
        private double coins;

        private TestPlayer() {
            super(new GameProfile(UUID.randomUUID(), "JaxShop"), new PlayerConnection() {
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
        @Override public boolean hasCustomCollectionAward(CustomCollectionAward award) { return award == CustomCollectionAward.QUIVER; }
        @Override public double getCoins() { return coins; }
        @Override public void removeCoins(double amount) { coins -= amount; }
    }
}
