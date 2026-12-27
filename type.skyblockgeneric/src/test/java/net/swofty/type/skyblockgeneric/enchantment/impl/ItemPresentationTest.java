package net.swofty.type.skyblockgeneric.enchantment.impl;

import net.minestom.server.MinecraftServer;
import net.minestom.server.component.DataComponents;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.EntityType;
import net.minestom.server.entity.LivingEntity;
import net.minestom.server.event.inventory.InventoryPreClickEvent;
import net.minestom.server.instance.Instance;
import net.minestom.server.inventory.Inventory;
import net.minestom.server.inventory.InventoryType;
import net.minestom.server.inventory.click.Click;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.network.packet.server.SendablePacket;
import net.minestom.server.network.player.GameProfile;
import net.minestom.server.network.player.PlayerConnection;
import net.swofty.commons.skyblock.item.ItemType;
import net.swofty.commons.skyblock.item.UnderstandableSkyBlockEnchantment;
import net.swofty.commons.skyblock.item.attribute.ItemAttribute;
import net.swofty.commons.skyblock.item.attribute.attributes.ItemAttributeEnchantments;
import net.swofty.commons.skyblock.statistics.ItemStatistics;
import net.swofty.commons.text.Text;
import net.swofty.type.generic.gui.inventory.item.GUIClickableItem;
import net.swofty.type.generic.user.HypixelPlayer;
import net.swofty.type.skyblockgeneric.data.SkyBlockDataHandler;
import net.swofty.type.skyblockgeneric.data.datapoints.DatapointSkills;
import net.swofty.type.skyblockgeneric.enchantment.EnchantmentType;
import net.swofty.type.skyblockgeneric.enchantment.SkyBlockEnchantment;
import net.swofty.type.skyblockgeneric.entity.mob.mobs.minionMobs.MobMinionZombie;
import net.swofty.type.skyblockgeneric.experimentation.ExperimentReward;
import net.swofty.type.skyblockgeneric.experimentation.ExperimentRules;
import net.swofty.type.skyblockgeneric.experimentation.ExperimentTier;
import net.swofty.type.skyblockgeneric.experimentation.ExperimentType;
import net.swofty.type.skyblockgeneric.gui.inventories.GUIEnchantmentTable;
import net.swofty.type.skyblockgeneric.item.ConfigurableSkyBlockItem;
import net.swofty.type.skyblockgeneric.item.SkyBlockItem;
import net.swofty.type.skyblockgeneric.item.components.EnchantableComponent;
import net.swofty.type.skyblockgeneric.item.handlers.anvilcombine.AnvilCombineRegistry;
import net.swofty.type.skyblockgeneric.skill.SkillCategories;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;
import net.swofty.type.skyblockgeneric.utility.groups.EnchantItemGroups;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ItemPresentationTest {
    private final EnchantmentDrain drain = new EnchantmentDrain();

    @BeforeAll static void initialize() {
        MinecraftServer.init();
        if (ItemAttribute.getPossibleAttributes().isEmpty()) ItemAttribute.registerItemAttributes();
        registerItem(ItemType.DIAMOND_SWORD, Material.DIAMOND_SWORD, List.of(EnchantItemGroups.SWORD));
        registerItem(ItemType.BOW, Material.BOW, List.of(EnchantItemGroups.BOW));
        registerItem(ItemType.ENCHANTED_BOOK, Material.ENCHANTED_BOOK, List.of());
    }

    @AfterAll static void stop() { MinecraftServer.stopCleanly(); }

    @ParameterizedTest
    @CsvSource({"1,0.5", "2,1.0", "3,1.5", "4,2.0", "5,2.5"})
    void mobHitsRestoreVitalityNotHealthAndShareCooldownAcrossLevels(int level, float restored) {
        var player = new TestPlayer(15);
        var mob = new MobMinionZombie();
        player.health = 10;
        assertTrue(player.trySpendVitality(10));

        drain.onDamageDealt(player, mob, 1, level);
        drain.onDamageDealt(player, new MobMinionZombie(), 100_000, 5);

        assertEquals(90 + restored, player.getVitality());
        assertEquals(10, player.getHealth());
    }

    @Test
    void invalidHitsDoNotApplyOrConsumeTheProc() throws InterruptedException {
        var player = new TestPlayer(15);
        var mob = new MobMinionZombie();
        assertTrue(player.trySpendVitality(2));
        drain.onDamageDealt(player, new LivingEntity(EntityType.ZOMBIE), 1, 3);
        drain.onDamageDealt(player, mob, 1, 0);
        drain.onDamageDealt(player, mob, 1, 6);
        assertEquals(98, player.getVitality());

        drain.onDamageDealt(player, mob, 1, 3);
        assertEquals(99.5f, player.getVitality());
        Thread.sleep(1050);
        drain.onDamageDealt(player, mob, 1, 5);
        assertEquals(100, player.getVitality());

        var belowRequirement = new TestPlayer(14);
        assertTrue(belowRequirement.trySpendVitality(10));
        drain.onDamageDealt(belowRequirement, mob, 1, 5);
        assertEquals(90, belowRequirement.getVitality());
    }

    @Test
    void progressionAndCompatibilityUseCurrentDrainRules() {
        var player = new TestPlayer(15);
        assertEquals(List.of(20, 25, 30, 50, 200), List.of(1, 2, 3, 4, 5).stream()
                .map(level -> drain.getLevelsToApply(player).get(level)).toList());
        assertEquals(List.of("ENCHANTMENT_TABLE:1-3", "EXPERIMENTS:4-5"), drain.getSources(player).stream()
                .map(source -> source.getSourceType().name() + ":" + source.minLevel + "-" + source.maxLevel).toList());
        assertEquals(List.of(EnchantItemGroups.SWORD, EnchantItemGroups.GAUNTLET, EnchantItemGroups.LONG_SWORD),
                drain.getGroups());
        assertEquals(List.of(EnchantmentType.MANA_STEAL), drain.getConflictingEnchantments());
        assertEquals(List.of(EnchantmentType.MANA_STEAL), new EnchantmentLifeSteal().getConflictingEnchantments());
        assertTrue(new EnchantmentManaSteal().getConflictingEnchantments().contains(EnchantmentType.DRAIN));
    }

    @Test
    void legacySyphonIdReadsAndWritesAsDrain() {
        var sword = new SkyBlockItem(ItemType.DIAMOND_SWORD);
        ((ItemAttributeEnchantments) sword.getAttribute("enchantments")).getValue()
                .addEnchantment(new UnderstandableSkyBlockEnchantment("SYPHON", 4));
        var enchantment = new SkyBlockEnchantment(EnchantmentType.DRAIN, 4);
        assertEquals(enchantment, sword.getAttributeHandler().getEnchantment(EnchantmentType.DRAIN));
        assertEquals(List.of(enchantment), sword.getAttributeHandler().getEnchantments().toList());
        assertEquals("DRAIN:4", enchantment.toUnderstandable().serialize());
        sword.getAttributeHandler().removeEnchantment(EnchantmentType.DRAIN);
        assertFalse(sword.getAttributeHandler().hasEnchantment(EnchantmentType.DRAIN));
    }

    @Test
    void superpairsBooksApplyThroughTheAnvilAtTheDocumentedLevels() {
        var grand = ExperimentRules.forExperiment(ExperimentType.SUPERPAIRS, ExperimentTier.GRAND);
        var supreme = ExperimentRules.forExperiment(ExperimentType.SUPERPAIRS, ExperimentTier.SUPREME);
        assertEquals(25, grand.requiredEnchantingLevel());
        assertEquals(30, supreme.requiredEnchantingLevel());
        assertTrue(grand.canContain(ExperimentReward.DRAIN_IV));
        assertFalse(grand.canContain(ExperimentReward.DRAIN_V));
        assertTrue(supreme.canContain(ExperimentReward.DRAIN_V));

        var anvil = AnvilCombineRegistry.getHandler("ENCHANTED_BOOK");
        var sword = new SkyBlockItem(ItemType.DIAMOND_SWORD);
        var player = new TestPlayer(15);
        var drainIV = ExperimentReward.DRAIN_IV.createItem();
        var drainV = ExperimentReward.DRAIN_V.createItem();
        var lifeSteal = new SkyBlockEnchantment(EnchantmentType.LIFE_STEAL, 4);
        sword.getAttributeHandler().addEnchantment(lifeSteal);

        assertFalse(anvil.validateFunction().canApply(new TestPlayer(14), sword, drainIV));
        assertFalse(anvil.validateFunction().canApply(player, new SkyBlockItem(ItemType.BOW), drainIV));
        assertFalse(anvil.validateFunction().canApply(player, drainIV, drainIV));
        assertFalse(anvil.validateFunction().canApply(player, sword, book(EnchantmentType.DRAIN, 0)));
        assertFalse(anvil.validateFunction().canApply(player, sword, book(EnchantmentType.DRAIN, 6)));
        sword.getAttributeHandler().addEnchantment(new SkyBlockEnchantment(EnchantmentType.MANA_STEAL, 3));
        assertFalse(anvil.validateFunction().canApply(player, sword, drainIV));
        sword.getAttributeHandler().removeEnchantment(EnchantmentType.MANA_STEAL);

        assertTrue(anvil.validateFunction().canApply(player, sword, drainIV));
        assertEquals(50, anvil.costFunction().getCost(sword, drainIV, player));
        anvil.combineFunction().apply(sword, drainIV);
        assertFalse(anvil.validateFunction().canApply(player, sword, drainIV));
        assertFalse(anvil.validateFunction().canApply(player, sword, book(EnchantmentType.MANA_STEAL, 3)));

        assertTrue(anvil.validateFunction().canApply(player, sword, drainV));
        assertEquals(200, anvil.costFunction().getCost(sword, drainV, player));
        anvil.combineFunction().apply(sword, drainV);
        assertEquals(List.of(lifeSteal, new SkyBlockEnchantment(EnchantmentType.DRAIN, 5)),
                sword.getAttributeHandler().getEnchantments().toList());
        assertFalse(anvil.validateFunction().canApply(player, sword, drainIV));
    }

    @Test
    void enchantingTablePagesToDrainAndOnlyOffersLevelsOneThroughThree() {
        var instances = MinecraftServer.getInstanceManager();
        var world = instances.createInstanceContainer();
        try {
            world.loadChunk(0, 0).join();
            var pos = new Pos(8, 65, 8);
            var sword = new SkyBlockItem(ItemType.DIAMOND_SWORD);
            var lifeSteal = new SkyBlockEnchantment(EnchantmentType.LIFE_STEAL, 3);
            sword.getAttributeHandler().addEnchantment(lifeSteal);
            var player = new TestPlayer(14);
            var table = new TestTable(world, pos, player);
            table.updateFromItem(sword, null);
            int drainSlot = table.findDrain();
            assertEquals(-1, drainSlot);
            while (drainSlot == -1) {
                table.click(53);
                drainSlot = table.findDrain();
            }
            table.click(drainSlot);
            assertEquals(drainSlot, table.findDrain());
            assertEquals(Text.key("gui_enchantment.title"), table.getTitle());

            player.enchantingLevel = 15;
            player.setLevel(35);
            table.click(drainSlot);
            for (int slot = 21; slot <= 23; slot++) assertInstanceOf(GUIClickableItem.class, table.get(slot));
            assertFalse(table.get(24) instanceof GUIClickableItem);
            table.click(23);
            assertEquals(5, player.getLevel());
            assertEquals(List.of(lifeSteal, new SkyBlockEnchantment(EnchantmentType.DRAIN, 3)),
                    sword.getAttributeHandler().getEnchantments().toList());
        } finally {
            instances.unregisterInstance(world);
        }
    }

    private static void registerItem(ItemType type, Material material, List<EnchantItemGroups> groups) {
        var item = new ConfigurableSkyBlockItem(type.name(), material, List.of(), Map.of());
        item.addComponent(new EnchantableComponent(groups, true), true);
        item.register();
    }

    private static SkyBlockItem book(EnchantmentType type, int level) {
        var book = new SkyBlockItem(ItemType.ENCHANTED_BOOK);
        book.getAttributeHandler().addEnchantment(new SkyBlockEnchantment(type, level));
        return book;
    }

    private static final class TestTable extends GUIEnchantmentTable {
        private final Inventory inventory = new Inventory(InventoryType.CHEST_6_ROW, "Enchanting Table");

        private TestTable(Instance world, Pos pos, SkyBlockPlayer player) {
            super(world, pos);
            this.player = player;
        }

        @Override protected void setTitle(Text title) { this.title = title; }
        @Override public void updateItemStacks(Inventory inventory, HypixelPlayer player) {}

        private void click(int slot) {
            var item = assertInstanceOf(GUIClickableItem.class, get(slot));
            inventory.setItemStack(slot, ItemStack.of(Material.ENCHANTED_BOOK));
            item.run(new InventoryPreClickEvent(inventory, player, new Click.Left(slot)), player);
        }

        private int findDrain() {
            return getItems().stream().filter(item -> item instanceof GUIClickableItem)
                    .filter(item -> item.itemSlot != 19)
                    .filter(item -> {
                        var name = item.getItem(player).build().get(DataComponents.CUSTOM_NAME);
                        return name != null && Text.component(name).plain().equals("Drain");
                    })
                    .mapToInt(item -> item.itemSlot).findFirst().orElse(-1);
        }
    }

    private static final class TestPlayer extends SkyBlockPlayer {
        private final SkyBlockDataHandler profile = SkyBlockDataHandler.initUserWithDefaultData(getUuid(), UUID.randomUUID());
        private final DatapointSkills.PlayerSkills skills;
        private int enchantingLevel;

        private TestPlayer(int enchantingLevel) {
            super(new GameProfile(UUID.randomUUID(), "DrainTest"), new PlayerConnection() {
                @Override public void sendPacket(SendablePacket packet) {}
                @Override public SocketAddress getRemoteAddress() { return new InetSocketAddress("localhost", 25565); }
            });
            this.enchantingLevel = enchantingLevel;
            skills = new DatapointSkills.PlayerSkills(new HashMap<>(), ItemStatistics.empty()) {
                @Override public Integer getCurrentLevel(SkillCategories category) { return TestPlayer.this.enchantingLevel; }
            };
        }

        @Override public DatapointSkills.PlayerSkills getSkills() { return skills; }
        @Override public SkyBlockDataHandler getSkyblockDataHandler() { return profile; }
        @Override public float getMaxVitality() { return 100; }
    }
}
