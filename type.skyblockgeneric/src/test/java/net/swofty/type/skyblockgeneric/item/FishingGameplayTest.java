package net.swofty.type.skyblockgeneric.item;

import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.PlayerHand;
import net.minestom.server.event.player.PlayerUseItemEvent;
import net.minestom.server.instance.Instance;
import net.minestom.server.instance.InstanceContainer;
import net.minestom.server.instance.block.Block;
import net.minestom.server.network.packet.server.SendablePacket;
import net.minestom.server.network.player.GameProfile;
import net.minestom.server.network.player.PlayerConnection;
import net.swofty.commons.YamlFileUtils;
import net.swofty.commons.skyblock.item.ItemType;
import net.swofty.commons.skyblock.item.attribute.ItemAttribute;
import net.swofty.commons.skyblock.statistics.ItemStatistics;
import net.swofty.type.generic.data.datapoints.DatapointToggles;
import net.swofty.type.skyblockgeneric.data.SkyBlockDataHandler;
import net.swofty.type.skyblockgeneric.data.datapoints.DatapointSkills;
import net.swofty.type.skyblockgeneric.entity.FishingHook;
import net.swofty.type.skyblockgeneric.event.actions.item.ActionItemRightUse;
import net.swofty.type.skyblockgeneric.fishing.FishingService;
import net.swofty.type.skyblockgeneric.fishing.registry.FishingRegistry;
import net.swofty.type.skyblockgeneric.item.components.InteractableComponent;
import net.swofty.type.skyblockgeneric.region.SkyBlockRegion;
import net.swofty.type.skyblockgeneric.skill.SkillCategories;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;
import net.swofty.type.skyblockgeneric.user.statistics.PlayerStatistics;
import net.swofty.type.skyblockgeneric.data.datapoints.DatapointPetData;
import net.swofty.type.skyblockgeneric.item.handlers.pet.abstr.PetEvent;
import net.swofty.type.skyblockgeneric.fishing.catches.CatchPayload;
import org.junit.jupiter.api.*;

import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.swofty.commons.ServerType;
import net.swofty.type.generic.HypixelConst;
import net.swofty.type.generic.HypixelTypeLoader;

import static org.junit.jupiter.api.Assertions.*;

class FishingGameplayTest {
    private static HypixelTypeLoader previousLoader;
    private InstanceContainer water;
    private TestPlayer player;

    @BeforeAll static void initialize() throws Exception {
        MinecraftServer.init();
        previousLoader = HypixelConst.getTypeLoader();
        HypixelConst.setTypeLoader((HypixelTypeLoader) java.lang.reflect.Proxy.newProxyInstance(
                HypixelTypeLoader.class.getClassLoader(), new Class<?>[]{HypixelTypeLoader.class},
                (_, method, _) -> method.getName().equals("getType") ? ServerType.SKYBLOCK_HUB : null));
        if (ItemAttribute.getPossibleAttributes().isEmpty()) ItemAttribute.registerItemAttributes();
        for (String name : List.of("rods.yml", "baits.yml", "parts.yml")) {
            var path = Path.of("configuration/skyblock/items/fishing", name);
            if (!java.nio.file.Files.exists(path)) continue;
            for (var entry : (List<Map<String, Object>>) YamlFileUtils.loadYaml(path.toFile()).get("items")) {
                ItemConfigParser.parseItem(entry).register();
            }
        }
        FishingRegistry.loadAll();
    }
    @AfterAll static void stop() { HypixelConst.setTypeLoader(previousLoader); MinecraftServer.stopCleanly(); }

    @BeforeEach void setup() {
        water = MinecraftServer.getInstanceManager().createInstanceContainer();
        water.loadChunk(0, 0).join();
        water.loadChunk(0, 1).join();
        for (int x = 0; x < 16; x++) for (int z = 0; z < 32; z++) {
            water.setBlock(x, -1, z, Block.STONE);
            water.setBlock(x, 0, z, Block.WATER);
        }
        player = new TestPlayer(water);
        player.getInventory().setItemStack(0, new SkyBlockItem(ItemType.CHALLENGE_ROD).getItemStack());
        player.setHeldItemSlot((byte) 0);
    }

