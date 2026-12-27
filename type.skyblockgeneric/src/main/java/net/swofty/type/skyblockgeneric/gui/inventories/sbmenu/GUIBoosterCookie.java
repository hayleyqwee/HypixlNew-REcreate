package net.swofty.type.skyblockgeneric.gui.inventories.sbmenu;

import net.minestom.server.inventory.InventoryType;
import net.minestom.server.item.Material;
import net.swofty.commons.StringUtility;
import net.swofty.type.generic.data.datapoints.DatapointInteger;
import net.swofty.type.generic.gui.inventory.ItemStacks;
import net.swofty.type.generic.gui.v2.Components;
import net.swofty.type.generic.gui.v2.DefaultState;
import net.swofty.type.generic.gui.v2.StatelessView;
import net.swofty.type.generic.gui.v2.ViewConfiguration;
import net.swofty.type.generic.gui.v2.ViewLayout;
import net.swofty.type.generic.gui.v2.context.ViewContext;
import net.swofty.type.skyblockgeneric.data.SkyBlockDataHandler;
import net.swofty.type.skyblockgeneric.gui.inventories.GUIAnvil;
import net.swofty.type.skyblockgeneric.gui.inventories.GUIEnchantmentTable;
import net.swofty.type.skyblockgeneric.gui.inventories.GUIReforge;
import net.swofty.type.skyblockgeneric.gui.inventories.auction.GUIAuctionHouse;
import net.swofty.type.skyblockgeneric.bazaar.BazaarCategories;
import net.swofty.type.skyblockgeneric.gui.inventories.bazaar.GUIBazaar;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;

public class GUIBoosterCookie extends StatelessView {

    @Override
    public ViewConfiguration<DefaultState> configuration() {
        return new ViewConfiguration<>("Booster Cookie", InventoryType.CHEST_6_ROW);
    }

    @Override
    public void layout(ViewLayout<DefaultState> layout, DefaultState state, ViewContext ctx) {
        Components.fill(layout);
        Components.back(layout, 48, ctx);
        Components.close(layout, 49);

        SkyBlockPlayer player = (SkyBlockPlayer) ctx.player();
        SkyBlockDataHandler handler = player.getSkyblockDataHandler();
        int gems = handler.get(SkyBlockDataHandler.Data.GEMS, DatapointInteger.class).getValue();
        int bits = player.getBits();
        boolean cookieActive = player.isBoosterCookieActive();
        String statusLine = cookieActive
                ? "<a>Active! <7>(Time left: <e>" + StringUtility.formatTimeLeft(Math.max(0L, player.getBoosterCookieExpirationDate() - System.currentTimeMillis())) + "<7>)"
                : "<c>You do not currently have a\n<c>Booster Cookie active!";
        String actionHint = cookieActive ? "<e>Click to open!" : "<c>Requires Cookie Buff!";

        layout.slot(11, ItemStacks.item(Material.DIAMOND, """
                <b>Bits
                <7>Bits are earned from booster
                <7>cookies and spent in the community
                <7>shop for unique items.

                <7>Bits Purse: <b>{}

                <7>Bits Available: <b>Unlimited
                <8>Earned from skills, kills,
                <8>level ups & Booster Cookies!

                <7>Bits Multiplier: <b>1x
                <7>Per <6>Cookie<7>: <b>+4,800 bits <7>granted""", StringUtility.commaify(bits)));

        layout.slot(13, ItemStacks.item(Material.COOKIE, """
                <6>Booster Cookie
                <7>Acquire Booster Cookies from the
                <b>Community Center <7>in the <a>Hub<7>.

                <d>Cookie Buff:
                <8>- <7>Ability to gain <b>Bits<7>!
                <8>- <3>+25 <7>on all <3>Wisdom <7>stats
                <8>- <b>+15 <7>Magic Find
                <8>- <7>Keep <6>coins <7>on death
                <8>- <e>Permafly <7>on private islands and gardens
                <8>- <7>Quick access to menus via commands & below

                {}

                <7>Cost (Elizabeth): <b>3,500 Bits""", statusLine));

        layout.slot(15, ItemStacks.item(Material.GOLDEN_HELMET, """
                <e>Fame Rank
                <7>Earn fame by <6>contributing to city
                <6>projects <7>and spending <b>Bits <7>& <a>Gems
                <7>with Elizabeth.

                <7>Bits Multiplier: <b>1x
                <7>Election Votes: <a>1"""));

        layout.slot(28, (_, _) -> ItemStacks.head("3b11fb90db7f57beb435954013b1c7ef776c6bd96cbf3308aa8ebac29591ebbd", """
                <d>Reforge / Hex
                <7>Reforge your items from anywhere
                <7>in SkyBlock!

                {}""", actionHint), (_, c) -> {
            if (cookieActive) new GUIReforge().open(player);
            else player.sendMessage("<c>Requires Cookie Buff!");
        });

        layout.slot(29, (_, _) -> ItemStacks.item(Material.ENCHANTING_TABLE, """
                <6>Enchantment Table
                <7>Access an Enchantment Table from
                <7>anywhere in SkyBlock!

                {}""", actionHint), (_, c) -> {
            if (cookieActive) { player.sendMessage("<e>Use /etable command to open Enchantment Table!"); }
            else player.sendMessage("<c>Requires Cookie Buff!");
        });

        layout.slot(30, (_, _) -> ItemStacks.item(Material.ANVIL, """
                <6>Anvil
                <7>Access an Anvil from anywhere in
                <7>SkyBlock!

                {}""", actionHint), (_, c) -> {
            if (cookieActive) new GUIAnvil().open(player);
            else player.sendMessage("<c>Requires Cookie Buff!");
        });

        layout.slot(32, (_, _) -> ItemStacks.item(Material.POTION, """
                <a>Potion Effects
                <7>All God Potion & Cookie buffs are
                <7>automatically persisted!

                {}""", cookieActive ? "<a>Active!" : "<c>Requires Cookie Buff!"));

        layout.slot(33, (_, _) -> ItemStacks.item(Material.GOLDEN_HORSE_ARMOR, """
                <6>Auction House
                <7>Access the Auction House menu from
                <7>anywhere in SkyBlock!

                <8>Also accessible via /auctions

                {}""", actionHint), (_, c) -> {
            if (cookieActive) new GUIAuctionHouse().open(player);
            else player.sendMessage("<c>Requires Cookie Buff!");
        });

        layout.slot(34, (_, _) -> ItemStacks.head("c232e3820897429157619b0ee099fec0628f602fff12b695de54aef11d923ad7", """
                <6>Bazaar
                <7>Access the Bazaar from anywhere in
                <7>SkyBlock!

                <8>Also accessible via /bazaar

                {}""", actionHint), (_, c) -> {
            if (cookieActive) new GUIBazaar(BazaarCategories.values()[0]).open(player);
            else player.sendMessage("<c>Requires Cookie Buff!");
        });

        layout.slot(50, ItemStacks.item(Material.EMERALD, """
                <a>SkyBlock Gems
                <7>Gems: <a>{}
                <7>Bits: <b>{}""", gems, StringUtility.commaify(bits)));
    }
}