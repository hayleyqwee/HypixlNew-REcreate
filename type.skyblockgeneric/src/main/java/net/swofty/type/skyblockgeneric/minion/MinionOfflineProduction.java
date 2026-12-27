package net.swofty.type.skyblockgeneric.minion;

import net.minestom.server.instance.Instance;
import net.minestom.server.instance.block.Block;
import net.swofty.commons.ServerType;
import net.swofty.commons.skyblock.item.ItemType;
import net.swofty.type.generic.utility.MathUtility;
import net.swofty.type.skyblockgeneric.item.SkyBlockItem;
import net.swofty.type.skyblockgeneric.item.components.CustomDropComponent;
import net.swofty.type.skyblockgeneric.item.components.MinionFuelComponent;
import net.swofty.type.skyblockgeneric.loottable.SkyBlockLootTable;
import net.swofty.type.skyblockgeneric.minion.IslandMinionData.IslandMinion;
import net.swofty.type.skyblockgeneric.minion.actions.*;
import net.swofty.type.skyblockgeneric.minion.extension.extensions.MinionFuelExtension;

import java.util.concurrent.ThreadLocalRandom;

final class MinionOfflineProduction {
    private final IslandMinion minion;
    private final MinionAction action;
    private final long baseInterval;
    private int phase;

    private MinionOfflineProduction(IslandMinion minion, SkyBlockMinion definition, Instance world) {
        this.minion = minion;
        this.action = definition.getAction();
        this.baseInterval = (long) (definition.getTiers().get(minion.getTier() - 1).timeBetweenActions() * 1000D);
        Integer saved = minion.getInternalMinionTags().getOfflinePhase();
        this.phase = saved == null ? initialPhase(world) : saved;
    }

    static boolean apply(IslandMinion minion, Instance world, long lastSaved, long now) {
        var tags = minion.getInternalMinionTags();
        long start = Math.max(Math.max(lastSaved, tags.getOfflineUntil()), minion.getLastAction());
        if (lastSaved <= 0 || now <= start) return false;
        var fuel = (MinionFuelExtension) minion.getExtensionData().getOfType(MinionFuelExtension.class);
        var definition = minion.getMinion().asSkyBlockMinion();
        if (definition.getExpectations().stream().allMatch(expectation -> expectation.meetsExpectation(world, minion))) {
            var production = new MinionOfflineProduction(minion, definition, world);
            production.advance(start, now, fuel, world);
            tags.setOfflinePhase(production.phase);
        } else {
            minion.setLastAction(now);
            tags.setOfflinePhase(null);
        }
        fuel.refresh(now);
        tags.setOfflineUntil(now);
        return true;
    }

    private void advance(long start, long now, MinionFuelExtension fuel, Instance world) {
        int speed = minion.getBaseSpeedPercentage();
        long interval = interval(speed);
        long previous = start - minion.getLastAction();
        if (previous >= interval) previous = 0; // No catch-up for blocked time while the island was online.
        var item = minion.getExtensionData().getFuel();
        if (item != null && (fuel.getItemTypePassedIn() != ItemType.SOLAR_PANEL || Math.floorMod(world.getTime(), 24000) < 12000)) {
            var component = item.getComponent(MinionFuelComponent.class);
            long duration = component.getFuelLastTimeInMS();
            long expiry = duration == 0 ? Long.MAX_VALUE : fuel.getInsertionTime() + duration * fuel.getCount();
            long from = Math.max(start, fuel.getInsertionTime());
            // At the expiry millisecond refresh() has already removed the output multiplier.
            long to = Math.min(now, component.getOutputMultiplier() > 1 ? expiry - 1 : expiry);
            if (to > from) {
                long boosted = interval(speed + (int) component.getFuelPercentage());
                if (from > start) previous = segment(from - start + previous, interval, 1) * boosted / interval;
                else if (previous >= boosted) previous = 0;
                previous = segment(to - from + previous, boosted, component.getOutputMultiplier());
                if (now >= expiry) previous = previous * interval / boosted;
                start = to;
            }
        }
        if (now > start) previous = segment(now - start + previous, interval, 1);
        minion.setLastAction(now - previous);
    }

    private long interval(int speed) {
        return Math.max(1, (long) (baseInterval / (1 + speed / 100D)));
    }

