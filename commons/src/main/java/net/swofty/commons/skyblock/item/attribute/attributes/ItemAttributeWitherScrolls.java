package net.swofty.commons.skyblock.item.attribute.attributes;

import net.swofty.commons.skyblock.item.ItemType;
import net.swofty.commons.skyblock.item.attribute.ItemAttribute;
import net.swofty.commons.skyblock.statistics.ItemStatistics;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.List;

public class ItemAttributeWitherScrolls extends ItemAttribute<List<ItemType>> {
    public static boolean isWitherScroll(@Nullable ItemType type) {
        return type == ItemType.IMPLOSION_SCROLL || type == ItemType.SHADOW_WARP_SCROLL
                || type == ItemType.WITHER_SHIELD_SCROLL;
    }

    public static boolean isWitherBlade(@Nullable ItemType type) {
        return type == ItemType.NECRON_BLADE || type == ItemType.HYPERION || type == ItemType.ASTRAEA
                || type == ItemType.SCYLLA || type == ItemType.VALKYRIE;
    }

    @Override
    public String getKey() {
        return "ability_scroll";
    }

    @Override
    public List<ItemType> getDefaultValue(@Nullable ItemStatistics defaultStatistics) {
        return List.of();
    }

    @Override
    public List<ItemType> loadFromString(String string) {
        if (string.isEmpty()) return List.of();
        return Arrays.stream(string.split(","))
                .map(ItemType::get)
                .filter(ItemAttributeWitherScrolls::isWitherScroll)
                .distinct()
                .toList();
    }

    @Override
    public String saveIntoString() {
        if (value.isEmpty()) return "";
        return String.join(",", value.stream().map(ItemType::name).toList());
    }
}
