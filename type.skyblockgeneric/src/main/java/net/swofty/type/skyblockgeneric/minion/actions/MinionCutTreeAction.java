package net.swofty.type.skyblockgeneric.minion.actions;

import lombok.AllArgsConstructor;
import lombok.Getter;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.instance.Instance;
import net.minestom.server.instance.block.Block;
import net.minestom.server.item.Material;
import net.swofty.commons.skyblock.item.ItemType;
import net.swofty.type.skyblockgeneric.item.SkyBlockItem;
import net.swofty.type.skyblockgeneric.minion.IslandMinionData;
import net.swofty.type.skyblockgeneric.minion.MinionAction;
import net.swofty.type.generic.utility.MathUtility;
import org.jetbrains.annotations.NotNull;

import java.util.List;

@AllArgsConstructor
@Getter
public class MinionCutTreeAction extends MinionAction {
    private final Block toCut;

    @Override
    public @NotNull List<SkyBlockItem> onAction(MinionActionEvent event, IslandMinionData.IslandMinion minion, Instance island) {
        List<Pos> positions = MathUtility.getRangeExcludingSelf(minion.getPosition().sub(0, 1, 0), 2 + minion.getBonusRange());
        boolean hasAir = positions.stream().anyMatch(pos -> island.getBlock(pos).air());
        List<Pos> targets = positions.stream()
                .filter(pos -> hasAir ? island.getBlock(pos).air() : island.getBlock(pos).compare(toCut))
                .toList();
        if (targets.isEmpty()) return List.of();

        Pos target = MathUtility.getRandomElement(targets);
        event.setToLook(target);
        event.setAction(() -> {
            if (!island.isChunkLoaded(target)) {
                event.setCancelled(true);
                return;
            }
            Block current = island.getBlock(target);
            if (hasAir) {
                if (!current.air()) {
                    event.setCancelled(true);
                    return;
                }
                minion.getMinionEntity().placeAnimation();
                island.setBlock(target, toCut);
            } else {
                if (!current.compare(toCut)) {
                    event.setCancelled(true);
                    return;
                }
                minion.getMinionEntity().swingAnimation();
                island.setBlock(target, Block.AIR);
            }
        });
        if (hasAir) return List.of();
        ItemType item = ItemType.get(toCut.key().value());
        return item == null ? List.of() : List.of(new SkyBlockItem(item));
    }

    @Override
    public boolean checkMaterials(IslandMinionData.IslandMinion minion, Instance island) {
        ItemType item = ItemType.get(toCut.key().value());
        if (item == null) return true;
        return minion.getItemsInMinion().stream().noneMatch(stack -> {
            var current = stack.getItem();
            return current.getAttributeHandler().getPotentialType() == item
                    && stack.getAmount() % current.getMaterial().maxStackSize() != 0;
        });
    }
}
