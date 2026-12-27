package net.swofty.type.skyblockgeneric.gui.inventories.sbmenu.bags;

import net.minestom.server.inventory.InventoryType;
import net.minestom.server.inventory.click.Click;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.utils.inventory.PlayerInventoryUtils;
import net.swofty.commons.skyblock.item.ItemType;
import net.swofty.commons.text.Text;
import net.swofty.type.generic.gui.inventory.ItemStacks;
import net.swofty.type.generic.gui.v2.Components;
import net.swofty.type.generic.gui.v2.StatefulView;
import net.swofty.type.generic.gui.v2.ViewConfiguration;
import net.swofty.type.generic.gui.v2.ViewLayout;
import net.swofty.type.generic.gui.v2.ViewSession;
import net.swofty.type.generic.gui.v2.context.ClickContext;
import net.swofty.type.generic.gui.v2.context.RawClickContext;
import net.swofty.type.generic.gui.v2.context.ViewContext;
import net.swofty.type.skyblockgeneric.collection.CustomCollectionAward;
import net.swofty.type.skyblockgeneric.data.SkyBlockDataHandler;
import net.swofty.type.skyblockgeneric.data.datapoints.DatapointQuiver;
import net.swofty.type.skyblockgeneric.event.actions.player.ActionPlayerChangeHypixelMenuDisplay;
import net.swofty.type.skyblockgeneric.item.SkyBlockItem;
import net.swofty.type.skyblockgeneric.item.updater.PlayerItemUpdater;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;

import java.util.Map;

public class GUIQuiver implements StatefulView<GUIQuiver.QuiverState> {
    private static final Map<CustomCollectionAward, Integer> SLOTS_PER_UPGRADE = Map.of(
            CustomCollectionAward.QUIVER, 18,
            CustomCollectionAward.QUIVER_UPGRADE_1, 9,
            CustomCollectionAward.QUIVER_UPGRADE_2, 9
    );

    @Override
    public ViewConfiguration<QuiverState> configuration() {
        return ViewConfiguration.translatable("gui_sbmenu.bags.quiver.title", InventoryType.CHEST_5_ROW);
    }

    @Override
    public QuiverState initialState() {
        return new QuiverState(0);
    }

    @Override
    public void layout(ViewLayout<QuiverState> layout, QuiverState state, ViewContext ctx) {
        Components.fill(layout);
        Components.close(layout, 40);
        Components.back(layout, 39, ctx);

        SkyBlockPlayer player = (SkyBlockPlayer) ctx.player();
        int amountOfSlots = getUnlockedSlots(player);
        int rawAmountOfSlots = 0;

        // Set up unlocked/locked slots
        for (Map.Entry<CustomCollectionAward, Integer> entry : SLOTS_PER_UPGRADE.entrySet()) {
            if (player.hasCustomCollectionAward(entry.getKey())) {
                rawAmountOfSlots += entry.getValue();
            } else {
                for (int i = 0; i < entry.getValue(); i++) {
                    int slotIndex = i + rawAmountOfSlots;
                    if (slotIndex < 36) {
                        layout.slot(slotIndex, (s, c) -> ItemStacks.item(Material.RED_STAINED_GLASS_PANE, 1,
                            Text.key("gui_sbmenu.bags.quiver.locked_slot"),
                            Text.keyLines("gui_sbmenu.bags.quiver.locked_slot.lore", entry.getKey().getDisplay())));
                    }
                }
                rawAmountOfSlots += entry.getValue();
            }
        }

        // Set up editable slots
        DatapointQuiver.PlayerQuiver quiver = player.getQuiver();
        for (int i = 0; i < amountOfSlots; i++) {
            int slotIndex = i;
            SkyBlockItem item = quiver.getInSlot(slotIndex);

            if (item == null) {
                layout.editable(slotIndex);
            } else {
                layout.editable(slotIndex, (s, c) -> PlayerItemUpdater.playerUpdate((SkyBlockPlayer) c.player(),
                        item.getItemStack()), null);
            }
        }
    }

