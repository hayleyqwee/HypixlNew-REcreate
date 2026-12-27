package net.swofty.type.skyblockgeneric.minion.actions;

import net.minestom.server.instance.block.Block;
import net.swofty.commons.skyblock.item.ItemType;

public class MinionMinePumpkinOrMelonAction extends MinionHarvestAction {
    public MinionMinePumpkinOrMelonAction(Block toMine) {
        super(toMine, toMine.compare(Block.MELON) ? ItemType.MELON_BLOCK : ItemType.PUMPKIN);
    }
}
