package net.swofty.type.skyblockgeneric.event.actions.item;

import lombok.SneakyThrows;
import net.minestom.server.coordinate.Point;
import net.minestom.server.entity.PlayerHand;
import net.minestom.server.event.player.PlayerUseItemEvent;
import net.minestom.server.event.player.PlayerUseItemOnBlockEvent;
import net.minestom.server.item.ItemStack;
import net.swofty.type.generic.event.EventNodes;
import net.swofty.type.generic.event.HypixelEventClass;
import net.swofty.type.generic.event.phase.EventPhase;
import net.swofty.type.generic.event.phase.PhasedEvent;
import net.swofty.type.skyblockgeneric.item.SkyBlockItem;
import net.swofty.type.skyblockgeneric.item.components.AbilityComponent;
import net.swofty.type.skyblockgeneric.item.components.ItemRequirementsComponent;
import net.swofty.type.skyblockgeneric.item.handlers.ability.AbilityRegistry;
import net.swofty.type.skyblockgeneric.item.handlers.ability.RegisteredAbility;
import net.swofty.type.skyblockgeneric.item.handlers.ability.abilities.BonemerangAbility;
import net.swofty.type.skyblockgeneric.user.PlayerAbilityHandler;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;

public class ActionItemAbilityRightUse implements HypixelEventClass {

    @SneakyThrows
    @PhasedEvent(node = EventNodes.PLAYER, requireDataLoaded = true, phase = EventPhase.GAMEPLAY)
    public void run(PlayerUseItemEvent event) {
        ItemStack itemStack = event.getItemStack();
        SkyBlockItem item = new SkyBlockItem(itemStack);
        SkyBlockPlayer player = (SkyBlockPlayer) event.getPlayer();

        if (item.hasComponent(AbilityComponent.class)) {
            AbilityComponent abilityComponent = item.getComponent(AbilityComponent.class);
            if (abilityComponent.isWitherScrolls()) {
                castWitherAbilities(player, item, abilityComponent);
                return;
            }

            RegisteredAbility ability = null;
            if (player.isSneaking()) {
                ability = abilityComponent.getAbility(RegisteredAbility.AbilityActivation.SNEAK_RIGHT_CLICK);
            }
            if (ability == null) {
                ability = abilityComponent.getAbility(RegisteredAbility.AbilityActivation.RIGHT_CLICK);
            }

            if (ability != null) {
                if (ability instanceof BonemerangAbility && event.getHand() != PlayerHand.MAIN) return;
                if (item.hasComponent(ItemRequirementsComponent.class)
                        && !item.getComponent(ItemRequirementsComponent.class).ensureCanUse(player)) return;
                if (!ability.getCost().canUse(player, item)) {
                    ability.getCost().onFail(player);
                    return;
                }

                PlayerAbilityHandler abilityHandler = player.getAbilityHandler();
                if (!abilityHandler.canUseAbility(item, ability.getCooldownTicks())) {
                    player.sendMessage("<c>This ability is on cooldown for {}s.",
                            Math.round((float) abilityHandler.getRemainingCooldown(item, ability.getCooldownTicks()) / 1000));
                    return;
                }

                if(ability.execute(player, item)){
                    abilityHandler.startAbilityCooldown(item);
                }
            }
        }
    }

    @PhasedEvent(node = EventNodes.PLAYER, requireDataLoaded = true, phase = EventPhase.GAMEPLAY)
    public void runOnBonemerangBlockUse(PlayerUseItemOnBlockEvent event) {
        if (event.getHand() != PlayerHand.MAIN) return;
        SkyBlockItem item = new SkyBlockItem(event.getItemStack());
        if (!item.hasComponent(AbilityComponent.class)) return;
        var ability = item.getComponent(AbilityComponent.class).getAbility(RegisteredAbility.AbilityActivation.RIGHT_CLICK);
        if (!(ability instanceof BonemerangAbility)) return;

        SkyBlockPlayer player = (SkyBlockPlayer) event.getPlayer();
        if (item.hasComponent(ItemRequirementsComponent.class)
                && !item.getComponent(ItemRequirementsComponent.class).ensureCanUse(player)) return;
        ability.execute(player, item);
    }

    private void castWitherAbilities(SkyBlockPlayer player, SkyBlockItem item, AbilityComponent component) {
        var abilities = component.getAbilities(item);
        if (abilities.isEmpty() || (item.hasComponent(ItemRequirementsComponent.class)
                && !item.getComponent(ItemRequirementsComponent.class).ensureCanUse(player))) return;

        PlayerAbilityHandler handler = player.getAbilityHandler();
        long remainingCooldown = Long.MAX_VALUE;
        RegisteredAbility.AbilityCost insufficientMana = null;
        boolean cast = false;
        for (RegisteredAbility ability : abilities) {
            String id = ability.getId();
            if (id.equals("SHADOW_WARP")) {
                Point center = handler.takeShadowWarp();
                if (center != null) {
                    AbilityRegistry.detonateShadowWarp(player, center);
                    cast = true;
                    continue;
                }
            }

            if (!ability.getCost().canUse(player, item)) {
                insufficientMana = ability.getCost();
                continue;
            }
            long remaining = handler.getRemainingCooldown(item, id, ability.getCooldownTicks());
            if (remaining > 0) {
                remainingCooldown = Math.min(remainingCooldown, remaining);
                continue;
            }
            if (ability.execute(player, item)) {
                handler.startAbilityCooldown(id);
                cast = true;
            }
        }
        if (cast) return;
        if (insufficientMana != null) {
            insufficientMana.onFail(player);
        } else if (remainingCooldown != Long.MAX_VALUE) {
            player.sendMessage("<c>This ability is on cooldown for {}s.", Math.round(remainingCooldown / 1000f));
        }
    }
}
