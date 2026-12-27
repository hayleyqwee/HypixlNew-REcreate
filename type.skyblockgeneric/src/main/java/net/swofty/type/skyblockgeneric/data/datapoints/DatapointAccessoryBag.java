package net.swofty.type.skyblockgeneric.data.datapoints;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import net.swofty.commons.skyblock.item.ItemType;
import net.swofty.commons.skyblock.item.Rarity;
import net.swofty.commons.skyblock.item.UnderstandableSkyBlockItem;
import net.swofty.commons.skyblock.item.attribute.attributes.ItemAttributeStatistics;
import net.swofty.commons.protocol.Serializer;
import net.swofty.type.skyblockgeneric.data.SkyBlockDatapoint;
import net.swofty.type.skyblockgeneric.item.SkyBlockItem;
import net.swofty.type.skyblockgeneric.item.TieredTalismansRegistry;
import org.jetbrains.annotations.Nullable;
import org.json.JSONObject;
import org.json.JSONArray;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class DatapointAccessoryBag extends SkyBlockDatapoint<DatapointAccessoryBag.PlayerAccessoryBag> {
    public static Serializer<DatapointAccessoryBag.PlayerAccessoryBag> serializer = new Serializer<>() {
        @Override
        public String serialize(DatapointAccessoryBag.PlayerAccessoryBag value) {
            JSONObject serialized = new JSONObject();
            serialized.put("discoveredAccessories", new JSONArray(value.getDiscoveredAccessories().stream().map(Enum::name).toList()));
            serialized.put("jacobus", new JSONObject()
                    .put("upgrades", value.getJacobusUpgrades())
                    .put("registerClaimed", value.isJacobusRegisterClaimed()));

            for (Map.Entry<Integer, SkyBlockItem> entry : value.getAccessoryMap().entrySet()) {
                serialized.put(String.valueOf(entry.getKey()),
                        entry.getValue().toUnderstandable().serialize());
            }

            return serialized.toString();
        }

        @Override
        public DatapointAccessoryBag.PlayerAccessoryBag deserialize(String json) {
            JSONObject obj = new JSONObject(json);
            Map<Integer, SkyBlockItem> map = new HashMap<>();
            List<ItemType> discoveredAccessories = new ArrayList<>();

            for (String key : obj.keySet()) {
                if (key.equals("discoveredAccessories") || key.equals("jacobus")) {
                    continue;
                }

                SkyBlockItem item = new SkyBlockItem(UnderstandableSkyBlockItem.deserialize(obj.getString(key)));
                if (TieredTalismansRegistry.getTieredTalisman(item.getAttributeHandler().getPotentialType())
                        == TieredTalismansRegistry.ABICASES && item.getAttributeHandler().getRarity() == Rarity.COMMON) {
                    item.getAttributeHandler().setRarity(Rarity.RARE);
                    ((ItemAttributeStatistics) item.getAttribute("statistics"))
                            .setValue(item.getConfig().getDefaultStatistics().clone());
                }
                map.put(Integer.parseInt(key), item);
            }

            JSONArray discovered = obj.optJSONArray("discoveredAccessories");
            if (discovered == null && obj.opt("discoveredAccessories") instanceof String saved && saved.startsWith("[")) {
                discovered = new JSONArray(saved);
            }
            if (discovered != null) {
                for (Object entry : discovered) {
                    ItemType type = ItemType.get(entry.toString());
                    if (type != null && !discoveredAccessories.contains(type)) discoveredAccessories.add(type);
                }
            }
            for (SkyBlockItem accessory : map.values()) {
                ItemType type = accessory.getAttributeHandler().getPotentialType();
                if (type != null && !discoveredAccessories.contains(type)) discoveredAccessories.add(type);
            }

            PlayerAccessoryBag bag = new PlayerAccessoryBag(map, discoveredAccessories);
            JSONObject jacobus = obj.optJSONObject("jacobus");
            if (jacobus != null) {
                bag.setJacobusUpgrades(jacobus.optInt("upgrades", 0));
                bag.setJacobusRegisterClaimed(jacobus.optBoolean("registerClaimed", false));
            }
            return bag;
        }

        @Override
        public DatapointAccessoryBag.PlayerAccessoryBag clone(DatapointAccessoryBag.PlayerAccessoryBag value) {
            return deserialize(serialize(value));
        }
    };

    public DatapointAccessoryBag(String key, DatapointAccessoryBag.PlayerAccessoryBag value) {
        super(key, value, serializer);
    }

    public DatapointAccessoryBag(String key) {
        super(key, new DatapointAccessoryBag.PlayerAccessoryBag(), serializer);
    }

    @Getter
    @Setter
    @AllArgsConstructor
    @NoArgsConstructor
    public static class PlayerAccessoryBag {
        private Map<Integer, SkyBlockItem> accessoryMap = new HashMap<>();
        private List<ItemType> discoveredAccessories = new ArrayList<>();
        private int jacobusUpgrades;
        private boolean jacobusRegisterClaimed;

        public PlayerAccessoryBag(Map<Integer, SkyBlockItem> accessoryMap, List<ItemType> discoveredAccessories) {
            this.accessoryMap = accessoryMap;
            this.discoveredAccessories = discoveredAccessories;
        }

        public @Nullable SkyBlockItem getInSlot(int slot) {
            return accessoryMap.get(slot);
        }

        public List<SkyBlockItem> getAllAccessories() {
            return List.copyOf(accessoryMap.values());
        }

        public List<SkyBlockItem> getUniqueAccessories() {
            return getUniqueAccessories(getAllAccessories());
        }

        public static List<SkyBlockItem> getUniqueAccessories(List<SkyBlockItem> accessories) {
            Map<Object, SkyBlockItem> selected = new LinkedHashMap<>();
            for (SkyBlockItem accessory : accessories) {
                if (accessory == null || accessory.isAir()) continue;
                ItemType itemType = accessory.getAttributeHandler().getPotentialType();
                TieredTalismansRegistry talismanGroup = TieredTalismansRegistry.getTieredTalisman(itemType);
                Object key = talismanGroup != null && (talismanGroup.isTiered()
                        || talismanGroup == TieredTalismansRegistry.ABICASES) ? talismanGroup : itemType;
                SkyBlockItem currentBest = selected.get(key);
                int newTier = TieredTalismansRegistry.getTier(itemType);
                int currentTier = currentBest == null ? -1
                        : TieredTalismansRegistry.getTier(currentBest.getAttributeHandler().getPotentialType());
                if (currentBest == null || newTier > currentTier || (newTier == currentTier
                        && effectiveRarity(accessory).ordinal() > effectiveRarity(currentBest).ordinal()))
                    selected.put(key, accessory);
            }
            return List.copyOf(selected.values());
        }

        private static Rarity effectiveRarity(SkyBlockItem item) {
            var attributes = item.getAttributeHandler();
            return attributes.isRecombobulated() ? attributes.getRarity().upgrade() : attributes.getRarity();
        }

        public List<SkyBlockItem> getUniqueAccessories(Rarity rarity) {
            List<SkyBlockItem> talismans = new ArrayList<>(List.of());
            for (SkyBlockItem item : getUniqueAccessories()) {
                if (rarity == effectiveRarity(item)) {
                    talismans.add(item);
                }
            }
            return talismans;
        }

        public void addDiscoveredAccessory(ItemType type) {
            if (discoveredAccessories.contains(type)) return;
            discoveredAccessories.add(type);
        }

        public boolean hasDiscoveredAccessory(ItemType type) {
            return discoveredAccessories.contains(type);
        }

        public void removeFromSlot(int slot) {
            accessoryMap.remove(slot);
        }

        public void setInSlot(int slot, SkyBlockItem item) {
            accessoryMap.put(slot, item);
        }
    }
}
