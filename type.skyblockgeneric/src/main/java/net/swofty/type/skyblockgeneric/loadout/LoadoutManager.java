package net.swofty.type.skyblockgeneric.loadout;

import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.swofty.commons.skyblock.item.ItemType;
import net.swofty.commons.skyblock.item.UnderstandableSkyBlockItem;
import net.swofty.commons.skyblock.statistics.ItemStatistic;
import net.swofty.commons.skyblock.statistics.ItemStatistics;
import net.swofty.type.skyblockgeneric.data.SkyBlockDataHandler;
import net.swofty.type.skyblockgeneric.data.datapoints.DatapointInventory;
import net.swofty.type.skyblockgeneric.data.datapoints.DatapointLoadouts;
import net.swofty.type.skyblockgeneric.data.datapoints.DatapointSkills;
import net.swofty.type.skyblockgeneric.data.datapoints.DatapointWardrobe;
import net.swofty.type.skyblockgeneric.item.SkyBlockItem;
import net.swofty.type.skyblockgeneric.item.components.StandardItemComponent;
import net.swofty.type.skyblockgeneric.skilltree.SkillTreeType;
import net.swofty.type.skyblockgeneric.skill.SkillCategories;
import net.swofty.type.skyblockgeneric.user.SkyBlockInventory;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;
import net.swofty.type.skyblockgeneric.user.statistics.AccessoryPower;
import net.swofty.type.skyblockgeneric.wardrobe.WardrobeService;

public final class LoadoutManager {
    public static final long TREE_SWAP_COOLDOWN = 10 * 60 * 1000L;
    public static final int TUNING_TEMPLATE_COST = 10_000;

    private LoadoutManager() {
    }

    public static DatapointLoadouts.LoadoutsData data(SkyBlockPlayer player) {
        return player.getSkyblockDataHandler().get(SkyBlockDataHandler.Data.LOADOUTS, DatapointLoadouts.class).getValue();
    }

    public static void save(SkyBlockPlayer player) {
        player.getSkyblockDataHandler().get(SkyBlockDataHandler.Data.LOADOUTS, DatapointLoadouts.class).setValue(data(player));
    }

    public static int tuningPoints(SkyBlockPlayer player) {
        return player.getMagicalPower() / 10;
    }

    public static ItemStatistics tuningStatistics(SkyBlockPlayer player) {
        return tuningStatistics(data(player).getTuningDistribution(), tuningPoints(player));
    }

    public static ItemStatistics tuningStatistics(DatapointLoadouts.Loadout loadout, SkyBlockPlayer player) {
        return tuningStatistics(loadout.getTuningDistribution(), tuningPoints(player));
    }

    private static ItemStatistics tuningStatistics(java.util.Map<String, Integer> allocations, int pointLimit) {
        ItemStatistics.Builder builder = ItemStatistics.builder();
        int remaining = pointLimit;
        for (ItemStatistic statistic : ItemStatistic.values()) {
            if (remaining <= 0) break;
            int requested = allocations.getOrDefault(statistic.name(), 0);
            if (requested <= 0) continue;
            int amount = Math.min(requested, remaining);
            double value = tuningValue(statistic);
            if (value <= 0) continue;
            builder.withBase(statistic, amount * value);
            remaining -= amount;
        }
        return builder.build();
    }

    public static double tuningValue(ItemStatistic statistic) {
        return switch (statistic) {
            case HEALTH -> 5D;
            case DEFENSE, STRENGTH, CRITICAL_DAMAGE -> 1D;
            case SPEED -> 1.5D;
            case CRITICAL_CHANCE -> 0.2D;
            case BONUS_ATTACK_SPEED -> 0.3D;
            case INTELLIGENCE -> 2D;
            default -> 0D;
        };
    }

    public static int tuningAllocation(DatapointLoadouts.Loadout loadout, ItemStatistic statistic) {
        return loadout.getTuningDistribution().getOrDefault(statistic.name(), 0);
    }

    public static int tuningAllocationTotal(DatapointLoadouts.Loadout loadout) {
        return loadout.getTuningDistribution().values().stream().mapToInt(value -> Math.max(0, value)).sum();
    }

