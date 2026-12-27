package net.swofty.type.skyblockgeneric.item;

import net.minestom.server.MinecraftServer;
import net.minestom.server.item.Material;
import net.minestom.server.network.packet.server.SendablePacket;
import net.minestom.server.network.player.GameProfile;
import net.minestom.server.network.player.PlayerConnection;
import net.swofty.commons.YamlFileUtils;
import net.swofty.commons.skyblock.item.ItemType;
import net.swofty.commons.skyblock.item.Rarity;
import net.swofty.commons.skyblock.item.attribute.ItemAttribute;
import net.swofty.commons.skyblock.statistics.ItemStatistic;
import net.swofty.commons.text.Text;
import net.swofty.type.skyblockgeneric.data.datapoints.DatapointFairySouls;
import net.swofty.type.skyblockgeneric.data.datapoints.DatapointSkills;
import net.swofty.type.skyblockgeneric.data.datapoints.DatapointSkyBlockExperience;
import net.swofty.type.skyblockgeneric.fishing.FishingMedium;
import net.swofty.type.skyblockgeneric.fishing.rod.FishingRodLoreBuilder;
import net.swofty.type.skyblockgeneric.item.components.CustomDisplayNameComponent;
import net.swofty.type.skyblockgeneric.item.components.FishingRodMetadataComponent;
import net.swofty.type.skyblockgeneric.item.handlers.pet.abstr.PetAbility;
import net.swofty.type.skyblockgeneric.item.handlers.pet.abstr.PetAbilityRegistration;
import net.swofty.type.skyblockgeneric.levels.SkyBlockLevelRequirement;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;
import net.swofty.type.skyblockgeneric.user.statistics.PlayerStatistics;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.reflections.Reflections;

