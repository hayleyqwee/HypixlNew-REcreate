package net.swofty.type.dungeonhub.gui;

import net.minestom.server.inventory.InventoryType;
import net.minestom.server.item.Material;
import net.swofty.commons.text.Text;
import net.swofty.dungeons.catacombs.CatacombsAPI;
import net.swofty.dungeons.catacombs.CatacombsFloor;
import net.swofty.dungeons.catacombs.CatacombsMode;
import net.swofty.dungeons.catacombs.classes.DungeonClassType;
import net.swofty.type.generic.gui.inventory.ItemStacks;
import net.swofty.type.generic.gui.v2.Components;
import net.swofty.type.generic.gui.v2.DefaultState;
import net.swofty.type.generic.gui.v2.StatelessView;
import net.swofty.type.generic.gui.v2.View;
import net.swofty.type.generic.gui.v2.ViewConfiguration;
import net.swofty.type.generic.gui.v2.ViewLayout;
import net.swofty.type.generic.gui.v2.context.ViewContext;
import net.swofty.type.skyblockgeneric.data.SkyBlockDataHandler;
import net.swofty.type.skyblockgeneric.data.datapoints.DatapointCatacombs;
import net.swofty.type.skyblockgeneric.skill.SkillCategories;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;

import java.util.ArrayList;
import java.util.List;

public final class CatacombsGateView implements View<CatacombsMode> {
    private static final int[] FLOOR_SLOTS = {11, 12, 13, 14, 15, 21, 22, 23};
    private static final int[] CLASS_SLOTS = {11, 12, 13, 14, 15};
    private static final CatacombsFloor[] FLOORS = CatacombsFloor.values();
    private static final DungeonClassType[] CLASSES = DungeonClassType.values();

    @Override
    public ViewConfiguration<CatacombsMode> configuration() {
        return new ViewConfiguration<>("Catacombs Gate", InventoryType.CHEST_6_ROW);
    }

    @Override
    public void layout(ViewLayout<CatacombsMode> layout, CatacombsMode mode, ViewContext ctx) {
        var player = (SkyBlockPlayer) ctx.player();
        var progress = progress(player).getValue();
        int combatLevel = player.getSkills().getCurrentLevel(SkillCategories.COMBAT);
        boolean completedFloorSeven = progress.completedFloors().contains(CatacombsFloor.FLOOR_SEVEN.ordinal());
        String dungeonName = mode == CatacombsMode.MASTER ? "MM Catacombs" : "The Catacombs";
        Components.fill(layout);
        for (CatacombsFloor floor : FLOORS) {
            if (!floor.supports(mode)) continue;
            boolean eligible = floor.meetsProgressionRequirements(mode, combatLevel, progress.level(), completedFloorSeven);
            var lore = new ArrayList<Text>();
            lore.add(Text.of("<7>Boss: <c>{}", floor.bossName()));
            lore.add(Text.empty());
            lore.add(Text.of("<7>Requirements:"));
            if (floor == CatacombsFloor.ENTRANCE || combatLevel < CatacombsFloor.REQUIRED_COMBAT_LEVEL) {
                lore.add(Text.of(requirementColor(combatLevel >= CatacombsFloor.REQUIRED_COMBAT_LEVEL)
                        + "Combat Skill {}", CatacombsFloor.REQUIRED_COMBAT_LEVEL));
            }
            if (floor != CatacombsFloor.ENTRANCE) {
                int requiredLevel = floor.requirement(mode);
                lore.add(Text.of(requirementColor(progress.level() >= requiredLevel) + "Catacombs Skill {}", requiredLevel));
            }
            if (mode == CatacombsMode.MASTER) {
                lore.add(Text.of(requirementColor(completedFloorSeven) + "The Catacombs Floor VII Completion"));
            }
            if (eligible) lore.add(Text.of("<c>Dungeon runs are not available."));
            layout.slot(FLOOR_SLOTS[floor.ordinal()], ItemStacks.item(
                    eligible ? Material.WITHER_SKELETON_SKULL : Material.RED_STAINED_GLASS_PANE, 1,
                    Text.of("<a>{} <8>- <e>{}", dungeonName, floor.displayName()), lore));
        }

        layout.slot(40, ItemStacks.item(Material.TRIPWIRE_HOOK, 1, Text.of("<c>Master Mode"), List.of(
                Text.of("<7>Currently: {}", mode == CatacombsMode.MASTER ? "Enabled" : "Disabled"),
                Text.of("<e>Click to toggle!"))), (_, context) -> context.replace(this,
                mode == CatacombsMode.MASTER ? CatacombsMode.NORMAL : CatacombsMode.MASTER));
        DungeonClassType selected = selectedClass(progress);
        layout.slot(45, ItemStacks.item(Material.NETHER_STAR, 1, Text.of("<a>Dungeon Classes"), List.of(
                Text.of("<a>Currently Selected: <b>{}", selected == null ? "None" : selected.displayName()),
                Text.of("<e>Click to open!"))), (_, context) -> context.push(new DungeonClassesView()));
        Components.close(layout, 49);
    }

    private static DatapointCatacombs progress(SkyBlockPlayer player) {
        return player.getSkyblockDataHandler().get(SkyBlockDataHandler.Data.CATACOMBS, DatapointCatacombs.class);
    }

    private static DungeonClassType selectedClass(DatapointCatacombs.Progress progress) {
        for (DungeonClassType type : CLASSES) {
            if (type.name().equals(progress.selectedClass())) return type;
        }
        return null;
    }

    private static String requirementColor(boolean eligible) {
        return eligible ? "<a>" : "<c>";
    }

    private static final class DungeonClassesView extends StatelessView {
        @Override
        public ViewConfiguration<DefaultState> configuration() {
            return new ViewConfiguration<>("Dungeon Classes", InventoryType.CHEST_3_ROW);
        }

        @Override
        public void layout(ViewLayout<DefaultState> layout, DefaultState state, ViewContext ctx) {
            var player = (SkyBlockPlayer) ctx.player();
            DatapointCatacombs data = progress(player);
            DungeonClassType selected = selectedClass(data.getValue());
            Components.fill(layout);
            for (DungeonClassType type : CLASSES) {
                Material icon = switch (type) {
                    case HEALER -> Material.GOLDEN_APPLE;
                    case MAGE -> Material.BLAZE_ROD;
                    case BERSERK -> Material.IRON_SWORD;
                    case ARCHER -> Material.BOW;
                    case TANK -> Material.SHIELD;
                };
                layout.slot(CLASS_SLOTS[type.ordinal()], ItemStacks.item(icon, 1,
                        Text.of("<a>{}", type.displayName()), List.of(
                                Text.of("<7>{}", CatacombsAPI.dungeonClass(type).role()),
                                Text.of(type == selected ? "<a>Selected" : "<e>Click to select!"))),
                        (_, context) -> {
                            var current = (SkyBlockPlayer) context.player();
                            if (current.isDataTransitioning() || data != progress(current)) return;
                            data.setValue(data.getValue().withSelectedClass(type.name()));
                            context.pop();
                        });
            }
            Components.back(layout, 22, ctx);
        }
    }
}