    public static AccessoryPower accessoryPower(SkyBlockPlayer player) {
        try {
            return AccessoryPower.valueOf(data(player).getAccessoryPower());
        } catch (IllegalArgumentException | NullPointerException ignored) {
            return AccessoryPower.FORTUITOUS;
        }
    }

    public static boolean canUsePower(SkyBlockPlayer player, AccessoryPower power) {
        if (power.powerStone() != null && !data(player).getLearnedPowers().contains(power.name())) return false;
        return !power.requiresCombatFifteen() || player.getSkyblockDataHandler()
                .get(SkyBlockDataHandler.Data.SKILLS, DatapointSkills.class).getValue()
                .getCurrentLevel(SkillCategories.COMBAT) >= 15;
    }

    public static boolean selectPower(SkyBlockPlayer player, int loadoutIndex, AccessoryPower power) {
        if (!canUsePower(player, power)) return false;
        DatapointLoadouts.LoadoutsData data = data(player);
        String activePower = data.getAccessoryPower();
        data.setAccessoryPower(power.name());
        if (loadoutIndex >= 0 && loadoutIndex < data.getLoadouts().length) {
            DatapointLoadouts.Loadout loadout = data.getLoadouts()[loadoutIndex];
            loadout.setAccessoryPower(power.name());
            if (data.getEquipped() != loadoutIndex) data.setAccessoryPower(activePower);
        } else if (data.getEquipped() >= 0) {
            data.getLoadouts()[data.getEquipped()].setAccessoryPower(power.name());
        }
        save(player);
        return true;
    }

    public static ItemStatistics powerStatistics(SkyBlockPlayer player) {
        AccessoryPower power = accessoryPower(player);
        if (!canUsePower(player, power)) power = AccessoryPower.FORTUITOUS;
        return power.statistics(player.getMagicalPower());
    }

    public static boolean changeTuningIntelligence(SkyBlockPlayer player, int loadoutIndex, int amount) {
        return changeTuning(player, loadoutIndex, ItemStatistic.INTELLIGENCE, amount);
    }

    public static boolean changeTuning(SkyBlockPlayer player, int loadoutIndex, ItemStatistic statistic, int amount) {
        DatapointLoadouts.LoadoutsData data = data(player);
        if (loadoutIndex < -1 || loadoutIndex >= data.getLoadouts().length) return false;
        if (tuningValue(statistic) <= 0) return false;
        int targetIndex = loadoutIndex == -1 ? data.getEquipped() : loadoutIndex;
        var allocations = targetIndex >= 0
                ? data.getLoadouts()[targetIndex].getTuningDistribution() : data.getTuningDistribution();
        int current = allocations.getOrDefault(statistic.name(), 0);
        long next = (long) current + amount;
        long total = allocations.values().stream().mapToLong(value -> Math.max(0, value)).sum();
        if (next < 0 || next > Integer.MAX_VALUE || amount > 0 && total + amount > tuningPoints(player)) return false;
        if (next == 0) allocations.remove(statistic.name());
        else allocations.put(statistic.name(), (int) next);
        if (targetIndex >= 0 && data.getEquipped() == targetIndex) {
            data.setTuningDistribution(new java.util.HashMap<>(allocations));
        }
        save(player);
        return true;
    }

    public static void resetTuning(SkyBlockPlayer player, int loadoutIndex) {
        DatapointLoadouts.LoadoutsData data = data(player);
        if (loadoutIndex < -1 || loadoutIndex >= data.getLoadouts().length) return;
        int targetIndex = loadoutIndex == -1 ? data.getEquipped() : loadoutIndex;
        if (targetIndex >= 0) data.getLoadouts()[targetIndex].getTuningDistribution().clear();
        if (targetIndex < 0 || data.getEquipped() == targetIndex) {
            data.getTuningDistribution().clear();
        }
        save(player);
    }

