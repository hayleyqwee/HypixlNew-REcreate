package net.swofty.type.skyblockgeneric.event.actions.item;

import net.minestom.server.event.player.PlayerMoveEvent;
import net.minestom.server.instance.EntityTracker;
import net.swofty.commons.skyblock.item.ItemType;
import net.swofty.type.generic.entity.drop.ItemDropPhysics;
import net.swofty.type.generic.entity.drop.ItemPickup;
import net.swofty.type.generic.event.EventNodes;
import net.swofty.type.generic.event.HypixelEventClass;
import net.swofty.type.generic.event.phase.EventPhase;
import net.swofty.type.generic.event.phase.PhasedEvent;
import net.swofty.type.skyblockgeneric.entity.DroppedItemEntityImpl;
import net.swofty.type.skyblockgeneric.item.SkyBlockItem;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;

public class ActionPlayerItemPickup implements HypixelEventClass {

    @PhasedEvent(node = EventNodes.PLAYER, requireDataLoaded = true, phase = EventPhase.GAMEPLAY)
    public void run(PlayerMoveEvent event) {
        final SkyBlockPlayer player = (SkyBlockPlayer) event.getPlayer();
        final var instance = player.getInstance();
        if (instance == null) return;

        instance.getEntityTracker().nearbyEntities(player.getPosition(), ItemDropPhysics.PICKUP_SCAN_RANGE,
                EntityTracker.Target.ITEMS, entity -> {
                    if (!(entity instanceof DroppedItemEntityImpl item)) return;
                    if (item.isRemoved() || !item.isPickable() || !item.canPickUp(player)) return;
                    if (!ItemPickup.isWithinRange(player, item)) return;

                    SkyBlockItem dropped = item.getItem();
                    int amount = dropped.getAmount();

                    ItemPickup.sendCollectPacket(player, item, amount);
                    ItemPickup.playPickupSound(player);

                    ItemType type = dropped.getAttributeHandler().getPotentialType();
                    if (player.canInsertItemIntoSacks(type, amount)) {
                        player.getSackItems().increase(type, amount);
                    } else {
                        player.addAndUpdateItem(dropped);
                    }
                    item.remove();
                });
    }
}
