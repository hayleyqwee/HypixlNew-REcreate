package net.swofty.type.skyblockgeneric.minion;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.instance.Instance;
import net.minestom.server.instance.SharedInstance;
import net.swofty.commons.skyblock.item.ItemType;
import net.swofty.commons.skyblock.item.UnderstandableSkyBlockItem;
import net.swofty.commons.skyblock.item.attribute.attributes.ItemAttributeMinionData;
import net.swofty.type.skyblockgeneric.entity.MinionEntityImpl;
import net.swofty.type.skyblockgeneric.item.ItemQuantifiable;
import net.swofty.type.skyblockgeneric.item.SkyBlockItem;
import net.swofty.type.skyblockgeneric.item.components.MinionFuelComponent;
import net.swofty.type.skyblockgeneric.item.components.MinionUpgradeComponent;
import net.swofty.type.skyblockgeneric.minion.extension.MinionExtensionData;
import net.swofty.type.skyblockgeneric.minion.extension.extensions.MinionFuelExtension;
import net.swofty.type.skyblockgeneric.user.island.SkyBlockIsland;
import org.tinylog.Logger;

import java.util.*;

@Getter
public class IslandMinionData {
    private final SkyBlockIsland island;
    private final List<IslandMinion> minions = new ArrayList<>();

    public IslandMinionData(SkyBlockIsland island) {
        this.island = island;
    }

    public IslandMinion initializeMinion(
            Pos position, MinionRegistry minion, ItemAttributeMinionData.MinionData previousData, boolean mithrilInfusion) {
        IslandMinion islandMinion = new IslandMinion(
                UUID.randomUUID(), position, minion,
                previousData.tier(), new ArrayList<>(),
                previousData.generatedResources(),
                System.currentTimeMillis(), null,
                new MinionHandler.InternalMinionTags(),
                new MinionExtensionData(),
                mithrilInfusion);
        minions.add(islandMinion);
        return islandMinion;
    }

    public void spawn(IslandMinion minion) {
        minion.spawnMinion(getIsland().getSharedInstance().join());
    }

    public synchronized boolean pickUp(IslandMinion minion) {
        if (!minions.remove(minion)) return false;
        minion.removeMinion();
        return true;
    }

    @Getter
    @Setter
    @AllArgsConstructor
    public static class IslandMinion {
        private final UUID minionUUID;
        private final Pos position;
        private final MinionRegistry minion;
        private final int tier;
        private List<ItemQuantifiable> itemsInMinion;
        private int generatedItems;
        private long lastAction;
        private MinionEntityImpl minionEntity;
        private MinionHandler.InternalMinionTags internalMinionTags;
        private final MinionExtensionData extensionData;
        private boolean mithrilInfusion;

        public void spawnMinion(SharedInstance instance) {
            minionEntity = new MinionEntityImpl(this, minion.asSkyBlockMinion());
            minionEntity.setInstance(instance, position.add(0.5, 0, 0.5));
        }

        public void removeMinion() {
            internalMinionTags.onMinionDespawn(this);
            minionEntity.remove();
        }

        public boolean addItem(SkyBlockItem item) {
            int slots = minion.asSkyBlockMinion().getTiers().get(getTier() - 1).getSlots();
            int occupiedSlots = getOccupiedSlots();
            int stackSize = item.getMaterial().maxStackSize();
            int previousAmount = itemsInMinion.stream().filter(entry -> entry.matchesType(item))
                    .mapToInt(ItemQuantifiable::getAmount).sum();
            int previousSlots = Math.ceilDiv(previousAmount, stackSize);
            int updatedSlots = Math.ceilDiv(previousAmount + item.getAmount(), stackSize);

            if (occupiedSlots - previousSlots + updatedSlots > slots) {
                return false; // Do not add the item if it exceeds capacity.
            }

            // Increment the generatedItems counter by the amount of the new item.
            setGeneratedItems(getGeneratedItems() + item.getAmount());

            // Check if the item already exists in the inventory.
            Optional<ItemQuantifiable> existingItem = itemsInMinion.stream()
                    .filter(materialQuantifiable -> materialQuantifiable.matchesType(item))
                    .findFirst();

            if (existingItem.isPresent()) {
                // If the item exists, increase its amount.
                existingItem.get().setAmount(existingItem.get().getAmount() + item.getAmount());
            } else {
                // If the item does not exist, add it as a new entry.
                if (item.getAttributeHandler().getPotentialType() == null) {
                    throw new NullPointerException(
                            "Item type is null for " + item.getAttributeHandler().getTypeAsString());
                }
                itemsInMinion.add(new ItemQuantifiable(item.getAttributeHandler().getPotentialType(), item.getAmount()));
            }
            return true;
        }

        public int getOccupiedSlots() {
            return itemsInMinion.stream().mapToInt(entry ->
                    Math.ceilDiv(entry.getAmount(), entry.getItem().getMaterial().maxStackSize())).sum();
        }

        public SkyBlockItem asSkyBlockItem() {
            SkyBlockItem toReturn = new SkyBlockItem(getMinion().getItemType());
            toReturn.getAttributeHandler().setMinionData(new ItemAttributeMinionData.MinionData(
                    getTier(),
                    getGeneratedItems()
            ));
            toReturn.getAttributeHandler().setMithrilInfused(mithrilInfusion);
            return toReturn;
        }