    public static boolean unlockTuningTemplate(SkyBlockPlayer player, int index) {
        if (index < 0 || index >= DatapointLoadouts.TUNING_TEMPLATE_COUNT) return false;
        synchronized (player) {
            var data = data(player);
            if (data.getUnlockedTuningTemplates().contains(index)) return false;
            if (player.getBits() < TUNING_TEMPLATE_COST) return false;
            player.removeBits(TUNING_TEMPLATE_COST);
            data.getUnlockedTuningTemplates().add(index);
            save(player);
            return true;
        }
    }

    public static boolean saveTuningTemplate(SkyBlockPlayer player, int loadoutIndex, int templateIndex) {
        var data = data(player);
        if (loadoutIndex < -1 || loadoutIndex >= data.getLoadouts().length
                || !data.getUnlockedTuningTemplates().contains(templateIndex)) return false;
        int targetIndex = loadoutIndex == -1 ? data.getEquipped() : loadoutIndex;
        var distribution = targetIndex < 0 ? data.getTuningDistribution()
                : data.getLoadouts()[targetIndex].getTuningDistribution();
        data.getTuningTemplates().set(templateIndex, new java.util.HashMap<>(distribution));
        save(player);
        return true;
    }

    public static boolean loadTuningTemplate(SkyBlockPlayer player, int loadoutIndex, int templateIndex) {
        var data = data(player);
        if (loadoutIndex < -1 || loadoutIndex >= data.getLoadouts().length
                || !data.getUnlockedTuningTemplates().contains(templateIndex)) return false;
        int targetIndex = loadoutIndex == -1 ? data.getEquipped() : loadoutIndex;
        var distribution = data.getTuningTemplates().get(templateIndex);
        if (targetIndex >= 0) {
            data.getLoadouts()[targetIndex].setTuningDistribution(new java.util.HashMap<>(distribution));
        }
        if (targetIndex < 0 || data.getEquipped() == targetIndex) {
            data.setTuningDistribution(new java.util.HashMap<>(distribution));
        }
        save(player);
        return true;
    }

