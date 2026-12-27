package net.swofty.type.skyblockgeneric.gui.inventories.sbmenu;

import net.minestom.server.inventory.InventoryType;
import net.minestom.server.inventory.click.Click;
import net.minestom.server.item.Material;
import net.swofty.commons.skyblock.statistics.ItemStatistic;
import net.swofty.commons.text.Text;
import net.swofty.type.generic.gui.v2.Components;
import net.swofty.type.generic.gui.v2.DefaultState;
import net.swofty.type.generic.gui.v2.StatefulView;
import net.swofty.type.generic.gui.v2.ViewConfiguration;
import net.swofty.type.generic.gui.v2.ViewLayout;
import net.swofty.type.generic.gui.v2.context.ViewContext;
import net.swofty.type.generic.gui.inventory.ItemStacks;
import net.swofty.type.skyblockgeneric.loadout.LoadoutManager;
import net.swofty.type.skyblockgeneric.data.datapoints.DatapointLoadouts;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;

public class GUITuning implements StatefulView<DefaultState> {
    private static final ItemStatistic[] TUNING_STATS = {
            ItemStatistic.HEALTH, ItemStatistic.DEFENSE, ItemStatistic.SPEED, ItemStatistic.STRENGTH,
            ItemStatistic.CRITICAL_CHANCE, ItemStatistic.CRITICAL_DAMAGE,
            ItemStatistic.BONUS_ATTACK_SPEED, ItemStatistic.INTELLIGENCE
    };
    private final int loadoutIndex;
    private final Runnable onBack;

    public GUITuning(int loadoutIndex) {
        this(loadoutIndex, null);
    }

    public GUITuning(int loadoutIndex, Runnable onBack) {
        this.loadoutIndex = loadoutIndex;
        this.onBack = onBack;
    }

    @Override
    public DefaultState initialState() {
        return new DefaultState();
    }

    @Override
    public ViewConfiguration<DefaultState> configuration() {
        return ViewConfiguration.withText((_, _) -> Text.of("Stats Tuning"), InventoryType.CHEST_5_ROW);
    }