    // Negative phases count placements still needed. Positive phases are already ripe crops.
    // Phase zero starts the repeating harvest/placement pair. No world edits or entities are needed.
    private int initialPhase(Instance world) {
        int range = 2 + minion.getBonusRange();
        return switch (action) {
            case MinionMineAction ignored -> -(int) MathUtility.getRangeExcludingSelf(minion.getPosition().sub(0, 1, 0), range)
                    .stream().filter(p -> world.getBlock(p).air()).count();
            case MinionHarvestAction harvest -> {
                int ripe = (int) MathUtility.getRangeExcludingSelf(minion.getPosition(), range).stream()
                        .filter(p -> world.getBlock(p).compare(harvest.getToMine(), Block.Comparator.STATE)).count();
                yield ripe == 0 ? -1 : ripe;
            }
            case MinionMineCocoaBeansAction cocoa -> -cocoa.missingBlocks(minion, world);
            default -> -1;
        };
    }

    private long segment(long elapsed, long interval, double multiplier) {
        long actions = elapsed / interval;
        long harvests = 0;
        if (phase < 0) {
            int placed = (int) Math.min(actions, -phase);
            phase += placed;
            actions -= placed;
        } else if (phase > 0) {
            harvests = Math.min(actions, phase);
            actions -= harvests;
            phase -= (int) harvests;
            if (phase == 0) phase = -1;
        }
        if (actions > 0) {
            harvests += (actions + phase + 1) / 2;
            phase = (actions + phase) % 2 == 0 ? 0 : -1;
        }
        if (harvests > 0) produce(harvests, multiplier);
        return elapsed % interval;
    }

    private void produce(long harvests, double multiplier) {
        long drops = 0;
        switch (action) {
            case MinionHarvestAction harvest -> {
                var crop = new SkyBlockItem(harvest.getCrop());
                var rule = crop.hasComponent(CustomDropComponent.class)
                        ? crop.getComponent(CustomDropComponent.class).getRules().stream()
                        .filter(r -> r.matches(null, null, ServerType.SKYBLOCK_ISLAND, true)).findFirst().orElse(null) : null;
                if (rule == null) drops = collect(harvest.getCrop(), harvests, multiplier);
                else for (var drop : rule.drops()) {
                    String[] range = drop.amount().split("-");
                    int low = Integer.parseInt(range[0].trim());
                    int high = range.length == 1 ? low : Integer.parseInt(range[1].trim());
                    long remaining = rolls(harvests, drop.chance());
                    long total = 0;
                    for (int amount = low; amount <= high; amount++) {
                        long count = rolls(remaining, 1D / (high - amount + 1));
                        total += count * (long) (amount * multiplier);
                        remaining -= count;
                    }
                    MinionAction.store(minion, drop.item(), total);
                    drops += total;
                }
            }
            case MinionKillMobAction kill -> {
                var table = kill.getLootTable();
                if (table == null) return;
                for (var drop : table.getLootTable()) {
                    if (!SkyBlockLootTable.LootRecord.isNone(drop)) {
                        drops += collect(drop.getItemType(), rolls(harvests, drop.getChancePercent() / 100D),
                                drop.getAmount() * multiplier);
                    }
                }
            }
            case MinionMineAction mine -> drops = collect(ItemType.get(mine.getToMine().key().value()), harvests, multiplier);
            case MinionMineCocoaBeansAction ignored -> drops = collect(ItemType.COCOA_BEANS, harvests, multiplier);
            case MinionCutTreeAction tree -> drops = collect(ItemType.get(tree.getToCut().key().value()), harvests, multiplier);
            default -> { return; }
        }
        MinionAction.spreadDiamonds(minion, drops);
    }

    private long collect(ItemType type, long count, double amount) {
        long total = count * (long) amount;
        MinionAction.store(minion, type, total);
        return total;
    }

    // Split a binomial draw at the median order statistic of independent uniform rolls.
    // The beta-distributed pivot halves the remaining work even for years of missed actions.
    static long rolls(long count, double chance) {
        if (chance >= 1) return count;
        if (chance <= 0 || count == 0) return 0;
        if (count < 32) {
            long successes = 0;
            for (long i = 0; i < count; i++) if (ThreadLocalRandom.current().nextDouble() < chance) successes++;
            return successes;
        }
        long middle = count / 2;
        double left = gamma(middle);
        double pivot = left / (left + gamma(count + 1 - middle));
        if (chance < pivot) return rolls(middle - 1, chance / pivot);
        return middle + rolls(count - middle, (chance - pivot) / (1 - pivot));
    }

    private static double gamma(long shape) {
        var random = ThreadLocalRandom.current();
        double d = shape - 1D / 3;
        while (true) {
            double x = random.nextGaussian();
            double v = 1 + x / Math.sqrt(9 * d);
            if (v <= 0) continue;
            v = v * v * v;
            if (Math.log(random.nextDouble()) < 0.5 * x * x + d * (1 - v + Math.log(v))) return d * v;
        }
    }
}
