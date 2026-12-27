package net.swofty.type.skyblockgeneric.data;

import net.minestom.server.MinecraftServer;
import net.minestom.server.event.inventory.InventoryPreClickEvent;
import net.minestom.server.inventory.click.Click;
import net.minestom.server.network.packet.server.SendablePacket;
import net.minestom.server.network.player.GameProfile;
import net.minestom.server.network.player.PlayerConnection;
import net.swofty.type.generic.event.HypixelEventHandler;
import net.swofty.type.generic.gui.v2.ViewNavigator;
import net.swofty.type.generic.gui.v2.event.*;
import net.swofty.type.generic.user.HypixelPlayer;
import net.swofty.type.skyblockgeneric.gui.inventories.sbmenu.profiles.*;
import org.junit.jupiter.api.*;

import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ProfileMenuTest {
    @BeforeAll static void initialize() {
        MinecraftServer.init();
        net.swofty.commons.text.Text.translationKeyLookup(key -> key.endsWith(".1"));
        HypixelEventHandler.registerEventMethods(new ActionInventoryPreClick());
        HypixelEventHandler.registerEventMethods(new ActionInventoryClose());
        HypixelEventHandler.registerEventMethods(new ActionInventoryOpen());
        HypixelEventHandler.register(MinecraftServer.getGlobalEventHandler());
    }
    @AfterAll static void stop() { MinecraftServer.stopCleanly(); }

    private HypixelPlayer player() {
        return new HypixelPlayer(new PlayerConnection() {
            @Override public void sendPacket(SendablePacket packet) {}
            @Override public SocketAddress getRemoteAddress() { return new InetSocketAddress("localhost", 25565); }
        }, new GameProfile(UUID.randomUUID(), "ProfileMenu"));
    }

    private void click(HypixelPlayer player, int slot) {
        var event = new InventoryPreClickEvent(player.getOpenInventory(), player, new Click.Left(slot));
        MinecraftServer.getGlobalEventHandler().call(event);
        assertTrue(event.isCancelled(), "Menu button must not be picked up");
    }

    @Test void classicModeOpensConfirmationAndCanReturn() {
        var player = player();
        player.openView(new GUIProfileSelectMode());
        click(player, 11);
        assertInstanceOf(GUIProfileCreate.class, ViewNavigator.get(player).getCurrentSession().view());
        assertFalse(ViewNavigator.get(player).getCurrentSession().isClosed());
        click(player, 15);
        assertInstanceOf(GUIProfileSelectMode.class, ViewNavigator.get(player).getCurrentSession().view());
        click(player, 15);
        assertInstanceOf(GUIProfileSelectSpecialMode.class, ViewNavigator.get(player).getCurrentSession().view());
        click(player, 12);
        assertInstanceOf(GUIProfileCreate.class, ViewNavigator.get(player).getCurrentSession().view());
        ViewNavigator.remove(player);
    }
}