    @Override
    public boolean onRawClick(RawClickContext<QuiverState> click, ViewContext ctx) {
        if (!click.inViewInventory()) return false;
        var player = (SkyBlockPlayer) click.player();
        var inventory = player.getInventory();
        int slot = click.slot();
        int unlocked = getUnlockedSlots(player);
        if (click.click() instanceof Click.Drag drag) {
            if (drag.slots().stream().noneMatch(target -> target >= 0 && target < unlocked)) return false;
        } else if (slot < 0 || slot >= unlocked) {
            return false;
        }
        ItemStack incoming = switch (click.click()) {
            case Click.Left _, Click.Right _, Click.LeftDrag _, Click.RightDrag _ -> inventory.getCursorItem();
            case Click.HotbarSwap swap -> inventory.getItemStack(swap.hotbarSlot());
            case Click.OffhandSwap _ -> inventory.getItemStack(PlayerInventoryUtils.OFFHAND_SLOT);
            default -> ItemStack.AIR;
        };
        if (canInsert(player, incoming)) return false;
        click.cancel();
        return true;
    }

    @Override
    public boolean onBottomClick(ClickContext<QuiverState> click, ViewContext ctx) {
        if (!(click.click() instanceof Click.LeftShift || click.click() instanceof Click.RightShift)) return true;
        var player = (SkyBlockPlayer) click.player();
        var inventory = player.getInventory();
        int slot = click.slot();
        return slot >= 0 && slot < inventory.getSize() && canInsert(player, inventory.getItemStack(slot));
    }

    private boolean canInsert(SkyBlockPlayer player, ItemStack item) {
        if (item.isAir() || item.material() == Material.ARROW || item.material() == Material.TIPPED_ARROW
                || item.material() == Material.SPECTRAL_ARROW
                || (SkyBlockItem.isSkyBlockItem(item) && DatapointQuiver.PlayerQuiver.isArrow(new SkyBlockItem(item)))) {
            return true;
        }
        player.sendMessage(Text.key("gui_sbmenu.bags.quiver.msg.cannot_put"));
        return false;
    }

    private SkyBlockItem readItem(ItemStack stack) {
        if (SkyBlockItem.isSkyBlockItem(stack)) return new SkyBlockItem(stack);
        if (stack.material() == Material.ARROW) return new SkyBlockItem(ItemType.FLINT_ARROW, stack.amount());
        var item = new SkyBlockItem(stack.material());
        item.setAmount(stack.amount());
        return item;
    }

    @Override
    public void onClose(QuiverState state, ViewContext ctx, ViewSession.CloseReason reason) {
        SkyBlockPlayer player = (SkyBlockPlayer) ctx.player();
        save(player, ctx.inventory(), getUnlockedSlots(player));
    }

    private int getUnlockedSlots(SkyBlockPlayer player) {
        int amountOfSlots = 0;
        for (Map.Entry<CustomCollectionAward, Integer> entry : SLOTS_PER_UPGRADE.entrySet()) {
            if (player.hasCustomCollectionAward(entry.getKey())) {
                amountOfSlots += entry.getValue();
            }
        }
        return amountOfSlots;
    }

    private void save(SkyBlockPlayer player, net.minestom.server.inventory.Inventory inventory, int slotToSaveUpTo) {
        DatapointQuiver.PlayerQuiver quiver = player.getQuiver();
        for (int i = 0; i < slotToSaveUpTo; i++) {
            ItemStack stack = inventory.getItemStack(i);
            SkyBlockItem item = stack.isAir() ? null : readItem(stack);
            if (item == null || item.isNA()) {
                quiver.getQuiverMap().remove(i);
            } else {
                quiver.getQuiverMap().put(i, item);
            }
        }
        player.getSkyblockDataHandler().get(SkyBlockDataHandler.Data.QUIVER, DatapointQuiver.class).setValue(quiver);
        ActionPlayerChangeHypixelMenuDisplay.runCheck(player);
    }

    public record QuiverState(int placeholder) {}
}
