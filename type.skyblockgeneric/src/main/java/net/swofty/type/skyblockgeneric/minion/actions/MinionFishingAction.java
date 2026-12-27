package net.swofty.type.skyblockgeneric.minion.actions;

import lombok.Getter;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.instance.Instance;
import net.swofty.commons.skyblock.item.ItemType;
import net.swofty.type.skyblockgeneric.fishing.registry.FishingRegistry;
import net.swofty.type.skyblockgeneric.item.SkyBlockItem;
import net.swofty.type.skyblockgeneric.minion.IslandMinionData;
import net.swofty.type.skyblockgeneric.minion.MinionAction;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

@Getter
public class MinionFishingAction extends MinionAction {

    @Override
    public @NotNull List<SkyBlockItem> onAction(MinionActionEvent event, IslandMinionData.IslandMinion minion, Instance island) {
        Pos target = minion.getPosition().sub(0, 1, 0);
        event.setToLook(target);
        event.setAction(() -> {});

        var table = FishingRegistry.getTable("DEFAULT_WATER");
        if (table == null || table.items().isEmpty()) return List.of();
        double totalChance = table.items().stream().mapToDouble(entry -> entry.chance()).sum();
        double roll = ThreadLocalRandom.current().nextDouble(totalChance);
        for (var entry : table.items()) {
            roll -= entry.chance();
            if (roll < 0) {
                ItemType type = ItemType.get(entry.itemId());
                return type == null ? List.of() : List.of(new SkyBlockItem(type, entry.amount()));
            }
        }
        return List.of();
    }

    @Override
    public boolean checkMaterials(IslandMinionData.IslandMinion minion, Instance island) {
        var table = FishingRegistry.getTable("DEFAULT_WATER");
        if (table == null) return true;
        Set<ItemType> outputs = table.items().stream().map(entry -> ItemType.get(entry.itemId()))
                .filter(type -> type != null).collect(Collectors.toUnmodifiableSet());
        return minion.getItemsInMinion().stream().noneMatch(stack -> {
            var item = stack.getItem();
            return outputs.contains(item.getAttributeHandler().getPotentialType())
                    && stack.getAmount() % item.getMaterial().maxStackSize() != 0;
        });
    }
}
