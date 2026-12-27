package net.swofty.type.hub.gui.elizabeth.subguis;

import net.minestom.server.event.inventory.InventoryPreClickEvent;
import net.minestom.server.inventory.InventoryType;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.swofty.commons.skyblock.item.ItemType;
import net.swofty.type.generic.data.datapoints.DatapointToggles;
import net.swofty.type.generic.gui.inventory.HypixelInventoryGUI;
import net.swofty.type.generic.gui.inventory.ItemStacks;
import net.swofty.type.generic.gui.inventory.item.GUIClickableItem;
import net.swofty.type.generic.user.HypixelPlayer;
import net.swofty.type.hub.gui.elizabeth.CommunityShopItem;
import net.swofty.type.skyblockgeneric.item.SkyBlockItem;
import net.swofty.type.skyblockgeneric.item.updater.NonPlayerItemUpdater;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;

import java.util.List;

public class GUIBitsSubCategorys extends HypixelInventoryGUI {

    private final int[] displaySlots = {
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34
    };

    private final List<CommunityShopItem> items;
    private final String guiName;
    private final HypixelInventoryGUI previousGUI;
    private final int page;

    public GUIBitsSubCategorys(List<CommunityShopItem> items, String guiName, HypixelInventoryGUI previousGUI) {
        this(items, guiName, previousGUI, 0);
    }

    public GUIBitsSubCategorys(List<CommunityShopItem> items, String guiName, HypixelInventoryGUI previousGUI, int page) {
        super(items.size() > 21 ? "{} ({}/{})" : "Bits Shop - {}",
                InventoryType.CHEST_5_ROW,
                items.size() > 21
                        ? new Object[]{guiName, page + 1, Math.max(1, (int) Math.ceil((double) items.size() / 21))}
                        : new Object[]{guiName});
        this.items = items;
        this.guiName = guiName;
        this.previousGUI = previousGUI;
        this.page = Math.max(0, page);
    }

    public void onOpen(InventoryGUIOpenEvent e) {
        border(ItemStacks.filler(Material.BLACK_STAINED_GLASS_PANE));
        set(GUIClickableItem.getGoBackItem(40, previousGUI));

        int pageSize = displaySlots.length;
        int totalPages = Math.max(1, (int) Math.ceil((double) items.size() / pageSize));
        int safePage = Math.min(page, totalPages - 1);
        int start = safePage * pageSize;
        int end = Math.min(start + pageSize, items.size());

        for (int i = 0; i < end - start; i++) {
            int slot = displaySlots[i];
            CommunityShopItem shopItem = items.get(start + i);
            ItemType item = shopItem.getItemType();
            int price = shopItem.getPrice();
            int amount = shopItem.getAmount();

            set(new GUIClickableItem(slot) {
                @Override
                public void run(InventoryPreClickEvent e, HypixelPlayer p) {
                    SkyBlockPlayer player = (SkyBlockPlayer) p;
                    if (player.getBits() >= price) {
                        SkyBlockItem skyBlockItem = new SkyBlockItem(item);
                        ItemStack.Builder itemStack = new NonPlayerItemUpdater(skyBlockItem).getUpdatedItem();
                        itemStack.amount(amount);
                        SkyBlockItem finalItem = new SkyBlockItem(itemStack.build());
                        if (!player.getToggles().get(DatapointToggles.Toggles.ToggleType.PURCHASE_CONFIRMATION_BITS)) {
                            player.addAndUpdateItem(finalItem);
                            player.removeBits(price);
                            new GUIBitsSubCategorys(items, guiName, previousGUI, safePage).open(player);
                        } else {
                            new GUIBitsConfirmBuy(finalItem, price).open(player);
                        }
                    } else {
                        player.sendMessage("<c>You don't have enough Bits to buy that!");
                    }
                }

                @Override
                public ItemStack.Builder getItem(HypixelPlayer p) {
                    SkyBlockItem skyBlockItem = new SkyBlockItem(item);
                    ItemStack.Builder itemStack = new NonPlayerItemUpdater(skyBlockItem).getUpdatedItem();
                    itemStack.amount(amount);
                    return ItemStacks.appendLore(itemStack, """
                            \s
                            <7>Cost
                            <b>{:,} Bits
                            <r>\s
                            <e>Click to trade!""", price);
                }
            });
        }

        if (safePage > 0) {
            set(new GUIClickableItem(38) {
                @Override
                public void run(InventoryPreClickEvent e, HypixelPlayer p) {
                    new GUIBitsSubCategorys(items, guiName, previousGUI, safePage - 1).open(p);
                }

                @Override
                public ItemStack.Builder getItem(HypixelPlayer p) {
                    return ItemStacks.item(Material.ARROW, """
                            <a>Previous Page
                            <e>Page {}""", safePage);
                }
            });
        }

        if (safePage + 1 < totalPages) {
            set(new GUIClickableItem(42) {
                @Override
                public void run(InventoryPreClickEvent e, HypixelPlayer p) {
                    new GUIBitsSubCategorys(items, guiName, previousGUI, safePage + 1).open(p);
                }

                @Override
                public ItemStack.Builder getItem(HypixelPlayer p) {
                    return ItemStacks.item(Material.ARROW, """
                            <a>Next Page
                            <e>Page {}""", safePage + 2);
                }
            });
        }

        updateItemStacks(getInventory(), getPlayer());
    }

    @Override
    public boolean allowHotkeying() {
        return false;
    }

    @Override
    public void onBottomClick(InventoryPreClickEvent e) {
    }
}