    @AfterEach void cleanup() {
        var hook = FishingHook.getFishingHookForOwner(player);
        if (hook != null) hook.remove();
        MinecraftServer.getInstanceManager().unregisterInstance(water);
    }

    @Test void rightClickCastsBitesAndAwardsOneCatchAndXp() {
        equipTreasureHook(ItemType.CHALLENGE_ROD);
        player.getInventory().setItemStack(1, new SkyBlockItem(ItemType.MINNOW_BAIT, 2).getItemStack());
        rightClick();
        var hook = FishingHook.getFishingHookForOwner(player);
        assertNotNull(hook, "Right click must cast the rod");
        for (int tick = 0; tick < 180; tick++) {
            tick();
            var session = FishingService.getSession(player.getUuid());
            if (session != null && session.biteReady()) break;
        }
        var session = FishingService.getSession(player.getUuid());
        assertNotNull(session, "The hook must reach the water");
        assertTrue(session.biteReady(), "The hook must produce a bite");
        rightClick();
        assertNull(FishingHook.getFishingHookForOwner(player));
        assertNull(FishingService.getSession(player.getUuid()));
        assertTrue(player.awarded > 0, "Retrieval must award the catch");
        assertTrue(player.fishingXp > 0, "Retrieval must award fishing XP");
        assertEquals(1, player.fishEvents);
        assertEquals(1, player.getAmountInInventory(ItemType.MINNOW_BAIT));
        int previous = player.awarded;
        hook.tryRetrieve(new SkyBlockItem(ItemType.CHALLENGE_ROD));
        assertEquals(previous, player.awarded, "A resolved hook cannot award twice");
        assertEquals(1, player.fishEvents, "A resolved hook cannot dispatch pet effects twice");
    }

    @Test void petCatchChangesAreAppliedBeforeLootAndExperienceAreAwarded() {
        player.replaceCatch = true;
        rightClick();
        waitForBite();
        rightClick();
        assertEquals(1, player.fishEvents);
        assertEquals(2, player.awarded);
        assertEquals(17, player.fishingXp);
    }

    @Test void lavaRodCanCatchInLava() {
        for (int x = 0; x < 16; x++) for (int z = 0; z < 32; z++) water.setBlock(x, 0, z, Block.LAVA);
        equipTreasureHook(ItemType.MAGMA_ROD);
        rightClick();
        waitForBite();
        rightClick();
        assertTrue(player.awarded > 0);
        assertTrue(player.fishingXp > 0);
    }

    @Test void lavaRodCannotFishInWater() {
        player.getInventory().setItemStack(0, new SkyBlockItem(ItemType.MAGMA_ROD).getItemStack());
        rightClick();
        var hook = FishingHook.getFishingHookForOwner(player);
        for (int i = 0; i < 100 && !hook.isRemoved(); i++) tick();
        assertTrue(hook.isRemoved());
        assertNull(FishingService.getSession(player.getUuid()));
    }

    @Test void changingRodDuringABiteCannotAwardTheCatch() {
        rightClick();
        waitForBite();
        var hook = FishingHook.getFishingHookForOwner(player);
        player.getInventory().setItemStack(0, new SkyBlockItem(ItemType.LEGEND_ROD).getItemStack());
        hook.tryRetrieve(new SkyBlockItem(ItemType.LEGEND_ROD));
        assertEquals(0, player.awarded);
        tick();
        assertTrue(hook.isRemoved());
    }

    private void waitForBite() {
        for (int tick = 0; tick < 180; tick++) {
            tick();
            var session = FishingService.getSession(player.getUuid());
            if (session != null && session.biteReady()) return;
        }
        fail("Expected a bite");
    }