        public boolean produceOffline(Instance instance, long lastSaved, long now) {
            return MinionOfflineProduction.apply(this, instance, lastSaved, now);
        }

        public int getSpeedPercentage() {
            int percentageSpeedIncrease = getBaseSpeedPercentage();
            MinionFuelExtension fuelExtension = (MinionFuelExtension)
                    extensionData.getOfType(MinionFuelExtension.class);
            ItemType minionFuel = fuelExtension.getItemTypePassedIn();
            if (minionFuel != null && fuelExtension.refresh()
                    && (minionFuel != ItemType.SOLAR_PANEL || isDaytime())) {
                percentageSpeedIncrease += (int) new SkyBlockItem(minionFuel).getComponent(MinionFuelComponent.class).getFuelPercentage();
            }

            return percentageSpeedIncrease;
        }

        int getBaseSpeedPercentage() {
            int percentageSpeedIncrease = isMithrilInfusion() ? 10 : 0;
            for (SkyBlockItem item : extensionData.getMinionUpgrades()) {
                if (item != null && item.hasComponent(MinionUpgradeComponent.class)) {
                    percentageSpeedIncrease += (int) item.getComponent(MinionUpgradeComponent.class).getSpeedIncrease();
                }
            }

            return percentageSpeedIncrease;
        }

        private boolean isDaytime() {
            if (minionEntity == null || minionEntity.getInstance() == null) return false;
            long time = Math.floorMod(minionEntity.getInstance().getTime(), 24000);
            return time < 12000;
        }

        public int getBonusRange() {
            int range = 0;
            range += extensionData.getMinionUpgradeCount(ItemType.MINION_EXPANDER);
            return range;
        }

        public Map<String, Object> serialize() {
            List<String> itemsInMinionAsString = new ArrayList<>();
            itemsInMinion.forEach(item -> {
                itemsInMinionAsString.add(item.getItem().toUnderstandable().serialize() + "," + item.getAmount());
            });

            Map<String, Object> data = new HashMap<>();
            data.put("position", position.blockX() + "," + position.blockY() + "," + position.blockZ());
            data.put("itemsInMinion", itemsInMinionAsString);
            data.put("minion", minion.name());
            data.put("lastAction", lastAction);
            data.put("offlineUntil", internalMinionTags.getOfflineUntil());
            if (internalMinionTags.getOfflinePhase() != null) data.put("offlinePhase", internalMinionTags.getOfflinePhase());
            data.put("tier", tier);
            data.put("generatedItems", generatedItems);
            data.put("minionUUID", minionUUID.toString());
            data.put("extensionData", extensionData.toString());
            data.put("mithrilInfusion", mithrilInfusion);
            return data;
        }

        public static IslandMinion deserialize(Map<String, Object> data) {
            List<ItemQuantifiable> itemsInMinion = new ArrayList<>();
            ((List<String>) data.get("itemsInMinion")).forEach(item -> {
                int splitIndex = item.lastIndexOf(",");
                if (splitIndex != -1) {
                    String itemJson = item.substring(0, splitIndex);
                    int amount;
                    try {
                        amount = Integer.parseInt(item.substring(splitIndex + 1));
                    } catch (NumberFormatException e) {
                        Logger.error("Failed to parse item amount: {}", item);
                        throw new RuntimeException("Failed to parse item amount: " + item, e);
                    }
                    itemsInMinion.add(new ItemQuantifiable(
                            new SkyBlockItem(UnderstandableSkyBlockItem.deserialize(itemJson)),
                            amount
                    ));
                } else {
                    Logger.error("Invalid item format: {}", item);
                    throw new RuntimeException("Invalid item format: " + item);
                }
            });

            MinionExtensionData extensionData;
            if (data.containsKey("extensionData"))
                extensionData = MinionExtensionData.fromString(data.get("extensionData").toString());
            else
                extensionData = new MinionExtensionData();

            var tags = new MinionHandler.InternalMinionTags();
            tags.setOfflineUntil(((Number) data.getOrDefault("offlineUntil", 0L)).longValue());
            if (data.get("offlinePhase") instanceof Number phase) tags.setOfflinePhase(phase.intValue());
            return new IslandMinion(
                    UUID.fromString(data.get("minionUUID").toString()),
                    new Pos(
                            Integer.parseInt(data.get("position").toString().split(",")[0]),
                            Integer.parseInt(data.get("position").toString().split(",")[1]),
                            Integer.parseInt(data.get("position").toString().split(",")[2])
                    ),
                    MinionRegistry.valueOf(data.get("minion").toString()),
                    (int) data.get("tier"),
                    itemsInMinion,
                    (int) data.get("generatedItems"),
                    ((Number) data.getOrDefault("lastAction", System.currentTimeMillis())).longValue(),
                    null,
                    tags,
                    extensionData,
                    data.containsKey("mithrilInfusion") && (boolean) data.get("mithrilInfusion")
            );
        }
    }

    public Map<String, Object> serialize() {
        Map<String, Object> data = new HashMap<>();

        minions.forEach(minion -> {
            data.put(minion.minionUUID.toString(), minion.serialize());
        });

        return data;
    }

    public static IslandMinionData deserialize(Map<String, Object> data, SkyBlockIsland island) {
        IslandMinionData islandMinionData = new IslandMinionData(island);
        data.forEach((uuid, minionData) -> {
            islandMinionData.minions.add(IslandMinion.deserialize((Map<String, Object>) minionData));
        });
        return islandMinionData;
    }
}
