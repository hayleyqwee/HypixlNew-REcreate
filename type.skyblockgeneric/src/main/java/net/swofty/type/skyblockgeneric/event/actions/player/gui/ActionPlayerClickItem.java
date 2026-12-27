package net.swofty.type.skyblockgeneric.event.actions.player.gui;

import net.minestom.server.event.inventory.InventoryPreClickEvent;
import net.minestom.server.inventory.PlayerInventory;
import net.minestom.server.inventory.click.Click;
import net.minestom.server.item.ItemStack;
import net.minestom.server.tag.Tag;
import net.minestom.server.utils.inventory.PlayerInventoryUtils;
import net.swofty.commons.skyblock.item.ItemType;
import net.swofty.type.generic.event.EventNodes;
import net.swofty.type.generic.event.HypixelEventClass;
import net.swofty.type.generic.event.phase.EventPhase;
import net.swofty.type.generic.event.phase.PhasedEvent;
import net.swofty.type.skyblockgeneric.event.actions.player.ActionPlayerChangeHypixelMenuDisplay;
import net.swofty.type.skyblockgeneric.gui.inventories.sbmenu.GUISkyBlockMenu;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;

public class ActionPlayerClickItem implements HypixelEventClass {

    @PhasedEvent(node = EventNodes.PLAYER, requireDataLoaded = true, phase = EventPhase.GAMEPLAY, order = -1)
    public void run(InventoryPreClickEvent event) {
        final SkyBlockPlayer player = (SkyBlockPlayer) event.getPlayer();

        if (event.getClick() instanceof Click.OffhandSwap
                || (event.getInventory() instanceof PlayerInventory && event.getClick() instanceof Click.Drag drag
                    && drag.slots().contains(PlayerInventoryUtils.OFFHAND_SLOT))
                || (event.getClick() instanceof Click.HotbarSwap swap
                    && isMenu(player.getInventory().getItemStack(swap.hotbarSlot())))) {
            event.setCancelled(true);
            return;
        }

        if (isMenu(event.getClickedItem())) {
            event.setCancelled(true);
            if (event.getInventory() instanceof PlayerInventory
                    && ActionPlayerChangeHypixelMenuDisplay.isQuiverDisplaySlot(player, event.getSlot())) return;
            player.openView(new GUISkyBlockMenu());
        }
    }

    private static boolean isMenu(ItemStack item) {
        return ItemType.SKYBLOCK_MENU.name().equals(item.getTag(Tag.String("item_type")));
    }
}
