package net.swofty.type.hub.npcs;

import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.PlayerHand;
import net.minestom.server.event.player.PlayerDisconnectEvent;
import net.minestom.server.event.player.PlayerMoveEvent;
import net.minestom.server.instance.Instance;
import net.minestom.server.instance.block.Block;
import net.minestom.server.item.Material;
import net.minestom.server.network.packet.server.SendablePacket;
import net.minestom.server.network.player.GameProfile;
import net.minestom.server.network.player.PlayerConnection;
import net.swofty.commons.skyblock.item.attribute.ItemAttribute;
import net.swofty.type.generic.data.datapoints.DatapointToggles;
import net.swofty.type.generic.event.custom.NPCInteractEvent;
import net.swofty.type.generic.gui.v2.View;
import net.swofty.type.generic.gui.v2.ViewSession;
import net.swofty.type.generic.user.HypixelPlayer;
import net.swofty.type.generic.utility.TimedActivityHandler;
import net.swofty.type.hub.events.ActionPlayerHandleTargetArchery;
import net.swofty.type.hub.gui.GUIJax;
import net.swofty.type.skyblockgeneric.data.datapoints.DatapointArcheryPractice;
import net.swofty.type.skyblockgeneric.event.custom.ArrowHitBlockEvent;
import net.swofty.type.skyblockgeneric.item.SkyBlockItem;
import net.swofty.type.skyblockgeneric.item.SkyBlockItemComponent;
import net.swofty.type.skyblockgeneric.targetpractice.PracticeTargets;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static net.swofty.type.generic.data.datapoints.DatapointToggles.Toggles.ToggleType.HAS_REALLY_SPOKEN_TO_JAX;
import static net.swofty.type.generic.data.datapoints.DatapointToggles.Toggles.ToggleType.HAS_SPOKEN_TO_JAX;
import static net.swofty.type.skyblockgeneric.data.datapoints.DatapointArcheryPractice.TargetPracticeLevels.FIRST_LEVEL;
import static net.swofty.type.skyblockgeneric.data.datapoints.DatapointArcheryPractice.TargetPracticeLevels.SECOND_LEVEL;
import static org.junit.jupiter.api.Assertions.*;

class NPCJaxTest {
    @BeforeAll
    static void init() {
        MinecraftServer.init();
        if (ItemAttribute.getPossibleAttributes().isEmpty()) ItemAttribute.registerItemAttributes();
    }

    @AfterAll
    static void stop() {
        MinecraftServer.stopCleanly();
    }

    @Test
    void introductionDoesNotCompletePracticeOrUnlockShop() {
        var player = new TestPlayer();
        var jax = new TestJax();

        jax.click(player);
        assertEquals("introduction", jax.dialogueKey);
        jax.dialogue.complete(jax.dialogueKey);
        assertTrue(player.getToggles().get(HAS_SPOKEN_TO_JAX));
        assertEquals(FIRST_LEVEL, player.getArcheryPracticeData().getTargetPracticeLevel());

        jax.click(player);
        assertEquals("introduction", jax.dialogueKey);
        assertNull(player.opened);
    }

    @Test
    void shopOpensAfterPracticeAndCompletedDialogueButNotAfterCancellation() {
        var player = new TestPlayer();
        var jax = new TestJax();
        player.getToggles().set(HAS_SPOKEN_TO_JAX, true);
        player.getArcheryPracticeData().setTargetPracticeLevel(SECOND_LEVEL);

        jax.click(player);
        assertEquals("completed_level_one", jax.dialogueKey);
        assertNull(player.opened);
        jax.dialogue.complete(null);
        assertFalse(player.getToggles().get(HAS_REALLY_SPOKEN_TO_JAX));

        jax.click(player);
        assertEquals("completed_level_one", jax.dialogueKey);
        jax.dialogue.complete(jax.dialogueKey);
        assertTrue(player.getToggles().get(HAS_REALLY_SPOKEN_TO_JAX));
        assertEquals(SECOND_LEVEL, player.getArcheryPracticeData().getTargetPracticeLevel());

        jax.click(player);
        assertInstanceOf(GUIJax.class, player.opened);
    }

