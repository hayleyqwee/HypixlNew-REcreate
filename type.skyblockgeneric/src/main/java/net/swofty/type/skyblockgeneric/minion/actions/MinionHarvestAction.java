package net.swofty.type.skyblockgeneric.minion.actions;

import lombok.Getter;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.instance.Instance;
import net.minestom.server.instance.block.Block;
import net.swofty.commons.ServerType;
import net.swofty.commons.skyblock.item.ItemType;
import net.swofty.type.generic.utility.MathUtility;
import net.swofty.type.skyblockgeneric.item.SkyBlockItem;
import net.swofty.type.skyblockgeneric.item.components.CustomDropComponent;
import net.swofty.type.skyblockgeneric.minion.IslandMinionData;
import net.swofty.type.skyblockgeneric.minion.MinionAction;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public class MinionHarvestAction extends MinionAction {
    @Getter
    private final Block toMine;
    @Getter
    private final ItemType crop;
    @Getter
    private final Block alternateToMine;
    @Getter
    private final ItemType alternateCrop;

    public MinionHarvestAction(Block toMine, ItemType crop) {
        this(toMine, crop, null, null);
    }

    public MinionHarvestAction(Block toMine, ItemType crop, Block alternateToMine, ItemType alternateCrop) {
        this.toMine = toMine;
        this.crop = crop;
        this.alternateToMine = alternateToMine;
        this.alternateCrop = alternateCrop;
    }

    public boolean matches(Block block) {
        return block.compare(toMine, Block.Comparator.STATE)
                || (alternateToMine != null && block.compare(alternateToMine, Block.Comparator.STATE));
    }

    @Override
    public @NotNull List<SkyBlockItem> onAction(MinionActionEvent event, IslandMinionData.IslandMinion minion, Instance island) {
        List<Pos> positions = MathUtility.getRangeExcludingSelf(minion.getPosition(), 2 + minion.getBonusRange());
        List<Pos> ripe = new ArrayList<>();
        for (Pos pos : positions) {
            if (matches(island.getBlock(pos))) ripe.add(pos);
        }

        boolean harvest = !ripe.isEmpty();
        Pos target = MathUtility.getRandomElement(harvest ? ripe : positions);
        event.setToLook(target);
        event.setAction(() -> {
            if (!island.isChunkLoaded(target)) {
                event.setCancelled(true);
                return;
            }
            Block current = island.getBlock(target);
            if (harvest) {
                if (!matches(current)) {
                    event.setCancelled(true);
                    return;
                }
                minion.getMinionEntity().swingAnimation();
                island.setBlock(target, Block.AIR);
            } else if (current.air() || current.compare(toMine, Block.Comparator.ID)) {
                minion.getMinionEntity().placeAnimation();
                if (crop == ItemType.WHEAT || crop == ItemType.CARROT || crop == ItemType.POTATO) {
                    Pos soil = target.sub(0, 1, 0);
                    if (!island.getBlock(soil).compare(Block.FARMLAND)) island.setBlock(soil, Block.FARMLAND);
                }
                Block planted = toMine;
                if (alternateToMine != null && ThreadLocalRandom.current().nextBoolean()) planted = alternateToMine;
                island.setBlock(target, planted);
            }
        });
        ItemType harvestedCrop = harvest && alternateToMine != null
                && island.getBlock(target).compare(alternateToMine, Block.Comparator.ID) ? alternateCrop : crop;
        return harvest ? CustomDropComponent.simulateDrop(new SkyBlockItem(harvestedCrop), null, null, null,
                ServerType.SKYBLOCK_ISLAND, true) : List.of();
    }

    @Override
    public boolean checkMaterials(IslandMinionData.IslandMinion minion, Instance island) {
        ItemType output = crop == ItemType.MELON_BLOCK ? ItemType.MELON_SLICE : crop;
        ItemType alternateOutput = alternateCrop == ItemType.MELON_BLOCK ? ItemType.MELON_SLICE : alternateCrop;
        return minion.getItemsInMinion().stream().noneMatch(stack -> {
            SkyBlockItem item = stack.getItem();
            ItemType type = item.getAttributeHandler().getPotentialType();
            return (type == output || type == alternateOutput || (crop == ItemType.WHEAT && type == ItemType.SEEDS))
                    && stack.getAmount() % item.getMaterial().maxStackSize() != 0;
        });
    }
}
