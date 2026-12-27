package net.swofty.type.skyblockgeneric.region.mining.configurations;

import net.minestom.server.coordinate.Point;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.instance.Instance;
import net.minestom.server.instance.block.Block;
import net.minestom.server.item.Material;
import net.swofty.type.skyblockgeneric.region.SkyBlockRegenConfiguration;

import java.util.List;

public class BarnConfiguration extends SkyBlockRegenConfiguration {
    @Override
    public MiningTask handleStageOne(MiningTask task, Pos brokenBlock) {
        task.setIntermediaryBlock(Block.AIR);
        Block initial = task.getInitialMinedBlock();
        if (initial != null && initial.compare(Block.WHEAT)) {
            task.setReviveBlock(Block.WHEAT.withProperty("age", "7"));
        } else if (initial != null && initial.compare(Block.CARROTS)) {
            task.setReviveBlock(Block.CARROTS.withProperty("age", "7"));
        } else if (initial != null && initial.compare(Block.POTATOES)) {
            task.setReviveBlock(Block.POTATOES.withProperty("age", "7"));
        } else if (initial != null && initial.compare(Block.NETHER_WART)) {
            task.setReviveBlock(Block.NETHER_WART.withProperty("age", "3"));
        } else if (initial != null && !initial.air()) {
            task.setReviveBlock(initial);
        } else {
            task.setReviveBlock(Block.WHEAT.withProperty("age", "7"));
        }
        return task;
    }

    @Override
    public MiningTask handleStageTwo(MiningTask task, Pos brokenBlock) {
        return MiningTask.never();
    }

    @Override
    public List<Material> getMineableBlocks(Instance instance, Point point) {
        return List.of(
                Material.WHEAT, Material.CARVED_PUMPKIN, Material.PUMPKIN, Material.MELON,
                Material.POTATO, Material.CARROT, Material.NETHER_WART, Material.COCOA_BEANS,
                Material.SUGAR_CANE, Material.CACTUS, Material.BROWN_MUSHROOM, Material.RED_MUSHROOM, Material.SAND
        );
    }

    @Override
    public long getRegenerationTime() {
        return 10000;
    }
}