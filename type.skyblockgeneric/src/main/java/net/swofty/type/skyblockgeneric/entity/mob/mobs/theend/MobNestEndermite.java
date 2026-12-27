package net.swofty.type.skyblockgeneric.entity.mob.mobs.theend;

import net.swofty.type.skyblockgeneric.entity.mob.impl.ProfiledBestiaryMob;
import net.swofty.type.skyblockgeneric.entity.mob.impl.RegionPopulator;
import net.swofty.type.skyblockgeneric.region.RegionType;
import java.util.List;
import net.swofty.type.skyblockgeneric.entity.mob.impl.StandardMobDefinitions;

public class MobNestEndermite extends ProfiledBestiaryMob {
    public MobNestEndermite() {
        super(StandardMobDefinitions.NEST_ENDERMITE);
    }

    @Override
    public List<RegionPopulator.Populator> getPopulators() {
        return List.of(new RegionPopulator.Populator(RegionType.THE_END, 3));
    }
}