    @Test void earlyRetrievalAndLeftClickDoNotAwardFish() {
        var rod = new SkyBlockItem(player.getItemInMainHand());
        rod.getComponent(InteractableComponent.class).onLeftClick(player, rod);
        assertNull(FishingHook.getFishingHookForOwner(player));
        rightClick();
        rightClick();
        assertEquals(0, player.awarded);
        assertNull(FishingHook.getFishingHookForOwner(player));
    }

    @Test void requiredLevelAndChangedProfileCannotBeBypassed() {
        player.fishingLevel = 0;
        rightClick();
        assertNull(FishingHook.getFishingHookForOwner(player));
        player.fishingLevel = 50;
        rightClick();
        var hook = FishingHook.getFishingHookForOwner(player);
        assertNotNull(hook);
        player.data = SkyBlockDataHandler.initUserWithDefaultData(player.getUuid(), UUID.randomUUID());
        tick();
        assertTrue(hook.isRemoved());
        assertNull(FishingService.getSession(player.getUuid()));
        assertEquals(0, player.awarded);
    }

    private void rightClick() {
        var event = new PlayerUseItemEvent(player, PlayerHand.MAIN, player.getItemInMainHand(), 0L);
        new ActionItemRightUse().run(event);
        assertTrue(event.isCancelled());
    }

    private void equipTreasureHook(ItemType rodType) {
        var rod = new SkyBlockItem(rodType);
        rod.getAttributeHandler().setFishingHook("TREASURE_HOOK");
        player.getInventory().setItemStack(0, rod.getItemStack());
    }

    private void tick() {
        for (var entity : new ArrayList<>(water.getEntities())) entity.tick(System.currentTimeMillis());
    }

    private static final class TestPlayer extends SkyBlockPlayer {
        private final Instance instance;
        private SkyBlockDataHandler data;
        private int fishingLevel = 50;
        private int awarded;
        private double fishingXp;
        private int fishEvents;
        private boolean replaceCatch;
        private final DatapointPetData.UserPetData pets = new DatapointPetData.UserPetData() {
            @Override public <E extends PetEvent> E dispatch(E event) {
                if (event instanceof PetEvent.FishCaught caught) {
                    fishEvents++;
                    if (replaceCatch) caught.payload(new CatchPayload.Quest("RAW_FISH", 2, 17, "test"));
                }
                return event;
            }
        };
        private final DatapointToggles.Toggles toggles = new DatapointToggles.Toggles(new HashMap<>());
        private TestPlayer(Instance instance) {
            super(new GameProfile(UUID.randomUUID(), "FishingTest"), new PlayerConnection() {
                @Override public void sendPacket(SendablePacket packet) {}
                @Override public SocketAddress getRemoteAddress() { return new InetSocketAddress("localhost", 25565); }
            });
            this.instance = instance;
            data = SkyBlockDataHandler.initUserWithDefaultData(getUuid(), UUID.randomUUID());
            data.get(SkyBlockDataHandler.Data.COLLECTION).setUser(null);
        }
        @Override public SkyBlockDataHandler getSkyblockDataHandler() { return data; }
        @Override public Instance getInstance() { return instance; }
        @Override public Pos getPosition() { return new Pos(8, 1, 8); }
        @Override public SkyBlockRegion getRegion() { return null; }
        @Override public boolean isOnline() { return true; }
        @Override public DatapointToggles.Toggles getToggles() { return toggles; }
        @Override public DatapointPetData.UserPetData getPetData() { return pets; }
        @Override public void addAndUpdateItem(ItemType type, int count) { awarded += count; }
        @Override public void setItemInHand(SkyBlockItem item) {}
        @Override public PlayerStatistics getStatistics() {
            return new PlayerStatistics(this) {
                @Override public ItemStatistics allStatistics() { return ItemStatistics.empty(); }
            };
        }
        @Override public DatapointSkills.PlayerSkills getSkills() {
            return new DatapointSkills.PlayerSkills(new HashMap<>(), ItemStatistics.empty()) {
                @Override public Integer getCurrentLevel(SkillCategories category) { return fishingLevel; }
                @Override public void increase(SkyBlockPlayer owner, SkillCategories category, Double amount) { fishingXp += amount; }
            };
        }
    }
}
