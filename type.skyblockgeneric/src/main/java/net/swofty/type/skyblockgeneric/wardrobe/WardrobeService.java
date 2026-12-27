package net.swofty.type.skyblockgeneric.wardrobe;

import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.swofty.type.generic.user.categories.Rank;
import net.swofty.type.skyblockgeneric.data.SkyBlockDataHandler;
import net.swofty.type.skyblockgeneric.data.datapoints.DatapointWardrobe;
import net.swofty.type.skyblockgeneric.item.SkyBlockItem;
import net.swofty.type.skyblockgeneric.item.components.StandardItemComponent;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;

public final class WardrobeService {

    public static int rankSlots(Rank rank) {
        if (rank.isEqualOrHigherThan(Rank.MVP_PLUS)) return 18;
        if (rank.isEqualOrHigherThan(Rank.MVP)) return 13;
        if (rank.isEqualOrHigherThan(Rank.VIP_PLUS)) return 9;
        if (rank.isEqualOrHigherThan(Rank.VIP)) return 5;
        return 2;
    }

    public static boolean isUnlocked(int slot, Rank rank, DatapointWardrobe.WardrobeData data) {
        return slot >= 0 && slot < Math.min(data.getSets().length, rankSlots(rank) + data.getCommunitySlots());
    }

    public static boolean setEquippedSlot(SkyBlockPlayer player, int slot) {
        var datapoint = player.getSkyblockDataHandler().get(SkyBlockDataHandler.Data.WARDROBE, DatapointWardrobe.class);
        var data = datapoint.getValue();
        int previous = data.getEquippedSlot();
        if (slot != -1 && !isUnlocked(slot, player.getRank(), data)) return false;
        if (slot == previous) return true;

        var target = slot == -1 ? null : data.getSets()[slot];
        if (target != null && target.isEmpty()) return false;

        SkyBlockItem[] worn = player.getArmor();
        if (previous != -1) data.getSets()[previous].setPieces(worn);
        SkyBlockItem[] pieces = target == null ? new SkyBlockItem[4] : target.getPieces();
        if (target != null) {
            if (target.isComplete() && target.getFirstWorn() == 0) target.setFirstWorn(System.currentTimeMillis());
            target.setPieces(new SkyBlockItem[4]);
        }
        player.setHelmet(stack(pieces[0]));
        player.setChestplate(stack(pieces[1]));
        player.setLeggings(stack(pieces[2]));
        player.setBoots(stack(pieces[3]));
        data.setEquippedSlot(slot);
        if (previous == -1) {
            for (SkyBlockItem item : worn) player.addAndUpdateItem(item);
        }
        datapoint.setValue(data);
        return true;
    }

    private static ItemStack stack(SkyBlockItem item) {
        return item == null || item.isNA() ? ItemStack.AIR : item.getItemStack();
    }

    public static boolean accepts(int pieceIndex, SkyBlockItem item) {
        if (item == null || item.isNA()) return true;
        if (item.hasComponent(StandardItemComponent.class)
                && item.getComponent(StandardItemComponent.class).getType().isEquipment()) return false;
        Material material = item.getMaterial();
        String key = material.key().value();
        return switch (pieceIndex) {
            case 0 -> key.endsWith("_helmet") || material == Material.PLAYER_HEAD;
            case 1 -> key.endsWith("_chestplate") || material == Material.ELYTRA;
            case 2 -> key.endsWith("_leggings");
            case 3 -> key.endsWith("_boots");
            default -> false;
        };
    }
}
