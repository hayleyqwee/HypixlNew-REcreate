package net.swofty.type.skyblockgeneric.user;

import net.minestom.server.coordinate.Point;
import net.swofty.type.skyblockgeneric.item.SkyBlockItem;
import net.swofty.type.skyblockgeneric.item.handlers.pet.abstr.PetEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class PlayerAbilityHandler {
    private final SkyBlockPlayer player;
    private final Map<String, Long> abilityCooldowns = new HashMap<>();
    private ShadowWarp shadowWarp;

    public PlayerAbilityHandler(SkyBlockPlayer player) {
        this.player = player;
    }

    public boolean canUseAbility(SkyBlockItem item, int coolDownDurationTicks) {
        String itemType = item.getAttributeHandler().getTypeAsString();
        Long lastUsedTime = abilityCooldowns.get(itemType);

        long cooldownDurationMillis = (long) effectiveCooldown(item, coolDownDurationTicks);
        return lastUsedTime == null || (System.currentTimeMillis() - lastUsedTime) >= cooldownDurationMillis;
    }

    public long getRemainingCooldown(SkyBlockItem item, int coolDownDurationTicks) {
        return getRemainingCooldown(item, item.getAttributeHandler().getTypeAsString(), coolDownDurationTicks);
    }

    public long getRemainingCooldown(SkyBlockItem item, String cooldownKey, int coolDownDurationTicks) {
        Long lastUsedTime = abilityCooldowns.get(cooldownKey);
        long cooldownDurationMillis = (long) effectiveCooldown(item, coolDownDurationTicks);
        if (lastUsedTime == null) {
            return 0;
        }
        long timePassed = System.currentTimeMillis() - lastUsedTime;
        return timePassed < cooldownDurationMillis ? cooldownDurationMillis - timePassed : 0;
    }

    public void startAbilityCooldown(SkyBlockItem item) {
        startAbilityCooldown(item.getAttributeHandler().getTypeAsString());
    }

    public void startAbilityCooldown(String cooldownKey) {
        abilityCooldowns.put(cooldownKey, System.currentTimeMillis());
    }

    public void startShadowWarp(Point center) {
        shadowWarp = new ShadowWarp(player.getInstance().getUuid(), center, System.currentTimeMillis() + 5000);
    }

    public Point takeShadowWarp() {
        ShadowWarp warp = shadowWarp;
        clearShadowWarp();
        if (warp == null || System.currentTimeMillis() >= warp.expiresAt()
                || player.getInstance() == null || !warp.instanceId().equals(player.getInstance().getUuid())) {
            return null;
        }
        return warp.center();
    }

    public void clearShadowWarp() {
        shadowWarp = null;
    }

    private double effectiveCooldown(SkyBlockItem item, int coolDownDurationTicks) {
        SkyBlockItem pet = player.getPetData().getEnabledPet();
        PetEvent.AbilityCooldown event = player.getPetData()
                .dispatch(new PetEvent.AbilityCooldown(player, pet, item, coolDownDurationTicks * 50D));
        return event.cooldown();
    }

    private record ShadowWarp(UUID instanceId, Point center, long expiresAt) {}
}
