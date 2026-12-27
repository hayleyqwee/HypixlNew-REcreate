package net.swofty.type.skyblockgeneric.data.datapoints;

import lombok.Getter;
import lombok.Setter;
import net.swofty.commons.protocol.Serializer;
import net.swofty.commons.protocol.serializers.UnderstandableSkyBlockItemSerializer;
import net.swofty.type.skyblockgeneric.data.SkyBlockDatapoint;
import net.swofty.type.skyblockgeneric.item.SkyBlockItem;
import org.json.JSONArray;
import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class DatapointLoadouts extends SkyBlockDatapoint<DatapointLoadouts.LoadoutsData> {
    public static final int LOADOUT_COUNT = 36;
    public static final int EQUIPMENT_SET_COUNT = 18;
    public static final int TREE_SLOT_COUNT = 5;
    public static final int TUNING_TEMPLATE_COUNT = 8;

    private static final Serializer<LoadoutsData> SERIALIZER = new Serializer<>() {
        @Override
        public String serialize(LoadoutsData value) {
            JSONArray loadouts = new JSONArray();
            for (Loadout loadout : value.loadouts) loadouts.put(loadout.toJson());
            JSONArray equipmentSets = new JSONArray();
            for (EquipmentSet set : value.equipmentSets) equipmentSets.put(set.toJson());
            JSONArray tuningTemplates = new JSONArray();
            for (Map<String, Integer> template : value.tuningTemplates) tuningTemplates.put(new JSONObject(template));
            return new JSONObject()
                    .put("equipped", value.equipped)
                    .put("loadouts", loadouts)
                    .put("equipmentSets", equipmentSets)
                    .put("equippedEquipmentSets", new JSONArray(value.equippedEquipmentSets))
                    .put("hotmNames", new JSONArray(value.hotmNames))
                    .put("hotfNames", new JSONArray(value.hotfNames))
                    .put("activeHotmSlot", value.activeHotmSlot)
                    .put("activeHotfSlot", value.activeHotfSlot)
                    .put("accessoryPower", value.accessoryPower)
                    .put("learnedPowers", new JSONArray(value.learnedPowers))
                    .put("tuningDistribution", new JSONObject(value.tuningDistribution))
                    .put("tuningTemplates", tuningTemplates)
                    .put("unlockedTuningTemplates", new JSONArray(value.unlockedTuningTemplates))
                    .put("lastHotmSwap", value.lastHotmSwap)
                    .put("lastHotfSwap", value.lastHotfSwap)
                    .toString();
        }

        @Override
        public LoadoutsData deserialize(String serialized) {
            LoadoutsData data = new LoadoutsData();
            if (serialized == null || serialized.isBlank()) return data;
            JSONObject json = new JSONObject(serialized);
            data.equipped = json.optInt("equipped", -1);
            JSONArray loadouts = json.optJSONArray("loadouts");
            if (loadouts != null) {
                for (int i = 0; i < Math.min(LOADOUT_COUNT, loadouts.length()); i++) {
                    data.loadouts[i] = Loadout.fromJson(loadouts.getJSONObject(i), i);
                }
            }
            JSONArray equipmentSets = json.optJSONArray("equipmentSets");
            if (equipmentSets != null) {
                for (int i = 0; i < Math.min(EQUIPMENT_SET_COUNT, equipmentSets.length()); i++) {
                    data.equipmentSets[i] = EquipmentSet.fromJson(equipmentSets.getJSONObject(i));
                }
            }
            readEquipmentSlots(json.optJSONArray("equippedEquipmentSets"), data.equippedEquipmentSets);
            readNames(json.optJSONArray("hotmNames"), data.hotmNames, "Heart of the Mountain");
            readNames(json.optJSONArray("hotfNames"), data.hotfNames, "Heart of the Forest");
            data.activeHotmSlot = Math.clamp(json.optInt("activeHotmSlot", 0), 0, TREE_SLOT_COUNT - 1);
            data.activeHotfSlot = Math.clamp(json.optInt("activeHotfSlot", 0), 0, TREE_SLOT_COUNT - 1);
            data.accessoryPower = json.optString("accessoryPower", "FORTUITOUS");
            JSONArray learnedPowers = json.optJSONArray("learnedPowers");
            if (learnedPowers != null) {
                for (int i = 0; i < learnedPowers.length(); i++) {
                    String power = learnedPowers.optString(i, "");
                    if (!power.isBlank()) data.learnedPowers.add(power);
                }
            }
            data.tuningDistribution = readTuning(json.optJSONObject("tuningDistribution"));
            if (data.tuningDistribution.isEmpty()) {
                int legacyTuning = Math.max(0, json.optInt("tuningIntelligence", 0));
                if (legacyTuning > 0) data.tuningDistribution.put("INTELLIGENCE", legacyTuning);
            }
            data.lastHotmSwap = json.optLong("lastHotmSwap", 0);
            data.lastHotfSwap = json.optLong("lastHotfSwap", 0);
            JSONArray templates = json.optJSONArray("tuningTemplates");
            if (templates != null) {
                for (int i = 0; i < Math.min(TUNING_TEMPLATE_COUNT, templates.length()); i++) {
                    data.tuningTemplates.set(i, readTuning(templates.optJSONObject(i)));
                }
            }
            JSONArray unlocked = json.optJSONArray("unlockedTuningTemplates");
            if (unlocked != null) {
                for (int i = 0; i < unlocked.length(); i++) {
                    int index = unlocked.optInt(i, -1);
                    if (index >= 0 && index < TUNING_TEMPLATE_COUNT) data.unlockedTuningTemplates.add(index);
                }
            }
            return data;
        }

        @Override
        public LoadoutsData clone(LoadoutsData value) {
            return deserialize(serialize(value));
        }
    };

    public DatapointLoadouts(String key) {
        super(key, new LoadoutsData(), SERIALIZER);
    }

    private static void readEquipmentSlots(JSONArray array, int[] slots) {
        if (array == null) return;
        for (int i = 0; i < slots.length; i++) {
            int slot = array.optInt(i, -1);
            if (slot >= 0 && slot < EQUIPMENT_SET_COUNT) slots[i] = slot;
        }
    }

    private static void readNames(JSONArray source, String[] target, String prefix) {
        if (source == null) return;
        for (int i = 0; i < Math.min(target.length, source.length()); i++) {
            String name = source.optString(i, "").trim();
            if (!name.isEmpty()) target[i] = name;
        }
    }

    @Getter
    @Setter
    public static class LoadoutsData {
        private Loadout[] loadouts = new Loadout[LOADOUT_COUNT];
        private EquipmentSet[] equipmentSets = new EquipmentSet[EQUIPMENT_SET_COUNT];
        private final int[] equippedEquipmentSets = {-1, -1, -1, -1};
        private String[] hotmNames = defaultNames("Heart of the Mountain");
        private String[] hotfNames = defaultNames("Heart of the Forest");
        private int equipped = -1;
        private int activeHotmSlot;
        private int activeHotfSlot;
        private String accessoryPower = "FORTUITOUS";
        private Set<String> learnedPowers = new HashSet<>();
        private Map<String, Integer> tuningDistribution = new HashMap<>();
        private List<Map<String, Integer>> tuningTemplates = new ArrayList<>();
        private Set<Integer> unlockedTuningTemplates = new HashSet<>(Set.of(0));
        private long lastHotmSwap;
        private long lastHotfSwap;

        public LoadoutsData() {
            for (int i = 0; i < loadouts.length; i++) loadouts[i] = new Loadout("Loadout " + (i + 1));
            for (int i = 0; i < equipmentSets.length; i++) equipmentSets[i] = new EquipmentSet();
            for (int i = 0; i < TUNING_TEMPLATE_COUNT; i++) tuningTemplates.add(new HashMap<>());
        }

        public int getTuningIntelligence() {
            return tuningDistribution.getOrDefault("INTELLIGENCE", 0);
        }

        public void setTuningIntelligence(int value) {
            if (value <= 0) tuningDistribution.remove("INTELLIGENCE");
            else tuningDistribution.put("INTELLIGENCE", value);
        }

        private static String[] defaultNames(String prefix) {
            String[] names = new String[TREE_SLOT_COUNT];
            for (int i = 0; i < names.length; i++) names[i] = prefix + " " + (i + 1);
            return names;
        }
    }

    @Getter
    @Setter
    public static class Loadout {
        private String name;
        private SkyBlockItem[] armor = new SkyBlockItem[4];
        private SkyBlockItem[] equipment = new SkyBlockItem[4];
        private final int[] equipmentSlots = {-1, -1, -1, -1};
        private int armorSet = -1;
        private String petType;
        private String petId;
        private int hotmSlot = -1;
        private int hotfSlot = -1;
        private String accessoryPower = "FORTUITOUS";
        private Map<String, Integer> tuningDistribution = new HashMap<>();

        public Loadout(String name) {
            this.name = name;
        }

        public void setPet(SkyBlockItem pet) {
            petType = pet == null ? null : pet.getAttributeHandler().getPotentialType().name();
            petId = pet == null ? null : pet.getAttributeHandler().getUniqueTrackedID();
        }

        public boolean isEmpty() {
            if (armorSet >= 0) return false;
            for (int slot : equipmentSlots) if (slot >= 0) return false;
            return petType == null && hotmSlot < 0 && hotfSlot < 0 && tuningDistribution.values().stream().mapToInt(Integer::intValue).sum() == 0
                    && "FORTUITOUS".equals(accessoryPower);
        }

        private JSONObject toJson() {
            return new JSONObject()
                    .put("name", name)
                    .put("armor", items(armor))
                    .put("equipment", items(equipment))
                    .put("equipmentSlots", new JSONArray(equipmentSlots))
                    .put("armorSet", armorSet)
                    .put("petType", petType == null ? JSONObject.NULL : petType)
                    .put("petId", petId == null ? JSONObject.NULL : petId)
                    .put("hotmSlot", hotmSlot)
                    .put("hotfSlot", hotfSlot)
                    .put("accessoryPower", accessoryPower)
                    .put("tuningDistribution", new JSONObject(tuningDistribution));
        }

        private static Loadout fromJson(JSONObject json, int index) {
            Loadout loadout = new Loadout(json.optString("name", "Loadout " + (index + 1)));
            loadout.equipment = readItems(json.optJSONArray("equipment"), 4);
            readEquipmentSlots(json.optJSONArray("equipmentSlots"), loadout.equipmentSlots);
            for (int i = 0; i < loadout.equipmentSlots.length; i++) {
                if (loadout.equipmentSlots[i] >= 0) loadout.equipment[i] = null;
            }
            loadout.armorSet = json.optInt("armorSet", -1);
            if (loadout.armorSet < 0) loadout.armor = readItems(json.optJSONArray("armor"), 4);
            loadout.petType = json.isNull("petType") ? null : json.optString("petType", null);
            loadout.petId = json.isNull("petId") ? null : json.optString("petId", null);
            loadout.hotmSlot = json.optInt("hotmSlot", -1);
            loadout.hotfSlot = json.optInt("hotfSlot", -1);
            loadout.accessoryPower = json.optString("accessoryPower", "FORTUITOUS");
            loadout.tuningDistribution = readTuning(json.optJSONObject("tuningDistribution"));
            if (loadout.tuningDistribution.isEmpty()) {
                int legacyTuning = Math.max(0, json.optInt("tuningIntelligence", 0));
                if (legacyTuning > 0) loadout.tuningDistribution.put("INTELLIGENCE", legacyTuning);
            }
            return loadout;
        }

        public int getTuningIntelligence() {
            return tuningDistribution.getOrDefault("INTELLIGENCE", 0);
        }

        public void setTuningIntelligence(int value) {
            setTuning("INTELLIGENCE", value);
        }

        public void setTuning(String statistic, int value) {
            if (value <= 0) tuningDistribution.remove(statistic);
            else tuningDistribution.put(statistic, value);
        }
    }

    @Getter
    @Setter
    public static class EquipmentSet {
        private SkyBlockItem[] pieces = new SkyBlockItem[4];

        public boolean isEmpty() {
            for (SkyBlockItem piece : pieces) if (present(piece)) return false;
            return true;
        }

        private JSONObject toJson() {
            return new JSONObject().put("pieces", items(pieces));
        }

        private static EquipmentSet fromJson(JSONObject json) {
            EquipmentSet set = new EquipmentSet();
            set.pieces = readItems(json.optJSONArray("pieces"), 4);
            return set;
        }
    }

    private static boolean present(SkyBlockItem item) {
        return item != null && !item.isNA();
    }

    private static Map<String, Integer> readTuning(JSONObject json) {
        Map<String, Integer> result = new HashMap<>();
        if (json == null) return result;
        for (String key : json.keySet()) {
            int amount = Math.max(0, json.optInt(key, 0));
            if (amount > 0) result.put(key, amount);
        }
        return result;
    }

    private static JSONArray items(SkyBlockItem[] items) {
        JSONArray array = new JSONArray();
        for (SkyBlockItem item : items) {
            array.put(present(item) ? item.toUnderstandable().serialize() : JSONObject.NULL);
        }
        return array;
    }

    private static SkyBlockItem[] readItems(JSONArray array, int size) {
        SkyBlockItem[] items = new SkyBlockItem[size];
        if (array == null) return items;
        for (int i = 0; i < Math.min(size, array.length()); i++) {
            if (!array.isNull(i)) {
                items[i] = new SkyBlockItem(new UnderstandableSkyBlockItemSerializer().deserialize(array.getString(i)));
            }
        }
        return items;
    }
}
