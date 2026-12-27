package net.swofty.type.hub.gui.rosetta;

import net.minestom.server.inventory.InventoryType;
import net.minestom.server.item.Material;
import net.swofty.type.generic.gui.inventory.ItemStacks;
import net.swofty.type.generic.gui.v2.*;
import net.swofty.type.generic.gui.v2.context.ViewContext;

public class GUIRosetta extends StatelessView {
    @Override
    public ViewConfiguration<DefaultState> configuration() {
        return new ViewConfiguration<>("Rosetta's Starter Gear", InventoryType.CHEST_6_ROW);
    }

    @Override
    public void layout(ViewLayout<DefaultState> layout, DefaultState state, ViewContext ctx) {
        Components.fill(layout);
        Components.close(layout, 49);

        layout.slot(19, (_, _) -> ItemStacks.item(Material.IRON_HELMET, """
                <e>Iron Armor
                <7>Plain old iron armor.

                <e>Click to view set!"""), (_, c) -> c.push(new GUIRosettaIronArmor()));

        layout.slot(21, (_, _) -> ItemStacks.item(Material.DIAMOND_HELMET, """
                <e>Rosetta's Armor
                <7>Custom-designed and
                <7>hand-crafted diamond armor.

                <e>Click to view set!"""), (_, c) -> c.push(new GUIRosettaArmor()));

        layout.slot(14, (_, _) -> ItemStacks.item(Material.CHAINMAIL_HELMET, """
                <e>Squire Armor
                <7>Solid set to venture into the
                <7>deep caverns.

                <e>Click to view set!"""), (_, c) -> c.push(new GUISquireArmor()));

        layout.slot(16, (_, _) -> ItemStacks.item(Material.IRON_HELMET, """
                <e>Mercenary Armor
                <7>Kickstart your warrior
                <7>journey!

                <e>Click to view set!"""), (_, c) -> c.push(new GUIMercenaryArmor()));

        layout.slot(32, (_, _) -> ItemStacks.item(Material.LEATHER_HELMET, """
                <e>Celeste Armor
                <7>Dip a toe into the world of
                <7>magic.

                <e>Click to view set!"""), (_, c) -> c.push(new GUICelesteArmor()));

        layout.slot(34, (_, _) -> ItemStacks.item(Material.GOLDEN_HELMET, """
                <e>Starlight Armor
                <7>This set was designed with the
                <7>help of Barry the Wizard.

                <e>Click to view set!"""), (_, c) -> c.push(new GUIStarlightArmor()));
    }
}