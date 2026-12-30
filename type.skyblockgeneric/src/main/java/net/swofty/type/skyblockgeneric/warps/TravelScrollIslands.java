package net.swofty.type.skyblockgeneric.warps;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NonNull;
import net.swofty.commons.ServerType;
import net.swofty.commons.text.Text;
import net.swofty.type.skyblockgeneric.skill.SkillCategories;
import net.swofty.type.skyblockgeneric.item.components.ItemRequirementsComponent;
import net.swofty.type.skyblockgeneric.data.SkyBlockDataHandler;
import net.swofty.type.skyblockgeneric.fishing.ship.FishingShipService;
import net.swofty.type.generic.data.datapoints.DatapointStringList;
import net.swofty.type.skyblockgeneric.user.ProfileTravelPolicy;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

@Getter
public enum TravelScrollIslands {
	PRIVATE_ISLAND("home", "<b>Private Island",
			"f151cffdaf303673531a7651b36637cad912ba485643158e548d59b2ead5011",
			(unused) -> "Your very own chunk of SkyBlock. Nice housing for your minions.", ServerType.SKYBLOCK_ISLAND),
	GARDEN("garden", "<a>The Garden",
			"7a7d8f7a5f36b6e8d6fbfe2f3ed5de1a260a6ef3c928b5b70d7f0a4f1fb2f6f0",
			(unused) -> "A private farming island with editable plots, visitors, pests, and Garden progression.", ServerType.SKYBLOCK_GARDEN),
	SKYBLOCK_HUB("hub", "<b>SkyBlock Hub", "9c465a5d348c53d473f8115ed8923be416f35149f73ebaf5f2b05e13401e814f", (unused) -> "Where everything happens and anything is possible.",
			ServerType.SKYBLOCK_HUB, List.of(TravelScrollType.HUB_CASTLE, TravelScrollType.HUB_MUSEUM, TravelScrollType.HUB_CRYPTS, TravelScrollType.HUB_DARK_AUCTION)),
	GOLD_MINE("gold", "<a>Gold Mine <7>- <b>Spawn",
			"d8573ed917444316b0b28dd9927fd68e56f6625fcfa73ad80b8770d5139891b1",
			(unused) -> "Your first stop for extended mining related activities and home to SkyBlock's local janitor Rusty", ServerType.SKYBLOCK_GOLD_MINE, SkillCategories.MINING, 1),
	DEEP_CAVERNS("deep", "<a>Deep Caverns <7>- <b>Spawn",
			"74213dc6dc4b1641defd333f4a4732cc714dd677718fa10f140a6939c12aa32b",
			(unused) -> "An island that gets progressively deeper and contains 6 layers of dangerous mobs and new resources.", ServerType.SKYBLOCK_DEEP_CAVERNS, SkillCategories.MINING, 2),
	DWARVEN_MINES("dwarven", "<a>Dwarven Mines <7>- <b>Spawn",
            "6b20b23c1aa2be0270f016b4c90d6ee6b8330a17cfef87869d6ad60b2ffbf3b5",
            (unused) -> "Deep dwarven mines packed with Mithril, Titanium, and Commissions.", ServerType.SKYBLOCK_DWARVEN_MINES, SkillCategories.MINING, 2),
    THE_FARMING_ISLANDS("barn", "<a>The Farming Islands <7>- <b>The Barn",
            "9c465a5d348c53d473f8115ed8923be416f35149f73ebaf5f2b05e13401e814f",
            (unused) -> "The Barn and Mushroom Desert — crops, animals, and trappers.", ServerType.SKYBLOCK_THE_FARMING_ISLANDS, SkillCategories.FARMING, 1),
    THE_PARK("park", "<a>The Park <7>- <b>Birch Park",
            "a221f813dacee0fef8c59f76894dbb26415478d9ddfc44c2e708a6d3b7549b",
            (unused) -> "Five foraging islands, Howling Cave, Melody, and Trial of Fire.", ServerType.SKYBLOCK_THE_PARK, List.of(TravelScrollType.THE_PARK)),
    SPIDERS_DEN("spiders", "<c>Spider's Den <7>- <b>Spawn",
            "895aeec6b842ada8669f846d65bc49762597824ab944f22f45bf3bbb941abe6c",
            (unused) -> "Spider caves, Gravel Mines, Grandma Wolf, and Arachne drops.", ServerType.SKYBLOCK_SPIDERS_DEN, SkillCategories.COMBAT, 1),
    THE_END("end", "<d>The End <7>- <b>Spawn",
            "f4559d75464b2e40a518e4de8e6cf3085f0a3ca0b1b7012614c4cd96fed60378",
            (unused) -> "Endermen, Zealots, Dragon's Nest, and Ender Dragons.", ServerType.SKYBLOCK_THE_END, SkillCategories.COMBAT, 2),
    CRIMSON_ISLE("crimson", "<c>Crimson Isle <7>- <b>Spawn",
            "67ae3e2539a442518130370d3b2d3b1837a491ee23d5aff20f015ae284a28c90",
            (unused) -> "Nether island with Stronghold, Mystic Marsh, and Nether ores.", ServerType.SKYBLOCK_CRIMSON_ISLE, SkillCategories.COMBAT, 3),
    DUNGEON_HUB("dungeon_hub", "<5>Dungeon Hub <7>- <b>Spawn",
            "67ae3e2539a442518130370d3b2d3b1837a491ee23d5aff20f015ae284a28c90",
            (unused) -> "The hub of Catacombs explorers and dungeon gear.", ServerType.SKYBLOCK_DUNGEON_HUB),
    GALATEA("galatea", "<a>Galatea <7>- <b>Spawn",
            "a221f813dacee0fef8c59f76894dbb26415478d9ddfc44c2e708a6d3b7549b",
            (unused) -> "Foraging update island with Fig & Mangrove trees and Hunting.", ServerType.SKYBLOCK_GALATEA, SkillCategories.FORAGING, 2),
    BACKWATER_BAYOU("bayou", "<2>Backwater Bayou <7>- <b>Spawn",
            "7a7d8f7a5f36b6e8d6fbfe2f3ed5de1a260a6ef3c928b5b70d7f0a4f1fb2f6f0",
            (unused) -> "Fishing island with Sea Creatures, Hotspots, and Rod Parts.", ServerType.SKYBLOCK_BACKWATER_BAYOU, SkillCategories.FISHING, 1),
    JERRYS_WORKSHOP("jerry", "<c>Jerry's Workshop <7>- <b>Spawn",
            "f151cffdaf303673531a7651b36637cad912ba485643158e548d59b2ead5011",
            (unused) -> "Winter island with Glacial Cave, Gifts, and St. Jerry.", ServerType.SKYBLOCK_JERRYS_WORKSHOP)
	;

