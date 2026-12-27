package net.swofty.commons.skyblock.item.attribute.attributes;

import net.minestom.server.tag.Tag;
import net.swofty.commons.skyblock.item.attribute.ItemAttribute;
import net.swofty.commons.skyblock.statistics.ItemStatistics;
import org.jetbrains.annotations.Nullable;

public class ItemAttributeBowKills extends ItemAttribute<Long> {
    public static final String KEY = "bow_kills";
    public static final Tag<String> TAG = Tag.String(KEY).defaultValue("0");

    @Override
    public String getKey() {
        return KEY;
    }

    @Override
    public Long getDefaultValue(@Nullable ItemStatistics defaultStatistics) {
        return 0L;
    }

    @Override
    public Long loadFromString(String string) {
        return Long.parseLong(string);
    }

    @Override
    public String saveIntoString() {
        return String.valueOf(getValue());
    }
}
