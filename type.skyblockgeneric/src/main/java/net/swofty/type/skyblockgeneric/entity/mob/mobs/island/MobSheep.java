package net.swofty.type.skyblockgeneric.entity.mob.mobs.island;

import net.swofty.type.skyblockgeneric.entity.mob.impl.PrivateIslandBestiaryMob;
import net.swofty.type.skyblockgeneric.entity.mob.impl.PrivateIslandMobDefinitions;

public class MobSheep extends PrivateIslandBestiaryMob {
    public MobSheep() {
        super(PrivateIslandMobDefinitions.SHEEP, new double[]{50}, new double[]{0});
    }

    @Override public java.util.List<net.swofty.type.skyblockgeneric.entity.mob.impl.RegionPopulator.Populator> getPopulators() { return java.util.List.of(new net.swofty.type.skyblockgeneric.entity.mob.impl.RegionPopulator.Populator(net.swofty.type.skyblockgeneric.region.RegionType.PRIVATE_ISLAND, 5), new net.swofty.type.skyblockgeneric.entity.mob.impl.RegionPopulator.Populator(net.swofty.type.skyblockgeneric.region.RegionType.MUSHROOM_DESERT, 8)); }
}