package net.swofty.type.island.lifecycle;

import net.swofty.type.skyblockgeneric.minion.IslandMinionData;
import net.swofty.type.skyblockgeneric.user.island.IslandLifecycleContext;
import net.swofty.type.skyblockgeneric.user.island.IslandLifecyclePhase;
import net.swofty.type.skyblockgeneric.user.island.IslandLifecycleStep;
import org.bson.Document;

import java.util.HashSet;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

public class MinionLoadStep implements IslandLifecycleStep {
    @Override
    public IslandLifecyclePhase phase() {
        return IslandLifecyclePhase.LOAD;
    }

    @Override
    public int order() {
        return 10;
    }

    @Override
    public void run(IslandLifecycleContext context) {
        var island = context.island();
        Document document = island.getDatabase().getDocument();
        Map<String, Object> rawData = document == null ? null : (Map<String, Object>) document.get("minions");
        var data = rawData == null ? new IslandMinionData(island) : IslandMinionData.deserialize(rawData, island);
        var world = island.getIslandInstance();
        long lastSaved = island.getLastSaved();
        long now = System.currentTimeMillis();
        if (lastSaved > 0 && now > lastSaved && !data.getMinions().isEmpty()) {
            var chunks = new HashSet<CompletableFuture<?>>();
            for (var minion : data.getMinions()) {
                int range = 2 + minion.getBonusRange();
                var min = minion.getPosition().sub(range, 0, range);
                var max = minion.getPosition().add(range, 0, range);
                for (int x = min.chunkX(); x <= max.chunkX(); x++) {
                    for (int z = min.chunkZ(); z <= max.chunkZ(); z++) {
                        if (!world.isChunkLoaded(x, z)) chunks.add(world.loadChunk(x, z));
                    }
                }
            }
            // LOAD already runs on the island's virtual thread, before any entity can tick.
            CompletableFuture.allOf(chunks.toArray(CompletableFuture[]::new)).join();
            boolean changed = false;
            for (var minion : data.getMinions()) changed |= minion.produceOffline(world, lastSaved, now);
            // A failed or retried load must see the inventory and its processed time together.
            if (changed) island.getDatabase().insertOrUpdate("minions", data.serialize());
        }
        island.setMinionData(data);
        data.getMinions().forEach(minion -> minion.spawnMinion(world));
    }
}
