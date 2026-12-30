package net.swofty.type.skyblockgeneric.item.components;

import lombok.Getter;
import net.swofty.commons.skyblock.item.ItemType;
import net.swofty.type.skyblockgeneric.item.SkyBlockItemComponent;

import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

@Getter
public class UpgradesComponent extends SkyBlockItemComponent {
    private final List<UpgradeLevel> levels;

    public UpgradesComponent(List<UpgradeLevel> levels) {
        this.levels = List.copyOf(levels);
    }

    public Optional<UpgradeLevel> nextLevel(int currentLevel) {
        if (currentLevel < 0 || currentLevel == Integer.MAX_VALUE) return Optional.empty();
        return levels.stream()
                .filter(level -> level.level() == currentLevel + 1)
                .findFirst();
    }

    public boolean hasRequirements(int currentLevel, Predicate<UpgradeRequirement> available) {
        return nextLevel(currentLevel)
                .map(UpgradeLevel::requirements)
                .filter(cost -> !cost.isEmpty())
                .map(cost -> cost.stream().allMatch(req -> req.isValid() && available.test(req)))
                .orElse(false);
    }

    public record UpgradeLevel(
            int level,
            List<UpgradeRequirement> requirements
    ) {
        public UpgradeLevel {
            requirements = List.copyOf(requirements);
        }
    }

    public record UpgradeRequirement(
            RequirementType type,
            Object requirementData
    ) {
        private boolean isValid() {
            return switch (requirementData) {
                case EssenceRequirement(var essence, int amount) ->
                        type == RequirementType.ESSENCE && essence != null && !essence.isBlank() && amount > 0;
                case ItemRequirement(var item, int amount) ->
                        type == RequirementType.ITEM && item != null && amount > 0;
                case null, default -> false;
            };
        }

        public enum RequirementType {
            ESSENCE,
            ITEM
        }

        public record EssenceRequirement(
                String essence,
                int amount
        ) {}

        public record ItemRequirement(
                ItemType item,
                int amount
        ) {}
    }
}
