package net.swofty.type.skyblockgeneric.item.handlers.ability;

import lombok.Getter;
import lombok.NonNull;
import net.minestom.server.coordinate.Point;
import net.minestom.server.instance.block.BlockFace;
import net.swofty.commons.text.Text;
import net.swofty.type.generic.data.datapoints.DatapointInteger;
import net.swofty.type.skyblockgeneric.data.SkyBlockDataHandler;
import net.swofty.type.skyblockgeneric.enchantment.EnchantmentType;
import net.swofty.type.skyblockgeneric.enchantment.impl.EnchantmentUltimateWise;
import net.swofty.type.skyblockgeneric.item.SkyBlockItem;
import net.swofty.type.skyblockgeneric.item.handlers.pet.abstr.PetEvent;
import net.swofty.type.skyblockgeneric.item.set.ArmorSetEffectDispatcher;
import net.swofty.type.skyblockgeneric.skill.SkillCategories;
import net.swofty.type.skyblockgeneric.user.SkyBlockActionBar;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.function.BiFunction;

import static net.swofty.commons.StringUtility.decimalify;

@Getter
public class RegisteredAbility {
    private final String id;
    private final String name;
    private final BiFunction<SkyBlockPlayer, SkyBlockItem, String> description;
    private final AbilityActivation activation;
    private final int cooldownTicks;
    private final AbilityCost cost;
    private final AbilityAction action;