import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class ItemPresentationTest {
    @BeforeAll
    static void initialize() {
        MinecraftServer.init();
        if (ItemAttribute.getPossibleAttributes().isEmpty()) ItemAttribute.registerItemAttributes();
    }

    @AfterAll
    static void stop() {
        MinecraftServer.stopCleanly();
    }

    @Test
    void customItemWithoutExplicitNameKeepsItsIdentity() {
        new ConfigurableSkyBlockItem("AIMING_BOW", Material.BOW, List.of(), Map.of()).register();
        var item = new SkyBlockItem(ItemType.AIMING_BOW);
        assertEquals("Aiming Bow", ItemLore.displayName(item).plain());
    }

    @Test
    void stackRoundTripPreservesEveryAttributeWithoutDuplicates() {
        var item = new SkyBlockItem(ItemType.DIAMOND_SWORD);
        item.getAttributeHandler().setRarity(Rarity.EPIC);
        var restored = new SkyBlockItem(item.getItemStack());
        assertEquals(item.attributes.size(), restored.attributes.size());
        assertEquals(restored.attributes.size(), restored.attributes.stream().map(ItemAttribute::getKey).distinct().count());
        for (var attribute : item.attributes) {
            assertEquals(attribute.saveIntoString(), restored.getAttribute(attribute.getKey()).saveIntoString(), attribute.getKey());
        }
    }

    @Test
    void levelStatsAreCalculatedOnceAndFollowProfileLevelChanges() {
        var lookups = new AtomicInteger();
        var selected = new AtomicInteger(500);
        var experience = new DatapointSkyBlockExperience.PlayerSkyBlockExperience() {
            @Override public SkyBlockLevelRequirement getLevel() {
                lookups.incrementAndGet();
                return SkyBlockLevelRequirement.getLevel(selected.get());
            }
        };
        var player = new SkyBlockPlayer(
                new GameProfile(UUID.randomUUID(), "StatsTest"),
                new PlayerConnection() {
                    @Override public void sendPacket(SendablePacket packet) {}
                    @Override public SocketAddress getRemoteAddress() { return new InetSocketAddress("localhost", 25565); }
                }) {
            @Override public DatapointSkills.PlayerSkills getSkills() {
                return DatapointSkills.PlayerSkills.getDefault();
            }
            @Override public DatapointFairySouls.PlayerFairySouls getFairySouls() {
                return new DatapointFairySouls.PlayerFairySouls();
            }
            @Override public DatapointSkyBlockExperience.PlayerSkyBlockExperience getSkyBlockExperience() {
                return experience;
            }
        };
        var stats = new PlayerStatistics(player);
        var atMax = stats.spareStatistics();
        assertEquals(1, lookups.get());
        assertEquals(atMax.toString(), stats.spareStatistics().toString());
        assertEquals(2, lookups.get());
        selected.set(0);
        assertEquals(0.0, stats.spareStatistics().getOverall(ItemStatistic.HEALTH));
        selected.set(500);
        assertEquals(atMax.toString(), stats.spareStatistics().toString());
        assertTrue(atMax.getOverall(ItemStatistic.HEALTH) > 0);
    }

    @Test
    void explicitAndComponentNamesTakePriority() {
        var config = new ConfigurableSkyBlockItem("AIMING_BOW", Material.BOW, List.of(), "Configured Bow", Map.of());
        config.register();
        assertEquals("Configured Bow", ItemLore.displayName(new SkyBlockItem(ItemType.AIMING_BOW)).plain());
        config.addComponent(new CustomDisplayNameComponent(_ -> Text.literal("Custom Bow")), true);
        config.register();
        assertEquals("Custom Bow", ItemLore.displayName(new SkyBlockItem(ItemType.AIMING_BOW)).plain());
    }

    @Test
    void fishingRodPresentationDoesNotRecursivelyUpdateItself() {
        var config = new ConfigurableSkyBlockItem("FISHING_ROD", Material.FISHING_ROD,
                List.of(), "Fishing Rod", Map.of());
        config.addComponent(new FishingRodMetadataComponent(FishingMedium.WATER, 0, true,
                null, null, List.of()), true);
        config.register();
        var item = new SkyBlockItem(ItemType.FISHING_ROD);
        var lore = assertDoesNotThrow(() -> FishingRodLoreBuilder.build(item, null));
        assertEquals("Fishing Rod", Text.parseLenient(lore.displayName()).plain());
        assertFalse(lore.lore().isEmpty());
    }

    @Test
    @SuppressWarnings("unchecked")
    void catalogDefinitionsAreUniqueAndParseSuccessfully() throws Exception {
        var ids = new HashSet<String>();
        var checks = new ArrayList<Executable>();
        for (var file : YamlFileUtils.getYamlFiles(Path.of("configuration", "skyblock", "items").toFile())) {
            var root = YamlFileUtils.loadYaml(file);
            for (var data : (List<Map<String, Object>>) root.getOrDefault("items", List.of())) {
                String id = String.valueOf(data.get("id"));
                checks.add(() -> {
                    assertTrue(ids.add(id), "Duplicate item: " + id);
                    assertNotNull(ItemConfigParser.parseItem(data), file + ": " + id);
                });
            }
        }
        assertAll(checks);
        assertAll(ids.stream().map(id -> (Executable) () -> {
            var item = new SkyBlockItem(ItemType.valueOf(id));
            assertFalse(ItemLore.displayName(item).plain().isBlank(), id);
            var lore = new ItemLore(item.getItemStack());
            assertDoesNotThrow(() -> lore.updateLore(null), id);
        }));
        System.out.println("Unique item configurations parsed: " + ids.size());
    }

    @Test
    @SuppressWarnings("unchecked")
    void everyPetConfigurationParsesAndHasAName() throws Exception {
        var root = YamlFileUtils.loadYaml(Path.of("configuration", "skyblock", "items", "pets.yml").toFile());
        for (var data : (List<Map<String, Object>>) root.get("items")) {
            var config = ItemConfigParser.parseItem(data);
            assertNotNull(config, String.valueOf(data.get("id")));
            assertFalse(config.getName().isBlank(), config.getId());
        }
    }

    @Test
    void petAbilityDescriptionsRenderAcrossSupportedRaritiesAndLevels() throws Exception {
        var classes = new Reflections("net.swofty.type.skyblockgeneric.item.handlers.pet")
                .getTypesAnnotatedWith(PetAbilityRegistration.class);
        assertFalse(classes.isEmpty());
        int descriptions = 0;
        for (var type : classes) {
            var registration = type.getAnnotation(PetAbilityRegistration.class);
            var ability = (PetAbility) type.getDeclaredConstructor().newInstance();
            assertFalse(ability.getName().isBlank(), type.getName());
            for (Rarity rarity : Rarity.values()) {
                if (!rarity.isAtLeast(registration.minimumRarity()) || !rarity.isAtMost(registration.maximumRarity())) continue;
                for (int level = 1; level <= 100; level++) {
                    var lines = ability.getDescription(rarity, level);
                    assertNotNull(lines, type.getName());
                    assertFalse(lines.isEmpty(), type.getName());
                    for (String line : lines) {
                        String rendered = Text.parseLenient(line).plain();
                        assertFalse(rendered.contains("NaN") || rendered.contains("Infinity") || rendered.contains("null"),
                                type.getName() + ": " + rendered);
                    }
                    descriptions++;
                }
            }
        }
        System.out.println("Pet ability descriptions checked: " + descriptions + "; abilities: " + classes.size());
    }
}
