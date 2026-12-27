package net.swofty.type.skyblockgeneric.item.components;

import lombok.Getter;

@Getter
public class ShortBowComponent extends BowComponent {
    private final float cooldown;

    public ShortBowComponent(float cooldown, String bowHandlerId, boolean shouldBeArrow) {
        super(bowHandlerId, shouldBeArrow);

        this.cooldown = cooldown;
    }

    public static int shotCooldownTicks(float baseSeconds, double attackSpeed) {
        double baseTicks = baseSeconds * 20;
        return Math.max(1, (int) Math.ceil(baseTicks / (1 + attackSpeed / 100)));
    }
}
