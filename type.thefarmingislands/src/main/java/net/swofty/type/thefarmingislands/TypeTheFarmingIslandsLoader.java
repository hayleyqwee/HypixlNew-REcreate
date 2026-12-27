package net.swofty.type.thefarmingislands;

import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.instance.Instance;
import net.minestom.server.instance.block.Block;
import net.swofty.type.generic.HypixelConst;
import net.swofty.commons.CustomWorlds;
import net.swofty.commons.ServerType;
import net.swofty.commons.ServiceType;
import net.swofty.commons.redis.RedisMessageHandler;
import net.swofty.type.generic.SkyBlockTypeLoader;

import net.swofty.type.generic.entity.npc.HypixelNPC;

import net.swofty.type.generic.event.HypixelEventClass;
import net.swofty.type.generic.tab.TablistManager;
import net.swofty.type.generic.tab.TablistModule;
import net.swofty.type.skyblockgeneric.tabmodules.AccountInformationModule;
import net.swofty.type.skyblockgeneric.tabmodules.SkyBlockPlayersOnlineModule;
import net.swofty.type.generic.tab.AreaServerModule;
import net.swofty.type.skyblockgeneric.SkyBlockGenericLoader;
import org.jetbrains.annotations.Nullable;
import org.tinylog.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class TypeTheFarmingIslandsLoader implements SkyBlockTypeLoader {
    @Override
    public ServerType getType() {
        return ServerType.SKYBLOCK_THE_FARMING_ISLANDS;
    }

    @Override
    public void onInitialize(MinecraftServer server) {
        Logger.info("TypeTheFarmingIslandsLoader initialized!");
    }

        @Override
    public void afterInitialize(MinecraftServer server) {
        fillBarnCrops();
    }

    private void fillBarnCrops() {
        try {
            Instance inst = HypixelConst.getInstanceContainer();
            if (inst == null) return;
            for (int cx = 5; cx <= 17; cx++) {
                for (int cz = -22; cz <= -10; cz++) {
                    inst.loadChunk(cx, cz).join();
                }
            }
            int planted = 0;
            for (int pass = 0; pass < 10; pass++) {
                int passPlanted = 0;
                for (int x = 95; x <= 245; x++) {
                    for (int z = -330; z <= -185; z++) {
                        if (!inst.isChunkLoaded(x >> 4, z >> 4)) continue;
                        for (int y = 55; y <= 115; y++) {
                            Block b = inst.getBlock(x, y, z);
                            if (b.compare(Block.WHEAT, Block.Comparator.ID) && !"7".equals(b.getProperty("age"))) {
                                inst.setBlock(x, y, z, Block.WHEAT.withProperty("age", "7"));
                            } else if (b.compare(Block.CARROTS, Block.Comparator.ID) && !"7".equals(b.getProperty("age"))) {
                                inst.setBlock(x, y, z, Block.CARROTS.withProperty("age", "7"));
                            } else if (b.compare(Block.POTATOES, Block.Comparator.ID) && !"7".equals(b.getProperty("age"))) {
                                inst.setBlock(x, y, z, Block.POTATOES.withProperty("age", "7"));
                            } else if (b.compare(Block.FARMLAND, Block.Comparator.ID) && inst.getBlock(x, y + 1, z).air()) {
                                Block nearby = findNearbyCrop(inst, x, y + 1, z);
                                if (nearby != null) {
                                    inst.setBlock(x, y + 1, z, nearby);
                                    planted++;
                                    passPlanted++;
                                }
                            }
                        }
                    }
                }
                if (passPlanted == 0) break;
            }
            Logger.info("Barn crops restored & ripened: {} empty farmland blocks replanted!", planted);
        } catch (Exception ex) {
            Logger.warn(ex, "Failed to restore Barn crops");
        }
    }

    private Block findNearbyCrop(Instance inst, int x, int y, int z) {
        int wheat = 0, carrot = 0, potato = 0;
        for (int dx = -6; dx <= 6; dx++) {
            for (int dz = -6; dz <= 6; dz++) {
                if (!inst.isChunkLoaded((x + dx) >> 4, (z + dz) >> 4)) continue;
                for (int dy = -2; dy <= 2; dy++) {
                    Block nb = inst.getBlock(x + dx, y + dy, z + dz);
                    if (nb.compare(Block.WHEAT, Block.Comparator.ID)) wheat++;
                    else if (nb.compare(Block.CARROTS, Block.Comparator.ID)) carrot++;
                    else if (nb.compare(Block.POTATOES, Block.Comparator.ID)) potato++;
                }
            }
        }
        if (carrot >= wheat && carrot >= potato && carrot > 0) return Block.CARROTS.withProperty("age", "7");
        if (potato >= wheat && potato >= carrot && potato > 0) return Block.POTATOES.withProperty("age", "7");
        if (wheat > 0) return Block.WHEAT.withProperty("age", "7");
        return null;
    }

    @Override
    public LoaderValues getLoaderValues() {
        return new LoaderValues(
                (type) -> switch (type) {
                    default -> new Pos(115, 71, -208.5, -130, 0);
                }, // Spawn position
                true // Announce death messages
        );
    }

    public TablistManager getTablistManager() {
        return new TablistManager() {
            @Override
            public List<TablistModule> getModules() {
                return new ArrayList<>(List.of(
                        new SkyBlockPlayersOnlineModule(1),
                        new SkyBlockPlayersOnlineModule(2),
                        new AreaServerModule("tablist.server_info.area.the_farming_islands"),
                        new AccountInformationModule()
                ));
            }
        };
    }

    @Override
    public List<HypixelEventClass> getTraditionalEvents() {
        return SkyBlockGenericLoader.loopThroughPackage(
                "net.swofty.type.thefarmingislands.events",
                HypixelEventClass.class
        ).collect(Collectors.toList());
    }

    @Override
    public List<HypixelEventClass> getCustomEvents() {
        return new ArrayList<>();
    }

    @Override
    public List<HypixelNPC> getNPCs() {
        return new ArrayList<>(SkyBlockGenericLoader.loopThroughPackage(
                "net.swofty.type.thefarmingislands.npcs",
                HypixelNPC.class
        ).toList());
    }


    @Override
    public List<RedisMessageHandler<?, ?>> getProxyHandlers() {
        return List.of();
    }

    @Override
    public List<ServiceType> getRequiredServices() {
        return new ArrayList<>();
    }

    @Override
    public @Nullable CustomWorlds getMainInstance() {
        return CustomWorlds.SKYBLOCK_THE_FARMING_ISLANDS;
    }
}
