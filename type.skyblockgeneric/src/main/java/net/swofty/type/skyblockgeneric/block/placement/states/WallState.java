package net.swofty.type.skyblockgeneric.block.placement.states;

import net.minestom.server.instance.block.Block;
import net.minestom.server.instance.block.BlockTags;
import net.minestom.server.registry.RegistryTag;
import net.swofty.type.skyblockgeneric.block.placement.states.state.BooleanState;
import net.swofty.type.skyblockgeneric.block.placement.states.state.Directional;
import net.swofty.type.skyblockgeneric.block.placement.states.state.WallHeight;
import org.jetbrains.annotations.NotNull;

public class WallState extends WaterloggedState {
    private static final RegistryTag<Block> WALLS = Block.staticRegistry().getTag(BlockTags.WALLS);

    public static boolean isWall(Block block) {
        return WALLS != null && WALLS.contains(Block.staticRegistry().getKey(block.id()));
    }

    public WallState(Block alternative) {
        super(alternative);
    }

    public WallHeight getHeight(Directional direction) {
        return get(direction, WallHeight.class);
    }

    public void setHeight(Directional direction, WallHeight height) {
        set(direction, height);
    }

    public boolean hasPost() {
        return get(BooleanState.Of(Directional.UP.getKey()));
    }

    public void setPost(boolean post) {
        set(BooleanState.Of(Directional.UP, post));
    }

    @NotNull
    @Override
    public WallState clone() {
        return new WallState(block());
    }
}
