package net.swofty.type.skyblockgeneric.gui.inventories;

import net.minestom.server.component.DataComponents;
import net.minestom.server.event.inventory.InventoryCloseEvent;
import net.minestom.server.event.inventory.InventoryPreClickEvent;
import net.minestom.server.inventory.Inventory;
import net.minestom.server.inventory.AbstractInventory;
import net.minestom.server.inventory.InventoryType;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.swofty.commons.StringUtility;
import net.swofty.commons.skyblock.item.Rarity;
import net.swofty.commons.skyblock.item.ItemType;
import net.swofty.commons.skyblock.item.reforge.Reforge;
import net.swofty.commons.skyblock.item.reforge.ReforgeLoader;
import net.swofty.commons.skyblock.item.reforge.ReforgeType;
import net.swofty.commons.text.Text;
import net.swofty.type.generic.gui.inventory.HypixelInventoryGUI;
import net.swofty.type.generic.gui.inventory.ItemStacks;
import net.swofty.type.generic.gui.inventory.item.GUIClickableItem;
import net.swofty.type.generic.gui.inventory.item.GUIItem;
import net.swofty.type.generic.user.HypixelPlayer;
import net.swofty.type.generic.utility.MathUtility;
import net.swofty.type.skyblockgeneric.item.SkyBlockItem;
import net.swofty.type.skyblockgeneric.item.components.ReforgableComponent;
import net.swofty.type.skyblockgeneric.item.updater.PlayerItemUpdater;
import net.swofty.type.skyblockgeneric.mission.MissionData;
import net.swofty.type.skyblockgeneric.mission.missions.blacksmith.MissionTalkToBlacksmithAgain;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class GUIReforge extends HypixelInventoryGUI {
    private static final Map<Rarity, Integer> COST_MAP = new HashMap<>();
    private final int[] borderSlots = {
            0, 8, 9, 17, 18, 26, 27, 35, 36, 44
    };

    static {
        COST_MAP.put(Rarity.COMMON, 250);
        COST_MAP.put(Rarity.UNCOMMON, 500);
        COST_MAP.put(Rarity.RARE, 1000);
        COST_MAP.put(Rarity.EPIC, 2500);
        COST_MAP.put(Rarity.LEGENDARY, 5000);
        COST_MAP.put(Rarity.MYTHIC, 10000);
    }

    public GUIReforge() {
        super(Text.key("gui_reforge.title"), InventoryType.CHEST_5_ROW);
    }

    @Override
    public void onOpen(InventoryGUIOpenEvent e) {
        fill(Material.BLACK_STAINED_GLASS_PANE, "");
        set(GUIClickableItem.getCloseItem(40));

        updateFromItem(null);
    }

    public void updateFromItem(SkyBlockItem item) {
        border(ItemStacks.named(Material.RED_STAINED_GLASS_PANE, ""));

        if (item == null) {
            set(new GUIClickableItem(13) {
                @Override
                public void run(InventoryPreClickEvent e, HypixelPlayer p) {
                    SkyBlockPlayer player = (SkyBlockPlayer) p;
                    ItemStack stack = player.getInventory().getCursorItem();

                    if (stack.get(DataComponents.CUSTOM_NAME) == null) return;

                    e.setCancelled(true);
                    SkyBlockItem item = new SkyBlockItem(stack);
                    player.getInventory().setCursorItem(ItemStack.AIR);
                    updateFromItem(item);
                }

                @Override
                public boolean canPickup() {
                    return true;
                }

                @Override
                public ItemStack.Builder getItem(HypixelPlayer p) {
                    SkyBlockPlayer player = (SkyBlockPlayer) p;
                    return ItemStack.builder(Material.AIR);
                }
            });
            set(new GUIClickableItem(22) {
                @Override
                public void run(InventoryPreClickEvent e, HypixelPlayer p) {
                    SkyBlockPlayer player = (SkyBlockPlayer) p;
                    player.sendMessage(Text.key("gui_reforge.place_item_message"));
                }

                @Override
                public ItemStack.Builder getItem(HypixelPlayer p) {
                    return ItemStacks.item(Material.ANVIL, 1, Text.key("gui_reforge.reforge_button_empty"),
                            Text.keyLines("gui_reforge.reforge_button_empty.lore"));
                }
            });
            updateItemStacks(getInventory(), getPlayer());
            return;
        }

        set(new GUIClickableItem(13) {
            @Override
            public void run(InventoryPreClickEvent e, HypixelPlayer p) {
                SkyBlockPlayer player = (SkyBlockPlayer) p;
                ItemStack stack = player.getInventory().getCursorItem();

                if (stack.isAir()) {
                    e.setCancelled(true);
                    player.getInventory().setCursorItem(PlayerItemUpdater.playerUpdate(player, item.getItemStack()).build());
                    updateFromItem(null);
                }
            }

            @Override
            public boolean canPickup() {
                return true;
            }

            @Override
            public ItemStack.Builder getItem(HypixelPlayer p) {
                SkyBlockPlayer player = (SkyBlockPlayer) p;
                return PlayerItemUpdater.playerUpdate(player, item.getItemStack());
            }
        });

        if (item.getAmount() > 1 || !item.hasComponent(ReforgableComponent.class)
                || !COST_MAP.containsKey(item.getAttributeHandler().getRarity())) {
            set(new GUIItem(22) {
                @Override
                public ItemStack.Builder getItem(HypixelPlayer p) {
                    return ItemStacks.item(Material.BARRIER, 1, Text.key("gui_reforge.error_cannot_reforge"),
                            List.of(Text.key("gui_reforge.error_cannot_reforge.lore")));
                }
            });
            updateItemStacks(getInventory(), getPlayer());
            return;
        }

        // Check if there are valid reforges for this item type
        ReforgeType reforgeType = item.getComponent(ReforgableComponent.class).getReforgeType();
        List<Reforge> validReforges = ReforgeLoader.getReforgesForType(reforgeType);

        if (validReforges.isEmpty()) {
            set(new GUIItem(22) {
                @Override
                public ItemStack.Builder getItem(HypixelPlayer p) {
                    return ItemStacks.item(Material.BARRIER, 1, Text.key("gui_reforge.error_no_reforges"),
                            List.of(Text.key("gui_reforge.error_no_reforges.lore")));
                }
            });
            updateItemStacks(getInventory(), getPlayer());
            return;
        }

        border(ItemStacks.named(Material.LIME_STAINED_GLASS_PANE, ""));
        set(new GUIClickableItem(22) {
            @Override
            public void run(InventoryPreClickEvent e, HypixelPlayer p) {
                SkyBlockPlayer player = (SkyBlockPlayer) p;
                int cost = COST_MAP.get(item.getAttributeHandler().getRarity());
                MissionData.ActiveMission tutorial = firstReforge(player);

                if (tutorial != null && player.getAmountInInventory(ItemType.COAL) < 10) {
                    player.sendMessage(Text.key("gui_reforge.not_enough_coal"));
                    return;
                }
                if (tutorial == null && player.getCoins() < cost) {
                    player.sendMessage(Text.key("gui_reforge.not_enough_coins"));
                    return;
                }

                ReforgeType itemReforgeType = item.getComponent(ReforgableComponent.class).getReforgeType();
                List<Reforge> availableReforges = ReforgeLoader.getReforgesForType(itemReforgeType);

                if (availableReforges.isEmpty()) {
                    player.sendMessage(Text.key("gui_reforge.no_reforges_available"));
                    return;
                }

                Reforge selectedReforge = availableReforges.get(MathUtility.random(0, availableReforges.size() - 1));

                // Get old reforge info for the message
                Reforge oldReforge = item.getAttributeHandler().getReforge();
                String oldPrefix = (oldReforge != null) ? " " + oldReforge.getPrefix() : "";

                try {
                    item.getAttributeHandler().setReforge(selectedReforge);
                } catch (IllegalArgumentException ex) {
                    player.sendMessage("<c>{}", ex.getMessage());
                    return;
                }

                if (tutorial != null) {
                    player.takeItem(ItemType.COAL, 10);
                    tutorial.getCustomData().put("firstReforge", true);
                } else {
                    player.removeCoins(cost);
                }

                String itemName = StringUtility.toNormalCase(item.getAttributeHandler().getTypeAsString());

                player.sendMessage(Text.key("gui_reforge.success_message",
                        Text.of("<color:{}>{}", item.getAttributeHandler().getRarity().getColor(), oldPrefix),
                        itemName,
                        Text.of("<color:{}> {}", item.getAttributeHandler().getRarity().getColor(), selectedReforge.getPrefix())));

                updateFromItem(item);
            }

            @Override
            public ItemStack.Builder getItem(HypixelPlayer p) {
                return ItemStacks.item(Material.ANVIL, 1, Text.key("gui_reforge.reforge_button"),
                    Text.keyLines(firstReforge((SkyBlockPlayer) p) != null
                                    ? "gui_reforge.first_reforge.lore" : "gui_reforge.reforge_button.lore",
                        COST_MAP.get(item.getAttributeHandler().getRarity())));
            }
        });
        updateItemStacks(getInventory(), getPlayer());
    }

    private static MissionData.ActiveMission firstReforge(SkyBlockPlayer player) {
        var mission = player.getMissionData().getMission(MissionTalkToBlacksmithAgain.class);
        if (mission == null || !mission.getValue()
                || Boolean.TRUE.equals(mission.getKey().getCustomData().get("firstReforge"))) return null;
        return mission.getKey();
    }

    @Override
    public boolean allowHotkeying() {
        return false;
    }

    @Override
    public void onClose(InventoryCloseEvent e, CloseReason reason) {
        returnItem(e.getInventory(), (SkyBlockPlayer) e.getPlayer());
    }

    @Override
    public void suddenlyQuit(Inventory inventory, HypixelPlayer p) {
        returnItem(inventory, (SkyBlockPlayer) p);
    }

    private void returnItem(AbstractInventory inventory, SkyBlockPlayer player) {
        ItemStack stack = inventory.getItemStack(13);
        inventory.setItemStack(13, ItemStack.AIR);
        if (!stack.isAir()) player.addAndUpdateItem(new SkyBlockItem(stack));
    }

    @Override
    public void border(ItemStack.Builder stack) {
        for (int i : borderSlots) {
            set(i, stack);
        }
        updateItemStacks(getInventory(), getPlayer());
    }

    @Override
    public void onBottomClick(InventoryPreClickEvent e) {

    }
}
