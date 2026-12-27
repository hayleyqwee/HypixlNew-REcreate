package net.swofty.type.skyblockgeneric.item.handlers.anvilcombine.rejuvenate;

import net.minestom.server.MinecraftServer;
import net.minestom.server.network.packet.server.SendablePacket;
import net.minestom.server.network.player.GameProfile;
import net.minestom.server.network.player.PlayerConnection;
import net.swofty.commons.skyblock.item.ItemType;
import net.swofty.commons.skyblock.item.attribute.ItemAttribute;
import net.swofty.commons.skyblock.statistics.ItemStatistics;
import net.swofty.type.skyblockgeneric.data.datapoints.DatapointSkills;
import net.swofty.type.skyblockgeneric.enchantment.EnchantmentType;
import net.swofty.type.skyblockgeneric.enchantment.SkyBlockEnchantment;
import net.swofty.type.skyblockgeneric.item.ConfigurableSkyBlockItem;
import net.swofty.type.skyblockgeneric.item.SkyBlockItem;
import net.swofty.type.skyblockgeneric.item.components.StandardItemComponent;
import net.swofty.type.skyblockgeneric.item.handlers.anvilcombine.AnvilCombineRegistry;
import net.swofty.type.skyblockgeneric.skill.SkillCategories;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static net.swofty.commons.skyblock.item.ItemType.*;
import static net.swofty.type.skyblockgeneric.enchantment.EnchantmentType.PROTECTION;
import static net.swofty.type.skyblockgeneric.enchantment.EnchantmentType.REJUVENATE;
import static net.swofty.type.skyblockgeneric.enchantment.EnchantmentType.RESPITE;
import static net.swofty.type.skyblockgeneric.enchantment.EnchantmentType.SHARPNESS;
import static org.junit.jupiter.api.Assertions.*;

class ItemPresentationTest {
    private static final Map<ItemType, ConfigurableSkyBlockItem> ORIGINAL_ITEMS = new HashMap<>();
    private static final Map<ItemType, String> ARMOR = Map.of(DIAMOND_HELMET, "HELMET", DIAMOND_CHESTPLATE, "CHESTPLATE",
            DIAMOND_LEGGINGS, "LEGGINGS", DIAMOND_BOOTS, "BOOTS");

    @BeforeAll static void initialize() {
        MinecraftServer.init();
        if (ItemAttribute.getPossibleAttributes().isEmpty()) ItemAttribute.registerItemAttributes();
        ARMOR.forEach(ItemPresentationTest::registerItem);
        registerItem(DIAMOND_SWORD, "SWORD");
    }

    @AfterAll static void stop() {
        ORIGINAL_ITEMS.forEach((type, original) -> {
            if (original == null) ConfigurableSkyBlockItem.getIDs().remove(type.name());
            else original.register();
        });
        MinecraftServer.stopCleanly();
    }

    @Test void appliesOnlyToArmorAtEnchantingTen() {
        var handler = AnvilCombineRegistry.getHandler("ENCHANTED_BOOK");
        var underleveled = new TestPlayer(9);
        underleveled.setLevel(50);
        var book = enchanted(ENCHANTED_BOOK, REJUVENATE, 5);
        assertFalse(handler.validateFunction().canApply(underleveled, new SkyBlockItem(DIAMOND_HELMET), book));

        var qualified = new TestPlayer(10);
        for (var type : ARMOR.keySet()) {
            var armor = new SkyBlockItem(type);
            assertTrue(handler.validateFunction().canApply(qualified, armor, book), type.name());
            assertEquals(50, handler.costFunction().getCost(armor, book, qualified));
            handler.combineFunction().apply(armor, book);
            assertEquals(new SkyBlockEnchantment(REJUVENATE, 5), armor.getAttributeHandler().getEnchantment(REJUVENATE));
        }
        assertFalse(handler.validateFunction().canApply(qualified, new SkyBlockItem(DIAMOND_SWORD), book));
    }

    @Test void equalBooksMergeForFreeWithoutTheSkillAndStopAtFive() {
        var handler = AnvilCombineRegistry.getHandler("ENCHANTED_BOOK");
        var player = new TestPlayer(0);
        var left = enchanted(ENCHANTED_BOOK, REJUVENATE, 1);
        for (int tier = 1; tier < 5; tier++) {
            var right = enchanted(ENCHANTED_BOOK, REJUVENATE, tier);
            assertTrue(handler.validateFunction().canApply(player, left, right));
            assertEquals(0, handler.costFunction().getCost(left, right, player));
            handler.combineFunction().apply(left, right);
            assertEquals(tier + 1, left.getAttributeHandler().getEnchantment(REJUVENATE).level());
            assertEquals(tier, right.getAttributeHandler().getEnchantment(REJUVENATE).level());
        }
        var four = enchanted(ENCHANTED_BOOK, REJUVENATE, 4);
        assertFalse(handler.validateFunction().canApply(player, left, enchanted(ENCHANTED_BOOK, REJUVENATE, 5)));
        assertFalse(handler.validateFunction().canApply(player, left, four));
        assertFalse(handler.validateFunction().canApply(player, four, left));
        assertFalse(handler.validateFunction().canApply(player, enchanted(ENCHANTED_BOOK, RESPITE, 4), four));
        assertFalse(handler.validateFunction().canApply(player, four, enchanted(ENCHANTED_BOOK, RESPITE, 4)));
    }