    public RegisteredAbility(String id, String name, BiFunction<SkyBlockPlayer, SkyBlockItem, String> description,
                             AbilityActivation activation, int cooldownTicks,
                             AbilityCost cost, AbilityAction action) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.activation = activation;
        this.cooldownTicks = cooldownTicks;
        this.cost = cost;
        this.action = action;
    }

    public boolean execute(SkyBlockPlayer player, SkyBlockItem item) {
        return execute(player, item, null, null);
    }

    public boolean execute(SkyBlockPlayer player, SkyBlockItem item, Point targetedBlock, BlockFace blockFace) {
        if (!cost.canUse(player, item)) {
            cost.onFail(player);
            return false;
        }
        if (!action.execute(player, item, targetedBlock, blockFace)){
            return false;
        }
        cost.onUse(player, item, this);
        player.getPetData().dispatch(new PetEvent.AbilityCast(player, player.getPetData().getEnabledPet()));
        return true;
    }

    @FunctionalInterface
    public interface Description {
        void execute(SkyBlockPlayer player, SkyBlockItem item, Point targetedBlock, BlockFace blockFace);
    }

    @FunctionalInterface
    public interface AbilityAction {
        boolean execute(SkyBlockPlayer player, SkyBlockItem item, Point targetedBlock, BlockFace blockFace);
    }

    @Getter
    public enum AbilityActivation {
        RIGHT_CLICK("RIGHT CLICK"),
        LEFT_CLICK("LEFT CLICK"),
        LEFT_CLICK_BLOCK("LEFT CLICK"),
        RIGHT_CLICK_BLOCK("RIGHT CLICK"),
        SNEAK_RIGHT_CLICK("SNEAK RIGHT CLICK"),
        SNEAK_LEFT_CLICK("SNEAK LEFT CLICK"),
        NEVER("")
        ;

        private final @NonNull String display;

        AbilityActivation(@NotNull String display) {
            this.display = display;
        }
    }

    public static abstract class AbilityCost {
        public abstract boolean canUse(@NonNull SkyBlockPlayer player);
        public abstract void onUse(@NonNull SkyBlockPlayer player, @NonNull RegisteredAbility ability);
        public abstract void onFail(@NonNull SkyBlockPlayer player);
        public abstract @Nullable String getLoreDisplay();

        public boolean canUse(SkyBlockPlayer player, @Nullable SkyBlockItem item) {
            return canUse(player);
        }

        public void onUse(SkyBlockPlayer player, @Nullable SkyBlockItem item, RegisteredAbility ability) {
            onUse(player, ability);
        }

        public @Nullable String getLoreDisplay(@Nullable SkyBlockItem item) {
            return getLoreDisplay();
        }
    }

    private static int itemManaCost(@Nullable SkyBlockPlayer player, @Nullable SkyBlockItem item, int baseCost) {
        if (item == null) return baseCost;
        var enchantment = item.getAttributeHandler().getEnchantment(EnchantmentType.ULTIMATE_WISE);
        if (enchantment == null || (player != null && player.getSkills().getCurrentLevel(SkillCategories.ENCHANTING)
                < EnchantmentUltimateWise.REQUIRED_ENCHANTING_LEVEL)) return baseCost;
        return (int) Math.ceil(baseCost * (100 - EnchantmentUltimateWise.discountPercent(enchantment.level())) / 100.0);
    }

    private static int effectiveManaCost(SkyBlockPlayer player, @Nullable SkyBlockItem item, int baseCost) {
        return ArmorSetEffectDispatcher.modifyManaCost(player, itemManaCost(player, item, baseCost));
    }

    public static class AbilityManaCost extends AbilityCost {
        private final int cost;

        public AbilityManaCost(int cost) {
            this.cost = cost;
        }

        @Override
        public boolean canUse(@NotNull SkyBlockPlayer player) {
            return canUse(player, null);
        }

        @Override
        public boolean canUse(SkyBlockPlayer player, @Nullable SkyBlockItem item) {
            return player.getMana() >= effectiveManaCost(player, item, cost);
        }

        @Override
        public void onUse(@NonNull SkyBlockPlayer player, @NonNull RegisteredAbility ability) {
            onUse(player, null, ability);
        }

        @Override
        public void onUse(SkyBlockPlayer player, @Nullable SkyBlockItem item, RegisteredAbility ability) {
            SkyBlockItem pet = player.getPetData().getEnabledPet();
            PetEvent.ManaCost manaCost = player.getPetData()
                    .dispatch(new PetEvent.ManaCost(player, pet, ability, effectiveManaCost(player, item, cost)));
            if (manaCost.free()) return;
            double finalCost = manaCost.cost();
            SkyBlockActionBar.getFor(player).addReplacement(
                    SkyBlockActionBar.BarSection.MANA,
                    Text.of("<b>-{} (<6>{}</6>)", decimalify(finalCost, 2), ability.getName()),
                    20,
                    2
            );
            player.setMana(player.getMana() - (float) finalCost);
        }

        @Override
        public void onFail(@NonNull SkyBlockPlayer player) {
            SkyBlockActionBar.getFor(player).addReplacement(
                    SkyBlockActionBar.BarSection.MANA,
                    Text.of("<c><l>NOT ENOUGH MANA"),
                    20 * 2,
                    2
            );
        }

        @Override
        public String getLoreDisplay() {
            return getLoreDisplay(null);
        }

        @Override
        public String getLoreDisplay(@Nullable SkyBlockItem item) {
            return "<8>Mana Cost: <3>" + itemManaCost(null, item, cost);
        }
    }

    public static class AbilityManaSoulflowCost extends AbilityCost {
        private final int cost;
        private final int soulflow;

        public AbilityManaSoulflowCost(int cost, int soulflow) {
            this.cost = cost;
            this.soulflow = soulflow;
        }

        @Override
        public boolean canUse(@NotNull SkyBlockPlayer player) {
            return canUse(player, null);
        }

        @Override
        public boolean canUse(SkyBlockPlayer player, @Nullable SkyBlockItem item) {
            return player.getMana() >= effectiveManaCost(player, item, cost)
                    && player.getSkyblockDataHandler().get(SkyBlockDataHandler.Data.SOULFLOW, DatapointInteger.class).getValue() >= soulflow;
        }

        @Override
        public void onUse(@NonNull SkyBlockPlayer player, @NonNull RegisteredAbility ability) {
            onUse(player, null, ability);
        }

        @Override
        public void onUse(SkyBlockPlayer player, @Nullable SkyBlockItem item, RegisteredAbility ability) {
            SkyBlockItem pet = player.getPetData().getEnabledPet();
            PetEvent.ManaCost manaCost = player.getPetData()
                    .dispatch(new PetEvent.ManaCost(player, pet, ability, effectiveManaCost(player, item, cost)));
            if (manaCost.free()) return;
            double finalCost = manaCost.cost();
            SkyBlockActionBar.getFor(player).addReplacement(
                    SkyBlockActionBar.BarSection.MANA,
                    Text.of("<b>-{} (<6>{}</6>)", decimalify(finalCost, 2), ability.getName()),
                    20,
                    2
            );
            player.setMana(player.getMana() - (float) finalCost);
            player.getSkyblockDataHandler().get(SkyBlockDataHandler.Data.SOULFLOW, DatapointInteger.class).setValue(
                    player.getSkyblockDataHandler().get(SkyBlockDataHandler.Data.SOULFLOW, DatapointInteger.class).getValue() - soulflow
            );
        }

        @Override
        public void onFail(@NonNull SkyBlockPlayer player) {
            if (player.getSkyblockDataHandler().get(SkyBlockDataHandler.Data.SOULFLOW, DatapointInteger.class).getValue() < soulflow) {
                SkyBlockActionBar.getFor(player).addReplacement(
                        SkyBlockActionBar.BarSection.MANA,
                        Text.of("<c><l>NOT ENOUGH SOULFLOW"),
                        20 * 2,
                        2
                );
                return;
            }
            SkyBlockActionBar.getFor(player).addReplacement(
                    SkyBlockActionBar.BarSection.MANA,
                    Text.of("<c><l>NOT ENOUGH MANA"),
                    20 * 2,
                    2
            );
        }

        @Override
        public String getLoreDisplay() {
            return getLoreDisplay(null);
        }

        @Override
        public String getLoreDisplay(@Nullable SkyBlockItem item) {
            return "<8>Soulflow Cost: <3>" + soulflow + "\n<8>Mana Cost: <3>" + itemManaCost(null, item, cost);
        }
    }

    public static final class AbilityVitalityCost extends AbilityCost {
        private final int cost;

        public AbilityVitalityCost(int cost) {
            this.cost = cost;
        }

        @Override
        public boolean canUse(SkyBlockPlayer player) {
            return player.getVitality() >= cost;
        }

        @Override
        public void onUse(SkyBlockPlayer player, RegisteredAbility ability) {
            player.trySpendVitality(cost);
        }

        @Override
        public void onFail(SkyBlockPlayer player) {
            SkyBlockActionBar.getFor(player).addReplacement(SkyBlockActionBar.BarSection.MANA,
                    Text.of("<c><l>NOT ENOUGH VITALITY"), 40, 2);
        }

        @Override
        public String getLoreDisplay() {
            return "<8>Vitality Cost: <4>" + cost;
        }
    }

    public static final class AbilityPowerOrbCost extends AbilityCost {
        @Override
        public boolean canUse(SkyBlockPlayer player) {
            return canUse(player, null);
        }

        @Override
        public boolean canUse(SkyBlockPlayer player, @Nullable SkyBlockItem item) {
            return player.getMana() >= player.getMaxMana() * 0.5f && player.getVitality() >= 50;
        }

        @Override
        public void onUse(SkyBlockPlayer player, RegisteredAbility ability) {
            onUse(player, null, ability);
        }

        @Override
        public void onUse(SkyBlockPlayer player, @Nullable SkyBlockItem item, RegisteredAbility ability) {
            player.setMana(player.getMana() - player.getMaxMana() * 0.5f);
            player.trySpendVitality(50);
        }

        @Override
        public void onFail(SkyBlockPlayer player) {
            Text message = player.getMana() < player.getMaxMana() * 0.5f
                    ? Text.of("<c><l>NOT ENOUGH MANA") : Text.of("<c><l>NOT ENOUGH VITALITY");
            SkyBlockActionBar.getFor(player).addReplacement(SkyBlockActionBar.BarSection.MANA, message, 40, 2);
        }

        @Override
        public String getLoreDisplay() {
            return "<8>Mana Cost: <3>50% of max\n<8>Vitality Cost: <4>50";
        }
    }

    public static class NoAbilityCost extends AbilityCost {
        @Override
        public boolean canUse(@NotNull SkyBlockPlayer player) {
            return true;
        }

        @Override
        public void onUse(@NonNull SkyBlockPlayer player, @NonNull RegisteredAbility ability) {}

        @Override
        public void onFail(@NonNull SkyBlockPlayer player) {}

        @Override
        public String getLoreDisplay() {
            return null;
        }
    }
}
