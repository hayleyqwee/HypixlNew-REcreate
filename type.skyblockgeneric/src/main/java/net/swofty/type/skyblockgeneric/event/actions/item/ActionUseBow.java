package net.swofty.type.skyblockgeneric.event.actions.item;

import net.minestom.server.coordinate.Pos;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.entity.GameMode;
import net.minestom.server.entity.PlayerHand;
import net.minestom.server.event.item.PlayerCancelItemUseEvent;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.property.ServerProperties;
import net.minestom.server.tag.Tag;
import net.swofty.commons.skyblock.item.ItemType;
import net.swofty.commons.skyblock.item.attribute.attributes.ItemAttributeBowKills;
import net.swofty.type.generic.event.EventNodes;
import net.swofty.type.generic.event.HypixelEventClass;
import net.swofty.type.generic.event.phase.EventPhase;
import net.swofty.type.generic.event.phase.PhasedEvent;
import net.swofty.type.skyblockgeneric.entity.ArrowEntityImpl;
import net.swofty.type.skyblockgeneric.item.SkyBlockItem;
import net.swofty.type.skyblockgeneric.item.components.ItemRequirementsComponent;
import net.swofty.type.skyblockgeneric.item.handlers.bow.BowRegistry;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;

import java.util.UUID;

public class ActionUseBow implements HypixelEventClass {
    private static final double MIN_POWER = 0.1;
    private static final Tag<String> TRACKED_ID = Tag.String("unique-tracked-id");
    private static final Tag<String> ITEM_TYPE = Tag.String("item_type");

    @PhasedEvent(node = EventNodes.PLAYER, requireDataLoaded = true, phase = EventPhase.GAMEPLAY)
    public void run(PlayerCancelItemUseEvent event) {
        SkyBlockPlayer player = (SkyBlockPlayer) event.getPlayer();
        SkyBlockItem item = new SkyBlockItem(event.getItemStack());
        if (item.getItemStack().material() != Material.BOW) return;
        if (ActionUseShortBow.isShortbow(item)) return;
        if (item.hasComponent(ItemRequirementsComponent.class)
                && !item.getComponent(ItemRequirementsComponent.class).ensureCanUse(player)) return;

        double power = getBowPower(event.getUseDuration());
        if (power < MIN_POWER) return;

        shootWithSpread(player, item, power, event.getHand());
        player.getInventory().update();
    }

    public static void shootWithSpread(SkyBlockPlayer player, SkyBlockItem bowItem, double power) {
        shootWithSpread(player, bowItem, power, PlayerHand.MAIN);
    }

    private static void shootWithSpread(SkyBlockPlayer player, SkyBlockItem bowItem, double power, PlayerHand hand) {
        SkyBlockItem arrow = player.getAndConsumeArrow();
        if (arrow == null) {
            if (player.getGameMode() == GameMode.CREATIVE) {
                arrow = new SkyBlockItem(ItemType.FLINT_ARROW);
            } else {
                player.sendMessage("<c>You don't have any arrows!");
                return;
            }
        }
        ItemType t = bowItem.getAttributeHandler().getPotentialType();
        String hurricaneBowId = null;
        float[] yawOffsets;
        if (t == ItemType.HURRICANE_BOW) {
            long kills = ((ItemAttributeBowKills) bowItem.getAttribute(ItemAttributeBowKills.KEY)).getValue();
            yawOffsets = hurricaneSpread(kills);
            hurricaneBowId = bowItem.getAttributeHandler().getUniqueTrackedID();
            if (hurricaneBowId == null) {
                ItemStack held = player.getItemInHand(hand);
                if (ItemType.HURRICANE_BOW.name().equals(held.getTag(ITEM_TYPE))) {
                    hurricaneBowId = UUID.randomUUID().toString();
                    player.setItemInHand(hand, held.withTag(TRACKED_ID, hurricaneBowId));
                }
            }
        } else {
            yawOffsets = (t == ItemType.RUNAANS_BOW || t == ItemType.TERMINATOR)
                    ? new float[]{0f, -8f, 8f} : new float[]{0f};
        }
        Pos spawn = player.getPosition().add(0, player.getEyeHeight() - 0.1, 0);
        UUID terminatorProfile = t == ItemType.TERMINATOR
                ? player.getSkyblockDataHandler().getCurrentProfileId() : null;
        for (float yawOff : yawOffsets) {
            ArrowEntityImpl e = new ArrowEntityImpl(player, arrow, hurricaneBowId, t == ItemType.JUJU_SHORTBOW,
                    t == ItemType.RUNAANS_BOW && yawOff != 0, terminatorProfile);
            Vec vel = BowRegistry.calculateArrowVelocity(player.getPosition().pitch(), player.getPosition().yaw() + yawOff, power);
            e.setVelocity(vel);
            e.setInstance(player.getInstance(), spawn);
        }
    }

    private static float[] hurricaneSpread(long kills) {
        if (kills >= 250) return new float[]{0f, -7.5f, 7.5f, -15f, 15f};
        if (kills >= 100) return new float[]{0f, -7.5f, 7.5f, -15f};
        if (kills >= 50) return new float[]{0f, -7.5f, 7.5f};
        if (kills >= 20) return new float[]{0f, -7.5f};
        return new float[]{0f};
    }

    public static void creditHurricaneKill(SkyBlockPlayer player, String bowId) {
        var inventory = player.getInventory();
        ItemStack[] stacks = inventory.getItemStacks();
        for (int slot = 0; slot < stacks.length; slot++) {
            ItemStack stack = stacks[slot];
            if (ItemType.HURRICANE_BOW.name().equals(stack.getTag(ITEM_TYPE)) && bowId.equals(stack.getTag(TRACKED_ID))) {
                long kills = Long.parseLong(stack.getTag(ItemAttributeBowKills.TAG));
                inventory.setItemStack(slot, stack.withTag(ItemAttributeBowKills.TAG, Long.toString(kills + 1)));
                return;
            }
        }
    }

    public static double getBowPower(long ticks) {
        double seconds = ticks / (double) ServerProperties.SERVER_TICKS_PER_SECOND.get();
        double power = (seconds * seconds + seconds * 2.0) / 3.0;
        return Math.min(power, 1.0);
    }
}
