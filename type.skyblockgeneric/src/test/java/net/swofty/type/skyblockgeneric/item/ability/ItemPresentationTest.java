package net.swofty.type.skyblockgeneric.item.ability;

import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.damage.Damage;
import net.minestom.server.entity.damage.DamageType;
import net.minestom.server.network.packet.server.SendablePacket;
import net.minestom.server.network.player.GameProfile;
import net.minestom.server.network.player.PlayerConnection;
import net.swofty.commons.skyblock.item.attribute.ItemAttribute;
import net.swofty.commons.skyblock.statistics.ItemStatistic;
import net.swofty.commons.skyblock.statistics.ItemStatistics;
import net.swofty.type.skyblockgeneric.data.SkyBlockDataHandler;
import net.swofty.type.skyblockgeneric.entity.mob.mobs.minionMobs.MobMinionZombie;
import net.swofty.type.skyblockgeneric.item.handlers.ability.AbilityRegistry;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;
import net.swofty.type.skyblockgeneric.user.statistics.TemporaryStatistic;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ItemPresentationTest {
    @BeforeAll static void initialize() {
        MinecraftServer.init();
        if (ItemAttribute.getPossibleAttributes().isEmpty()) ItemAttribute.registerItemAttributes();
    }

    @AfterAll static void stop() {
        MinecraftServer.stopCleanly();
    }

    @ParameterizedTest
    @CsvSource({
            "WITHER_IMPACT, 0, 0, 10000",
            "WITHER_IMPACT, 100, 0, 13000",
            "WITHER_IMPACT, 0, 25, 12500",
            "WITHER_IMPACT, 100, 25, 16250",
            "IMPLOSION, 100, 25, 16250",
            "SHADOW_WARP, 100, 25, 16250"
    })
    void explosionDealsBaseMagicDamageScaledByCasterStats(String ability, double intelligence,
                                                         double abilityDamage, float expectedDamage) {
        var player = new TestPlayer();
        var instances = MinecraftServer.getInstanceManager();
        var world = instances.createInstanceContainer();
        var target = new ExplosionTarget();
        try {
            var origin = new Pos(8.5, 65, 2.5);
            var center = ability.equals("IMPLOSION") ? origin : origin.add(0, 0, 10);
            player.setInstance(world, origin).join();
            target.setInstance(world, center.add(2, 0, 0)).join();
            player.getStatistics().boostStatistic(TemporaryStatistic.builder()
                    .withStatistics(ItemStatistics.builder()
                            .withBase(ItemStatistic.INTELLIGENCE, intelligence)
                            .withBase(ItemStatistic.ABILITY_DAMAGE, abilityDamage)
                            .build())
                    .withExpirationInMs(60_000)
                    .withDisplayName("Explosion test stats")
                    .build());

            if (ability.equals("SHADOW_WARP")) {
                AbilityRegistry.detonateShadowWarp(player, center);
            } else {
                assertTrue(AbilityRegistry.getAbility(ability).getAction().execute(player, null, null, null));
            }

            assertNotNull(target.received);
            assertEquals(DamageType.MAGIC, target.received.getType());
            assertEquals(expectedDamage, target.received.getAmount());
        } finally {
            target.remove();
            player.remove();
            instances.unregisterInstance(world);
        }
    }

    private static final class ExplosionTarget extends MobMinionZombie {
        private Damage received;

        @Override public boolean damage(Damage damage) {
            received = damage;
            return true;
        }
    }

    private static final class TestPlayer extends SkyBlockPlayer {
        private final SkyBlockDataHandler profile = SkyBlockDataHandler.initUserWithDefaultData(getUuid(), UUID.randomUUID());

        private TestPlayer() {
            super(new GameProfile(UUID.randomUUID(), "WitherExplosion"), new PlayerConnection() {
                @Override public void sendPacket(SendablePacket packet) {}
                @Override public SocketAddress getRemoteAddress() { return new InetSocketAddress("localhost", 25565); }
            });
        }

        @Override public SkyBlockDataHandler getSkyblockDataHandler() { return profile; }
    }
}
