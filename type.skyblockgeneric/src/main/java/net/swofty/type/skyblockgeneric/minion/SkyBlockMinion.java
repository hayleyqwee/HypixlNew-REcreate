package net.swofty.type.skyblockgeneric.minion;

import net.minestom.server.color.Color;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.instance.Instance;
import net.minestom.server.instance.block.Block;
import net.minestom.server.item.Material;
import net.swofty.type.generic.utility.MathUtility;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public abstract class SkyBlockMinion {
    public abstract List<MinionTier> getTiers();
    public abstract Color getBootColour();
    public abstract Color getLeggingsColour();
    public abstract Color getChestplateColour();
    public abstract List<MinionExpectation> getExpectations();
    public abstract MinionAction getAction();

    public record MinionTier(int tier, float timeBetweenActions, int storage, String texture, Material heldItem, boolean craftable) {
        public int getSlots() {
            return storage / 64;
        }
    }

    public interface MinionExpectation {
        boolean meetsExpectation(Instance container,
                                 IslandMinionData.IslandMinion minion);
    }

    public record BlockExpectation(int yLevel, Block... material) implements MinionExpectation {
        @Override
        public boolean meetsExpectation(Instance container,
                                        IslandMinionData.IslandMinion minion) {
            int updatedYLevel = minion.getPosition().blockY() + yLevel;
            List<Pos> positions = MathUtility.getRangeExcludingSelf(minion.getPosition()
                    .withY(updatedYLevel), 2 + minion.getBonusRange());

            for (Pos position : positions) {
                if (!container.isChunkLoaded(position)) return false;
                Block actual = container.getBlock(position);
                if (Arrays.stream(material).noneMatch(m -> actual.compare(m, Block.Comparator.ID))) {
                    return false;
                }
            }
            return true;
        }
    }

    public record MobGapExpectation(int yGap) implements MinionExpectation {
        @Override
        public boolean meetsExpectation(Instance container, IslandMinionData.IslandMinion minion) {
            return findPosition(container, minion, false) != null;
        }

        public Pos findPosition(Instance container, IslandMinionData.IslandMinion minion, boolean randomize) {
            List<Pos> positions = MathUtility.getRangeExcludingSelf(minion.getPosition(), 2 + minion.getBonusRange());
            if (randomize) Collections.shuffle(positions);
            for (Pos pos : positions) {
                for (int y = -3; y <= 2; y++) {
                    Pos candidate = pos.add(0, y, 0);
                    if (isClear(container, candidate)) return candidate;
                }
            }
            return null;
        }

        public boolean isClear(Instance container, Pos pos) {
            if (!container.isChunkLoaded(pos)) return false;
            for (int i = 0; i < yGap; i++) {
                if (!container.getBlock(pos.add(0, i, 0)).air()) return false;
            }
            return true;
        }
    }
}
