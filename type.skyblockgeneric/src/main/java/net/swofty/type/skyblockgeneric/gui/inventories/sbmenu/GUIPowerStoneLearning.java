package net.swofty.type.skyblockgeneric.gui.inventories.sbmenu;

import net.minestom.server.MinecraftServer;
import net.minestom.server.inventory.InventoryType;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.swofty.commons.skyblock.item.ItemType;
import net.swofty.type.generic.gui.inventory.ItemStacks;
import net.swofty.type.generic.gui.v2.Components;
import net.swofty.type.generic.gui.v2.DefaultState;
import net.swofty.type.generic.gui.v2.StatelessView;
import net.swofty.type.generic.gui.v2.ViewConfiguration;
import net.swofty.type.generic.gui.v2.ViewLayout;
import net.swofty.type.generic.gui.v2.ViewSession;
import net.swofty.type.generic.gui.v2.context.ClickContext;
import net.swofty.type.generic.gui.v2.context.ViewContext;
import net.swofty.type.skyblockgeneric.data.SkyBlockDataHandler;
import net.swofty.type.skyblockgeneric.data.datapoints.DatapointSkills;
import net.swofty.type.skyblockgeneric.item.SkyBlockItem;
import net.swofty.type.skyblockgeneric.loadout.LoadoutManager;
import net.swofty.type.skyblockgeneric.skill.SkillCategories;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;
import net.swofty.type.skyblockgeneric.user.statistics.AccessoryPower;

public class GUIPowerStoneLearning extends StatelessView {
    private static final int[] STONE_SLOTS = {10, 11, 12, 19, 20, 21, 28, 29, 30};
    private final Runnable onBack;

    public GUIPowerStoneLearning() {
        this(null);
    }

    public GUIPowerStoneLearning(Runnable onBack) {
        this.onBack = onBack;
    }

    @Override
    public ViewConfiguration<DefaultState> configuration() {
        return new ViewConfiguration<>("Learn Powers", InventoryType.CHEST_6_ROW);
    }

    @Override
    public void layout(ViewLayout<DefaultState> layout, DefaultState state, ViewContext ctx) {
        Components.fill(layout);
        Components.close(layout, 49);
        for (int slot : STONE_SLOTS) {
            layout.editable(slot, (_, _, _, _) -> ctx.session().refresh());
        }
        layout.slot(23, (_, _) -> {
            AccessoryPower power = placedPower(ctx);
            return power == null
                    ? ItemStacks.item(Material.RED_STAINED_GLASS_PANE, 1, """
                    <c>Learn Powers
                    <7>Place 9 matching Power Stones in
                    <7>the slots to the left to learn
                    <7>their power.""")
                    : ItemStacks.item(power.material(), 1, """
                    <a>Learn {}
                    <7>Consumes <a>9 Power Stones<7>.

                    <e>Click to learn!""", power.displayName());
        }, (_, c) -> learn(c));
        layout.slot(48, ItemStacks.item(Material.ARROW, 1, """
                <a>Go Back
                <7>To Accessory Bag Thaumaturgy"""), (_, c) -> {
            if (onBack == null) {
                c.backOrClose();
            } else {
                c.navigator().clear();
                onBack.run();
            }
        });
    }

    private AccessoryPower placedPower(ViewContext ctx) {
        ItemType stone = null;
        for (int slot : STONE_SLOTS) {
            ItemStack stack = ctx.inventory().getItemStack(slot);
            if (stack.isAir()) return null;
            ItemType type = new SkyBlockItem(stack).getAttributeHandler().getPotentialType();
            if (type == null || stone != null && type != stone) return null;
            stone = type;
        }
        for (AccessoryPower power : AccessoryPower.values()) {
            if (power.powerStone() == stone) return power;
        }
        return null;
    }

    private void learn(ViewContext ctx) {
        SkyBlockPlayer player = (SkyBlockPlayer) ctx.player();
        AccessoryPower power = placedPower(ctx);
        if (power == null) {
            player.sendMessage("<c>Place 9 matching Power Stones to learn a power!");
            return;
        }
        var data = LoadoutManager.data(player);
        if (data.getLearnedPowers().contains(power.name())) {
            player.sendMessage("<c>You have already learned this power!");
            return;
        }
        if (power.requiresCombatFifteen() && player.getSkyblockDataHandler()
                .get(SkyBlockDataHandler.Data.SKILLS, DatapointSkills.class).getValue()
                .getCurrentLevel(SkillCategories.COMBAT) < 15) {
            player.sendMessage("<c>You must be at least Combat Level 15 to learn this power!");
            return;
        }
        for (int slot : STONE_SLOTS) {
            ctx.inventory().setItemStack(slot, ctx.inventory().getItemStack(slot).consume(1));
        }
        data.getLearnedPowers().add(power.name());
        LoadoutManager.save(player);
        player.sendMessage("<a>You learned the {} power!", power.displayName());
        ctx.session().refresh();
    }

    @Override
    public boolean onBottomClick(ClickContext<DefaultState> click, ViewContext ctx) {
        MinecraftServer.getSchedulerManager().scheduleNextTick(() -> ctx.session().refresh());
        return true;
    }

    @Override
    public void onClose(DefaultState state, ViewContext ctx, ViewSession.CloseReason reason) {
        SkyBlockPlayer player = (SkyBlockPlayer) ctx.player();
        for (int slot : STONE_SLOTS) {
            ItemStack stack = ctx.inventory().getItemStack(slot);
            ctx.inventory().setItemStack(slot, ItemStack.AIR);
            if (!stack.isAir()) player.addAndUpdateItem(new SkyBlockItem(stack));
        }
    }
}
