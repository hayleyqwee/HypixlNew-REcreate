package net.swofty.type.skyblockgeneric.user.statistics;

import net.minestom.server.item.Material;
import net.swofty.commons.skyblock.item.ItemType;
import net.swofty.commons.skyblock.statistics.ItemStatistic;
import net.swofty.commons.skyblock.statistics.ItemStatistics;

import java.util.Map;

public enum AccessoryPower {
    FORTUITOUS("Fortuitous", Material.GOLD_INGOT, false, Map.of(
            ItemStatistic.HEALTH, 32D, ItemStatistic.DEFENSE, 12D, ItemStatistic.STRENGTH, 46D,
            ItemStatistic.CRITICAL_CHANCE, 42D, ItemStatistic.CRITICAL_DAMAGE, 46D)),
    PRETTY("Pretty", Material.EMERALD, false, Map.of(
            ItemStatistic.HEALTH, 16D, ItemStatistic.DEFENSE, 12D, ItemStatistic.SPEED, 6D,
            ItemStatistic.STRENGTH, 46D, ItemStatistic.INTELLIGENCE, 104D,
            ItemStatistic.CRITICAL_CHANCE, 5D, ItemStatistic.CRITICAL_DAMAGE, 12D)),
    PROTECTED("Protected", Material.IRON_INGOT, false, Map.of(
            ItemStatistic.HEALTH, 113D, ItemStatistic.DEFENSE, 104D, ItemStatistic.STRENGTH, 23D,
            ItemStatistic.CRITICAL_CHANCE, 5D, ItemStatistic.CRITICAL_DAMAGE, 12D)),
    SIMPLE("Simple", Material.REDSTONE, false, Map.of(
            ItemStatistic.HEALTH, 48D, ItemStatistic.DEFENSE, 35D, ItemStatistic.SPEED, 12D,
            ItemStatistic.STRENGTH, 35D, ItemStatistic.INTELLIGENCE, 52D,
            ItemStatistic.CRITICAL_CHANCE, 14D, ItemStatistic.CRITICAL_DAMAGE, 35D)),
    WARRIOR("Warrior", Material.DIAMOND_SWORD, false, Map.of(
            ItemStatistic.HEALTH, 32D, ItemStatistic.DEFENSE, 12D, ItemStatistic.STRENGTH, 81D,
            ItemStatistic.CRITICAL_CHANCE, 23D, ItemStatistic.CRITICAL_DAMAGE, 58D)),
    COMMANDO("Commando", Material.IRON_SWORD, true, Map.of(
            ItemStatistic.HEALTH, 48D, ItemStatistic.DEFENSE, 23D, ItemStatistic.STRENGTH, 81D,
            ItemStatistic.CRITICAL_CHANCE, 5D, ItemStatistic.CRITICAL_DAMAGE, 81D)),
    DISCIPLINED("Disciplined", Material.GOLDEN_SWORD, true, Map.of(
            ItemStatistic.HEALTH, 48D, ItemStatistic.DEFENSE, 23D, ItemStatistic.STRENGTH, 69D,
            ItemStatistic.CRITICAL_CHANCE, 14D, ItemStatistic.CRITICAL_DAMAGE, 69D)),
    INSPIRED("Inspired", Material.LAPIS_LAZULI, true, Map.of(
            ItemStatistic.HEALTH, 16D, ItemStatistic.DEFENSE, 12D, ItemStatistic.STRENGTH, 46D,
            ItemStatistic.INTELLIGENCE, 156D, ItemStatistic.CRITICAL_CHANCE, 9D, ItemStatistic.CRITICAL_DAMAGE, 35D)),
    OMINOUS("Ominous", Material.ENDER_EYE, true, Map.of(
            ItemStatistic.HEALTH, 48D, ItemStatistic.SPEED, 9D, ItemStatistic.STRENGTH, 35D,
            ItemStatistic.INTELLIGENCE, 59D, ItemStatistic.CRITICAL_CHANCE, 14D,
            ItemStatistic.CRITICAL_DAMAGE, 35D, ItemStatistic.BONUS_ATTACK_SPEED, 9D)),
    PREPARED("Prepared", Material.BREAD, true, Map.of(
            ItemStatistic.HEALTH, 120D, ItemStatistic.DEFENSE, 109D, ItemStatistic.STRENGTH, 19D,
            ItemStatistic.CRITICAL_CHANCE, 4D, ItemStatistic.CRITICAL_DAMAGE, 9D)),
    NONE("No Power", Material.BARRIER, false, Map.of()),
    SILKY("Silky", Material.COBWEB, true, Map.of(
            ItemStatistic.CRITICAL_DAMAGE, 219.84D, ItemStatistic.SPEED, 5.79D),
            ItemType.LUXURIOUS_SPOOL, Map.of(ItemStatistic.BONUS_ATTACK_SPEED, 5D));

    private static final double MULTIPLIER_AT_250_POWER = 29.97 * Math.pow(Math.log(0.0019 * 250 + 1), 1.2);

    private final String displayName;
    private final Material material;
    private final boolean requiresCombatFifteen;
    private final Map<ItemStatistic, Double> statsAt250Power;
    private final ItemType powerStone;
    private final Map<ItemStatistic, Double> uniqueBonus;

    AccessoryPower(String displayName, Material material, boolean requiresCombatFifteen,
                   Map<ItemStatistic, Double> statsAt250Power) {
        this(displayName, material, requiresCombatFifteen, statsAt250Power, null, Map.of());
    }

    AccessoryPower(String displayName, Material material, boolean requiresCombatFifteen,
                   Map<ItemStatistic, Double> statsAt250Power, ItemType powerStone,
                   Map<ItemStatistic, Double> uniqueBonus) {
        this.displayName = displayName;
        this.material = material;
        this.requiresCombatFifteen = requiresCombatFifteen;
        this.statsAt250Power = statsAt250Power;
        this.powerStone = powerStone;
        this.uniqueBonus = uniqueBonus;
    }

    public String displayName() {
        return displayName;
    }

    public Material material() {
        return material;
    }

    public boolean requiresCombatFifteen() {
        return requiresCombatFifteen;
    }

    public ItemType powerStone() {
        return powerStone;
    }

    public ItemStatistics statistics(int accessoryPower) {
        double multiplier = 29.97 * Math.pow(Math.log(0.0019 * accessoryPower + 1), 1.2);
        double scale = multiplier / MULTIPLIER_AT_250_POWER;
        ItemStatistics.Builder result = ItemStatistics.builder();
        statsAt250Power.forEach((stat, amount) -> result.withBase(stat, amount * scale));
        uniqueBonus.forEach(result::withBase);
        return result.build();
    }
}
