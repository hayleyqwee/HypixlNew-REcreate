package net.swofty.type.skyblockgeneric.item.components;

import lombok.Getter;
import net.swofty.type.skyblockgeneric.item.SkyBlockItem;
import net.swofty.type.skyblockgeneric.item.SkyBlockItemComponent;
import net.swofty.type.skyblockgeneric.item.handlers.ability.AbilityRegistry;
import net.swofty.type.skyblockgeneric.item.handlers.ability.RegisteredAbility;

import java.util.List;
import java.util.Objects;

public class AbilityComponent extends SkyBlockItemComponent {
    @Getter
    private final List<String> abilityIds;
    @Getter
    private final boolean witherScrolls;

    public AbilityComponent(List<String> abilityIds) {
        this(abilityIds, false);
    }

    public AbilityComponent(List<String> abilityIds, boolean witherScrolls) {
        this.abilityIds = abilityIds;
        this.witherScrolls = witherScrolls;
    }

    public List<RegisteredAbility> getAbilities(SkyBlockItem item) {
        if (!witherScrolls) return getAbilities();
        var scrolls = item.getAttributeHandler().getWitherScrolls();
        if (scrolls.isEmpty()) return List.of();
        if (scrolls.size() == 3) return List.of(AbilityRegistry.getAbility("WITHER_IMPACT"));
        return scrolls.stream()
                .map(scroll -> AbilityRegistry.getAbility(switch (scroll) {
                    case IMPLOSION_SCROLL -> "IMPLOSION";
                    case SHADOW_WARP_SCROLL -> "SHADOW_WARP";
                    case WITHER_SHIELD_SCROLL -> "WITHER_SHIELD";
                    default -> throw new IllegalStateException("Not a Wither scroll: " + scroll);
                }))
                .toList();
    }

    public boolean hasAbility(SkyBlockItem item, String id) {
        return witherScrolls
                ? getAbilities(item).stream().anyMatch(ability -> ability.getId().equals(id))
                : abilityIds.contains(id);
    }

    public List<RegisteredAbility> getAbilities() {
        return abilityIds.stream()
                .map(AbilityRegistry::getAbility)
                .filter(Objects::nonNull)
                .toList();
    }

    public RegisteredAbility getAbility(RegisteredAbility.AbilityActivation type) {
        return getAbilities().stream()
                .filter(ability -> ability.getActivation() == type)
                .findFirst()
                .orElse(null);
    }
}
