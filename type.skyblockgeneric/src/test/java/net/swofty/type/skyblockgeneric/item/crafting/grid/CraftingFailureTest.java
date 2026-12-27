package net.swofty.type.skyblockgeneric.item.crafting.grid;

import net.swofty.type.generic.gui.v2.click.SlotStack;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CraftingFailureTest {
    private static final SlotStack INPUT = SlotStack.of("input", 2, 64);
    private static final SlotStack OUTPUT = SlotStack.of("output", 1, 64);

    @Test
    void rejectedConsumptionDoesNotGiveCursorOutput() {
        CraftingGridModel model = model(false);
        assertFalse(model.pickUp(CraftingSlot.RESULT, false));
        assertEquals(INPUT, model.grid()[0]);
        assertTrue(model.cursor().isEmpty());
        assertEquals(0, model.craftCount());
    }

    @Test
    void throwingConsumptionCannotMutateTheGridOrGiveShiftOutput() {
        CraftingGridModel model = model(true);
        assertFalse(model.quickMove(CraftingSlot.RESULT));
        assertEquals(INPUT, model.grid()[0]);
        for (SlotStack stack : model.playerItems()) assertTrue(stack.isEmpty());
        assertEquals(0, model.craftedTotal());
    }

    @Test
    void shiftCraftKeepsEarlierSuccessAndStopsAtConsumptionFailure() {
        CraftingResolver resolver = new CraftingResolver() {
            @Override
            public SlotStack result(SlotStack[] grid) { return OUTPUT; }

            @Override
            public SlotStack[] consume(SlotStack[] grid) {
                if (grid[0].amount() == 1) throw new IllegalStateException("Rejected");
                grid[0] = grid[0].shrink(1);
                return grid;
            }
        };
        CraftingGridModel model = new CraftingGridModel(resolver, new SlotStack[]{INPUT}, null, null);
        assertTrue(model.quickMove(CraftingSlot.RESULT));
        assertEquals(1, model.grid()[0].amount());
        assertEquals(1, model.craftedTotal());
        assertEquals(1, java.util.Arrays.stream(model.playerItems()).mapToInt(SlotStack::amount).sum());
    }

    private CraftingGridModel model(boolean throwing) {
        CraftingResolver resolver = new CraftingResolver() {
            @Override
            public SlotStack result(SlotStack[] grid) { return OUTPUT; }

            @Override
            public SlotStack[] consume(SlotStack[] grid) {
                if (throwing) {
                    grid[0] = SlotStack.EMPTY;
                    throw new IllegalStateException("Rejected");
                }
                return grid;
            }
        };
        return new CraftingGridModel(resolver, new SlotStack[]{INPUT}, null, null);
    }
}
