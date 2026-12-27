package net.swofty.type.skyblockgeneric.entity.mob.mobs.island;

import net.swofty.type.skyblockgeneric.entity.mob.impl.PrivateIslandBestiaryMob;
import net.swofty.type.skyblockgeneric.entity.mob.impl.PrivateIslandMobDefinitions;

public class MobChicken extends PrivateIslandBestiaryMob {
    public MobChicken() {
        super(PrivateIslandMobDefinitions.CHICKEN, new double[]{20}, new double[]{0});
    }

    @Override public java.util.List<net.swofty.type.skyblockgeneric.entity.mob.impl.RegionPopulator.Populator> getPopulators() { return java.util.List.of(new net.swofty.type.skyblockgeneric.entity.mob.impl.RegionPopulator.Populator(net.swofty.type.skyblockgeneric.region.RegionType.PRIVATE_ISLAND, 5), new net.swofty.type.skyblockgeneric.entity.mob.impl.RegionPopulator.Populator(net.swofty.type.skyblockgeneric.region.RegionType.THE_BARN, 6)); }
}