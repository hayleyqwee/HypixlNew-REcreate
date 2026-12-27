package net.swofty.type.skyblockgeneric.item.ability.bonemerang;

import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.entity.Entity;
import net.minestom.server.entity.EntityType;
import net.minestom.server.entity.damage.Damage;
import net.minestom.server.event.player.PlayerUseItemEvent;
import net.minestom.server.event.player.PlayerUseItemOnBlockEvent;
import net.minestom.server.instance.InstanceContainer;
import net.minestom.server.instance.block.Block;
import net.minestom.server.instance.block.BlockFace;
import net.minestom.server.network.packet.server.SendablePacket;
import net.minestom.server.network.player.GameProfile;
import net.minestom.server.network.player.PlayerConnection;
import net.swofty.commons.ServerType;
import net.swofty.commons.YamlFileUtils;
import net.swofty.commons.skyblock.item.ItemType;
import net.swofty.commons.skyblock.item.attribute.ItemAttribute;
import net.swofty.commons.skyblock.statistics.ItemStatistic;
import net.swofty.commons.skyblock.statistics.ItemStatistics;
import net.swofty.type.generic.HypixelConst;
import net.swofty.type.generic.HypixelTypeLoader;
import net.swofty.type.skyblockgeneric.data.SkyBlockDataHandler;
import net.swofty.type.skyblockgeneric.data.datapoints.DatapointCatacombs;
import net.swofty.type.skyblockgeneric.entity.mob.mobs.minionMobs.MobMinionZombie;
import net.swofty.type.skyblockgeneric.event.actions.item.ActionItemAbilityRightUse;
import net.swofty.type.skyblockgeneric.item.ItemConfigParser;
import net.swofty.type.skyblockgeneric.item.SkyBlockItem;
import net.swofty.type.skyblockgeneric.item.components.AbilityComponent;
import net.swofty.type.skyblockgeneric.item.handlers.ability.RegisteredAbility;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;
import net.swofty.type.skyblockgeneric.user.statistics.TemporaryStatistic;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.lang.reflect.Proxy;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static net.minestom.server.entity.PlayerHand.MAIN;
import static org.junit.jupiter.api.Assertions.*;

class ItemPresentationTest {
    private static final Pos ORIGIN = new Pos(8.5, 65, 1.5);
    private static HypixelTypeLoader previousLoader;

    @BeforeAll
    @SuppressWarnings("unchecked")
    static void initialize() throws Exception {
        MinecraftServer.init();
        previousLoader = HypixelConst.getTypeLoader();
        HypixelConst.setTypeLoader((HypixelTypeLoader) Proxy.newProxyInstance(
                HypixelTypeLoader.class.getClassLoader(), new Class<?>[]{HypixelTypeLoader.class},
                (_, method, _) -> method.getName().equals("getType") ? ServerType.SKYBLOCK_HUB : null));
        if (ItemAttribute.getPossibleAttributes().isEmpty()) ItemAttribute.registerItemAttributes();
        var weapons = YamlFileUtils.loadYaml(new File("configuration/skyblock/items/weapons.yml"));
        ((List<Map<String, Object>>) weapons.get("items")).stream()
                .filter(item -> Set.of("BONE_BOOMERANG", "STARRED_BONE_BOOMERANG").contains(item.get("id")))
                .map(ItemConfigParser::parseItem).forEach(item -> item.register());
    }

    @AfterAll
    static void stop() {
        HypixelConst.setTypeLoader(previousLoader);
        MinecraftServer.stopCleanly();
    }

    @Test
    void bothVariantsRegisterTheSameRightClickAbility() {
        assertSame(swing(new SkyBlockItem(ItemType.BONE_BOOMERANG)),
                swing(new SkyBlockItem(ItemType.STARRED_BONE_BOOMERANG)));
    }

    @Test
    void piercesTenTargetsOnBothLegsAndKeepsTheThrowingWeaponStats() {
        try (var game = new Fixture()) {
            var targets = new ArrayList<Target>();
            for (int i = 1; i <= 10; i++) targets.add(game.target(i));
            var outOfRange = game.target(15);

            game.rightClick();
            var bone = game.bone();
            assertFalse(game.cast(), "A bone cannot be thrown again before it returns");
            game.player.setHeldItemSlot((byte) 1);
            tickFlight(bone);

            for (Target target : targets) {
                assertEquals(2, target.hits.size());
                assertTrue(target.hits.getFirst() > 270);
                assertEquals(target.hits.getFirst() * 2, target.hits.getLast(), 0.001);
            }
            assertTrue(outOfRange.hits.isEmpty());
            assertTrue(bone.isRemoved());
            game.player.setHeldItemSlot((byte) 0);
            assertTrue(game.cast(), "The original bone is available after catching it");
        }
    }

    @Test
    void shattersOnTheEleventhTargetWithoutDamagingIt() {
        try (var game = new Fixture()) {
            var targets = new ArrayList<Target>();
            for (int i = 1; i <= 11; i++) targets.add(game.target(i));
            assertTrue(game.cast());
            var bone = game.bone();
            tickFlight(bone);
            assertTrue(bone.isRemoved());
            for (Target target : targets.subList(0, 10)) assertEquals(1, target.hits.size());
            assertTrue(targets.getLast().hits.isEmpty());
            assertFalse(game.cast());
        }
    }

