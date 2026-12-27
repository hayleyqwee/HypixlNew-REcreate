package net.swofty.type.skyblockgeneric.item.bow.juju;

import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.PlayerHand;
import net.minestom.server.entity.attribute.Attribute;
import net.minestom.server.event.entity.projectile.ProjectileCollideWithEntityEvent;
import net.minestom.server.event.player.PlayerHandAnimationEvent;
import net.minestom.server.event.player.PlayerUseItemEvent;
import net.minestom.server.instance.Instance;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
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
import net.swofty.type.skyblockgeneric.entity.ArrowEntityImpl;
import net.swofty.type.skyblockgeneric.entity.mob.SkyBlockMob;
import net.swofty.type.skyblockgeneric.entity.mob.mobs.minionMobs.MobMinionZombie;
import net.swofty.type.skyblockgeneric.entity.mob.mobs.theend.MobEnderman_42;
import net.swofty.type.skyblockgeneric.event.actions.item.ActionUseBow;
import net.swofty.type.skyblockgeneric.event.actions.item.ActionUseShortBow;
import net.swofty.type.skyblockgeneric.event.actions.player.mobdamage.PlayerActionArrowDamageMob;
import net.swofty.type.skyblockgeneric.item.ItemConfigParser;
import net.swofty.type.skyblockgeneric.item.SkyBlockItem;
import net.swofty.type.skyblockgeneric.slayer.SlayerRegistry;
import net.swofty.type.skyblockgeneric.slayer.SlayerType;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;
import net.swofty.type.skyblockgeneric.user.statistics.TemporaryStatistic;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.io.File;
import java.lang.reflect.Proxy;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ItemPresentationTest {
    private static final Pos ORIGIN = new Pos(8.5, 65, 8.5);
    private static final float TEST_MOB_HEALTH = 1000;
    private static HypixelTypeLoader previousLoader;
    private final ActionUseShortBow action = new ActionUseShortBow();
    private Instance world;
    private TestPlayer player;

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
        SlayerRegistry.loadAll();
        if (ItemAttribute.getPossibleAttributes().isEmpty()) ItemAttribute.registerItemAttributes();
        var weapons = YamlFileUtils.loadYaml(new File("configuration/skyblock/items/weapons.yml"));
        ((List<Map<String, Object>>) weapons.get("items")).stream()
                .filter(item -> ItemType.JUJU_SHORTBOW.name().equals(item.get("id")))
                .findFirst().map(ItemConfigParser::parseItem).orElseThrow().register();
    }

    @AfterAll
    static void stop() {
        HypixelConst.setTypeLoader(previousLoader);
        MinecraftServer.stopCleanly();
    }

    @BeforeEach
    void prepareShot() {
        world = MinecraftServer.getInstanceManager().createInstanceContainer();
        player = new TestPlayer();
        player.setInstance(world, ORIGIN).join();
        player.getSlayerData().progress(SlayerType.VOIDGLOOM_SERAPH).setXp(5_000);
        player.setItemInHand(PlayerHand.MAIN, new SkyBlockItem(ItemType.JUJU_SHORTBOW).getItemStack());
        player.getInventory().setItemStack(1, ItemStack.of(Material.ARROW, 4));
    }

    @AfterEach
    void unloadWorld() {
        world.getEntities().forEach(entity -> entity.remove());
        MinecraftServer.getInstanceManager().unregisterInstance(world);
    }

    @ParameterizedTest
    @CsvSource({"0, 10", "11.11, 10", "11.12, 9", "25, 8", "43, 7", "67, 6", "99.99, 6", "100, 5", "150, 5"})
    void effectiveAttackSpeedControlsTickBreakpoints(double attackSpeed, long cooldown) {
        player.getStatistics().boostStatistic(TemporaryStatistic.builder()
                .withStatistics(ItemStatistics.builder().withBase(ItemStatistic.BONUS_ATTACK_SPEED, attackSpeed).build())
                .withExpirationInMs(60_000).withDisplayName("Shortbow test attack speed").build());

        assertTrue(click().isCancelled());
        swing();
        assertEquals(1, arrows().size());
        assertEquals(3, player.getInventory().getItemStack(1).amount());

        player.ticks += cooldown - 1;
        swing();
        assertEquals(1, arrows().size());
        player.ticks++;
        swing();
        assertEquals(2, arrows().size());
        assertEquals(2, player.getInventory().getItemStack(1).amount());
    }

    @Test
    void requiresEndermanSlayerFiveBeforeSpendingAnArrow() {
        player.getSlayerData().progress(SlayerType.VOIDGLOOM_SERAPH).setXp(4_999);
        assertTrue(click().isCancelled());
        swing();
        assertTrue(arrows().isEmpty());
        assertEquals(4, player.getInventory().getItemStack(1).amount());

        player.getSlayerData().progress(SlayerType.VOIDGLOOM_SERAPH).setXp(5_000);
        swing();
        assertEquals(1, arrows().size());
        assertEquals(3, player.getInventory().getItemStack(1).amount());
    }

    @Test
    void oneArrowHitsAtMostThreeMobsIncludingEndermenEvenAfterChangingHeldItems() {
        var target = spawn(new MobEnderman_42(), ORIGIN.add(0, 0, 2.5));
        var nearest = spawn(new MobMinionZombie(), target.getPosition().add(1, 0, 0));
        var secondNearest = spawn(new MobMinionZombie(), target.getPosition().add(-1.5, 0, 0));
        var fourth = spawn(new MobMinionZombie(), target.getPosition().add(2, 0, 0));

        click();
        assertEquals(1, arrows().size());
        assertEquals(3, player.getInventory().getItemStack(1).amount());
        player.setItemInHand(PlayerHand.MAIN, ItemStack.AIR);
        arrows().getFirst().tick(System.currentTimeMillis());

        assertTrue(target.getHealth() < TEST_MOB_HEALTH);
        assertTrue(nearest.getHealth() < TEST_MOB_HEALTH);
        assertTrue(secondNearest.getHealth() < TEST_MOB_HEALTH);
        assertEquals(TEST_MOB_HEALTH, fourth.getHealth());
    }

    @Test
    void ordinaryBowShotDoesNotGainSplashWhenSwitchingToJuju() {
        var target = spawn(new MobMinionZombie(), ORIGIN.add(0, 0, 2.5));
        var nearby = spawn(new MobMinionZombie(), target.getPosition().add(1, 0, 0));

        var ordinaryBow = ItemStack.of(Material.BOW);
        player.setItemInHand(PlayerHand.MAIN, ordinaryBow);
        ActionUseBow.shootWithSpread(player, new SkyBlockItem(ordinaryBow), 1);
        player.setItemInHand(PlayerHand.MAIN, new SkyBlockItem(ItemType.JUJU_SHORTBOW).getItemStack());
        arrows().getFirst().tick(System.currentTimeMillis());

        assertTrue(target.getHealth() < TEST_MOB_HEALTH);
        assertEquals(TEST_MOB_HEALTH, nearby.getHealth());
    }

    private void swing() {
        action.onSwing(new PlayerHandAnimationEvent(player, PlayerHand.MAIN));
    }

    private PlayerUseItemEvent click() {
        var event = new PlayerUseItemEvent(player, PlayerHand.MAIN, player.getItemInMainHand(), 0);
        action.onRightClick(event);
        return event;
    }

    private List<ArrowEntityImpl> arrows() {
        return world.getEntities().stream().filter(ArrowEntityImpl.class::isInstance).map(ArrowEntityImpl.class::cast).toList();
    }

    private SkyBlockMob spawn(SkyBlockMob mob, Pos position) {
        mob.setInstance(world, position).join();
        mob.getAttribute(Attribute.MAX_HEALTH).setBaseValue(TEST_MOB_HEALTH);
        mob.setHealth(TEST_MOB_HEALTH);
        return mob;
    }

    private static final class TestPlayer extends SkyBlockPlayer {
        private final SkyBlockDataHandler profile = SkyBlockDataHandler.initUserWithDefaultData(getUuid(), UUID.randomUUID());
        private long ticks;

        private TestPlayer() {
            super(new GameProfile(UUID.randomUUID(), "JujuBow"), new PlayerConnection() {
                @Override public void sendPacket(SendablePacket packet) {}
                @Override public SocketAddress getRemoteAddress() { return new InetSocketAddress("localhost", 25565); }
            });
        }

        @Override public SkyBlockDataHandler getSkyblockDataHandler() { return profile; }
        @Override public long getAliveTicks() { return ticks; }
    }
}
