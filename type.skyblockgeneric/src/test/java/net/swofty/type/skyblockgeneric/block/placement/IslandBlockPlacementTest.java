package net.swofty.type.skyblockgeneric.block.placement;

import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.entity.PlayerHand;
import net.minestom.server.event.player.PlayerBlockInteractEvent;
import net.minestom.server.event.player.PlayerBlockPlaceEvent;
import net.minestom.server.instance.InstanceContainer;
import net.minestom.server.instance.block.Block;
import net.minestom.server.instance.block.BlockFace;
import net.minestom.server.instance.block.BlockHandler;
import net.minestom.server.instance.block.rule.BlockPlacementRule;
import net.minestom.server.network.packet.server.SendablePacket;
import net.minestom.server.network.player.GameProfile;
import net.minestom.server.network.player.PlayerConnection;
import net.minestom.server.tag.Tag;
import net.swofty.commons.ServerType;
import net.swofty.commons.skyblock.item.attribute.ItemAttribute;
import net.swofty.type.generic.HypixelConst;
import net.swofty.type.generic.HypixelTypeLoader;
import net.swofty.type.skyblockgeneric.block.placement.states.BlockStateManager;
import net.swofty.type.skyblockgeneric.block.placement.states.WallState;
import net.swofty.type.skyblockgeneric.event.actions.player.blocks.ActionBlockInteract;
import net.swofty.type.skyblockgeneric.event.actions.player.blocks.ActionBlockPlaceable;
import net.swofty.type.skyblockgeneric.garden.SkyBlockEditableWorldHandle;
import net.swofty.type.skyblockgeneric.garden.WorldBuildLimits;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.lang.reflect.Proxy;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class IslandBlockPlacementTest {
    private static final BlockVec BASE = new BlockVec(8, 64, 8);
    private static final BlockVec TOP = BASE.relative(BlockFace.TOP);
    private static final BlockVec FLOOR = BASE.relative(BlockFace.BOTTOM);
    private static final BlockVec EAST = BASE.relative(BlockFace.EAST);
    private static final Tag<Boolean> PLACED = Tag.Boolean("player_placed");
    private static HypixelTypeLoader previousLoader;
    private static ServerType serverType;
    private InstanceContainer world;
    private SkyBlockPlayer player;
    private SkyBlockEditableWorldHandle island;

    @BeforeAll static void initialize() {
        MinecraftServer.init();
        if (ItemAttribute.getPossibleAttributes().isEmpty()) ItemAttribute.registerItemAttributes();
        previousLoader = HypixelConst.getTypeLoader();
        HypixelConst.setTypeLoader((HypixelTypeLoader) Proxy.newProxyInstance(
                HypixelTypeLoader.class.getClassLoader(), new Class[]{HypixelTypeLoader.class},
                (_, method, _) -> method.getName().equals("getType") ? serverType : null));
        BlockPlacementManager.registerAll();
    }

    @AfterAll static void stop() {
        HypixelConst.setTypeLoader(previousLoader);
        MinecraftServer.stopCleanly();
    }

    @BeforeEach void setup() {
        serverType = ServerType.SKYBLOCK_ISLAND;
        island = () -> new WorldBuildLimits(-80, 80, -80, 80);
        world = MinecraftServer.getInstanceManager().createInstanceContainer();
        world.loadChunk(0, 0).join();
        world.setBlock(FLOOR, Block.STONE);
        player = new SkyBlockPlayer(new GameProfile(UUID.randomUUID(), "IslandBuilder"), new PlayerConnection() {
            @Override public void sendPacket(SendablePacket packet) {}
            @Override public SocketAddress getRemoteAddress() { return new InetSocketAddress("localhost", 25565); }
        }) {
            @Override public SkyBlockEditableWorldHandle getEditableWorldHandle() { return island; }
        };
    }

    @AfterEach void unload() {
        MinecraftServer.getInstanceManager().unregisterInstance(world);
    }

    private void place(BlockVec position, Block block) {
        assertTrue(world.placeBlock(new BlockHandler.PlayerPlacement(block, world.getBlock(position), world,
                position, player, PlayerHand.MAIN, BlockFace.TOP, 0.25f, 1, 0.25f)));
    }

    private PlayerBlockInteractEvent click(BlockVec position) {
        var event = new PlayerBlockInteractEvent(player, PlayerHand.MAIN, world, world.getBlock(position),
                position, Vec.ZERO, BlockFace.NORTH);
        new ActionBlockInteract().onInteract(event);
        return event;
    }

    @Test void occupiedDoorwayIsRejectedBeforeTheItemIsConsumed() {
        world.setBlock(TOP, Block.DIAMOND_BLOCK);
        var event = new PlayerBlockPlaceEvent(player, world, Block.OAK_DOOR, BlockFace.TOP, BASE, Vec.ZERO, PlayerHand.MAIN);
        new ActionBlockPlaceable().onPlace(event);
        assertTrue(event.isCancelled());
        place(BASE, Block.OAK_DOOR);
        assertTrue(world.getBlock(BASE).air());
        assertEquals(Block.DIAMOND_BLOCK, world.getBlock(TOP));
    }

    @Test void unsupportedDoorAndDoorAboveBuildHeightAreRejected() {
        place(EAST, Block.OAK_DOOR);
        assertTrue(world.getBlock(EAST).air());
        assertTrue(world.getBlock(EAST.relative(BlockFace.TOP)).air());
        var ceiling = BASE.withBlockY(world.getCachedDimensionType().maxY() - 1);
        world.setBlock(ceiling.relative(BlockFace.BOTTOM), Block.STONE);
        place(ceiling, Block.OAK_DOOR);
        assertTrue(world.getBlock(ceiling).air());
    }

    @Test void openingEitherDoorHalfUpdatesBothAndPreservesPlacementTags() {
        place(BASE, Block.OAK_DOOR.withTag(PLACED, true));
        assertEquals("lower", world.getBlock(BASE).getProperty("half"));
        assertEquals("upper", world.getBlock(TOP).getProperty("half"));
        assertEquals("south", world.getBlock(BASE).getProperty("facing"));
        assertEquals("right", world.getBlock(BASE).getProperty("hinge"));
        assertTrue(click(TOP).isBlockingItemUse());
        for (var position : new BlockVec[]{BASE, TOP}) {
            assertEquals("true", world.getBlock(position).getProperty("open"));
            assertEquals(true, world.getBlock(position).getTag(PLACED));
        }
        assertTrue(click(BASE).isBlockingItemUse());
        assertEquals("false", world.getBlock(BASE).getProperty("open"));
        assertEquals("false", world.getBlock(TOP).getProperty("open"));
    }

    @Test void ironDoorIgnoresManualClicksButMirrorsStateUpdates() {
        place(BASE, Block.IRON_DOOR);
        click(BASE);
        assertEquals("false", world.getBlock(BASE).getProperty("open"));
        world.setBlock(BASE, world.getBlock(BASE).withProperty("powered", "true").withProperty("open", "true"));
        assertEquals("true", world.getBlock(TOP).getProperty("powered"));
        assertEquals("true", world.getBlock(TOP).getProperty("open"));
    }

    @Test void doorsOutsideEditableIslandsAreUntouched() {
        place(BASE, Block.OAK_DOOR);
        serverType = ServerType.SKYBLOCK_HUB;
        assertFalse(click(TOP).isBlockingItemUse());
        serverType = ServerType.SKYBLOCK_ISLAND;
        island = null;
        assertFalse(click(BASE).isBlockingItemUse());
        assertEquals("false", world.getBlock(BASE).getProperty("open"));
        assertEquals("false", world.getBlock(TOP).getProperty("open"));
    }

    @ParameterizedTest @ValueSource(ints = {-1, 0, 1})
    void removingSupportOrEitherHalfClearsTheDoor(int offset) {
        place(BASE, Block.OAK_DOOR);
        world.setBlock(BASE.add(0, offset, 0), Block.AIR);
        assertTrue(world.getBlock(BASE).air());
        assertTrue(world.getBlock(TOP).air());
    }

    @Test void directionalBooleanBlocksAreNotWalls() {
        for (var block : new Block[]{Block.VINE, Block.BROWN_MUSHROOM_BLOCK, Block.CHORUS_PLANT}) {
            assertFalse(BlockStateManager.get(block) instanceof WallState, block.name());
            place(BASE, block);
            assertTrue(world.getBlock(BASE).compare(block, Block.Comparator.ID));
        }
    }

    @Test void wallsRecalculateSidesHeightAndPostWithoutDrainingWater() {
        world.setBlock(EAST, Block.STONE);
        place(BASE, Block.COBBLESTONE_WALL.withProperty("waterlogged", "true"));
        assertEquals("low", world.getBlock(BASE).getProperty("east"));
        assertEquals("true", world.getBlock(BASE).getProperty("up"));
        world.setBlock(BASE.relative(BlockFace.WEST), Block.BRICK_WALL);
        assertEquals("false", world.getBlock(BASE).getProperty("up"));
        world.setBlock(TOP, Block.STONE);
        assertEquals("tall", world.getBlock(BASE).getProperty("east"));
        assertEquals("tall", world.getBlock(BASE).getProperty("west"));
        world.setBlock(EAST, Block.AIR);
        assertEquals("none", world.getBlock(BASE).getProperty("east"));
        assertEquals("true", world.getBlock(BASE).getProperty("up"));
        assertEquals("true", world.getBlock(BASE).getProperty("waterlogged"));
    }

    @Test void stackedWallRaisesOnlyMatchingSideAndKeepsTheUpperPost() {
        world.setBlock(EAST, Block.STONE);
        world.setBlock(BASE.relative(BlockFace.WEST), Block.STONE);
        place(BASE, Block.COBBLESTONE_WALL);
        world.setBlock(EAST.relative(BlockFace.TOP), Block.STONE);
        place(TOP, Block.BRICK_WALL);
        assertEquals("tall", world.getBlock(BASE).getProperty("east"));
        assertEquals("low", world.getBlock(BASE).getProperty("west"));
        assertEquals("true", world.getBlock(BASE).getProperty("up"));
    }

    @Test void wallConnectsOnlyAcrossTheGateAndUpdatesWhenGateTurns() {
        world.setBlock(EAST, Block.OAK_FENCE_GATE.withProperty("facing", "north"));
        place(BASE, Block.COBBLESTONE_WALL);
        assertEquals("low", world.getBlock(BASE).getProperty("east"));
        // Minestom suppresses a return to the original placement state until the tick ends.
        world.tick(System.nanoTime());
        world.setBlock(EAST, Block.OAK_FENCE_GATE.withProperty("facing", "east"));
        assertEquals("east", world.getBlock(EAST).getProperty("facing"));
        assertEquals("none", world.getBlock(BASE).getProperty("east"));
        world.tick(System.nanoTime());
        world.setBlock(EAST, Block.OAK_FENCE_GATE.withProperty("facing", "south"));
        assertEquals("low", world.getBlock(BASE).getProperty("east"));
    }

    @Test void wallRuleDisconnectsFromPerpendicularGateEvenWithNoTick() {
        world.setBlock(EAST, Block.OAK_FENCE_GATE.withProperty("facing", "east"));
        Block wall = Block.COBBLESTONE_WALL.withProperty("east", "low");
        var rule = MinecraftServer.getBlockManager().getBlockPlacementRule(wall);
        var update = new BlockPlacementRule.UpdateState(world, BASE, wall, BlockFace.EAST);
        assertEquals("none", rule.blockUpdate(update).getProperty("east"));
    }

    @Test void gateReflectsAddedAndRemovedWallWithoutClosing() {
        place(EAST, Block.OAK_FENCE_GATE.withProperty("open", "true"));
        assertEquals("false", world.getBlock(EAST).getProperty("in_wall"));
        world.tick(System.nanoTime());
        place(BASE, Block.BRICK_WALL);
        assertEquals("true", world.getBlock(EAST).getProperty("in_wall"));
        assertEquals("true", world.getBlock(EAST).getProperty("open"));
        world.tick(System.nanoTime());
        world.setBlock(BASE, Block.AIR);
        assertEquals("false", world.getBlock(EAST).getProperty("in_wall"));
        assertEquals("true", world.getBlock(EAST).getProperty("open"));
    }

    @Test void replacingUpperDoorHalfDoesNotEraseReplacementOrNeighboringDoor() {
        world.setBlock(EAST.relative(BlockFace.BOTTOM), Block.STONE);
        place(BASE, Block.OAK_DOOR);
        place(EAST, Block.BIRCH_DOOR);
        world.tick(System.nanoTime());
        world.setBlock(TOP, Block.GOLD_BLOCK);
        assertTrue(world.getBlock(BASE).air());
        assertEquals(Block.GOLD_BLOCK, world.getBlock(TOP));
        assertEquals("lower", world.getBlock(EAST).getProperty("half"));
        assertEquals("upper", world.getBlock(EAST.relative(BlockFace.TOP)).getProperty("half"));
    }
}