	public static final int DWARVEN_MINES_MINING_LEVEL = 12;

    private final String internalName;
    @Getter(AccessLevel.NONE)
    private final String descriptiveName;
    private final String texture;
    private final Function<Boolean, String> description;
    private final @NonNull ServerType serverType;
    private final List<TravelScrollType> associatedScrolls = new ArrayList<>();

	private final SkillCategories associatedSkill;
	private final Integer islandTier;

	TravelScrollIslands(String internalName, String descriptiveName, String texture, Function<Boolean, String> description, @NonNull ServerType serverType, SkillCategories associatedSkill, Integer islandTier) {
		this.internalName = internalName;
		this.descriptiveName = descriptiveName;
		this.texture = texture;
		this.description = description;
		this.serverType = serverType;
		this.associatedSkill = associatedSkill;
		this.islandTier = islandTier;
	}

	TravelScrollIslands(String internalName, String descriptiveName, String texture, Function<Boolean, String> description, @NonNull ServerType serverType) {
		this.internalName = internalName;
		this.descriptiveName = descriptiveName;
		this.texture = texture;
		this.description = description;
		this.serverType = serverType;
		this.associatedSkill = null;
		this.islandTier = null;
	}

	TravelScrollIslands(String internalName, String descriptiveName, String texture, Function<Boolean, String> description, @NonNull ServerType serverType, List<TravelScrollType> associatedScrolls) {
		this.internalName = internalName;
		this.description = description;
		this.serverType = serverType;
		this.texture = texture;
		this.descriptiveName = descriptiveName;
		this.associatedScrolls.addAll(associatedScrolls);
		this.associatedSkill = null;
		this.islandTier = null;
	}

