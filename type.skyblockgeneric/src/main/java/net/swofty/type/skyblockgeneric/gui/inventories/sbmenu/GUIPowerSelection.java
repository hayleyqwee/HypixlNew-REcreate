package net.swofty.type.skyblockgeneric.gui.inventories.sbmenu;

import net.minestom.server.inventory.InventoryType;
import net.minestom.server.item.Material;
import net.swofty.commons.StringUtility;
import net.swofty.commons.skyblock.statistics.ItemStatistic;
import net.swofty.commons.text.Text;
import net.swofty.type.generic.gui.inventory.ItemStacks;
import net.swofty.type.generic.gui.v2.Components;
import net.swofty.type.generic.gui.v2.DefaultState;
import net.swofty.type.generic.gui.v2.StatefulView;
import net.swofty.type.generic.gui.v2.ViewConfiguration;
import net.swofty.type.generic.gui.v2.ViewLayout;
import net.swofty.type.generic.gui.v2.context.ViewContext;
import net.swofty.type.skyblockgeneric.loadout.LoadoutManager;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;
import net.swofty.type.skyblockgeneric.user.statistics.AccessoryPower;

import java.util.ArrayList;
import java.util.List;

public class GUIPowerSelection implements StatefulView<DefaultState> {
    private final int loadoutIndex;
    private final Runnable onBack;

    public GUIPowerSelection(int loadoutIndex) {
        this(loadoutIndex, null);
    }

    public GUIPowerSelection(int loadoutIndex, Runnable onBack) {
        this.loadoutIndex = loadoutIndex;
        this.onBack = onBack;
    }

    @Override
    public DefaultState initialState() {
        return new DefaultState();
    }

    @Override
    public ViewConfiguration<DefaultState> configuration() {
        return ViewConfiguration.withText((_, _) -> Text.of("Choose Accessory Power"), InventoryType.CHEST_6_ROW);
    }

    @Override
    public void layout(ViewLayout<DefaultState> layout, DefaultState state, ViewContext ctx) {
        Components.fill(layout);
        Components.close(layout, 49);
        SkyBlockPlayer player = (SkyBlockPlayer) ctx.player();
        int magicalPower = player.getMagicalPower();
        for (int i = 0; i < AccessoryPower.values().length; i++) {
            AccessoryPower power = AccessoryPower.values()[i];
            boolean unlocked = LoadoutManager.canUsePower(player, power);
            boolean selected = power == selectedPower(player);
            List<Text> lore = new ArrayList<>();
            lore.add(Text.of("<7>At <6>{} Magical Power<7>", magicalPower));
            var statistics = power.statistics(magicalPower);
            for (ItemStatistic statistic : ItemStatistic.values()) {
                double amount = statistics.getOverall(statistic);
                if (amount == 0D) continue;
                lore.add(Text.of("<color:{}>+{}{} {}", statistic.getLoreColor(),
                        StringUtility.decimalify(amount, 1), statistic.getSuffix(), statistic.getDisplayName()));
            }
            if (!unlocked) {
                lore.add(Text.of(power.powerStone() != null && !LoadoutManager.data(player).getLearnedPowers().contains(power.name())
                        ? "<c>Learn this power at Maxwell!" : "<c>Requires Combat XV"));
            }
            lore.add(Text.empty());
            lore.add(Text.of(selected ? "<a><l>SELECTED" : unlocked ? "<e>Click to select!" : "<c>LOCKED"));
            int slot = 10 + i;
            layout.slot(slot, ItemStacks.item(unlocked ? power.material() : Material.BARRIER, 1,
                            Text.of(unlocked ? "<a>{}" : "<c>{}", power.displayName()), lore),
                    (_, c) -> select((SkyBlockPlayer) c.player(), power, c));
        }
        layout.slot(48, ItemStacks.item(Material.ARROW, 1, """
                <a>Go Back
                <7>To Thaumaturgist Power"""), (_, c) -> back(c));
    }

    private AccessoryPower selectedPower(SkyBlockPlayer player) {
        if (loadoutIndex >= 0) {
            try {
                return AccessoryPower.valueOf(LoadoutManager.data(player).getLoadouts()[loadoutIndex].getAccessoryPower());
            } catch (IllegalArgumentException | NullPointerException ignored) {
            }
        }
        return LoadoutManager.accessoryPower(player);
    }

    private void select(SkyBlockPlayer player, AccessoryPower power, ViewContext ctx) {
        if (!LoadoutManager.selectPower(player, loadoutIndex, power)) {
            player.sendMessage(power.powerStone() != null && !LoadoutManager.data(player).getLearnedPowers().contains(power.name())
                    ? "<c>You have not learned this power yet!"
                    : "<c>You must be at least Combat Level 15 to select this power!");
            return;
        }
        back(ctx);
    }

    private void back(ViewContext ctx) {
        if (onBack == null) {
            ctx.pop();
        } else {
            ctx.navigator().clear();
            onBack.run();
        }
    }
}
