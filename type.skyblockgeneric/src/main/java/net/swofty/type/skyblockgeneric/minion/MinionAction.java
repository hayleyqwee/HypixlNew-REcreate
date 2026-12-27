package net.swofty.type.skyblockgeneric.minion;

import lombok.Getter;
import lombok.NonNull;
import lombok.Setter;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.instance.Instance;
import net.swofty.commons.skyblock.item.ItemType;
import net.swofty.type.skyblockgeneric.item.ConfigurableSkyBlockItem;
import net.swofty.type.skyblockgeneric.item.ItemQuantifiable;
import net.swofty.type.skyblockgeneric.item.SkyBlockItem;
import net.swofty.type.skyblockgeneric.item.components.CraftableComponent;
import net.swofty.type.skyblockgeneric.item.components.MinionFuelComponent;
import net.swofty.type.skyblockgeneric.item.components.MinionShippingComponent;
import net.swofty.type.skyblockgeneric.item.components.SellableComponent;
import net.swofty.type.skyblockgeneric.item.crafting.FurnaceRecipeRegistry;
import net.swofty.type.skyblockgeneric.minion.IslandMinionData.IslandMinion;
import net.swofty.type.skyblockgeneric.minion.extension.MinionExtensionData;
import net.swofty.type.skyblockgeneric.minion.extension.extensions.MinionShippingExtension;

import java.util.List;

public abstract class MinionAction {

    public abstract @NonNull List<SkyBlockItem> onAction(MinionActionEvent event, IslandMinion minion, Instance island);
    public abstract boolean checkMaterials(IslandMinion minion, Instance island);

    @Getter
    @Setter
    public static class MinionActionEvent {
        private Pos toLook;
        private Runnable action;
        private boolean cancelled;
    }

    public static void onMinionIteration(IslandMinion islandMinion, SkyBlockMinion minion, List<SkyBlockItem> items) {
        MinionExtensionData extensions = islandMinion.getExtensionData();
        SkyBlockItem fuel = extensions.getFuel();
        double multiplier = fuel == null ? 1.0 : fuel.getComponent(MinionFuelComponent.class).getOutputMultiplier();
        long drops = 0;
        for (SkyBlockItem item : items) {
            long count = (long) (item.getAmount() * multiplier);
            store(islandMinion, item.getAttributeHandler().getPotentialType(), count);
            drops += count;
        }
        spreadDiamonds(islandMinion, drops);
    }

    static void spreadDiamonds(IslandMinion minion, long drops) {
        if (minion.getExtensionData().hasMinionUpgrade(ItemType.DIAMOND_SPREADING)) {
            long diamonds = MinionOfflineProduction.rolls(drops, 0.1);
            if (diamonds > 0) store(minion, ItemType.DIAMOND, diamonds);
        }
    }

    static void store(IslandMinion minion, ItemType type, long count) {
        if (type == null || count == 0) return;
        MinionExtensionData extensions = minion.getExtensionData();
        if (extensions.hasMinionUpgrade(ItemType.AUTO_SMELTER)) {
            type = FurnaceRecipeRegistry.find(type).map(recipe -> recipe.output()).orElse(type);
        }
        Compaction recipe = Compaction.find(extensions, type);
        List<ItemQuantifiable> inventory = minion.getItemsInMinion();
        int slots = minion.getMinion().asSkyBlockMinion().getTiers().get(minion.getTier() - 1).getSlots();
        ItemQuantifiable raw = null;
        ItemQuantifiable compacted = null;
        for (ItemQuantifiable entry : inventory) {
            var item = entry.getItem();
            ItemType stored = item.getAttributeHandler().getPotentialType();
            if (stored == type) raw = entry;
            else if (recipe != null && stored == recipe.output()) compacted = entry;
            else slots -= Math.ceilDiv(entry.getAmount(), item.getMaterial().maxStackSize());
        }
        long remaining = count + (raw == null ? 0 : raw.getAmount());
        int size = type.material.maxStackSize();
        if (recipe != null) {
            int blockSize = recipe.output().material.maxStackSize();
            int blocks = compacted == null ? 0 : compacted.getAmount();
            slots -= Math.ceilDiv(blocks, blockSize);
            // A new output stack takes a slot away from the next recipe's ingredients.
            while (remaining >= recipe.required() && slots * size >= recipe.required()) {
                int room = blockSize - blocks % blockSize;
                if (room == blockSize) {
                    slots--;
                    room = 1;
                }
                int crafted = (int) Math.min(room, remaining / recipe.required());
                remaining -= (long) crafted * recipe.required();
                blocks += crafted;
            }
            setAmount(inventory, compacted, recipe.output(), blocks);
        }
        int stored = (int) Math.min(remaining, Math.max(0, slots * size));
        setAmount(inventory, raw, type, stored);
        long overflow = remaining - stored;
        minion.setGeneratedItems((int) Math.min(Integer.MAX_VALUE, minion.getGeneratedItems() + count - overflow));
        if (overflow == 0) return;

        var shipping = (MinionShippingExtension) extensions.getOfType(MinionShippingExtension.class);
        if (shipping.getItemTypePassedIn() == null) return;
        var item = new SkyBlockItem(type);
        if (!item.hasComponent(SellableComponent.class)) return;
        double price = item.getComponent(SellableComponent.class).getSellValue();
        double percentage = extensions.getAutomatedShipping().getComponent(MinionShippingComponent.class).getPercentageOfOriginalPrice();
        if (price > 0) shipping.addCoins(price * overflow * (percentage / 100), overflow);
    }

    private static void setAmount(List<ItemQuantifiable> inventory, ItemQuantifiable entry, ItemType type, int amount) {
        if (entry == null) {
            if (amount > 0) inventory.add(new ItemQuantifiable(type, amount));
        } else if (amount > 0) entry.setAmount(amount);
        else inventory.remove(entry);
    }

    private record Compaction(ItemType output, int required) {
        static Compaction find(MinionExtensionData extensions, ItemType input) {
            ItemType output;
            if (extensions.hasMinionUpgrade(ItemType.SUPER_COMPACTOR_3000)) {
                output = input == ItemType.MELON_SLICE ? ItemType.ENCHANTED_MELON : ItemType.get("ENCHANTED_" + input);
            } else if (extensions.hasMinionUpgrade(ItemType.COMPACTOR)) {
                output = switch (input) {
                    case WHEAT -> ItemType.HAY_BALE;
                    case MELON_SLICE -> ItemType.MELON_BLOCK;
                    default -> ItemType.get(input.name().replace("_INGOT", "") + "_BLOCK");
                };
            } else return null;
            if (output == null) return null;
            var config = ConfigurableSkyBlockItem.getFromID(output.name());
            if (config == null || !config.hasComponent(CraftableComponent.class)) return null;
            for (var recipe : config.getComponent(CraftableComponent.class).getRecipes()) {
                if (recipe.getAmount() != 1 || recipe.getResult().getAttributeHandler().getPotentialType() != output) continue;
                int required = 0;
                for (var ingredient : recipe.getRecipeDisplay()) {
                    if (ingredient == null || ingredient.isAir()) continue;
                    if (ingredient.getAttributeHandler().getPotentialType() != input) {
                        required = 0;
                        break;
                    }
                    required += ingredient.getAmount();
                }
                if (required > 1) return new Compaction(output, required);
            }
            return null;
        }
    }
}
