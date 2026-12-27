package net.swofty.type.skyblockgeneric.gui.inventories;

import net.minestom.server.inventory.InventoryType;
import net.minestom.server.inventory.click.Click;
import net.minestom.server.item.Material;
import net.swofty.commons.StringUtility;
import net.swofty.commons.skyblock.item.ItemType;
import net.swofty.commons.text.Text;
import net.swofty.type.generic.entity.npc.HypixelNPC;
import net.swofty.type.generic.gui.inventory.ItemStacks;
import net.swofty.type.generic.gui.v2.*;
import net.swofty.type.generic.gui.v2.context.ViewContext;
import net.swofty.type.skyblockgeneric.data.SkyBlockDataHandler;
import net.swofty.type.skyblockgeneric.data.datapoints.DatapointAccessoryBag;
import net.swofty.type.skyblockgeneric.data.datapoints.DatapointStash;
import net.swofty.type.skyblockgeneric.item.SkyBlockItem;
import net.swofty.type.skyblockgeneric.item.updater.PlayerItemUpdater;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;

import java.util.List;
import java.util.UUID;

public final class GUIJacobus extends StatelessView {
    static final int MAX_UPGRADES = 99;
    private final HypixelNPC npc;
    private final UUID profileId;
    private final int upgrades;

    public GUIJacobus(HypixelNPC npc, SkyBlockPlayer player) {
        this.npc = npc;
        this.profileId = player.getSkyblockDataHandler().getCurrentProfileId();
        this.upgrades = player.getAccessoryBag().getJacobusUpgrades();
    }

    @Override
    public ViewConfiguration<DefaultState> configuration() {
        return new ViewConfiguration<>("Accessory Bag Upgrades", InventoryType.CHEST_3_ROW);
    }

    @Override
    public void layout(ViewLayout<DefaultState> layout, DefaultState state, ViewContext ctx) {
        Components.fill(layout);
        Components.close(layout, 22);
        if (upgrades >= MAX_UPGRADES) {
            layout.slot(13, (_, _) -> ItemStacks.item(Material.REDSTONE, 1,
                    Text.of("<a>Accessory Bag Fully Upgraded"), List.of()));
            return;
        }
        layout.slot(13, (_, _) -> ItemStacks.item(Material.REDSTONE, 1,
                Text.of("<a>Accessory Bag Upgrade"), List.of(
                        Text.of("<7>Additional Slots: <a>+2"),
                        Text.of("<7>Cost: <6>{} Coins", StringUtility.commaify(getUpgradeCost(upgrades))),
                        Text.of("<e>Click to purchase!"))),
                (click, c) -> {
                    if (!(click.click() instanceof Click.Left || click.click() instanceof Click.Right)) return;
                    SkyBlockPlayer player = (SkyBlockPlayer) c.player();
                    if (purchase(player, profileId, upgrades)) {
                        npc.sendNPCMessage(player, "Pleasure doing business with you. I added <a>+2 Accessory Bag Slots<f> for you. Run out of room already?");
                        if (upgrades == 4 && player.getAccessoryBag().isJacobusRegisterClaimed()) {
                            npc.sendNPCMessage(player, "You're becoming a regular customer, and I enjoy that. Here is a modest token of appreciation for your business.");
                        }
                    }
                    player.closeInventory();
                });
    }

    static int getUpgradeCost(int purchasedUpgrades) {
        return switch (purchasedUpgrades) {
            case 0 -> 100_000;
            case 1 -> 250_000;
            case 2 -> 500_000;
            default -> Math.min(10_000_000, (purchasedUpgrades - 1) * 500_000);
        };
    }

    static boolean purchase(SkyBlockPlayer player, UUID profileId, int expectedUpgrades) {
        synchronized (player) {
            var profile = player.getSkyblockDataHandler();
            var bag = player.getAccessoryBag();
            if (!profile.getCurrentProfileId().equals(profileId)
                    || bag.getJacobusUpgrades() != expectedUpgrades
                    || expectedUpgrades < 0 || expectedUpgrades >= MAX_UPGRADES) return false;
            int price = getUpgradeCost(expectedUpgrades);
            if (player.getCoins() < price) {
                player.sendMessage(Text.key("gui_shop.confirm_buy.not_enough_coins"));
                return false;
            }
            player.removeCoins(price);
            bag.setJacobusUpgrades(expectedUpgrades + 1);
            claimRegister(player);
            profile.get(SkyBlockDataHandler.Data.ACCESSORY_BAG, DatapointAccessoryBag.class).setValue(bag);
            return true;
        }
    }

    public static void claimRegister(SkyBlockPlayer player) {
        synchronized (player) {
            var bag = player.getAccessoryBag();
            if (bag.getJacobusUpgrades() < 5 || bag.isJacobusRegisterClaimed()) return;
            if (!player.hasEmptySlots(1)
                    && player.getStash().getItemStashCount() >= DatapointStash.ITEM_STASH_LIMIT) return;
            var reward = new SkyBlockItem(PlayerItemUpdater.playerUpdate(player,
                    new SkyBlockItem(ItemType.JACOBUS_REGISTER).getItemStack(), true).build());
            player.addAndUpdateItem(reward);
            bag.setJacobusRegisterClaimed(true);
            player.getSkyblockDataHandler().get(SkyBlockDataHandler.Data.ACCESSORY_BAG, DatapointAccessoryBag.class).setValue(bag);
            player.getSkyblockDataHandler().get(SkyBlockDataHandler.Data.STASH, DatapointStash.class).setValue(player.getStash());
        }
    }
}