    @Test
    void wallShattersBoneWithoutHittingBehindItAndOnlyTheThrownCopyIsUnavailable() {
        try (var game = new Fixture()) {
            var behindWall = game.target(6);
            var wall = ORIGIN.add(0, 1, 4);
            game.world.setBlock(wall, Block.STONE);
            new ActionItemAbilityRightUse().runOnBonemerangBlockUse(
                    new PlayerUseItemOnBlockEvent(game.player, MAIN, game.player.getItemInHand(MAIN), wall,
                            new Vec(0.5, 0.5, 0), BlockFace.NORTH));
            var bone = game.bone();
            tickFlight(bone);
            assertTrue(bone.isRemoved());
            assertTrue(behindWall.hits.isEmpty());
            assertFalse(game.cast(), "Shattered bone is still recovering");

            game.player.getInventory().setItemStack(1, new SkyBlockItem(ItemType.BONE_BOOMERANG).getItemStack());
            game.player.setHeldItemSlot((byte) 1);
            assertTrue(game.cast(), "Another copy is independent");
            for (int i = 0; i < 61; i++) MinecraftServer.getSchedulerManager().processTick();
            game.player.setHeldItemSlot((byte) 0);
            assertTrue(game.cast(), "Shattered copy recovers after three seconds");
        }
    }

    @Test
    void floorFourCompletionIsRequiredToThrow() {
        try (var game = new Fixture()) {
            game.player.profile.get(SkyBlockDataHandler.Data.CATACOMBS, DatapointCatacombs.class)
                    .setValue(new DatapointCatacombs.Progress(4, Set.of()));
            game.rightClick();
            assertTrue(game.world.getEntities().stream().noneMatch(entity -> entity.getEntityType() == EntityType.ITEM_DISPLAY));
        }
    }

    private static RegisteredAbility swing(SkyBlockItem item) {
        assertTrue(item.hasComponent(AbilityComponent.class));
        var ability = item.getComponent(AbilityComponent.class)
                .getAbility(RegisteredAbility.AbilityActivation.RIGHT_CLICK);
        assertNotNull(ability);
        assertEquals("Swing", ability.getName());
        return ability;
    }

    private static void tickFlight(Entity bone) {
        for (int i = 0; i < 100 && !bone.isRemoved(); i++) bone.tick(i * 50L);
    }

    private static final class Fixture implements AutoCloseable {
        private final TestPlayer player = new TestPlayer();
        private final InstanceContainer world = MinecraftServer.getInstanceManager().createInstanceContainer();

        private Fixture() {
            player.setInstance(world, ORIGIN).join();
            player.getInventory().setItemStack(0, new SkyBlockItem(ItemType.BONE_BOOMERANG).getItemStack());
            player.getStatistics().boostStatistic(TemporaryStatistic.builder()
                    .withStatistics(ItemStatistics.builder().withBase(ItemStatistic.CRITICAL_CHANCE, 100D).build())
                    .withExpirationInMs(60_000).withDisplayName("Bonemerang test crit chance").build());
        }

        private Target target(int distance) {
            var target = new Target();
            target.setInstance(world, ORIGIN.add(0, 0, distance)).join();
            return target;
        }

        private void rightClick() {
            new ActionItemAbilityRightUse().run(new PlayerUseItemEvent(player, MAIN, player.getItemInHand(MAIN), 0));
        }

        private boolean cast() {
            SkyBlockItem item = new SkyBlockItem(player.getItemInHand(MAIN));
            return swing(item).execute(player, item);
        }

        private Entity bone() {
            return world.getEntities().stream().filter(entity -> entity.getEntityType() == EntityType.ITEM_DISPLAY)
                    .findFirst().orElseThrow();
        }

        @Override public void close() {
            List.copyOf(world.getEntities()).forEach(Entity::remove);
            MinecraftServer.getInstanceManager().unregisterInstance(world);
        }
    }

    private static final class Target extends MobMinionZombie {
        private final List<Float> hits = new ArrayList<>();

        @Override public boolean damage(Damage damage) {
            hits.add(damage.getAmount());
            return true;
        }
    }

    private static final class TestPlayer extends SkyBlockPlayer {
        private final SkyBlockDataHandler profile = SkyBlockDataHandler.initUserWithDefaultData(getUuid(), UUID.randomUUID());

        private TestPlayer() {
            super(new GameProfile(UUID.randomUUID(), "BonemerangTest"), new PlayerConnection() {
                @Override public void sendPacket(SendablePacket packet) {}
                @Override public SocketAddress getRemoteAddress() { return new InetSocketAddress("localhost", 25565); }
            });
            profile.get(SkyBlockDataHandler.Data.CATACOMBS, DatapointCatacombs.class)
                    .setValue(new DatapointCatacombs.Progress(4, Set.of(4)));
        }

        @Override public SkyBlockDataHandler getSkyblockDataHandler() { return profile; }
    }
}
