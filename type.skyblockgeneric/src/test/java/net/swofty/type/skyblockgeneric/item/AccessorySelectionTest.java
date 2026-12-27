package net.swofty.type.skyblockgeneric.item;

import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.item.ItemStack;
import net.minestom.server.network.packet.server.SendablePacket;
import net.minestom.server.network.player.GameProfile;
import net.minestom.server.network.player.PlayerConnection;
import net.swofty.commons.YamlFileUtils;
import net.swofty.commons.ServerType;
import net.swofty.commons.skyblock.item.ItemType;
import net.swofty.commons.skyblock.item.Rarity;
import net.swofty.commons.skyblock.item.UnderstandableSkyBlockItem;
import net.swofty.commons.skyblock.item.attribute.ItemAttribute;
import net.swofty.commons.skyblock.item.attribute.attributes.ItemAttributeStatistics;
import net.swofty.commons.skyblock.item.reforge.ReforgeLoader;
import net.swofty.commons.skyblock.statistics.ItemStatistic;
import net.swofty.commons.skyblock.statistics.ItemStatistics;
import net.swofty.type.generic.HypixelConst;
import net.swofty.type.generic.HypixelTypeLoader;
import net.swofty.type.skyblockgeneric.abiphone.AbiphoneNPC;
import net.swofty.type.skyblockgeneric.abiphone.AbiphoneRegistry;
import net.swofty.type.skyblockgeneric.abiphone.impl.AbiphoneAlda;
import net.swofty.type.skyblockgeneric.abiphone.impl.AbiphoneBuilder;
import net.swofty.type.skyblockgeneric.abiphone.impl.AbiphoneRusty;
import net.swofty.type.skyblockgeneric.abiphone.impl.AbiphoneWalter;
import net.swofty.type.skyblockgeneric.data.SkyBlockDataHandler;
import net.swofty.type.skyblockgeneric.data.datapoints.DatapointAccessoryBag;
import net.swofty.type.skyblockgeneric.region.RegionType;
import net.swofty.type.skyblockgeneric.region.SkyBlockRegion;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;
import net.swofty.type.skyblockgeneric.user.statistics.StatisticSourceType;
import net.swofty.type.skyblockgeneric.user.statistics.StatisticModifierType;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class AccessorySelectionTest {
    private static final Map<ItemType, ConfigurableSkyBlockItem> previous = new EnumMap<>(ItemType.class);
    private static HypixelTypeLoader previousLoader;
    private static List<AbiphoneNPC> previousContacts;
    private static List<AbiphoneNPC> contacts;
    private static ServerType serverType = ServerType.SKYBLOCK_HUB;

    @BeforeAll
    static void initialize() throws Exception {
        MinecraftServer.init();
        previousLoader = HypixelConst.getTypeLoader();
        HypixelConst.setTypeLoader((HypixelTypeLoader) java.lang.reflect.Proxy.newProxyInstance(
                HypixelTypeLoader.class.getClassLoader(), new Class<?>[]{HypixelTypeLoader.class},
                (_, method, _) -> method.getName().equals("getType") ? serverType : null));
        if (ItemAttribute.getPossibleAttributes().isEmpty()) ItemAttribute.registerItemAttributes();
        Path directory = Path.of("configuration/skyblock/items/accessories");
        var files = new ArrayList<>(YamlFileUtils.getYamlFiles(directory.toFile()));
        files.add(Path.of("configuration/skyblock/items/miscellaneous/abiphones.yml").toFile());
        for (var file : files) {
            for (var entry : (List<Map<String, Object>>) YamlFileUtils.loadYaml(file).get("items")) {
                ItemType type = ItemType.valueOf(entry.get("id").toString());
                previous.put(type, ConfigurableSkyBlockItem.getFromID(type.name()));
                ItemConfigParser.parseItem(entry).register();
            }
        }
        previousContacts = List.copyOf(AbiphoneRegistry.getRegisteredContactNPCs());
        contacts = List.of(new AbiphoneAlda(), new AbiphoneBuilder(), new AbiphoneRusty(), new AbiphoneWalter());
        AbiphoneRegistry.getRegisteredContactNPCs().clear();
        contacts.forEach(AbiphoneRegistry::registerContact);
    }

    @AfterAll
    static void stop() {
        previous.forEach((type, config) -> {
            if (config == null) ConfigurableSkyBlockItem.getIDs().remove(type.name());
            else config.register();
        });
        HypixelConst.setTypeLoader(previousLoader);
        AbiphoneRegistry.getRegisteredContactNPCs().clear();
        AbiphoneRegistry.getRegisteredContactNPCs().addAll(previousContacts);
        MinecraftServer.stopCleanly();
    }

    @AfterEach
    void resetLocation() {
        serverType = ServerType.SKYBLOCK_HUB;
    }

    @Test
    void everyRegisteredTieredFamilySelectsOnlyItsHighestOwnedTier() {
        for (TieredTalismansRegistry family : TieredTalismansRegistry.values()) {
            if (!family.isTiered()) continue;
            var bag = new DatapointAccessoryBag.PlayerAccessoryBag();
            ItemType[] tiers = family.getTalismans();
            for (int i = 0; i < tiers.length; i++) bag.setInSlot(i, new SkyBlockItem(tiers[i]));
            assertEquals(List.of(tiers[tiers.length - 1]), bag.getUniqueAccessories().stream()
                    .map(item -> item.getAttributeHandler().getPotentialType()).toList(), family.name());
        }
    }

    @Test
    void aRecombobulatedDuplicateWinsInEitherSlotOrderAndAfterSerialization() {
        for (boolean upgradedFirst : List.of(false, true)) {
            var source = new DatapointAccessoryBag("accessory_bag");
            var ordinary = new SkyBlockItem(ItemType.SPEED_ARTIFACT);
            var upgraded = new SkyBlockItem(ItemType.SPEED_ARTIFACT);
            upgraded.getAttributeHandler().setRecombobulated(true);
            source.getValue().setInSlot(0, upgradedFirst ? upgraded : ordinary);
            source.getValue().setInSlot(1, upgradedFirst ? ordinary : upgraded);
            assertSame(upgraded, source.getValue().getUniqueAccessories().getFirst());

            var restored = new DatapointAccessoryBag("accessory_bag");
            restored.deserializeValue(source.getSerializedValue());
            assertTrue(restored.getValue().getUniqueAccessories().getFirst().getAttributeHandler().isRecombobulated());
            assertEquals(1, restored.getValue().getUniqueAccessories(Rarity.EPIC).size());
            assertTrue(restored.getValue().getUniqueAccessories(Rarity.RARE).isEmpty());
        }
    }

    @Test
    void duplicateStandaloneAccessoriesAlsoKeepTheirHighestRarity() {
        var bag = new DatapointAccessoryBag.PlayerAccessoryBag();
        var upgraded = new SkyBlockItem(ItemType.POTATO_TALISMAN);
        upgraded.getAttributeHandler().setRecombobulated(true);
        bag.setInSlot(0, upgraded);
        bag.setInSlot(1, new SkyBlockItem(ItemType.POTATO_TALISMAN));
        assertSame(upgraded, bag.getUniqueAccessories().getFirst());
    }

    @Test
    void abicaseVariantsShareOneSlotOfMagicalPowerAndKeepTheRecombobulatedCaseAfterReload() {
        var player = new TestPlayer();
        var source = player.getSkyblockDataHandler()
                .get(SkyBlockDataHandler.Data.ACCESSORY_BAG, DatapointAccessoryBag.class);
        ItemType[] cases = TieredTalismansRegistry.ABICASES.getTalismans();
        for (int i = 0; i < cases.length; i++) {
            var abicase = new SkyBlockItem(cases[i]);
            assertEquals(Rarity.RARE, abicase.getAttributeHandler().getRarity(), cases[i].name());
            source.getValue().setInSlot(i, abicase);
        }
        assertEquals(1, source.getValue().getUniqueAccessories().size());
        assertEquals(8, player.getMagicalPower());

        var upgraded = new SkyBlockItem(ItemType.ACTUALLY_BLUE_ABICASE);
        upgraded.getAttributeHandler().setRecombobulated(true);
        source.getValue().setInSlot(cases.length, upgraded);
        assertSame(upgraded, source.getValue().getUniqueAccessories().getFirst());
        assertEquals(12, player.getMagicalPower());

        source.deserializeValue(source.getSerializedValue());
        var restored = source.getValue().getUniqueAccessories();
        assertEquals(1, restored.size());
        assertEquals(ItemType.ACTUALLY_BLUE_ABICASE, restored.getFirst().getAttributeHandler().getPotentialType());
        assertTrue(restored.getFirst().getAttributeHandler().isRecombobulated());
        assertEquals(12, player.getMagicalPower());
    }

    @Test
    void abicasePowerUsesPersistedAbiphoneContactsOnceAndRoundsDown() {
        var player = new TestPlayer();
        var phone = new SkyBlockItem(ItemType.ABIPHONE_BASIC);
        phone.getAttributeHandler().setAbiphoneNPCs(contacts.subList(0, 3));
        var restoredPhone = new SkyBlockItem(UnderstandableSkyBlockItem.deserialize(phone.toUnderstandable().serialize()));
        player.getInventory().setItemStack(10, restoredPhone.getItemStack());
        assertEquals(3, new SkyBlockItem(player.getInventory().getItemStack(10))
                .getAttributeHandler().getAbiphoneNPCs().size());
        assertEquals(0, player.getMagicalPower());

        player.getAccessoryBag().setInSlot(0, new SkyBlockItem(ItemType.ACTUALLY_BLUE_ABICASE));
        player.getAccessoryBag().setInSlot(1, new SkyBlockItem(ItemType.BLUE_BUT_GREEN_ABICASE));
        assertEquals(9, player.getMagicalPower());

        phone.getAttributeHandler().setAbiphoneNPCs(contacts);
        player.getInventory().setItemStack(11, phone.getItemStack());
        assertEquals(10, player.getMagicalPower());

        player.getInventory().setItemStack(11, ItemStack.AIR);
        assertEquals(9, player.getMagicalPower());
        player.getInventory().setItemStack(10, ItemStack.AIR);
        assertEquals(8, player.getMagicalPower());
        player.getAccessoryBag().getAccessoryMap().clear();
        player.getInventory().setItemStack(10, restoredPhone.getItemStack());
        player.getInventory().setItemStack(11, new SkyBlockItem(ItemType.ACTUALLY_BLUE_ABICASE).getItemStack());
        assertEquals(0, player.getMagicalPower());
    }

    @Test
    void legacyCommonAbicasesRestoreTheirCurrentRarityAndNativeWisdomWithoutLosingRecombobulation() {
        var player = new TestPlayer();
        double baseline = player.getStatistics().allStatistics().getOverall(ItemStatistic.MINING_WISDOM);
        var source = player.getSkyblockDataHandler()
                .get(SkyBlockDataHandler.Data.ACCESSORY_BAG, DatapointAccessoryBag.class);
        ItemType[] cases = TieredTalismansRegistry.ABICASES.getTalismans();
        for (int i = 0; i < cases.length; i++) {
            var legacy = new SkyBlockItem(cases[i]);
            legacy.getAttributeHandler().setRarity(Rarity.COMMON);
            ((ItemAttributeStatistics) legacy.getAttribute("statistics")).setValue(ItemStatistics.empty());
            legacy.getAttributeHandler().setRecombobulated(cases[i] == ItemType.ACTUALLY_BLUE_ABICASE);
            source.getValue().setInSlot(i, legacy);
        }
        source.deserializeValue(source.getSerializedValue());
        for (var accessory : source.getValue().getAllAccessories())
            assertEquals(Rarity.RARE, accessory.getAttributeHandler().getRarity());
        assertEquals(12, player.getMagicalPower());
        var selected = source.getValue().getUniqueAccessories().getFirst();
        assertEquals(ItemType.ACTUALLY_BLUE_ABICASE, selected.getAttributeHandler().getPotentialType());
        assertTrue(selected.getAttributeHandler().isRecombobulated());
        player.getStatistics().updateAccessoryStatistics();
        assertEquals(baseline + 1.5D, player.getStatistics().allStatistics().getOverall(ItemStatistic.MINING_WISDOM));
    }

    @Test
    void blueAbicaseWisdomUsesNativeConfigurationAndDoesNotStackWithDuplicates() {
        var cases = Map.of(ItemType.ACTUALLY_BLUE_ABICASE, ItemStatistic.MINING_WISDOM,
                ItemType.BLUE_BUT_GREEN_ABICASE, ItemStatistic.FORAGING_WISDOM,
                ItemType.BLUE_BUT_RED_ABICASE, ItemStatistic.COMBAT_WISDOM,
                ItemType.BLUE_BUT_YELLOW_ABICASE, ItemStatistic.FARMING_WISDOM,
                ItemType.LIGHTER_BLUE_ABICASE, ItemStatistic.FISHING_WISDOM);
        var player = new TestPlayer();
        for (var entry : cases.entrySet()) {
            double baseline = player.getStatistics().allStatistics().getOverall(entry.getValue());
            player.getAccessoryBag().setInSlot(0, new SkyBlockItem(entry.getKey()));
            player.getAccessoryBag().setInSlot(1, new SkyBlockItem(entry.getKey()));
            player.getStatistics().updateAccessoryStatistics();
            assertEquals(baseline + 1.5D, player.getStatistics().allStatistics().getOverall(entry.getValue()),
                    entry.getKey().name());
            assertEquals(1.5D, player.getStatistics().statisticModifiers().stream()
                    .filter(modifier -> modifier.sourceType() == StatisticSourceType.ACCESSORY_BAG)
                    .mapToDouble(modifier -> modifier.statistics().getOverall(entry.getValue())).sum(), entry.getKey().name());
            player.getAccessoryBag().getAccessoryMap().clear();
            player.getStatistics().updateAccessoryStatistics();
            assertEquals(baseline, player.getStatistics().allStatistics().getOverall(entry.getValue()));
        }
    }

    @Test
    void savedAccessoryReforgesDoNotApplyWhileNativePassivesAndHeldWeaponReforgesRemainActive() {
        ReforgeLoader.loadAllReforges();
        var player = new TestPlayer();
        var accessory = new SkyBlockItem(ItemType.SPEED_ARTIFACT);
        var source = player.getSkyblockDataHandler()
                .get(SkyBlockDataHandler.Data.ACCESSORY_BAG, DatapointAccessoryBag.class);
        source.getValue().setInSlot(0, accessory);
        player.getStatistics().updateAccessoryStatistics();
        double baseline = player.getStatistics().allStatistics().getOverall(ItemStatistic.STRENGTH);
        accessory.getAttributeHandler().setReforge("Spicy");
        source.deserializeValue(source.getSerializedValue());
        assertNotNull(source.getValue().getInSlot(0).getAttributeHandler().getReforge());
        player.getStatistics().updateAccessoryStatistics();
        assertEquals(baseline, player.getStatistics().allStatistics().getOverall(ItemStatistic.STRENGTH));
        assertEquals(5D, accessorySpeed(player));
        assertTrue(player.getStatistics().statisticModifiers().stream().noneMatch(modifier ->
                modifier.sourceType() == StatisticSourceType.ACCESSORY_BAG
                        && modifier.modifierType() == StatisticModifierType.REFORGE));

        var sword = new SkyBlockItem(ItemType.WOODEN_SWORD);
        sword.getAttributeHandler().setReforge("Spicy");
        player.getInventory().setItemStack(0, sword.getItemStack());
        assertTrue(player.getStatistics().mainHandStatistics(null, null).getOverall(ItemStatistic.STRENGTH) > 0D);
    }

    @Test
    void hegemonyDoublesItsOwnPowerBeforeAndAfterRecombobulationAndDoesNotStackWithDuplicates() {
        var player = new TestPlayer();
        var source = player.getSkyblockDataHandler()
                .get(SkyBlockDataHandler.Data.ACCESSORY_BAG, DatapointAccessoryBag.class);
        source.getValue().setInSlot(0, new SkyBlockItem(ItemType.HEGEMONY_ARTIFACT));
        source.getValue().setInSlot(1, new SkyBlockItem(ItemType.HEGEMONY_ARTIFACT));
        assertEquals(32, player.getMagicalPower());
        var upgraded = new SkyBlockItem(ItemType.HEGEMONY_ARTIFACT);
        upgraded.getAttributeHandler().setRecombobulated(true);
        source.getValue().setInSlot(2, upgraded);
        assertEquals(44, player.getMagicalPower());
        source.getValue().setInSlot(3, new SkyBlockItem(ItemType.POTATO_TALISMAN));
        assertEquals(47, player.getMagicalPower());
        source.deserializeValue(source.getSerializedValue());
        assertEquals(47, player.getMagicalPower());
    }

    @Test
    void higherFamilyTierTakesPriorityOverARecombobulatedLowerTier() {
        var bag = new DatapointAccessoryBag.PlayerAccessoryBag();
        var lower = new SkyBlockItem(ItemType.SPEED_TALISMAN);
        lower.getAttributeHandler().setRecombobulated(true);
        var higher = new SkyBlockItem(ItemType.SPEED_ARTIFACT);
        bag.setInSlot(0, lower);
        bag.setInSlot(1, higher);
        assertEquals(List.of(higher), bag.getUniqueAccessories());
    }

    @Test
    void magicalPowerUsesTheDisplayedRarityOfEachUniqueBagAccessory() {
        var player = new TestPlayer();
        var bag = player.getAccessoryBag();
        List<ItemType> types = List.of(ItemType.POTATO_TALISMAN, ItemType.RED_CLAW_TALISMAN,
                ItemType.SPEED_ARTIFACT, ItemType.TITANIUM_ARTIFACT, ItemType.TITANIUM_RELIC);
        List<Integer> basePower = List.of(3, 5, 8, 12, 16);
        List<Integer> upgradedPower = List.of(5, 8, 12, 16, 22);
        for (int i = 0; i < types.size(); i++) {
            bag.getAccessoryMap().clear();
            var accessory = new SkyBlockItem(types.get(i));
            bag.setInSlot(0, accessory);
            assertEquals(basePower.get(i), player.getMagicalPower(), types.get(i).name());
            accessory.getAttributeHandler().setRecombobulated(true);
            assertEquals(upgradedPower.get(i), player.getMagicalPower(), types.get(i).name());
        }
    }

    @Test
    void inventoryAccessoriesDoNotIncreaseMagicalPowerAndFamiliesDoNotStack() {
        var player = new TestPlayer();
        player.getInventory().setItemStack(10, new SkyBlockItem(ItemType.SPEED_ARTIFACT).getItemStack());
        assertEquals(0, player.getMagicalPower());
        player.getAccessoryBag().setInSlot(0, new SkyBlockItem(ItemType.SPEED_TALISMAN));
        player.getAccessoryBag().setInSlot(1, new SkyBlockItem(ItemType.SPEED_RING));
        player.getAccessoryBag().setInSlot(2, new SkyBlockItem(ItemType.SPEED_ARTIFACT));
        player.getAccessoryBag().setInSlot(3, new SkyBlockItem(ItemType.SPEED_ARTIFACT));
        player.getAccessoryBag().setInSlot(4, new SkyBlockItem(ItemType.POTATO_TALISMAN));
        assertEquals(11, player.getMagicalPower());
    }

    @Test
    void configuredPassiveStatsAndTheirBreakdownUseTheSameFamilySelectionAcrossInventoryAndBag() {
        var player = new TestPlayer();
        double baseline = player.getStatistics().allStatistics().getOverall(ItemStatistic.SPEED);
        player.getInventory().setItemStack(10, new SkyBlockItem(ItemType.SPEED_TALISMAN).getItemStack());
        player.getAccessoryBag().setInSlot(0, new SkyBlockItem(ItemType.SPEED_RING));
        player.getAccessoryBag().setInSlot(1, new SkyBlockItem(ItemType.SPEED_ARTIFACT));
        player.getAccessoryBag().setInSlot(2, new SkyBlockItem(ItemType.SPEED_ARTIFACT));
        player.getStatistics().updateAccessoryStatistics();
        assertEquals(5D, accessorySpeed(player));
        assertEquals(baseline + 5D, player.getStatistics().allStatistics().getOverall(ItemStatistic.SPEED));
        assertEquals(List.of(ItemType.SPEED_ARTIFACT), player.getTalismans());

        player.getAccessoryBag().getAccessoryMap().clear();
        player.getAccessoryBag().setInSlot(0, new SkyBlockItem(ItemType.SPEED_RING));
        player.getStatistics().updateAccessoryStatistics();
        assertEquals(3D, accessorySpeed(player));
        assertEquals(baseline + 3D, player.getStatistics().allStatistics().getOverall(ItemStatistic.SPEED));
        assertEquals(List.of(ItemType.SPEED_RING), player.getTalismans());

        player.getAccessoryBag().getAccessoryMap().clear();
        player.getInventory().setItemStack(10, ItemStack.AIR);
        player.getStatistics().updateAccessoryStatistics();
        assertEquals(0D, accessorySpeed(player));
        assertEquals(baseline, player.getStatistics().allStatistics().getOverall(ItemStatistic.SPEED));
    }

    private static double accessorySpeed(TestPlayer player) {
        return player.getStatistics().statisticModifiers().stream()
                .filter(modifier -> modifier.sourceType() == StatisticSourceType.ACCESSORY_BAG)
                .mapToDouble(modifier -> modifier.statistics().getOverall(ItemStatistic.SPEED)).sum();
    }

    @Test
    void farmingTalismanGrantsNativeFarmingFortuneAndUncommonPowerWithoutSpeed() {
        var player = new TestPlayer();
        double speed = player.getStatistics().allStatistics().getOverall(ItemStatistic.SPEED);
        double fortune = player.getStatistics().allStatistics().getOverall(ItemStatistic.FARMING_FORTUNE);
        var talisman = new SkyBlockItem(ItemType.FARMING_TALISMAN);
        assertEquals(Rarity.UNCOMMON, talisman.getAttributeHandler().getRarity());
        player.getAccessoryBag().setInSlot(0, talisman);
        player.getAccessoryBag().setInSlot(1, new SkyBlockItem(ItemType.FARMING_TALISMAN));
        player.getInventory().setItemStack(10, new SkyBlockItem(ItemType.FARMING_TALISMAN).getItemStack());
        player.getStatistics().updateAccessoryStatistics();
        assertEquals(5, player.getMagicalPower());
        assertEquals(fortune + 3D, player.getStatistics().allStatistics().getOverall(ItemStatistic.FARMING_FORTUNE));
        assertEquals(speed, player.getStatistics().allStatistics().getOverall(ItemStatistic.SPEED));
        assertEquals(0D, accessorySpeed(player));
        assertEquals(3D, player.getStatistics().statisticModifiers().stream()
                .filter(modifier -> modifier.sourceType() == StatisticSourceType.ACCESSORY_BAG)
                .mapToDouble(modifier -> modifier.statistics().getOverall(ItemStatistic.FARMING_FORTUNE)).sum());
        talisman.getAttributeHandler().setRecombobulated(true);
        assertEquals(8, player.getMagicalPower());
    }

    @Test
    void mineAffinitySpeedUsesMiningIslandsAndReevaluatesLocationWithoutRefreshingTheAccessoryCache() {
        var player = new TestPlayer();
        double baseline = player.getStatistics().allStatistics().getOverall(ItemStatistic.SPEED);
        player.getAccessoryBag().setInSlot(0, new SkyBlockItem(ItemType.MINE_AFFINITY_TALISMAN));
        player.getAccessoryBag().setInSlot(1, new SkyBlockItem(ItemType.MINE_AFFINITY_TALISMAN));
        player.getInventory().setItemStack(10, new SkyBlockItem(ItemType.MINE_AFFINITY_TALISMAN).getItemStack());
        player.getStatistics().updateAccessoryStatistics();
        for (ServerType location : ServerType.values()) {
            serverType = location;
            double expected = switch (location) {
                case SKYBLOCK_GOLD_MINE, SKYBLOCK_DEEP_CAVERNS, SKYBLOCK_DWARVEN_MINES -> 25D;
                default -> 0D;
            };
            assertEquals(baseline + expected, player.getStatistics().allStatistics().getOverall(ItemStatistic.SPEED),
                    location.name());
            assertEquals(expected, accessorySpeed(player), location.name());
        }
        serverType = ServerType.SKYBLOCK_GOLD_MINE;
        player.getAccessoryBag().getAccessoryMap().clear();
        player.getInventory().setItemStack(10, ItemStack.AIR);
        player.getStatistics().updateAccessoryStatistics();
        assertEquals(baseline, player.getStatistics().allStatistics().getOverall(ItemStatistic.SPEED));
        assertEquals(0D, accessorySpeed(player));
    }

    @Test
    void villageAffinitySpeedRequiresTheVillageAndReevaluatesRegionWithoutRefreshingTheAccessoryCache() {
        var player = new TestPlayer();
        double baseline = player.getStatistics().allStatistics().getOverall(ItemStatistic.SPEED);
        player.getAccessoryBag().setInSlot(0, new SkyBlockItem(ItemType.VILLAGE_AFFINITY_TALISMAN));
        player.getInventory().setItemStack(10, new SkyBlockItem(ItemType.VILLAGE_AFFINITY_TALISMAN).getItemStack());
        player.getStatistics().updateAccessoryStatistics();
        assertEquals(baseline, player.getStatistics().allStatistics().getOverall(ItemStatistic.SPEED));
        assertEquals(0D, accessorySpeed(player));
        for (RegionType location : List.of(RegionType.VILLAGE, RegionType.BANK, RegionType.BAZAAR_ALLEY,
                RegionType.COMMUNITY_CENTER, RegionType.DWARVEN_VILLAGE, RegionType.PRIVATE_ISLAND,
                RegionType.THE_GARDEN, RegionType.VILLAGE)) {
            player.region = new SkyBlockRegion(location.name(), Pos.ZERO, Pos.ZERO, location, serverType);
            double expected = location == RegionType.VILLAGE ? 10D : 0D;
            assertEquals(baseline + expected, player.getStatistics().allStatistics().getOverall(ItemStatistic.SPEED),
                    location.name());
            assertEquals(expected, accessorySpeed(player), location.name());
            if (expected != 0D) {
                assertTrue(player.getStatistics().statisticModifiers().stream().anyMatch(modifier ->
                        modifier.sourceType() == StatisticSourceType.ACCESSORY_BAG
                                && modifier.modifierType() == StatisticModifierType.ABILITY_PASSIVE
                                && modifier.statistics().getOverall(ItemStatistic.SPEED) == expected));
            }
        }
        player.getAccessoryBag().getAccessoryMap().clear();
        player.getInventory().setItemStack(10, ItemStack.AIR);
        player.getStatistics().updateAccessoryStatistics();
        assertEquals(baseline, player.getStatistics().allStatistics().getOverall(ItemStatistic.SPEED));
        assertEquals(0D, accessorySpeed(player));
    }

    @Test
    void legacyFarmingAndAffinityTalismansRestoreCurrentNativeStatsWithoutLosingRecombobulation() {
        for (ItemType type : List.of(ItemType.FARMING_TALISMAN, ItemType.MINE_AFFINITY_TALISMAN,
                ItemType.VILLAGE_AFFINITY_TALISMAN)) {
            var legacy = new SkyBlockItem(type);
            legacy.getAttributeHandler().setRarity(Rarity.COMMON);
            legacy.getAttributeHandler().setRecombobulated(true);
            ((ItemAttributeStatistics) legacy.getAttribute("statistics")).setValue(
                    ItemStatistics.builder().withBase(ItemStatistic.SPEED, 10D).build());
            var bag = new DatapointAccessoryBag("accessory_bag");
            bag.getValue().setInSlot(0, legacy);
            bag.deserializeValue(bag.getSerializedValue());
            for (SkyBlockItem restored : List.of(
                    new SkyBlockItem(UnderstandableSkyBlockItem.deserialize(legacy.toUnderstandable().serialize())),
                    new SkyBlockItem(legacy.getItemStack()), bag.getValue().getInSlot(0))) {
                assertEquals(type == ItemType.FARMING_TALISMAN ? Rarity.UNCOMMON : Rarity.COMMON,
                        restored.getAttributeHandler().getRarity(), type.name());
                assertTrue(restored.getAttributeHandler().isRecombobulated(), type.name());
                assertEquals(0D, restored.getAttributeHandler().getBaseStatistics().getOverall(ItemStatistic.SPEED),
                        type.name());
                assertEquals(type == ItemType.FARMING_TALISMAN ? 3D : 0D,
                        restored.getAttributeHandler().getBaseStatistics().getOverall(ItemStatistic.FARMING_FORTUNE),
                        type.name());
            }
        }
    }

    private static final class TestPlayer extends SkyBlockPlayer {
        private final SkyBlockDataHandler data = SkyBlockDataHandler.initUserWithDefaultData(getUuid(), UUID.randomUUID());
        private SkyBlockRegion region;

        private TestPlayer() {
            super(new GameProfile(UUID.randomUUID(), "Accessories"), new PlayerConnection() {
                @Override public void sendPacket(SendablePacket packet) {}
                @Override public SocketAddress getRemoteAddress() { return new InetSocketAddress("localhost", 25565); }
            });
        }

        @Override public SkyBlockDataHandler getSkyblockDataHandler() { return data; }
        @Override public SkyBlockRegion getRegion() { return region; }
    }
}
