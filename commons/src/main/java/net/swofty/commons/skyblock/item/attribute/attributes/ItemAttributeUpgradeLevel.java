package net.swofty.commons.skyblock.item.attribute.attributes;

import net.swofty.commons.skyblock.item.attribute.ItemAttribute;
import net.swofty.commons.skyblock.statistics.ItemStatistics;
import org.jetbrains.annotations.Nullable;

public class ItemAttributeUpgradeLevel extends ItemAttribute<Integer> {
    @Override
    public String getKey() {
        return "upgrade_level";
    }

    @Override
    public Integer getDefaultValue(@Nullable ItemStatistics defaultStatistics) {
        return 0;
    }

    @Override
    public Integer loadFromString(String string) {
        try {
            return Math.max(0, Integer.parseInt(string));
        } catch (NumberFormatException ignored) {
            return 0;
        }
    }

    @Override
    public String saveIntoString() {
        return String.valueOf(Math.max(0, getValue()));
    }
}