    public static SkyBlockItem selectedPet(SkyBlockPlayer player, DatapointLoadouts.Loadout loadout) {
        if (loadout.getPetType() == null) return null;
        if (loadout.getPetId() != null) {
            return player.getPetData().getPetById(loadout.getPetId());
        }
        try {
            return player.getPetData().getPet(ItemType.valueOf(loadout.getPetType()));
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    public static int unlockedLoadouts(SkyBlockPlayer player) {
        return Math.min(DatapointLoadouts.LOADOUT_COUNT, WardrobeService.rankSlots(player.getRank()) + communitySlots(player));
    }

    public static int unlockedEquipmentSets(SkyBlockPlayer player) {
        return Math.min(DatapointLoadouts.EQUIPMENT_SET_COUNT, WardrobeService.rankSlots(player.getRank()) + communitySlots(player));
    }

    private static int communitySlots(SkyBlockPlayer player) {
        return player.getSkyblockDataHandler().get(SkyBlockDataHandler.Data.WARDROBE, DatapointWardrobe.class)
                .getValue().getCommunitySlots();
    }

    public static boolean equip(SkyBlockPlayer player, int index) {
        DatapointLoadouts.LoadoutsData data = data(player);
        if (index < 0 || index >= unlockedLoadouts(player)) return false;
        DatapointLoadouts.Loadout loadout = data.getLoadouts()[index];
        if (loadout.isEmpty()) {
            player.sendMessage("<c>You must customize this loadout before you can equip it!");
            return false;
        }
        long now = System.currentTimeMillis();
        if (!canSwap(data.getActiveHotmSlot(), loadout.getHotmSlot(), data.getLastHotmSwap(), now)
                || !canSwap(data.getActiveHotfSlot(), loadout.getHotfSlot(), data.getLastHotfSwap(), now)) {
            player.sendMessage("<c>You must wait before swapping skill trees again!");
            return false;
        }

        int[] equipmentSlots = loadout.getEquipmentSlots();
        for (int i = 0; i < equipmentSlots.length; i++) {
            if (equipmentSlots[i] >= 0 && !acceptsEquipment(i, loadoutEquipment(player, loadout, i))) return false;
        }

        if (loadout.getArmorSet() >= 0 && !WardrobeService.setEquippedSlot(player, loadout.getArmorSet())) {
            player.sendMessage("<c>You cannot equip an empty wardrobe slot!");
            return false;
        }

        equipEquipment(player, data, equipmentSlots);

        player.getPetData().deselectCurrent();
        SkyBlockItem pet = selectedPet(player, loadout);
        if (pet != null) player.getPetData().setEnabled(pet, true);
        player.getPetData().updatePetEntityImpl(player);
        data.setTuningDistribution(new java.util.HashMap<>(loadout.getTuningDistribution()));
        data.setAccessoryPower(loadout.getAccessoryPower());

        if (loadout.getHotmSlot() >= 0 && loadout.getHotmSlot() != data.getActiveHotmSlot()) {
            data.setActiveHotmSlot(loadout.getHotmSlot());
            data.setLastHotmSwap(now);
        }
        if (loadout.getHotfSlot() >= 0 && loadout.getHotfSlot() != data.getActiveHotfSlot()) {
            data.setActiveHotfSlot(loadout.getHotfSlot());
            data.setLastHotfSwap(now);
        }
        data.setEquipped(index);
        save(player);
        player.sendMessage("<a>Equipped {}!", loadout.getName());
        return true;
    }

    public static boolean switchTree(SkyBlockPlayer player, SkillTreeType tree, int slot) {
        if (slot < 0 || slot >= 2) return false;
        DatapointLoadouts.LoadoutsData data = data(player);
        int active = activeSlot(data, tree);
        if (slot == active) return true;
        long lastSwap = lastSwap(data, tree);
        long now = System.currentTimeMillis();
        if (!canSwap(active, slot, lastSwap, now)) {
            player.sendMessage("<c>You must wait before swapping trees again!");
            return false;
        }
        if (tree == SkillTreeType.HOTM) {
            data.setActiveHotmSlot(slot);
            data.setLastHotmSwap(now);
        } else {
            data.setActiveHotfSlot(slot);
            data.setLastHotfSwap(now);
        }
        save(player);
        return true;
    }

    public static boolean switchTree(SkyBlockPlayer player, TreeType tree, int slot) {
        return switchTree(player, tree.asSkillTreeType(), slot);
    }

    public static int activeSlot(SkyBlockPlayer player, SkillTreeType tree) {
        return activeSlot(data(player), tree);
    }

    private static int activeSlot(DatapointLoadouts.LoadoutsData data, SkillTreeType tree) {
        return tree == SkillTreeType.HOTM ? data.getActiveHotmSlot() : data.getActiveHotfSlot();
    }

    private static long lastSwap(DatapointLoadouts.LoadoutsData data, SkillTreeType tree) {
        return tree == SkillTreeType.HOTM ? data.getLastHotmSwap() : data.getLastHotfSwap();
    }

    private static boolean canSwap(int active, int requested, long lastSwap, long now) {
        return requested < 0 || requested == active || now - lastSwap >= TREE_SWAP_COOLDOWN;
    }

    public static boolean acceptsEquipment(int component, SkyBlockItem item) {
        if (item == null || item.isNA() || !item.hasComponent(StandardItemComponent.class)) return false;
        StandardItemComponent.StandardItemType type = item.getComponent(StandardItemComponent.class).getType();
        return switch (component) {
            case 0 -> type == StandardItemComponent.StandardItemType.NECKLACE;
            case 1 -> type == StandardItemComponent.StandardItemType.CLOAK;
            case 2 -> type == StandardItemComponent.StandardItemType.BELT;
            case 3 -> type == StandardItemComponent.StandardItemType.GLOVES
                    || type == StandardItemComponent.StandardItemType.BRACELET;
            default -> false;
        };
    }

    public static SkyBlockItem currentEquipment(SkyBlockPlayer player, int component) {
        SkyBlockInventory inventory = player.getSkyblockDataHandler()
                .get(SkyBlockDataHandler.Data.INVENTORY, DatapointInventory.class).getValue();
        return currentEquipment(inventory, component);
    }

    private static SkyBlockItem currentEquipment(SkyBlockInventory inventory, int component) {
        UnderstandableSkyBlockItem item = switch (component) {
            case 0 -> inventory.getNecklace();
            case 1 -> inventory.getCloak();
            case 2 -> inventory.getBelt();
            default -> inventory.getGloves();
        };
        return new SkyBlockItem(item);
    }

    public static SkyBlockItem equipmentSetPiece(SkyBlockPlayer player, int slot, int component) {
        if (slot < 0 || slot >= unlockedEquipmentSets(player)) return null;
        var data = data(player);
        return data.getEquippedEquipmentSets()[component] == slot ? currentEquipment(player, component)
                : data.getEquipmentSets()[slot].getPieces()[component];
    }

    public static SkyBlockItem loadoutEquipment(SkyBlockPlayer player, DatapointLoadouts.Loadout loadout, int component) {
        return equipmentSetPiece(player, loadout.getEquipmentSlots()[component], component);
    }

    private static void equipEquipment(SkyBlockPlayer player, DatapointLoadouts.LoadoutsData data, int[] slots) {
        var datapoint = player.getSkyblockDataHandler().get(SkyBlockDataHandler.Data.INVENTORY, DatapointInventory.class);
        var inventory = datapoint.getValue();
        int[] equipped = data.getEquippedEquipmentSets();
        boolean changed = false;
        for (int i = 0; i < slots.length; i++) {
            int slot = slots[i];
            int previous = equipped[i];
            if (slot < 0 || slot == previous) continue;

            SkyBlockItem worn = currentEquipment(inventory, i);
            SkyBlockItem[] target = data.getEquipmentSets()[slot].getPieces();
            setEquipment(inventory, i, target[i]);
            target[i] = null;
            equipped[i] = slot;
            if (!worn.isNA()) {
                if (previous < 0) player.addAndUpdateItem(worn);
                else data.getEquipmentSets()[previous].getPieces()[i] = worn;
            }
            changed = true;
        }
        if (changed) datapoint.setValue(inventory);
    }

    public static void setManualEquipment(SkyBlockPlayer player, int component, SkyBlockItem item) {
        var datapoint = player.getSkyblockDataHandler().get(SkyBlockDataHandler.Data.INVENTORY, DatapointInventory.class);
        var inventory = datapoint.getValue();
        setEquipment(inventory, component, item);
        datapoint.setValue(inventory);
        int[] equipped = data(player).getEquippedEquipmentSets();
        if (equipped[component] < 0) return;
        equipped[component] = -1;
        save(player);
    }

    private static void setEquipment(SkyBlockInventory inventory, int component, SkyBlockItem item) {
        var value = understandable(item);
        switch (component) {
            case 0 -> inventory.setNecklace(value);
            case 1 -> inventory.setCloak(value);
            case 2 -> inventory.setBelt(value);
            case 3 -> inventory.setGloves(value);
        }
    }

    public static SkyBlockItem currentArmor(SkyBlockPlayer player, int component) {
        ItemStack item = switch (component) {
            case 0 -> player.getHelmet();
            case 1 -> player.getChestplate();
            case 2 -> player.getLeggings();
            default -> player.getBoots();
        };
        return item.isAir() ? null : new SkyBlockItem(item);
    }

    public static SkyBlockItem loadoutArmor(SkyBlockPlayer player, DatapointLoadouts.Loadout loadout, int component) {
        int setIndex = loadout.getArmorSet();
        DatapointWardrobe.WardrobeData wardrobe = player.getSkyblockDataHandler()
                .get(SkyBlockDataHandler.Data.WARDROBE, DatapointWardrobe.class).getValue();
        if (!WardrobeService.isUnlocked(setIndex, player.getRank(), wardrobe)) return null;
        if (wardrobe.getEquippedSlot() == setIndex) return currentArmor(player, component);
        return wardrobe.getSets()[setIndex].getPieces()[component];
    }

    private static UnderstandableSkyBlockItem understandable(SkyBlockItem item) {
        return (item == null || item.isNA() ? new SkyBlockItem(Material.AIR) : item).toUnderstandable();
    }

    public enum TreeType {
        HOTM,
        HOTF;

        public SkillTreeType asSkillTreeType() {
            return this == HOTM ? SkillTreeType.HOTM : SkillTreeType.HOTF;
        }
    }
}
