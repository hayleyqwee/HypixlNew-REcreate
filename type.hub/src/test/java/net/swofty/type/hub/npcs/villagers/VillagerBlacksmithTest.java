package net.swofty.type.hub.npcs.villagers;

import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.PlayerHand;
import net.minestom.server.network.packet.server.SendablePacket;
import net.minestom.server.network.player.GameProfile;
import net.minestom.server.network.player.PlayerConnection;
import net.swofty.commons.skyblock.item.attribute.ItemAttribute;
import net.swofty.type.generic.event.custom.NPCInteractEvent;
import net.swofty.type.generic.user.HypixelPlayer;
import net.swofty.type.skyblockgeneric.data.SkyBlockDataHandler;
import net.swofty.type.skyblockgeneric.levels.SkyBlockLevelCause;
import net.swofty.type.skyblockgeneric.levels.causes.MissionLevelCause;
import net.swofty.type.skyblockgeneric.mission.MissionData;
import net.swofty.type.skyblockgeneric.mission.MissionSet;
import net.swofty.type.skyblockgeneric.mission.missions.blacksmith.MissionMineCoal;
import net.swofty.type.skyblockgeneric.mission.missions.blacksmith.MissionTalkToBlacksmith;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;
import org.junit.jupiter.api.*;

import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;

class VillagerBlacksmithTest {
    @BeforeAll static void initialize() {
        MinecraftServer.init();
        if (ItemAttribute.getPossibleAttributes().isEmpty()) ItemAttribute.registerItemAttributes();
        for (var mission : MissionSet.TIME_TO_MINE.getMissions()) MissionData.registerMission(mission);
        for (String id : MissionData.getAllMissionIDs()) {
            SkyBlockLevelCause.getCauses().put("mission-" + id, new MissionLevelCause(id));
        }
    }

    @AfterAll static void stop() { MinecraftServer.stopCleanly(); }

    @Test void clickingWithoutEnteringARegionStartsTheCoalQuest() {
        var player = new TestPlayer();
        var blacksmith = new TestBlacksmith();
        var click = new NPCInteractEvent(player, PlayerHand.MAIN, blacksmith);
        blacksmith.onClick(click);
        assertEquals("initial-hello", blacksmith.dialogueKey);
        assertTrue(player.getMissionData().isCurrentlyActive(MissionTalkToBlacksmith.class));
        blacksmith.onClick(click);
        blacksmith.conversation.complete("initial-hello");
        assertTrue(player.getMissionData().hasCompleted(MissionTalkToBlacksmith.class));
        assertTrue(player.getMissionData().isCurrentlyActive(MissionMineCoal.class));
        assertEquals(1, player.getMissionData().getCompletedMissions().size());
    }

    @Test void finishingADialogueAfterSwitchingProfilesCannotAdvanceEitherProfile() {
        var player = new TestPlayer();
        var blacksmith = new TestBlacksmith();
        blacksmith.onClick(new NPCInteractEvent(player, PlayerHand.MAIN, blacksmith));
        var previous = player.getMissionData();
        player.data = SkyBlockDataHandler.initUserWithDefaultData(player.getUuid(), UUID.randomUUID());
        blacksmith.conversation.complete("initial-hello");
        assertFalse(previous.hasCompleted(MissionTalkToBlacksmith.class));
        assertNull(player.getMissionData().getMission(MissionMineCoal.class));
    }

    @Test void disconnectedDialogueDoesNotCompleteTheMission() {
        var player = new TestPlayer();
        var blacksmith = new TestBlacksmith();
        blacksmith.onClick(new NPCInteractEvent(player, PlayerHand.MAIN, blacksmith));
        player.online = false;
        blacksmith.conversation.complete("initial-hello");
        assertTrue(player.getMissionData().isCurrentlyActive(MissionTalkToBlacksmith.class));
    }

    private static final class TestBlacksmith extends VillagerBlacksmith {
        private String dialogueKey;
        private final CompletableFuture<String> conversation = new CompletableFuture<>();
        @Override public boolean isInDialogue(HypixelPlayer player) { return dialogueKey != null && !conversation.isDone(); }
        @Override public CompletableFuture<String> setDialogue(HypixelPlayer player, String key) {
            dialogueKey = key;
            return conversation;
        }
    }

    private static final class TestPlayer extends SkyBlockPlayer {
        private SkyBlockDataHandler data;
        private boolean online = true;
        private TestPlayer() {
            super(new GameProfile(UUID.randomUUID(), "BlacksmithTest"), new PlayerConnection() {
                @Override public void sendPacket(SendablePacket packet) {}
                @Override public SocketAddress getRemoteAddress() { return new InetSocketAddress("localhost", 25565); }
            });
            data = SkyBlockDataHandler.initUserWithDefaultData(getUuid(), UUID.randomUUID());
        }
        @Override public SkyBlockDataHandler getSkyblockDataHandler() { return data; }
        @Override public boolean isOnline() { return online; }
    }
}