    @Test
    void practiceIgnoresArrowsDuringCountdownAndStopsOnDisconnect() {
        var player = new TestPlayer();
        var archery = new ActionPlayerHandleTargetArchery();
        var instances = MinecraftServer.getInstanceManager();
        var world = instances.createInstanceContainer();
        var plate = DatapointArcheryPractice.getArcheryPosition();
        var target = PracticeTargets.TARGET_1.getLocation();
        try {
            world.loadChunk(target).join();
            player.standAt(world, plate.add(1, 0, 0));
            archery.handleOnMove(new PlayerMoveEvent(player, plate, true));
            assertTrue(TimedActivityHandler.getActiveHandler(player).isCountingDown());

            archery.handleOnArrowHit(new ArrowHitBlockEvent(player, null, Block.LANTERN, target));
            assertTrue(player.getArcheryPracticeData().getTargetsHitList().isEmpty());

            archery.handleOnDisconnect(new PlayerDisconnectEvent(player));
            assertNull(TimedActivityHandler.getActiveHandler(player));
            assertEquals(FIRST_LEVEL, player.getArcheryPracticeData().getTargetPracticeLevel());
        } finally {
            var handler = TimedActivityHandler.getActiveHandler(player);
            if (handler != null) handler.cancel();
            instances.unregisterInstance(world);
        }
    }

    @Test
    void anotherTimedActivityDoesNotAcceptTargetPracticeHits() {
        var player = new TestPlayer();
        var activity = TimedActivityHandler.builder(player).countdownSeconds(0).build();
        var instances = MinecraftServer.getInstanceManager();
        var world = instances.createInstanceContainer();
        var target = PracticeTargets.TARGET_1.getLocation();
        try {
            world.loadChunk(target).join();
            player.standAt(world, target);
            activity.start();
            assertTrue(activity.isInProgress());

            var archery = new ActionPlayerHandleTargetArchery();
            archery.handleOnArrowHit(new ArrowHitBlockEvent(player, null, Block.LANTERN, target));
            assertTrue(player.getArcheryPracticeData().getTargetsHitList().isEmpty());
            assertTrue(activity.isInProgress());
        } finally {
            activity.cancel();
            instances.unregisterInstance(world);
        }
    }

    private static final class TestJax extends NPCJax {
        private String dialogueKey;
        private CompletableFuture<String> dialogue;

        @Override
        public CompletableFuture<String> setDialogue(HypixelPlayer player, String key) {
            dialogueKey = key;
            dialogue = new CompletableFuture<>();
            return dialogue;
        }

        private void click(TestPlayer player) {
            onClick(new NPCInteractEvent(player, PlayerHand.MAIN, this));
        }
    }

    private static final class TestPlayer extends SkyBlockPlayer {
        private final DatapointToggles.Toggles toggles = new DatapointToggles.Toggles(new HashMap<>());
        private final DatapointArcheryPractice.ArcheryPracticeData archery = new DatapointArcheryPractice.ArcheryPracticeData();
        private View<?> opened;

        private TestPlayer() {
            super(new GameProfile(UUID.randomUUID(), "JaxTest"), new PlayerConnection() {
                @Override public void sendPacket(SendablePacket packet) {}
                @Override public SocketAddress getRemoteAddress() { return new InetSocketAddress("localhost", 25565); }
            });
        }

        @Override public DatapointToggles.Toggles getToggles() { return toggles; }
        @Override public DatapointArcheryPractice.ArcheryPracticeData getArcheryPracticeData() { return archery; }
        @Override
        public Map<Integer, SkyBlockItem> getAllOfComponentInInventory(Class<? extends SkyBlockItemComponent> component) {
            return Map.of(0, new SkyBlockItem(Material.BOW));
        }

        @Override public <S> ViewSession<S> openView(View<S> view) {
            opened = view;
            return null;
        }

        private void standAt(Instance world, Pos location) {
            instance = world;
            position = location;
        }
    }
}
