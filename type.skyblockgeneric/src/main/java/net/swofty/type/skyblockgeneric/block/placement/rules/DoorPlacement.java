package net.swofty.type.skyblockgeneric.block.placement.rules;

import net.minestom.server.coordinate.Point;
import net.minestom.server.instance.Instance;
import net.minestom.server.instance.block.Block;
import net.minestom.server.instance.block.BlockFace;
import net.minestom.server.instance.block.rule.BlockPlacementRule;
import net.swofty.type.skyblockgeneric.block.placement.PlacementRule;
import net.swofty.type.skyblockgeneric.block.placement.states.BlockState;
import net.swofty.type.skyblockgeneric.block.placement.states.state.DoorHalf;
import net.swofty.type.skyblockgeneric.block.placement.states.state.Facing;
import net.swofty.type.skyblockgeneric.block.placement.states.state.Hinge;

public class DoorPlacement extends PlacementRule {

    public DoorPlacement(Block block) {
        super(block);
    }

    public static boolean canPlaceAt(Instance instance, Point position, BlockFace face) {
        var dimension = instance.getCachedDimensionType();
        return face != BlockFace.BOTTOM && position.blockY() > dimension.minY()
                && position.blockY() + 1 < dimension.maxY()
                && instance.getBlock(position).replaceable()
                && instance.getBlock(position.relative(BlockFace.TOP)).replaceable()
                && instance.getBlock(position.relative(BlockFace.BOTTOM)).collisionShape().isFaceFull(BlockFace.TOP);
    }

    @Override
    public boolean canPlace(BlockState blockState, BlockPlacementRule.PlacementState placementState) {
        return canPlaceAt((Instance) placementState.instance(), placementState.placePosition(), placementState.blockFace());
    }

    @Override
    public boolean canUpdate(BlockState blockState, BlockPlacementRule.UpdateState updateState) {
        return updateState.fromFace() == BlockFace.BOTTOM || updateState.fromFace() == BlockFace.TOP;
    }

    @Override
    public void update(BlockState blockState, BlockPlacementRule.UpdateState updateState) {
        boolean lower = blockState.get(DoorHalf.class) == DoorHalf.LOWER;
        BlockFace face = updateState.fromFace();
        if (!lower && face == BlockFace.TOP) return;
        Block neighbor = updateState.instance().getBlock(updateState.blockPosition().relative(face));
        if (lower && face == BlockFace.BOTTOM) {
            if (!neighbor.collisionShape().isFaceFull(BlockFace.TOP)) blockState.withBlock(Block.AIR);
            return;
        }
        if (!neighbor.compare(block(), Block.Comparator.ID)
                || !(lower ? "upper" : "lower").equals(neighbor.getProperty("half"))) {
            blockState.withBlock(Block.AIR);
            return;
        }
        blockState.map().putAll(neighbor.properties());
        blockState.set(lower ? DoorHalf.LOWER : DoorHalf.UPPER);
    }

    @Override
    public void place(BlockState blockState, BlockPlacementRule.PlacementState placementState) {
        Instance instance = (Instance) placementState.instance();
        if (placementState.playerPosition() != null) {
            float yaw = placementState.playerPosition().yaw();
            blockState.set(Facing.fromYaw(yaw));
            if (placementState.cursorPosition() != null) blockState.set(calculateHinge(placementState.cursorPosition(), yaw));
        }
        blockState.set(DoorHalf.LOWER);
        instance.setBlock(placementState.placePosition().relative(BlockFace.TOP),
                blockState.block().withProperty("half", DoorHalf.UPPER.getValue()));
    }

    public Hinge calculateHinge(Point hit, float yaw) {
        return switch (Facing.fromYaw(yaw)) {
            case EAST -> hit.z() > 0.5 ? Hinge.RIGHT : Hinge.LEFT;
            case WEST -> hit.z() < 0.5 ? Hinge.RIGHT : Hinge.LEFT;
            case NORTH -> hit.x() > 0.5 ? Hinge.RIGHT : Hinge.LEFT;
            case SOUTH -> hit.x() < 0.5 ? Hinge.RIGHT : Hinge.LEFT;
            default -> Hinge.LEFT;
        };
    }
}