    @Test void higherBookUpgradesArmorWithoutDowngradingOrExceedingFive() {
        var handler = AnvilCombineRegistry.getHandler("ENCHANTED_BOOK");
        var player = new TestPlayer(10);
        var armor = enchanted(DIAMOND_HELMET, REJUVENATE, 3);
        assertFalse(handler.validateFunction().canApply(player, armor, enchanted(ENCHANTED_BOOK, REJUVENATE, 2)));
        assertFalse(handler.validateFunction().canApply(player, armor, enchanted(ENCHANTED_BOOK, REJUVENATE, 6)));

        var five = enchanted(ENCHANTED_BOOK, REJUVENATE, 5);
        assertTrue(handler.validateFunction().canApply(player, armor, five));
        handler.combineFunction().apply(armor, five);
        assertEquals(List.of(new SkyBlockEnchantment(REJUVENATE, 5)), armor.getAttributeHandler().getEnchantments().toList());
        assertFalse(handler.validateFunction().canApply(player, armor, five));
    }

    @Test void eachBookReplacesTheConflictingArmorEnchantAndKeepsProtection() {
        var handler = AnvilCombineRegistry.getHandler("ENCHANTED_BOOK");
        var armor = enchanted(DIAMOND_CHESTPLATE, RESPITE, 4);
        var protection = new SkyBlockEnchantment(PROTECTION, 5);
        armor.getAttributeHandler().addEnchantment(protection);

        var rejuvenate = enchanted(ENCHANTED_BOOK, REJUVENATE, 1);
        assertTrue(handler.validateFunction().canApply(new TestPlayer(10), armor, rejuvenate));
        handler.combineFunction().apply(armor, rejuvenate);
        assertEquals(List.of(protection, new SkyBlockEnchantment(REJUVENATE, 1)),
                armor.getAttributeHandler().getEnchantments().toList());

        var respite = enchanted(ENCHANTED_BOOK, RESPITE, 3);
        assertTrue(handler.validateFunction().canApply(new TestPlayer(23), armor, respite));
        handler.combineFunction().apply(armor, respite);
        assertEquals(List.of(protection, new SkyBlockEnchantment(RESPITE, 3)),
                armor.getAttributeHandler().getEnchantments().toList());
    }

    @Test void mixedBooksCannotCarryWeaponEnchantsOntoArmorOrLoseTheirExtraEnchants() {
        var handler = AnvilCombineRegistry.getHandler("ENCHANTED_BOOK");
        var player = new TestPlayer(60);
        var armor = new SkyBlockItem(DIAMOND_CHESTPLATE);
        var plainBook = enchanted(ENCHANTED_BOOK, REJUVENATE, 1);
        var armorBook = enchanted(ENCHANTED_BOOK, REJUVENATE, 1);
        armorBook.getAttributeHandler().addEnchantment(new SkyBlockEnchantment(PROTECTION, 5));
        var mixedBook = enchanted(ENCHANTED_BOOK, REJUVENATE, 1);
        mixedBook.getAttributeHandler().addEnchantment(new SkyBlockEnchantment(SHARPNESS, 5));

        assertFalse(handler.validateFunction().canApply(player, armor, mixedBook));
        assertFalse(handler.validateFunction().canApply(player, plainBook, armorBook));
        assertFalse(handler.validateFunction().canApply(player, armorBook, plainBook));
        assertTrue(handler.validateFunction().canApply(player, armor, armorBook));
        handler.combineFunction().apply(armor, armorBook);
        assertEquals(List.of(new SkyBlockEnchantment(REJUVENATE, 1), new SkyBlockEnchantment(PROTECTION, 5)),
                armor.getAttributeHandler().getEnchantments().toList());

        var mixedRespite = enchanted(ENCHANTED_BOOK, RESPITE, 1);
        mixedRespite.getAttributeHandler().addEnchantment(new SkyBlockEnchantment(SHARPNESS, 5));
        assertFalse(handler.validateFunction().canApply(player, armor, mixedRespite));
    }

    private static void registerItem(ItemType type, String standardType) {
        ORIGINAL_ITEMS.put(type, ConfigurableSkyBlockItem.getFromID(type.name()));
        var item = new ConfigurableSkyBlockItem(type.name(), type.material, List.of(), Map.of());
        item.addComponent(new StandardItemComponent(standardType), true);
        item.register();
    }

    private static SkyBlockItem enchanted(ItemType itemType, EnchantmentType type, int level) {
        var item = new SkyBlockItem(itemType);
        item.getAttributeHandler().addEnchantment(new SkyBlockEnchantment(type, level));
        return item;
    }

    private static final class TestPlayer extends SkyBlockPlayer {
        private final DatapointSkills.PlayerSkills skills;

        private TestPlayer(int enchantingLevel) {
            super(new GameProfile(UUID.randomUUID(), "RejuvenateAnvil"), new PlayerConnection() {
                @Override public void sendPacket(SendablePacket packet) {}
                @Override public SocketAddress getRemoteAddress() { return new InetSocketAddress("localhost", 25565); }
            });
            skills = new DatapointSkills.PlayerSkills(new HashMap<>(), ItemStatistics.empty()) {
                @Override public Integer getCurrentLevel(SkillCategories category) {
                    return category == SkillCategories.ENCHANTING ? enchantingLevel : 0;
                }
            };
        }

        @Override public DatapointSkills.PlayerSkills getSkills() { return skills; }
    }
}
