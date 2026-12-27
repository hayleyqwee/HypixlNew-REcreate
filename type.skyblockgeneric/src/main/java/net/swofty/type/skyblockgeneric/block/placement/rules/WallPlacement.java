package net.swofty.type.skyblockgeneric.block.placement.rules;

import net.minestom.server.coordinate.Point;
import net.minestom.server.instance.Instance;
import net.minestom.server.instance.block.Block;
import net.minestom.server.instance.block.BlockFace;
import net.minestom.server.instance.block.rule.BlockPlacementRule;
import net.swofty.type.generic.utility.BlockProps;
import net.swofty.type.skyblockgeneric.block.placement.BlockUtils;
import net.swofty.type.skyblockgeneric.block.placement.PlacementRule;
import net.swofty.type.skyblockgeneric.block.placement.states.BlockState;
import net.swofty.type.skyblockgeneric.block.placement.states.BlockStateManager;
import net.swofty.type.skyblockgeneric.block.placement.states.FenceGateState;
import net.swofty.type.skyblockgeneric.block.placement.states.WallState;
import net.swofty.type.skyblockgeneric.block.placement.states.state.Directional;
import net.swofty.type.skyblockgeneric.block.placement.states.state.WallHeight;

public class WallPlacement extends PlacementRule {

    public WallPlacement(Block block) {
        super(block);
    }

    @Override
    public boolean canPlace(BlockState blockState, BlockPlacementRule.PlacementState placementState) {
        return true;
    }

    @Override
    public boolean canUpdate(BlockState blockState, BlockPlacementRule.UpdateState updateState) {
        return updateState.fromFace() != BlockFace.BOTTOM;
    }

    @Override
    public void update(BlockState blockState, BlockPlacementRule.UpdateState updateState) {
        updateState(blockState, (Instance) updateState.instance(), updateState.blockPosition());
    }

    @Override
    public void place(BlockState blockState, BlockPlacementRule.PlacementState placementState) {
        updateState(blockState, (Instance) placementState.instance(), placementState.placePosition());
    }

    public void updateState(BlockState blockState, Instance instance, Point blockPosition) {
        WallState wall = (WallState) blockState;
        BlockState above = BlockStateManager.get(instance.getBlock(blockPosition.relative(BlockFace.TOP)));
        for (Directional direction : Directional.axis) {
            Point position = blockPosition.relative(direction.getMinestomBlockFace());
            Block neighbor = instance.isChunkLoaded(position) ? instance.getBlock(position) : Block.AIR;
            Directional opposite = direction.getOpposite();
            boolean solid = neighbor.collisionShape().isFaceFull(opposite.getMinestomBlockFace());
            boolean connected = shouldConnect(BlockStateManager.get(neighbor), solid, opposite);
            wall.setHeight(direction, getWallHeight(connected, direction, above));
        }
        wall.setPost(needUp(wall, above));
    }

    public WallHeight getWallHeight(boolean connected, Directional directional, BlockUtils selfBlock) {
        return getWallHeight(connected, directional, selfBlock.above().getState());
    }

    private WallHeight getWallHeight(boolean connected, Directional direction, BlockState above) {
        if (!connected) return WallHeight.NONE;
        boolean covered = above instanceof WallState wall ? wall.getHeight(direction) != WallHeight.NONE
                : above.block().collisionShape().isFaceFull(BlockFace.BOTTOM);
        return covered ? WallHeight.TALL : WallHeight.LOW;
    }

    public boolean shouldConnect(BlockState state, boolean sideSolid, Directional direction) {
        if (state instanceof FenceGateState gate) return gate.isParallel(state, direction);
        if (isWall(state)) return true;
        Block block = state.block();
        return isPane(block) || sideSolid && !cannotAttach(block);
    }

    public boolean needUp(BlockState state, BlockState upState) {
        if (upState instanceof WallState above && above.hasPost()) return true;
        WallState wall = (WallState) state;
        boolean east = wall.getHeight(Directional.EAST) != WallHeight.NONE;
        boolean west = wall.getHeight(Directional.WEST) != WallHeight.NONE;
        boolean north = wall.getHeight(Directional.NORTH) != WallHeight.NONE;
        boolean south = wall.getHeight(Directional.SOUTH) != WallHeight.NONE;
        if (east != west || north != south || !east && !north) return true;
        return east && north && !(upState instanceof WallState) && isSolidBlock(upState.block());
    }

    public boolean cannotAttach(Block blockIn) {
        return BlockProps.isLeaves(blockIn.defaultState()) || blockIn == Block.BARRIER || blockIn == Block.CARVED_PUMPKIN || blockIn == Block.JACK_O_LANTERN
                || blockIn == Block.MELON || blockIn == Block.PUMPKIN || blockIn.name().contains("shulker_box");
    }

    public boolean isSolidBlock(Block block) {
        return block.solid();
    }

    public boolean isFenceGate(Block block) {
        return BlockProps.isFenceGate(block.defaultState());
    }

    public boolean isWall(BlockState state) {
        return state instanceof WallState;
    }

    public boolean isPane(Block block) {
        return block.name().contains("pane") || block.compare(Block.IRON_BARS, Block.Comparator.ID);
    }
}
