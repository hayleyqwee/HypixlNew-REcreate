package net.swofty.type.skyblockgeneric.item.bow.terminator;

import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.PlayerHand;
import net.minestom.server.entity.attribute.Attribute;
import net.minestom.server.event.entity.projectile.ProjectileCollideWithEntityEvent;
import net.minestom.server.event.player.PlayerHandAnimationEvent;
import net.minestom.server.event.player.PlayerUseItemEvent;
import net.minestom.server.instance.Instance;
import net.minestom.server.instance.block.Block;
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
import net.swofty.type.generic.data.datapoints.DatapointInteger;
import net.swofty.type.skyblockgeneric.data.SkyBlockDataHandler;
import net.swofty.type.skyblockgeneric.entity.ArrowEntityImpl;
import net.swofty.type.skyblockgeneric.entity.mob.SkyBlockMob;
import net.swofty.type.skyblockgeneric.entity.mob.mobs.minionMobs.MobMinionZombie;
import net.swofty.type.skyblockgeneric.entity.mob.mobs.theend.MobEnderman_42;
import net.swofty.type.skyblockgeneric.event.actions.item.ActionUseShortBow;
import net.swofty.type.skyblockgeneric.event.actions.player.mobdamage.PlayerActionArrowDamageMob;
import net.swofty.type.skyblockgeneric.item.ItemConfigParser;
import net.swofty.type.skyblockgeneric.item.SkyBlockItem;
import net.swofty.type.skyblockgeneric.slayer.SlayerRegistry;
import net.swofty.type.skyblockgeneric.slayer.SlayerType;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;
import net.swofty.type.skyblockgeneric.user.statistics.TemporaryStatistic;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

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
    private static final float MOB_HEALTH = 1_000;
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
                .filter(item -> ItemType.TERMINATOR.name().equals(item.get("id")))
                .findFirst().map(ItemConfigParser::parseItem).orElseThrow().register();
    }

    @AfterAll
    static void stop() {
        HypixelConst.setTypeLoader(previousLoader);
        MinecraftServer.stopCleanly();
    }

    @BeforeEach
    void prepare() {
        world = MinecraftServer.getInstanceManager().createInstanceContainer();
        player = new TestPlayer();
        player.setInstance(world, ORIGIN).join();
        player.getSlayerData().progress(SlayerType.VOIDGLOOM_SERAPH).setXp(100_000);
        player.setItemInHand(PlayerHand.MAIN, new SkyBlockItem(ItemType.TERMINATOR).getItemStack());
        player.getInventory().setItemStack(1, ItemStack.of(Material.ARROW, 4));
        soulflow().setValue(2);
        player.getStatistics().boostStatistic(TemporaryStatistic.builder()
                .withStatistics(ItemStatistics.builder().withBase(ItemStatistic.DAMAGE, -250D)
                        .withBase(ItemStatistic.CRITICAL_CHANCE, -100D).build())
                .withExpirationInMs(60_000).withDisplayName("Terminator test damage").build());
    }

    @AfterEach
    void unload() {
        world.getEntities().forEach(entity -> entity.remove());
        MinecraftServer.getInstanceManager().unregisterInstance(world);
    }

    @Test
    void threeArrowsCostOneAndUseHalfSecondBaseShotCooldown() {
        assertTrue(rightClick().isCancelled());
        assertEquals(3, arrows().size());
        assertEquals(3, player.getInventory().getItemStack(1).amount());
        player.ticks = 7;
        rightClick();
        assertEquals(3, arrows().size());
        player.ticks = 8;
        rightClick();
        assertEquals(6, arrows().size());
        assertEquals(2, player.getInventory().getItemStack(1).amount());
    }

    @Test
    void requiresEndermanSlayerSevenBeforeConsumingAmmo() {
        player.getSlayerData().progress(SlayerType.VOIDGLOOM_SERAPH).setXp(99_999);
        assertTrue(rightClick().isCancelled());
        swing();
        assertTrue(arrows().isEmpty());
        assertEquals(4, player.getInventory().getItemStack(1).amount());
        assertEquals(2, soulflow().getValue());
    }

    @Test
    void chargedSalvationSpendsOnlySoulflowAndAlwaysCritsOnFiveNearestMobs() {
        var line = List.of(zombie(12), zombie(10), zombie(8), zombie(6), zombie(4), zombie(2));
        var offAxis = spawn(new MobMinionZombie(), ORIGIN.add(1, 0, 3));
        var enderman = spawn(new MobEnderman_42(), ORIGIN.add(3, 0, 2.5));
        rightClick();
        var shots = arrows();
        assertEquals(3, shots.size());
        collide(shots.get(0), enderman);
        landOffAxis(shots.get(1));
        assertTrue(enderman.getHealth() < MOB_HEALTH);
        swing();
        assertEquals(2, soulflow().getValue());
        landOffAxis(shots.get(2));

        rightClick();
        assertEquals(2, soulflow().getValue());
        swing();

        assertEquals(1, soulflow().getValue());
        assertEquals(3, player.getInventory().getItemStack(1).amount());
        assertEquals(3, arrows().size());
        var stats = player.getStatistics().allStatistics(player, line.getLast());
        double strengthFactor = 1 + stats.getOverall(ItemStatistic.STRENGTH) / 100;
        double critFactor = 1 + stats.getOverall(ItemStatistic.CRITICAL_DAMAGE) / 100;
        assertEquals(stats.getOverall(ItemStatistic.DAMAGE) * strengthFactor * critFactor,
                MOB_HEALTH - line.getLast().getHealth(), 0.01);
        assertEquals(MOB_HEALTH, line.getFirst().getHealth());
        assertEquals(MOB_HEALTH, offAxis.getHealth());
        line.subList(1, 6).forEach(mob -> assertTrue(mob.getHealth() < MOB_HEALTH));
    }

    @Test
    void missedFuelCheckKeepsChargeAndSolidBlocksStopTheBeam() {
        var ahead = zombie(3);
        var behind = zombie(9);
        world.setBlock(8, 66, 14, Block.STONE);
        rightClick();
        arrows().forEach(this::landOffAxis);
        soulflow().setValue(0);
        swing();
        assertEquals(MOB_HEALTH, ahead.getHealth());
        soulflow().setValue(1);
        swing();
        assertEquals(0, soulflow().getValue());
        assertTrue(ahead.getHealth() < MOB_HEALTH);
        assertEquals(MOB_HEALTH, behind.getHealth());
    }

    @Test
    void salvationHasItsOwnFiveTickCooldownAndDoesNotBlockShooting() {
        rightClick();
        var firstVolley = arrows();
        firstVolley.forEach(this::landOffAxis);
        player.ticks = 8;
        swing();
        assertEquals(1, soulflow().getValue());

        rightClick();
        var secondVolley = arrows().stream().filter(arrow -> !firstVolley.contains(arrow)).toList();
        assertEquals(3, secondVolley.size());
        secondVolley.forEach(this::landOffAxis);
        player.ticks = 12;
        swing();
        assertEquals(1, soulflow().getValue());
        player.ticks = 13;
        swing();
        assertEquals(0, soulflow().getValue());
        assertEquals(2, player.getInventory().getItemStack(1).amount());
    }

    @Test
    void arrowsFromPreviousProfileCannotChargeSalvationOnTheNewProfile() {
        rightClick();
        var firstVolley = arrows();
        landOffAxis(firstVolley.getFirst());
        player.profile = SkyBlockDataHandler.initUserWithDefaultData(player.getUuid(), UUID.randomUUID());
        player.getSlayerData().progress(SlayerType.VOIDGLOOM_SERAPH).setXp(100_000);
        soulflow().setValue(1);
        player.ticks = 8;
        rightClick();
        var secondVolley = arrows().stream().filter(arrow -> !firstVolley.contains(arrow)).toList();
        assertEquals(3, secondVolley.size());
        landOffAxis(secondVolley.get(0));
        landOffAxis(secondVolley.get(1));
        landOffAxis(firstVolley.get(1));
        swing();
        assertEquals(1, soulflow().getValue());
        landOffAxis(secondVolley.get(2));
        swing();
        assertEquals(0, soulflow().getValue());
    }

    private PlayerUseItemEvent rightClick() {
        var event = new PlayerUseItemEvent(player, PlayerHand.MAIN, player.getItemInMainHand(), 0);
        action.onRightClick(event);
        return event;
    }

    private void swing() {
        action.onSwing(new PlayerHandAnimationEvent(player, PlayerHand.MAIN));
    }

    private DatapointInteger soulflow() {
        return player.getSkyblockDataHandler().get(SkyBlockDataHandler.Data.SOULFLOW, DatapointInteger.class);
    }

    private List<ArrowEntityImpl> arrows() {
        return world.getEntities().stream().filter(ArrowEntityImpl.class::isInstance).map(ArrowEntityImpl.class::cast).toList();
    }

    private static void collide(ArrowEntityImpl arrow, SkyBlockMob mob) {
        MinecraftServer.getGlobalEventHandler().call(new ProjectileCollideWithEntityEvent(arrow, mob.getPosition(), mob));
    }

    private void landOffAxis(ArrowEntityImpl arrow) {
        var target = spawn(new MobMinionZombie(), ORIGIN.add(3, 0, 3));
        collide(arrow, target);
        assertTrue(target.getHealth() < MOB_HEALTH);
    }

    private SkyBlockMob zombie(double z) {
        return spawn(new MobMinionZombie(), ORIGIN.add(0, 0, z));
    }

    private SkyBlockMob spawn(SkyBlockMob mob, Pos position) {
        mob.setInstance(world, position).join();
        mob.getAttribute(Attribute.MAX_HEALTH).setBaseValue(MOB_HEALTH);
        mob.setHealth(MOB_HEALTH);
        return mob;
    }

    private static final class TestPlayer extends SkyBlockPlayer {
        private SkyBlockDataHandler profile = SkyBlockDataHandler.initUserWithDefaultData(getUuid(), UUID.randomUUID());
        private long ticks;

        private TestPlayer() {
            super(new GameProfile(UUID.randomUUID(), "TerminatorBow"), new PlayerConnection() {
                @Override public void sendPacket(SendablePacket packet) {}
                @Override public SocketAddress getRemoteAddress() { return new InetSocketAddress("localhost", 25565); }
            });
        }

        @Override public SkyBlockDataHandler getSkyblockDataHandler() { return profile; }
        @Override public long getAliveTicks() { return ticks; }
    }
}
