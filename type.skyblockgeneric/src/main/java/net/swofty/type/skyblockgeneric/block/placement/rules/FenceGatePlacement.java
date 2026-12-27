package net.swofty.type.skyblockgeneric.block.placement.rules;

import net.minestom.server.coordinate.Point;
import net.minestom.server.instance.Instance;
import net.minestom.server.instance.block.Block;
import net.minestom.server.instance.block.BlockFace;
import net.minestom.server.instance.block.rule.BlockPlacementRule;
import net.swofty.type.skyblockgeneric.block.placement.BlockUtils;
import net.swofty.type.skyblockgeneric.block.placement.PlacementRule;
import net.swofty.type.skyblockgeneric.block.placement.states.BlockState;
import net.swofty.type.skyblockgeneric.block.placement.states.FenceGateState;
import net.swofty.type.skyblockgeneric.block.placement.states.WallState;

public class FenceGatePlacement extends PlacementRule {

    public FenceGatePlacement(Block block) {
        super(block);
    }

    @Override
    public boolean canPlace(BlockState blockState, BlockPlacementRule.PlacementState placementState) {
        return true;
    }

    @Override
    public boolean canUpdate(BlockState blockState, BlockPlacementRule.UpdateState updateState) {
        return updateState.fromFace() != BlockFace.TOP && updateState.fromFace() != BlockFace.BOTTOM;
    }

    @Override
    public void update(BlockState blockState, BlockPlacementRule.UpdateState updateState) {
        updateInWall((FenceGateState) blockState, (Instance) updateState.instance(), updateState.blockPosition());
    }

    @Override
    public void place(BlockState blockState, BlockPlacementRule.PlacementState placementState) {
        updateInWall((FenceGateState) blockState, (Instance) placementState.instance(), placementState.placePosition());
    }

    private void updateInWall(FenceGateState gate, Instance instance, Point position) {
        BlockFace side = gate.getFacing().rotateY().getMinestomBlockFace();
        Point left = position.relative(side.getOppositeFace());
        Point right = position.relative(side);
        gate.setInWall(instance.isChunkLoaded(left) && WallState.isWall(instance.getBlock(left))
                || instance.isChunkLoaded(right) && WallState.isWall(instance.getBlock(right)));
    }

    public boolean isWall(BlockUtils alsBlock) {
        return isWall(alsBlock.getState());
    }

    public boolean isWall(BlockState state) {
        return state instanceof WallState;
    }
}
