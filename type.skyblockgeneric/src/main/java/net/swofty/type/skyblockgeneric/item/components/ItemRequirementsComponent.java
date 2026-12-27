package net.swofty.type.skyblockgeneric.item.components;

import lombok.Getter;
import net.swofty.commons.StringUtility;
import net.swofty.type.skyblockgeneric.data.SkyBlockDataHandler;
import net.swofty.type.skyblockgeneric.data.datapoints.DatapointCatacombs;
import net.swofty.type.skyblockgeneric.item.SkyBlockItemComponent;
import net.swofty.type.skyblockgeneric.skill.SkillCategories;
import net.swofty.type.skyblockgeneric.slayer.SlayerRegistry;
import net.swofty.type.skyblockgeneric.slayer.SlayerType;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;

import java.util.List;

@Getter
public class ItemRequirementsComponent extends SkyBlockItemComponent {
    private final List<Requirement> requirements;

    public ItemRequirementsComponent(List<Requirement> requirements) {
        this.requirements = List.copyOf(requirements);
    }

    public boolean canUse(SkyBlockPlayer player) {
        return requirements.stream().allMatch(requirement -> requirement.isMet(player));
    }

    public boolean ensureCanUse(SkyBlockPlayer player) {
        Requirement unmet = requirements.stream()
                .filter(requirement -> !requirement.isMet(player))
                .findFirst()
                .orElse(null);
        if (unmet == null) return true;
        player.sendMessage("<c>You do not meet this item's {} requirement!", unmet.display());
        return false;
    }

    public record Requirement(Type type, String category, int level, String description) {
        public boolean isMet(SkyBlockPlayer player) {
            if (level < 0 || category == null) return false;
            try {
                return switch (type) {
                    case SKILL -> player.getSkills().getCurrentLevel(SkillCategories.valueOf(category)) >= level;
                    case SLAYER -> {
                        SlayerType slayer = SlayerType.valueOf(category);
                        var definition = SlayerRegistry.get(slayer);
                        var progress = player.getSlayerData().getProgress().get(slayer);
                        yield definition != null && definition.levelForXp(progress == null ? 0 : progress.getXp()) >= level;
                    }
                    case DUNGEON_SKILL, DUNGEON_TIER -> {
                        if (!category.equals("CATACOMBS")) yield false;
                        var progress = player.getSkyblockDataHandler()
                                .get(SkyBlockDataHandler.Data.CATACOMBS, DatapointCatacombs.class).getValue();
                        yield progress != null && (type == Type.DUNGEON_SKILL
                                ? progress.level() >= level : progress.completedFloors().contains(level));
                    }
                    case PENDING -> false;
                };
            } catch (IllegalArgumentException ignored) {
                return false;
            }
        }

        public String display() {
            return switch (type) {
                case SKILL -> StringUtility.toNormalCase(category) + " " + level;
                case SLAYER -> SlayerType.valueOf(category).categoryName() + " Slayer " + level;
                case DUNGEON_SKILL -> StringUtility.toNormalCase(category) + " level " + level;
                case DUNGEON_TIER -> StringUtility.toNormalCase(category) + " floor " + level + " completion";
                case PENDING -> description == null || description.isBlank()
                        ? "pending progression" : "pending progression (" + description + ")";
            };
        }
    }

    public enum Type {
        SKILL,
        SLAYER,
        DUNGEON_SKILL,
        DUNGEON_TIER,
        PENDING
    }
}
