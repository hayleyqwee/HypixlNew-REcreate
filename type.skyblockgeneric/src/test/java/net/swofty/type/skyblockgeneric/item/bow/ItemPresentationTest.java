package net.swofty.type.skyblockgeneric.item.bow;

import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.PlayerHand;
import net.minestom.server.entity.attribute.Attribute;
import net.minestom.server.event.entity.projectile.ProjectileCollideWithEntityEvent;
import net.minestom.server.event.item.PlayerCancelItemUseEvent;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.network.packet.server.SendablePacket;
import net.minestom.server.network.player.GameProfile;
import net.minestom.server.network.player.PlayerConnection;
import net.minestom.server.tag.Tag;
import net.swofty.commons.ServerType;
import net.swofty.commons.YamlFileUtils;
import net.swofty.commons.skyblock.item.ItemType;
import net.swofty.commons.skyblock.item.attribute.ItemAttribute;
import net.swofty.commons.skyblock.statistics.ItemStatistic;
import net.swofty.commons.skyblock.statistics.ItemStatistics;
import net.swofty.type.generic.HypixelConst;
import net.swofty.type.generic.HypixelTypeLoader;
import net.swofty.type.skyblockgeneric.data.SkyBlockDataHandler;
import net.swofty.type.skyblockgeneric.entity.ArrowEntityImpl;
import net.swofty.type.skyblockgeneric.entity.mob.mobs.minionMobs.MobMinionZombie;
import net.swofty.type.skyblockgeneric.event.actions.item.ActionUseBow;
import net.swofty.type.skyblockgeneric.event.actions.player.mobdamage.PlayerActionArrowDamageMob;
import net.swofty.type.skyblockgeneric.item.ItemConfigParser;
import net.swofty.type.skyblockgeneric.item.SkyBlockItem;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;
import net.swofty.type.skyblockgeneric.user.statistics.TemporaryStatistic;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.io.File;
import java.lang.reflect.Proxy;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ItemPresentationTest {
    private static final Tag<String> BOW_KILLS = Tag.String("bow_kills").defaultValue("0");
    private static HypixelTypeLoader previousLoader;

    @BeforeAll
    @SuppressWarnings("unchecked")
    static void initialize() throws Exception {
        MinecraftServer.init();
        previousLoader = HypixelConst.getTypeLoader();
        HypixelConst.setTypeLoader((HypixelTypeLoader) Proxy.newProxyInstance(
                HypixelTypeLoader.class.getClassLoader(), new Class<?>[]{HypixelTypeLoader.class},
                (_, method, _) -> method.getName().equals("getType") ? ServerType.SKYBLOCK_HUB : null));
        MinecraftServer.getGlobalEventHandler().addListener(ProjectileCollideWithEntityEvent.class,
                new PlayerActionArrowDamageMob()::run);
        if (ItemAttribute.getPossibleAttributes().isEmpty()) ItemAttribute.registerItemAttributes();
        var weapons = YamlFileUtils.loadYaml(new File("configuration/skyblock/items/weapons.yml"));
        ((List<Map<String, Object>>) weapons.get("items")).stream()
                .filter(item -> List.of("HURRICANE_BOW", "RUNAANS_BOW").contains(item.get("id")))
                .forEach(item -> ItemConfigParser.parseItem(item).register());
    }

    @AfterAll
    static void stop() {
        HypixelConst.setTypeLoader(previousLoader);
        MinecraftServer.stopCleanly();
    }

    @ParameterizedTest
    @CsvSource({"RUNAANS_BOW, 0.4", "HURRICANE_BOW, 1.0"})
    void sideArrowDamageUsesTheFiringBowAfterSwitchingItems(ItemType weapon, double sideMultiplier) {
        var instances = MinecraftServer.getInstanceManager();
        var world = instances.createInstanceContainer();
        var player = new TestPlayer();
        try {
            var origin = new Pos(8.5, 65, 8.5);
            player.setInstance(world, origin).join();
            player.getStatistics().boostStatistic(TemporaryStatistic.builder()
                    .withStatistics(ItemStatistics.builder().withBase(ItemStatistic.DAMAGE, 100D)
                            .withBase(ItemStatistic.CRITICAL_CHANCE, 100D).build())
                    .withExpirationInMs(60_000).withDisplayName("Bow test damage").build());
            var bow = new SkyBlockItem(weapon).getItemStack().withTag(BOW_KILLS, "50");
            player.setItemInHand(PlayerHand.MAIN, bow);
            player.getInventory().setItemStack(1, ItemStack.of(Material.ARROW, 2));

            new ActionUseBow().run(new PlayerCancelItemUseEvent(player, PlayerHand.MAIN, bow, 20));

            var arrows = world.getEntities().stream().filter(ArrowEntityImpl.class::isInstance)
                    .map(ArrowEntityImpl.class::cast).toList();
            assertEquals(3, arrows.size());
            assertEquals(1, player.getInventory().getItemStack(1).amount());
            player.setItemInHand(PlayerHand.MAIN, ItemStack.AIR);

            double centerDamage = 0;
            var sideDamage = new ArrayList<Double>();
            for (var arrow : arrows) {
                var target = new MobMinionZombie();
                target.setInstance(world, origin.add(0, 0, 2.5)).join();
                target.getAttribute(Attribute.MAX_HEALTH).setBaseValue(1000);
                target.setHealth(1000);
                MinecraftServer.getGlobalEventHandler().call(
                        new ProjectileCollideWithEntityEvent(arrow, target.getPosition(), target));
                double damage = 1000 - target.getHealth();
                if (arrow.getVelocity().x() == 0) centerDamage = damage;
                else sideDamage.add(damage);
            }
            assertTrue(centerDamage > 0);
            assertEquals(2, sideDamage.size());
            for (double damage : sideDamage) assertEquals(centerDamage * sideMultiplier, damage, 0.001);
        } finally {
            world.getEntities().forEach(entity -> entity.remove());
            instances.unregisterInstance(world);
        }
    }

    @ParameterizedTest
    @CsvSource({"HURRICANE_BOW, 1, true, 20", "HURRICANE_BOW, 1000, false, 19", "RUNAANS_BOW, 1, true, 19"})
    void onlyALethalHitFromTheFiringHurricaneBowAdvancesIt(ItemType weapon, float health,
                                                           boolean killed, int expectedKills) {
        var instances = MinecraftServer.getInstanceManager();
        var world = instances.createInstanceContainer();
        var player = new TestPlayer();
        try {
            var origin = new Pos(8.5, 65, 8.5);
            player.setInstance(world, origin).join();
            player.getStatistics().boostStatistic(TemporaryStatistic.builder()
                    .withStatistics(ItemStatistics.builder().withBase(ItemStatistic.DAMAGE, 10D).build())
                    .withExpirationInMs(60_000).withDisplayName("Bow test damage").build());
            var target = new MobMinionZombie();
            target.setInstance(world, origin.add(0, 0, 2.5)).join();
            target.getAttribute(Attribute.MAX_HEALTH).setBaseValue(1000);
            target.setHealth(health);

            var bow = new SkyBlockItem(weapon).getItemStack().withTag(BOW_KILLS, "19");
            player.setItemInHand(PlayerHand.MAIN, bow);
            player.getInventory().setItemStack(1, ItemStack.of(Material.ARROW));
            var otherBow = new SkyBlockItem(ItemType.HURRICANE_BOW).getItemStack().withTag(BOW_KILLS, "19");
            player.getInventory().setItemStack(2, otherBow);
            var action = new ActionUseBow();
            action.run(new PlayerCancelItemUseEvent(player, PlayerHand.MAIN, bow, 20));

            var firingBow = player.getItemInMainHand();
            player.getInventory().setItemStack(2, firingBow);
            player.setItemInHand(PlayerHand.MAIN, otherBow);
            var arrow = world.getEntities().stream().filter(ArrowEntityImpl.class::isInstance)
                    .map(ArrowEntityImpl.class::cast).filter(entity -> entity.getVelocity().x() == 0).findFirst().orElseThrow();
            arrow.tick(System.currentTimeMillis());

            assertTrue(target.getHealth() < health, "The arrow should inflict damage through collision");
            assertEquals(killed, target.isDead());
            assertEquals("19", player.getItemInMainHand().getTag(BOW_KILLS));
            assertEquals(Integer.toString(expectedKills), player.getInventory().getItemStack(2).getTag(BOW_KILLS));
            if (expectedKills == 20) {
                player.getInventory().setItemStack(1, ItemStack.of(Material.ARROW));
                player.setHeldItemSlot((byte) 2);
                action.run(new PlayerCancelItemUseEvent(player, PlayerHand.MAIN, player.getItemInMainHand(), 20));
                assertEquals(2, world.getEntities().stream().filter(ArrowEntityImpl.class::isInstance).count());
            }
        } finally {
            world.getEntities().forEach(entity -> entity.remove());
            instances.unregisterInstance(world);
        }
    }

    @ParameterizedTest
    @CsvSource({"0, 1", "19, 1", "20, 2", "49, 2", "50, 3", "99, 3", "100, 4", "249, 4", "250, 5", "314, 5"})
    void bowReleaseUsesTheBowsOwnTempestTier(int kills, int expectedCount) {
        var instances = MinecraftServer.getInstanceManager();
        var world = instances.createInstanceContainer();
        var player = new TestPlayer();
        try {
            player.setInstance(world, new Pos(8.5, 65, 8.5)).join();
            ItemStack bow = new SkyBlockItem(ItemType.HURRICANE_BOW).getItemStack();
            if (kills != 0) bow = bow.withTag(BOW_KILLS, Integer.toString(kills));
            player.setItemInHand(PlayerHand.MAIN, bow);
            player.getInventory().setItemStack(1, ItemStack.of(Material.ARROW));

            new ActionUseBow().run(new PlayerCancelItemUseEvent(player, PlayerHand.MAIN, bow, 20));

            var arrows = world.getEntities().stream().filter(ArrowEntityImpl.class::isInstance).toList();
            assertEquals(expectedCount, arrows.size());
            assertTrue(player.getInventory().getItemStack(1).isAir());
            if (expectedCount == 5) {
                var offsets = arrows.stream().map(arrow -> Math.toDegrees(
                        Math.atan2(-arrow.getVelocity().x(), arrow.getVelocity().z()))).sorted().toList();
                for (int i = 0; i < offsets.size(); i++) {
                    assertEquals((i - 2) * 7.5, offsets.get(i), 0.001);
                }
            }
        } finally {
            world.getEntities().forEach(entity -> entity.remove());
            instances.unregisterInstance(world);
        }
    }

    private static final class TestPlayer extends SkyBlockPlayer {
        private final SkyBlockDataHandler profile = SkyBlockDataHandler.initUserWithDefaultData(getUuid(), UUID.randomUUID());

        private TestPlayer() {
            super(new GameProfile(UUID.randomUUID(), "HurricaneBow"), new PlayerConnection() {
                @Override public void sendPacket(SendablePacket packet) {}
                @Override public SocketAddress getRemoteAddress() { return new InetSocketAddress("localhost", 25565); }
            });
        }

        @Override public SkyBlockDataHandler getSkyblockDataHandler() { return profile; }
    }
}
