package net.swofty.type.skyblockgeneric.collection;

import lombok.Getter;
import net.swofty.commons.skyblock.item.ItemType;
import net.swofty.type.skyblockgeneric.user.ProfileMode;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.stream.Collectors;

@Getter
public enum CollectionCategories {
    FARMING("Farming"),
    MINING("Mining"),
    COMBAT("Combat"),
    FORAGING("Foraging"),
    FISHING("Fishing"),
    BOSS("Boss"),
    STRANDED("Stranded"),
    ;

    private final String file;
    private volatile CollectionCategory category;

    CollectionCategories(String file) {
        this.file = file;
    }

    public CollectionCategory getCategory() {
        if (category == null) {
            category = CollectionLoader.loadFromFile(file);
        }
        return category;
    }

    public static @Nullable CollectionCategory getCategory(ItemType type) {
        return getCategory(type, ProfileMode.CLASSIC);
    }

    private static class Index {
        static final EnumMap<ItemType, CollectionCategories> BY_ITEM = new EnumMap<>(ItemType.class);

        static {
            for (var category : values()) {
                var loaded = category.getCategory();
                if (loaded == null) continue;
                for (var entry : loaded.getCollections()) {
                    BY_ITEM.putIfAbsent(entry.type(), category);
                }
            }
        }
    }

    public static @Nullable CollectionCategory getCategory(ItemType type, ProfileMode mode) {
        var category = Index.BY_ITEM.get(type);
        return category != null && isAvailable(mode, category) ? category.getCategory() : null;
    }

    public static ArrayList<CollectionCategory> getCategories() {
        return getCategories(ProfileMode.CLASSIC);
    }

    public static ArrayList<CollectionCategory> getCategories(ProfileMode mode) {
        return Arrays.stream(values())
                .filter(category -> isAvailable(mode, category))
                .map(CollectionCategories::getCategory)
                .collect(Collectors.toCollection(ArrayList::new));
    }

    public static boolean isAvailable(ProfileMode mode, CollectionCategories category) {
        return mode == ProfileMode.STRANDED || category != STRANDED;
    }
}
