package net.swofty.type.skyblockgeneric.entity.mob.mobs.theend;

import net.swofty.type.skyblockgeneric.entity.mob.impl.ProfiledBestiaryMob;
import net.swofty.type.skyblockgeneric.entity.mob.impl.RegionPopulator;
import net.swofty.type.skyblockgeneric.region.RegionType;
import java.util.List;
import net.swofty.type.skyblockgeneric.entity.mob.impl.StandardMobDefinitions;

public class MobEnderman_45 extends ProfiledBestiaryMob {
    public MobEnderman_45() {
        super(StandardMobDefinitions.ENDERMAN_45);
    }

    @Override
    public List<RegionPopulator.Populator> getPopulators() {
        return List.of(new RegionPopulator.Populator(RegionType.THE_END, 8));
    }
}