	public Text getDescriptiveName() {
		return Text.of(descriptiveName);
	}

    public @Nullable ItemRequirementsComponent.Requirement accessRequirement() {
        return switch (this) {
            case GOLD_MINE -> skillRequirement(SkillCategories.MINING, 1);
            case DEEP_CAVERNS -> skillRequirement(SkillCategories.MINING, 5);
            case DWARVEN_MINES -> skillRequirement(SkillCategories.MINING, DWARVEN_MINES_MINING_LEVEL);
            case THE_FARMING_ISLANDS -> skillRequirement(SkillCategories.FARMING, 1);
            case THE_PARK -> skillRequirement(SkillCategories.FORAGING, 1);
            case SPIDERS_DEN -> skillRequirement(SkillCategories.COMBAT, 1);
            case THE_END -> skillRequirement(SkillCategories.COMBAT, 12);
            case CRIMSON_ISLE -> skillRequirement(SkillCategories.COMBAT, 22);
            case GALATEA -> skillRequirement(SkillCategories.FORAGING, 12);
            default -> null;
        };
    }

    private static ItemRequirementsComponent.Requirement skillRequirement(SkillCategories skill, int level) {
        return new ItemRequirementsComponent.Requirement(ItemRequirementsComponent.Type.SKILL, skill.name(), level, "");
    }

    public boolean ensureCanAccess(SkyBlockPlayer player) {
        if (!ProfileTravelPolicy.allowsCrossLocationTravel(player.getProfileMode(), serverType)) return false;
        var requirement = accessRequirement();
        if (requirement != null && !requirement.isMet(player)) {
            player.sendMessage("<c>You must be at least {} Level {:roman} to join this island!",
                    SkillCategories.valueOf(requirement.category()), requirement.level());
            return false;
        }
        if (this == BACKWATER_BAYOU
                && !FishingShipService.getState(player).hasDestination("BACKWATER_BAYOU")) {
            player.sendMessage("<c>You must help Captain Baha repair his ship before traveling to Backwater Bayou!");
            return false;
        }
        return true;
    }

    public boolean isWarpUnlocked(SkyBlockPlayer player) {
        if (!ProfileTravelPolicy.allowsCrossLocationTravel(player.getProfileMode(), serverType)) return false;
        return this == PRIVATE_ISLAND || this == SKYBLOCK_HUB || this == JERRYS_WORKSHOP || player.getSkyblockDataHandler()
                .get(SkyBlockDataHandler.Data.VISITED_ISLANDS, DatapointStringList.class)
                .getValue().contains(internalName);
    }

	public static @Nullable TravelScrollIslands getFromType(ServerType type) {
		for (TravelScrollIslands island : values()) {
			if (island.getServerType().equals(type)) {
				return island;
			}
		}
		return null;
	}

	public static @Nullable TravelScrollIslands getFromInternalName(String internalName) {
		for (TravelScrollIslands island : values()) {
			if (island.getInternalName().equalsIgnoreCase(internalName)) {
				return island;
			}
		}
		return null;
	}

	public static @Nullable TravelScrollIslands getFromTravelScroll(TravelScrollType type) {
		for (TravelScrollIslands island : values()) {
			if (island.getAssociatedScrolls().contains(type)) {
				return island;
			}
		}
		return null;
	}

}
