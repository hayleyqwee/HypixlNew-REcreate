package net.swofty.type.skyblockgeneric.minion;

import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.Pos;
import net.swofty.commons.YamlFileUtils;
import net.swofty.commons.skyblock.item.ItemType;
import net.swofty.commons.skyblock.item.attribute.ItemAttribute;
import net.swofty.commons.skyblock.item.attribute.attributes.ItemAttributeMinionData.MinionData;
import net.swofty.type.skyblockgeneric.item.ConfigurableSkyBlockItem;
import net.swofty.type.skyblockgeneric.item.ItemConfigParser;
import net.swofty.type.skyblockgeneric.item.SkyBlockItem;
import net.swofty.type.skyblockgeneric.item.components.CraftableComponent;
import net.swofty.type.skyblockgeneric.item.components.MinionComponent;
import net.swofty.type.skyblockgeneric.item.crafting.ShapedRecipe;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.nio.file.Files;
import java.nio.file.Path;
import java.text.DecimalFormat;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class MinionTierTest {
    private static final Map<String, ConfigurableSkyBlockItem> previous = new HashMap<>();
    private static final Map<MinionRegistry, List<String>> ingredients = new EnumMap<>(MinionRegistry.class);

    @BeforeAll
    @SuppressWarnings("unchecked")
    static void initialize() throws Exception {
        MinecraftServer.init();
        if (ItemAttribute.getPossibleAttributes().isEmpty()) ItemAttribute.registerItemAttributes();
        Path file = Path.of("configuration/skyblock/items/minions.yml");
        if (!Files.exists(file)) file = Path.of("..").resolve(file);
        for (var entry : (List<Map<String, Object>>) YamlFileUtils.loadYaml(file.toFile()).get("items")) {
            String id = entry.get("id").toString();
            if (!id.endsWith("_MINION")) continue;
            previous.put(id, ConfigurableSkyBlockItem.getFromID(id));
            ItemConfigParser.parseItem(entry).register();
            var component = ((List<Map<String, Object>>) entry.get("components")).stream()
                    .filter(c -> "MINION".equals(c.get("id"))).findFirst().orElseThrow();
            var registry = MinionRegistry.valueOf(component.get("minion_type").toString());
            assertEquals(registry.getItemType().name(), id);
            assertNull(ingredients.put(registry, (List<String>) component.get("ingredients")));
        }
        assertEquals(MinionRegistry.values().length, ingredients.size());
    }

    @AfterAll
    static void stop() {
        previous.forEach((id, config) -> {
            if (config == null) ConfigurableSkyBlockItem.getIDs().remove(id);
            else config.register();
        });
        MinecraftServer.stopCleanly();
    }

    static Stream<Arguments> tiers() {
        return Arrays.stream(MinionRegistry.values()).flatMap(type -> IntStream.rangeClosed(1,
                type.asSkyBlockMinion().getTiers().size()).mapToObj(number -> Arguments.of(type, number)));
    }

    @ParameterizedTest(name = "{0} tier {1}")
    @MethodSource("tiers")
    void tierMatchesRecipeSpeedAndCapacity(MinionRegistry type, int level) {
        var tiers = type.asSkyBlockMinion().getTiers();
        var tier = tiers.get(level - 1);
        assertEquals(level, tier.tier());
        assertTrue(tier.timeBetweenActions() > 0 && tier.getSlots() > 0);
        assertEquals(tier.storage(), tier.getSlots() * 64);
        if (level > 1) {
            assertTrue(tier.timeBetweenActions() <= tiers.get(level - 2).timeBetweenActions());
            assertTrue(tier.storage() >= tiers.get(level - 2).storage());
        }
        var minion = new IslandMinionData(null).initializeMinion(Pos.ZERO, type, new MinionData(level, 0), false);
        var item = minion.asSkyBlockItem();
        assertEquals(type, item.getAttributeHandler().getMinionType());
        assertEquals(level, item.getAttributeHandler().getMinionData().tier());
        var lore = MinionComponent.getLore(item, minion.getSpeedPercentage());
        assertTrue(lore.contains("<7>Time Between Actions: <a>" + new DecimalFormat("#.##").format(tier.timeBetweenActions()) + "s"));
        assertTrue(lore.contains("<7>Max Storage: <e>" + tier.storage()));
        MinionAction.store(minion, ItemType.COBBLESTONE, tier.storage() + 1L);
        assertEquals(tier.getSlots(), minion.getOccupiedSlots());
        assertEquals(tier.storage(), minion.getItemsInMinion().getFirst().getAmount());
        assertFalse(minion.addItem(new SkyBlockItem(ItemType.COBBLESTONE)));

        var recipes = item.getComponent(CraftableComponent.class).getRecipes().stream()
                .filter(r -> new SkyBlockItem(r.getResult().getItemStack()).getAttributeHandler().getMinionData().tier() == level).toList();
        assertEquals(tier.craftable() ? 1 : 0, recipes.size());
        if (!tier.craftable()) return;
        var recipe = assertInstanceOf(ShapedRecipe.class, recipes.getFirst());
        assertEquals(type.getItemType(), recipe.getResult().getAttributeHandler().getPotentialType());
        var grid = recipe.getRecipeDisplay();
        String[] requirement = ingredients.get(type).get(level - 1).split(":");
        for (int slot = 0; slot < grid.length; slot++) {
            if (slot == 4) continue;
            assertEquals(ItemType.valueOf(requirement[0]), grid[slot].getAttributeHandler().getPotentialType());
            assertEquals(Integer.parseInt(requirement[1]), grid[slot].getAmount());
        }
        grid[4] = new SkyBlockItem(grid[4].getItemStack());
        var center = grid[4].getAttributeHandler();
        if (level == 1) assertEquals(item.getComponent(MinionComponent.class).getBaseItem(), center.getPotentialType());
        else {
            assertEquals(type, center.getMinionType());
            assertEquals(level - 1, center.getMinionData().tier());
        }
        assertArrayEquals(new SkyBlockItem[9], recipe.consume(grid));
        if (level > 1) {
            center.setMinionData(new MinionData(level, 0));
            assertThrows(IllegalStateException.class, () -> recipe.consume(grid));
        }
        grid[4] = recipe.getRecipeDisplay()[4];
        grid[0] = null;
        assertThrows(IllegalStateException.class, () -> recipe.consume(grid));
    }
}
