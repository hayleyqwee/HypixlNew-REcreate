package net.swofty.type.skyblockgeneric.event.actions.player;

import net.minestom.server.event.player.PlayerChangeHeldSlotEvent;
import net.minestom.server.event.player.PlayerPacketOutEvent;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.network.packet.server.ServerPacket;
import net.minestom.server.network.packet.server.play.SetPlayerInventorySlotPacket;
import net.minestom.server.network.packet.server.play.SetSlotPacket;
import net.minestom.server.network.packet.server.play.WindowItemsPacket;
import net.minestom.server.tag.Tag;
import net.minestom.server.utils.inventory.PlayerInventoryUtils;
import net.swofty.commons.StringUtility;
import net.swofty.commons.skyblock.item.ItemType;
import net.swofty.type.generic.event.EventNodes;
import net.swofty.type.generic.event.HypixelEventClass;
import net.swofty.type.generic.event.phase.EventPhase;
import net.swofty.type.generic.event.phase.PhasedEvent;
import net.swofty.type.generic.gui.inventory.ItemStacks;
import net.swofty.type.skyblockgeneric.collection.CustomCollectionAward;
import net.swofty.type.skyblockgeneric.data.datapoints.DatapointQuiver;
import net.swofty.type.skyblockgeneric.event.actions.item.ActionUseShortBow;
import net.swofty.type.skyblockgeneric.item.SkyBlockItem;
import net.swofty.type.skyblockgeneric.item.components.QuiverDisplayComponent;
import net.swofty.type.skyblockgeneric.item.updater.NonPlayerItemUpdater;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;

import java.util.ArrayList;
import java.util.Objects;

public class ActionPlayerChangeHypixelMenuDisplay implements HypixelEventClass {
    private static final int MENU_SLOT = 8;
    private static final int MENU_WINDOW_SLOT = PlayerInventoryUtils.convertMinestomSlotToWindowSlot(MENU_SLOT);
    private static final int MENU_PACKET_SLOT = PlayerInventoryUtils.convertMinestomSlotToPlayerInventorySlot(MENU_SLOT);
    private static final Tag<ItemStack> QUIVER_DISPLAY = Tag.ItemStack("quiver_display");

    @PhasedEvent(node = EventNodes.PLAYER, requireDataLoaded = true, phase = EventPhase.GAMEPLAY)
    public void run(PlayerChangeHeldSlotEvent event) {
        SkyBlockPlayer player = (SkyBlockPlayer) event.getPlayer();
        updateDisplay(player, event.getItemInNewSlot());
    }

    public static void runCheck(SkyBlockPlayer player) {
        updateDisplay(player, player.getItemInMainHand());
    }

    private static void updateDisplay(SkyBlockPlayer player, ItemStack held) {
        ItemStack previous = player.getTag(QUIVER_DISPLAY);
        ItemStack display = held.material() == Material.BOW ? getDisplay(player, new SkyBlockItem(held)) : null;
        if (Objects.equals(previous, display)) return;

        player.setTag(QUIVER_DISPLAY, display);
        if (player.getOpenInventory() == null) {
            player.sendPacket(new SetPlayerInventorySlotPacket(MENU_PACKET_SLOT,
                    display == null ? player.getInventory().getItemStack(MENU_SLOT) : display));
        }
    }

    private static ItemStack getDisplay(SkyBlockPlayer player, SkyBlockItem bow) {
        if (!player.hasCustomCollectionAward(CustomCollectionAward.QUIVER)) return null;

        DatapointQuiver.PlayerQuiver quiver = player.getQuiver();
        SkyBlockItem arrow = quiver.getActiveArrow();
        if (arrow == null) {
            return ItemStacks.item(Material.FEATHER, 1, """
                    <8>Empty Quiver
                    <7>This item is in your inventory
                    <7>because you are currently holding a
                    <7>Bow

                    <c>Quiver is empty

                    <7>Switch away from your Bow to see
                    <7>the item that was here before.""").build();
        }

        int count = quiver.getArrowCount(arrow);
        boolean showsArrow = bow.hasComponent(QuiverDisplayComponent.class)
                ? bow.getComponent(QuiverDisplayComponent.class).isShouldBeArrow() : !ActionUseShortBow.isShortbow(bow);
        Material material = showsArrow ? Material.ARROW : Material.FEATHER;
        return ItemStacks.item(material, Math.min(64, count), """
                <8>Quiver {}
                <7>This item is in your inventory
                <7>because you are currently holding a
                <7>Bow

                <7>Active Arrow: {} <7>(<e>{}<7>)

                <7>Switch away from your Bow to see
                <7>the item that was here before.""",
                StringUtility.stripColor(arrow.getDisplayName()), arrow.getDisplayName(), count).build();
    }

    @PhasedEvent(node = EventNodes.PLAYER, phase = EventPhase.GAMEPLAY)
    public void onInventoryPacket(PlayerPacketOutEvent event) {
        if (!(event.getPlayer() instanceof SkyBlockPlayer player) || event.isCancelled() || player.getOpenInventory() != null) return;
        ItemStack display = player.getTag(QUIVER_DISPLAY);
        if (display == null) return;

        // Keep the real menu slot unchanged when another inventory packet refreshes the hotbar.
        ServerPacket replacement = switch (event.getPacket()) {
            case SetPlayerInventorySlotPacket packet when packet.slot() == MENU_PACKET_SLOT && !display.equals(packet.itemStack()) ->
                    new SetPlayerInventorySlotPacket(packet.slot(), display);
            case SetSlotPacket packet when packet.windowId() == 0 && packet.slot() == MENU_WINDOW_SLOT && !display.equals(packet.itemStack()) ->
                    new SetSlotPacket(packet.windowId(), packet.stateId(), packet.slot(), display);
            case WindowItemsPacket packet when packet.windowId() == 0 && packet.items().size() > MENU_WINDOW_SLOT
                    && !display.equals(packet.items().get(MENU_WINDOW_SLOT)) -> {
                var items = new ArrayList<>(packet.items());
                items.set(MENU_WINDOW_SLOT, display);
                yield new WindowItemsPacket(packet.windowId(), packet.stateId(), items, packet.carriedItem());
            }
            default -> null;
        };
        if (replacement != null) {
            event.setCancelled(true);
            player.sendPacket(replacement);
        }
    }

    public static boolean isQuiverDisplaySlot(SkyBlockPlayer player, int slot) {
        return slot == MENU_SLOT && player.getOpenInventory() == null && player.getTag(QUIVER_DISPLAY) != null;
    }

    public static void setMainMenu(SkyBlockPlayer player) {
        player.getInventory().setItemStack(MENU_SLOT,
                new NonPlayerItemUpdater(new SkyBlockItem(ItemType.SKYBLOCK_MENU).getItemStack())
                        .getUpdatedItem().build());
    }
}