    @Override
    public void layout(ViewLayout<DefaultState> layout, DefaultState state, ViewContext ctx) {
        Components.fill(layout);
        Components.close(layout, 40);
        SkyBlockPlayer player = (SkyBlockPlayer) ctx.player();
        var data = LoadoutManager.data(player);
        int targetIndex = loadoutIndex == -1 ? data.getEquipped() : loadoutIndex;
        var allocations = targetIndex >= 0
                ? data.getLoadouts()[targetIndex].getTuningDistribution() : data.getTuningDistribution();
        int points = LoadoutManager.tuningPoints(player);
        int allocated = allocations.values().stream().mapToInt(value -> Math.max(0, value)).sum();
        for (int i = 0; i < TUNING_STATS.length; i++) {
            ItemStatistic statistic = TUNING_STATS[i];
            int count = allocations.getOrDefault(statistic.name(), 0);
            double statBonus = count * LoadoutManager.tuningValue(statistic);
            layout.slot(10 + i, ItemStacks.item(material(statistic), 1, """
                    <a>{} Tuning
                    <7>Current: <e>{} points
                    <7>Bonus: <b>+{} {}

                    <e>Left-click to add one point
                    <e>Right-click to remove one point""",
                    label(statistic), count, statBonus, label(statistic)),
                    (click, c) -> {
                        if (click.click() instanceof Click.Right || click.click() instanceof Click.RightShift) {
                            update((SkyBlockPlayer) c.player(), c, statistic, -1);
                        } else if (click.click() instanceof Click.Left || click.click() instanceof Click.LeftShift) {
                            update((SkyBlockPlayer) c.player(), c, statistic, 1);
                        }
                    });
        }
        layout.slot(4, ItemStacks.item(Material.COMPARATOR, 1, """
                <a>Stats Tuning
                <7>Every <6>10 Magical Power <7>grants <e>1 Tuning Point<7>.

                <7>Magical Power: <6>{}
                <7>Tuning Points: <e>{}/{}""",
                player.getMagicalPower(), allocated, points));
        layout.slot(36, ItemStacks.item(Material.ARROW, 1, """
                <a>Go Back
                <7>To {}""", onBack == null ? "Loadouts" : "Accessory Bag Thaumaturgy"), (_, c) -> {
            if (onBack == null) {
                c.pop();
            } else {
                c.navigator().clear();
                onBack.run();
            }
        });
        layout.slot(42, ItemStacks.item(Material.BARRIER, 1, """
                <c>Reset Tuning
                <7>Clear all allocated Tuning Points.

                <e>Click to reset!"""), (_, c) -> {
            LoadoutManager.resetTuning((SkyBlockPlayer) c.player(), loadoutIndex);
            player.getStatistics().updateAccessoryStatistics();
            c.session(DefaultState.class).refresh();
        });
        for (int index = 0; index < DatapointLoadouts.TUNING_TEMPLATE_COUNT; index++) {
            int templateIndex = index;
            if (!data.getUnlockedTuningTemplates().contains(index)) {
                layout.slot(28 + index, ItemStacks.item(Material.GRAY_DYE, 1, """
                        <c>Tuning Template #{}
                        <7>Save a distribution of Tuning Points.

                        <7>Cost: <b>{} Bits

                        <e>Click to unlock!""", index + 1, LoadoutManager.TUNING_TEMPLATE_COST), (_, c) -> {
                    if (!LoadoutManager.unlockTuningTemplate((SkyBlockPlayer) c.player(), templateIndex)) {
                        player.sendMessage("<c>You do not have enough Bits to unlock this template!");
                    }
                    c.session(DefaultState.class).refresh();
                });
            } else {
                int savedPoints = data.getTuningTemplates().get(index).values().stream().mapToInt(Integer::intValue).sum();
                layout.slot(28 + index, ItemStacks.item(Material.PAPER, 1, """
                        <a>Tuning Template #{}
                        <7>Saved Tuning Points: <e>{}

                        <e>Left-click to load!
                        <e>Right-click to save!""", index + 1, savedPoints), (click, c) -> {
                    if (click.click() instanceof Click.Right || click.click() instanceof Click.RightShift) {
                        LoadoutManager.saveTuningTemplate((SkyBlockPlayer) c.player(), loadoutIndex, templateIndex);
                    } else if (click.click() instanceof Click.Left || click.click() instanceof Click.LeftShift) {
                        LoadoutManager.loadTuningTemplate((SkyBlockPlayer) c.player(), loadoutIndex, templateIndex);
                        player.getStatistics().updateAccessoryStatistics();
                    }
                    c.session(DefaultState.class).refresh();
                });
            }
        }
    }

    private void update(SkyBlockPlayer player, ViewContext ctx, ItemStatistic statistic, int amount) {
        if (!LoadoutManager.changeTuning(player, loadoutIndex, statistic, amount)) {
            player.sendMessage(amount > 0 ? "<c>You have used all your Tuning Points!" : "<c>You have no {} Tuning Points to remove!", label(statistic));
            return;
        }
        player.getStatistics().updateAccessoryStatistics();
        ctx.session(DefaultState.class).refresh();
    }

    private static String label(ItemStatistic statistic) {
        return switch (statistic) {
            case CRITICAL_CHANCE -> "Crit Chance";
            case CRITICAL_DAMAGE -> "Crit Damage";
            case BONUS_ATTACK_SPEED -> "Attack Speed";
            default -> statistic.getDisplayName();
        };
    }

    private static Material material(ItemStatistic statistic) {
        return switch (statistic) {
            case HEALTH -> Material.GOLDEN_APPLE;
            case DEFENSE -> Material.IRON_CHESTPLATE;
            case SPEED -> Material.SUGAR;
            case STRENGTH -> Material.BLAZE_POWDER;
            case CRITICAL_CHANCE -> Material.SPECTRAL_ARROW;
            case CRITICAL_DAMAGE -> Material.DIAMOND_SWORD;
            case BONUS_ATTACK_SPEED -> Material.GOLDEN_SWORD;
            case INTELLIGENCE -> Material.LAPIS_LAZULI;
            default -> Material.PAPER;
        };
    }
}
