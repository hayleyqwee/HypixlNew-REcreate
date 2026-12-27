package net.swofty.type.skyblockgeneric.gui.inventories.sbmenu.fasttravel;

import net.swofty.type.skyblockgeneric.warps.TravelScrollIslands;
import net.swofty.type.skyblockgeneric.warps.TravelScrollType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GUIFastTravelTest {
    @Test
    void everyIslandHasAFastTravelSlot() {
        assertEquals(TravelScrollIslands.values().length, GUIFastTravel.SLOTS.length);
        assertTrue(java.util.Arrays.stream(GUIFastTravel.SLOTS).anyMatch(slot -> slot == 31));
    }

    @Test
    void dwarvenMinesAndRhysUseTheSameMiningRequirement() {
        assertEquals(12, TravelScrollIslands.DWARVEN_MINES_MINING_LEVEL);
        assertEquals(TravelScrollIslands.DWARVEN_MINES_MINING_LEVEL,
                TravelScrollIslands.DWARVEN_MINES.accessRequirement().level());
    }

    @Test
    void everyIslandWithAProgressionGateUsesTheSameGateForWarpAndFastTravel() {
        for (TravelScrollIslands island : TravelScrollIslands.values()) {
            if (island.accessRequirement() != null) {
                if (island.getAssociatedSkill() != null) {
                    assertEquals(island.getAssociatedSkill().name(), island.accessRequirement().category());
                }
                assertTrue(!island.accessRequirement().category().isBlank());
                assertTrue(island.accessRequirement().level() > 0);
            }
        }
    }

    @Test
    void everyTravelScrollResolvesToItsFastTravelIsland() {
        for (TravelScrollType scroll : TravelScrollType.values()) {
            assertTrue(TravelScrollIslands.getFromTravelScroll(scroll) != null,
                    scroll.name() + " must have a destination island");
        }
    }
}
