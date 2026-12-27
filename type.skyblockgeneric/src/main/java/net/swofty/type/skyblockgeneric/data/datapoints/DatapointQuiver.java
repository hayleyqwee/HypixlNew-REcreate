package net.swofty.type.skyblockgeneric.data.datapoints;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import net.minestom.server.item.Material;
import net.swofty.commons.skyblock.item.ItemType;
import net.swofty.commons.skyblock.item.UnderstandableSkyBlockItem;
import net.swofty.commons.protocol.Serializer;
import net.swofty.commons.skyblock.statistics.ItemStatistic;
import net.swofty.type.skyblockgeneric.data.SkyBlockDatapoint;
import net.swofty.type.skyblockgeneric.item.SkyBlockItem;
import net.swofty.type.skyblockgeneric.item.components.ArrowComponent;
import org.jetbrains.annotations.Nullable;
import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

public class DatapointQuiver extends SkyBlockDatapoint<DatapointQuiver.PlayerQuiver> {
    public static Serializer<PlayerQuiver> serializer = new Serializer<>() {
        @Override
        public String serialize(PlayerQuiver value) {
            Map<String, String> serialized = new HashMap<>();

            for (Map.Entry<Integer, SkyBlockItem> entry : value.getQuiverMap().entrySet()) {
                if (!PlayerQuiver.isStoredItem(entry.getValue())) continue;
                serialized.put(
                        String.valueOf(entry.getKey()),
                        entry.getValue().toUnderstandable().serialize()
                );
            }
            return new JSONObject(serialized).toString();
        }

        @Override
        public PlayerQuiver deserialize(String json) {
            JSONObject obj = new JSONObject(json);
            Map<Integer, SkyBlockItem> map = new HashMap<>();

            for (String key : obj.keySet()) {
                if (obj.isNull(key)) continue;
                map.put(Integer.parseInt(key),
                        new SkyBlockItem(UnderstandableSkyBlockItem.deserialize(obj.getString(key))));
            }

            return new PlayerQuiver(map);
        }

        @Override
        public PlayerQuiver clone(PlayerQuiver value) {
            return deserialize(serialize(value));
        }
    };

    public DatapointQuiver(String key, PlayerQuiver value) {
        super(key, value, serializer);
    }

    public DatapointQuiver(String key) {
        super(key, new PlayerQuiver(), serializer);
    }

    @Getter
    @Setter
    @AllArgsConstructor
    @NoArgsConstructor
    public static class PlayerQuiver {
        private Map<Integer, SkyBlockItem> quiverMap = new HashMap<>();
        public static boolean isArrow(@Nullable SkyBlockItem item) {
            if (!isStoredItem(item)) return false;
            Material material = item.getMaterial();
            return item.hasComponent(ArrowComponent.class) || material == Material.ARROW
                    || material == Material.TIPPED_ARROW || material == Material.SPECTRAL_ARROW;
        }

        private static boolean isStoredItem(@Nullable SkyBlockItem item) {
            return item != null && item.getAmount() > 0 && !item.isNA() && !item.isAir();
        }

        private int getFirstFilledSlot() {
            int first = Integer.MAX_VALUE;
            for (var entry : quiverMap.entrySet()) {
                if (isStoredItem(entry.getValue()) && entry.getKey() < first) first = entry.getKey();
            }
            return first == Integer.MAX_VALUE ? -1 : first;
        }

        public @Nullable SkyBlockItem getFirstItemInQuiver() {
            return quiverMap.get(getFirstFilledSlot());
        }

        public @Nullable SkyBlockItem getInSlot(int slot) {
            return quiverMap.get(slot);
        }

        public void setFirstItemInQuiver(SkyBlockItem item) {
            int slot = getFirstFilledSlot();
            if (isStoredItem(item)) quiverMap.put(slot == -1 ? 0 : slot, item);
            else quiverMap.remove(slot);
        }

        private @Nullable Map.Entry<Integer, SkyBlockItem> getActiveArrowEntry() {
            Map.Entry<Integer, SkyBlockItem> best = null;
            double bestDamage = 0;
            for (var entry : quiverMap.entrySet()) {
                SkyBlockItem item = entry.getValue();
                if (!isArrow(item)) continue;
                double damage = item.getAttributeHandler().getStatistics().getOverall(ItemStatistic.DAMAGE);
                if (best == null || damage > bestDamage || (damage == bestDamage && entry.getKey() < best.getKey())) {
                    best = entry;
                    bestDamage = damage;
                }
            }
            return best;
        }

        public @Nullable SkyBlockItem getActiveArrow() {
            var entry = getActiveArrowEntry();
            return entry == null ? null : entry.getValue();
        }

        public @Nullable SkyBlockItem consumeArrow() {
            var entry = getActiveArrowEntry();
            if (entry == null) return null;

            SkyBlockItem stored = entry.getValue();
            SkyBlockItem fired = stored.clone();
            fired.setAmount(1);
            if (stored.getAmount() == 1) quiverMap.remove(entry.getKey());
            else stored.setAmount(stored.getAmount() - 1);
            return fired;
        }

        public static @Nullable ItemType getArrowType(SkyBlockItem arrow) {
            ItemType type = arrow.getAttributeHandler().getPotentialType();
            return type == null && arrow.getMaterial() == Material.ARROW ? ItemType.FLINT_ARROW : type;
        }

        public boolean isEmpty() {
            return getFirstItemInQuiver() == null;
        }

        public Integer getAmountOfArrows(ItemType arrowType) {
            int amount = 0;
            for (SkyBlockItem item : quiverMap.values()) {
                if (isArrow(item) && getArrowType(item) == arrowType) {
                    amount += item.getAmount();
                }
            }
            return amount;
        }

        public int getArrowCount(SkyBlockItem arrow) {
            ItemType type = getArrowType(arrow);
            if (type != null) return getAmountOfArrows(type);

            int amount = 0;
            for (SkyBlockItem item : quiverMap.values()) {
                if (isArrow(item) && item.getMaterial() == arrow.getMaterial()) amount += item.getAmount();
            }
            return amount;
        }
    }
}
