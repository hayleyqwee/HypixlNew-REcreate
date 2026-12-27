package net.swofty.type.skyblockgeneric.user.statistics;

import net.minestom.server.MinecraftServer;
import net.minestom.server.network.packet.server.SendablePacket;
import net.minestom.server.network.player.GameProfile;
import net.minestom.server.network.player.PlayerConnection;
import net.swofty.commons.skyblock.item.ItemType;
import net.swofty.commons.skyblock.item.attribute.ItemAttribute;
import net.swofty.commons.skyblock.statistics.ItemStatistic;
import net.swofty.commons.skyblock.statistics.ItemStatistics;
import net.swofty.type.skyblockgeneric.data.SkyBlockDataHandler;
import net.swofty.type.skyblockgeneric.data.datapoints.DatapointSkills;
import net.swofty.type.skyblockgeneric.enchantment.EnchantmentSource;
import net.swofty.type.skyblockgeneric.enchantment.EnchantmentType;
import net.swofty.type.skyblockgeneric.enchantment.SkyBlockEnchantment;
import net.swofty.type.skyblockgeneric.enchantment.abstr.ConflictingEnch;
import net.swofty.type.skyblockgeneric.enchantment.abstr.EnchFromTable;
import net.swofty.type.skyblockgeneric.item.ConfigurableSkyBlockItem;
import net.swofty.type.skyblockgeneric.item.SkyBlockItem;
import net.swofty.type.skyblockgeneric.item.components.StandardItemComponent;
import net.swofty.type.skyblockgeneric.item.updater.PlayerItemOrigin;
import net.swofty.type.skyblockgeneric.skill.SkillCategories;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;
import net.swofty.type.skyblockgeneric.utility.groups.EnchantItemGroups;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ItemPresentationTest {
    private static final Map<ItemType, ConfigurableSkyBlockItem> ORIGINAL_ARMOR = new HashMap<>();
    private TestPlayer player;

    @BeforeAll static void initialize() {
        MinecraftServer.init();
        if (ItemAttribute.getPossibleAttributes().isEmpty()) ItemAttribute.registerItemAttributes();
        registerArmor(ItemType.DIAMOND_HELMET, "HELMET");
        registerArmor(ItemType.DIAMOND_CHESTPLATE, "CHESTPLATE");
    }

    @AfterAll static void stop() {
        ORIGINAL_ARMOR.forEach((type, item) -> {
            if (item == null) ConfigurableSkyBlockItem.getIDs().remove(type.name());
            else item.register();
        });
        MinecraftServer.stopCleanly();
    }

    @BeforeEach void createPlayer() { player = new TestPlayer(); }

    @AfterEach void clearItemCache() { PlayerItemOrigin.clearCache(player.getUuid()); }

    @Test
    void rejuvenateIsAnArmorBookWithFiveLevelsAndConflictsWithRespite() {
        var enchantment = EnchantmentType.fromId("REJUVENATE").getEnch();
        assertEquals(List.of(EnchantItemGroups.ARMOR), enchantment.getGroups());
        assertFalse(enchantment instanceof EnchFromTable);
        assertEquals(List.of(EnchantmentType.RESPITE),
                assertInstanceOf(ConflictingEnch.class, enchantment).getConflictingEnchantments());
        assertEquals(Map.of(1, 10, 2, 20, 3, 30, 4, 40, 5, 50),
                enchantment.getLevelsToApply(player).levelsFromTableToApply());
        for (int level = 1; level <= 5; level++) {
            assertEquals((double) level, enchantment.getStatistics(level).getOverall(ItemStatistic.HEALTH_REGENERATION));
        }
        assertEquals(0D, enchantment.getStatistics(6).getOverall(ItemStatistic.HEALTH_REGENERATION));
        var sources = enchantment.getSources(player);
        assertEquals(List.of(EnchantmentSource.SourceType.CATACOMBS, EnchantmentSource.SourceType.BAZAAR),
                sources.stream().map(EnchantmentSource::getSourceType).toList());
        assertEquals(List.of(1, 1), sources.stream().map(EnchantmentSource::getMinLevel).toList());
        assertEquals(List.of(3, 5), sources.stream().map(EnchantmentSource::getMaxLevel).toList());
    }

    @Test
    void equippedPiecesStackOnlyAtEnchantingTenAndHoldingABookDoesNotCount() {
        var cache = PlayerItemOrigin.getFromCache(player.getUuid());
        var helmet = enchantedItem(ItemType.DIAMOND_HELMET, 3);
        cache.put(PlayerItemOrigin.HELMET, helmet);
        cache.put(PlayerItemOrigin.CHESTPLATE, enchantedItem(ItemType.DIAMOND_CHESTPLATE, 5));
        var book = enchantedItem(ItemType.ENCHANTED_BOOK, 5);
        player.setItemInMainHand(book.getItemStack());

        player.enchantingLevel = 9;
        assertEquals(100D, healthRegen());
        player.enchantingLevel = 10;
        assertEquals(108D, healthRegen());
        assertEquals(8D, player.getStatistics().statisticModifiers().stream()
                .filter(modifier -> modifier.modifierType() == StatisticModifierType.ENCHANTMENT)
                .mapToDouble(modifier -> modifier.statistics().getOverall(ItemStatistic.HEALTH_REGENERATION)).sum());
        cache.put(PlayerItemOrigin.HELMET, book);
        assertEquals(105D, healthRegen());
        PlayerItemOrigin.clearCache(player.getUuid());
        assertEquals(100D, healthRegen());
        player.setItemInMainHand(helmet.getItemStack());
        assertEquals(100D, healthRegen());
    }

    @Test
    void naturalHealingUsesHealthRegenAndCannotExceedMaxHealth() {
        var statistics = player.getStatistics();
        var cache = PlayerItemOrigin.getFromCache(player.getUuid());
        player.setHealth(500);
        statistics.regenerateHealth();
        assertEquals(511.5F, player.getHealth(), 0.001F);

        cache.put(PlayerItemOrigin.HELMET, enchantedItem(ItemType.DIAMOND_HELMET, 3));
        cache.put(PlayerItemOrigin.CHESTPLATE, enchantedItem(ItemType.DIAMOND_CHESTPLATE, 5));
        player.setHealth(500);
        statistics.regenerateHealth();
        assertEquals(512.42F, player.getHealth(), 0.001F);

        player.setHealth(999);
        statistics.regenerateHealth();
        assertEquals(1000F, player.getHealth());
    }

    private double healthRegen() {
        return player.getStatistics().allStatistics().getOverall(ItemStatistic.HEALTH_REGENERATION);
    }

    private static SkyBlockItem enchantedItem(ItemType type, int level) {
        var item = new SkyBlockItem(type);
        item.getAttributeHandler().addEnchantment(new SkyBlockEnchantment(EnchantmentType.REJUVENATE, level));
        return item;
    }

    private static void registerArmor(ItemType type, String slot) {
        ORIGINAL_ARMOR.put(type, ConfigurableSkyBlockItem.getFromID(type.name()));
        var item = new ConfigurableSkyBlockItem(type.name(), type.material, List.of(), Map.of());
        item.addComponent(new StandardItemComponent(slot), true);
        item.register();
    }

    private static final class TestPlayer extends SkyBlockPlayer {
        private final SkyBlockDataHandler profile = SkyBlockDataHandler.initUserWithDefaultData(getUuid(), UUID.randomUUID());
        private int enchantingLevel = 10;
        private final DatapointSkills.PlayerSkills skills = new DatapointSkills.PlayerSkills(new HashMap<>(), ItemStatistics.empty()) {
            @Override public Integer getCurrentLevel(SkillCategories category) {
                return category == SkillCategories.ENCHANTING ? enchantingLevel : 0;
            }
        };

        private TestPlayer() {
            super(new GameProfile(UUID.randomUUID(), "RejuvenateTest"), new PlayerConnection() {
                @Override public void sendPacket(SendablePacket packet) {}
                @Override public SocketAddress getRemoteAddress() { return new InetSocketAddress("localhost", 25565); }
            });
        }

        @Override public DatapointSkills.PlayerSkills getSkills() { return skills; }
        @Override public SkyBlockDataHandler getSkyblockDataHandler() { return profile; }
        @Override public float getMaxHealth() { return 1000F; }
        @Override public void setHealth(float health) { this.health = health; }
    }
}
