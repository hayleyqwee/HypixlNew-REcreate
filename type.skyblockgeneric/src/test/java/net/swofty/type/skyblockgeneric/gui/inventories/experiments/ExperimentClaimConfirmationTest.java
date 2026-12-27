package net.swofty.type.skyblockgeneric.gui.inventories.experiments;

import net.minestom.server.MinecraftServer;
import net.minestom.server.event.inventory.InventoryPreClickEvent;
import net.minestom.server.inventory.click.Click;
import net.minestom.server.network.packet.server.SendablePacket;
import net.minestom.server.network.player.GameProfile;
import net.minestom.server.network.player.PlayerConnection;
import net.swofty.commons.skyblock.statistics.ItemStatistics;
import net.swofty.commons.skyblock.item.attribute.ItemAttribute;
import net.swofty.commons.text.Text;
import net.swofty.type.generic.user.categories.Rank;
import net.swofty.type.skyblockgeneric.data.SkyBlockDataHandler;
import net.swofty.type.skyblockgeneric.data.datapoints.DatapointExperimentation;
import net.swofty.type.skyblockgeneric.data.datapoints.DatapointSkills;
import net.swofty.type.skyblockgeneric.experimentation.ExperimentRules;
import net.swofty.type.skyblockgeneric.experimentation.ExperimentTier;
import net.swofty.type.skyblockgeneric.experimentation.ExperimentType;
import net.swofty.type.skyblockgeneric.experimentation.ExperimentationManager;
import net.swofty.type.skyblockgeneric.gui.inventories.experiments.GUIExperimentOver;
import net.swofty.type.generic.gui.v2.ViewNavigator;
import net.swofty.type.generic.gui.v2.ViewSession;
import net.swofty.type.skyblockgeneric.skill.SkillCategories;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.util.HashMap;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExperimentClaimConfirmationTest {
    private TestDataHandler data;
    private TestPlayer player;
    private final AtomicInteger awardedXp = new AtomicInteger();
    private final AtomicInteger skillAwards = new AtomicInteger();

    @BeforeAll
    static void initialize() {
        MinecraftServer.init();
        Text.translationKeyLookup(key -> key.endsWith(".1"));
        if (ItemAttribute.getPossibleAttributes().isEmpty()) ItemAttribute.registerItemAttributes();
    }

    @AfterAll
    static void stop() {
        MinecraftServer.stopCleanly();
    }

    @BeforeEach
    void createPlayer() {
        UUID uuid = UUID.randomUUID();
        data = new TestDataHandler(uuid);
        player = new TestPlayer(uuid, data, skillAwards, awardedXp);
    }

    @AfterEach
    void closeView() {
        if (player != null) ViewNavigator.remove(player);
    }

    @Test
    void experimentResultsRemainPendingOnCloseAndClaimOnlyOnceFromTheSpecializedView() {
        var pending = chronomatronResult(1);
        data.experimentation.setValue(data.experimentation.getValue().withPendingResult(pending));

        var abandoned = player.openView(GUIExperimentOver.fromPending(pending));
        abandoned.close(ViewSession.CloseReason.PLAYER_EXITED);
        assertEquals(pending, ExperimentationManager.pendingResult(player));
        assertEquals(0, skillAwards.get());

        var result = player.openView(GUIExperimentOver.fromPending(pending));
        click(result, 11);
        assertEquals(1, skillAwards.get());
        assertEquals(pending.xpAward(), awardedXp.get());
        assertNull(ExperimentationManager.pendingResult(player));
        assertTrue(data.experimentation.getValue().chronomatronCompleted());

        assertFalse(ExperimentationManager.claimPending(player));
        result.close(ViewSession.CloseReason.PLAYER_EXITED);
        assertEquals(1, skillAwards.get());
        assertEquals(pending.xpAward(), awardedXp.get());
    }

    @Test
    void concurrentSpecializedResultClaimsAwardExperienceOnce() throws Exception {
        var pending = chronomatronResult(1);
        data.experimentation.setValue(data.experimentation.getValue().withPendingResult(pending));
        var ready = new CountDownLatch(2);
        var start = new CountDownLatch(1);

        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            var first = executor.submit(() -> claimTogether(ready, start));
            var second = executor.submit(() -> claimTogether(ready, start));
            assertTrue(ready.await(5, TimeUnit.SECONDS));
            start.countDown();
            assertTrue(first.get(5, TimeUnit.SECONDS) ^ second.get(5, TimeUnit.SECONDS));
        }

        assertEquals(1, skillAwards.get());
        assertEquals(pending.xpAward(), awardedXp.get());
        assertNull(ExperimentationManager.pendingResult(player));
    }

    private boolean claimTogether(CountDownLatch ready, CountDownLatch start) throws InterruptedException {
        ready.countDown();
        assertTrue(start.await(5, TimeUnit.SECONDS));
        return ExperimentationManager.claimPending(player);
    }

    private void click(ViewSession<?> session, int slot) {
        var event = new InventoryPreClickEvent(session.inventory(), player, new Click.Left(slot));
        session.onPreClickEvent(event);
        assertTrue(event.isCancelled());
    }

    private static DatapointExperimentation.PendingResult chronomatronResult(int score) {
        var rules = ExperimentRules.forExperiment(ExperimentType.CHRONOMATRON, ExperimentTier.HIGH);
        return new DatapointExperimentation.PendingResult(ExperimentType.CHRONOMATRON.name(),
                ExperimentTier.HIGH.name(), false, score, score * rules.xpPerStep(),
                rules.bonusClicksForScore(score), List.of());
    }

    private static final class TestDataHandler extends SkyBlockDataHandler {
        private final DatapointExperimentation experimentation;

        private TestDataHandler(UUID uuid) {
            super(uuid, UUID.randomUUID());
            experimentation = (DatapointExperimentation) new DatapointExperimentation("experimentation")
                    .setUser(this);
            datapoints.put(SkyBlockDataHandler.Data.EXPERIMENTATION.getKey(), experimentation);
        }
    }

    private static final class TestPlayer extends SkyBlockPlayer {
        private final SkyBlockDataHandler data;
        private final DatapointSkillsFixture skills;

        private TestPlayer(UUID uuid, SkyBlockDataHandler data, AtomicInteger skillAwards, AtomicInteger awardedXp) {
            super(new GameProfile(uuid, "ExperimentClaim"), new PlayerConnection() {
                @Override public void sendPacket(SendablePacket packet) {}
                @Override public SocketAddress getRemoteAddress() {
                    return new InetSocketAddress("localhost", 25565);
                }
            });
            this.data = data;
            this.skills = new DatapointSkillsFixture(skillAwards, awardedXp);
        }

        @Override public SkyBlockDataHandler getSkyblockDataHandler() { return data; }
        @Override public DatapointSkills.PlayerSkills getSkills() { return skills; }
        @Override public Rank getRank() { return Rank.DEFAULT; }
    }

    private static final class DatapointSkillsFixture extends DatapointSkills.PlayerSkills {
        private final AtomicInteger skillAwards;
        private final AtomicInteger awardedXp;

        private DatapointSkillsFixture(AtomicInteger skillAwards, AtomicInteger awardedXp) {
            super(new HashMap<>(), ItemStatistics.empty());
            this.skillAwards = skillAwards;
            this.awardedXp = awardedXp;
            for (var category : SkillCategories.values()) getSkills().put(category, 0.0);
        }

        @Override
        public void increase(SkyBlockPlayer player, SkillCategories category, Double value) {
            skillAwards.incrementAndGet();
            awardedXp.addAndGet(value.intValue());
        }
    }
}
