package net.swofty.type.skyblockgeneric.item.components;

import lombok.Getter;
import net.swofty.commons.skyblock.item.ItemType;
import net.swofty.type.skyblockgeneric.item.SkyBlockItemComponent;

import java.util.LinkedHashMap;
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
            if (requirements.size() > 1 && requirements.stream().allMatch(UpgradeRequirement::isValid)) {
                var costs = new LinkedHashMap<Object, UpgradeRequirement>();
                for (var requirement : requirements) {
                    switch (requirement.requirementData()) {
                        case UpgradeRequirement.EssenceRequirement(var essence, int amount) ->
                                costs.merge(essence, requirement, (previous, next) -> {
                                    var old = (UpgradeRequirement.EssenceRequirement) previous.requirementData();
                                    return new UpgradeRequirement(next.type(), new UpgradeRequirement.EssenceRequirement(
                                            essence, Math.addExact(old.amount(), amount)));
                                });
                        case UpgradeRequirement.ItemRequirement(var item, int amount) ->
                                costs.merge(item, requirement, (previous, next) -> {
                                    var old = (UpgradeRequirement.ItemRequirement) previous.requirementData();
                                    return new UpgradeRequirement(next.type(), new UpgradeRequirement.ItemRequirement(
                                            item, Math.addExact(old.amount(), amount)));
                                });
                        default -> throw new IllegalStateException("Unknown upgrade requirement");
                    }
                }
                requirements = List.copyOf(costs.values());
            }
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
