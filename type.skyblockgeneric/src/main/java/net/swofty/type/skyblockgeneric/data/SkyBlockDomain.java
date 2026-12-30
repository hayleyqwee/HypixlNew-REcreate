package net.swofty.type.skyblockgeneric.data;

import net.minestom.server.MinecraftServer;
import net.minestom.server.network.packet.server.play.UpdateHealthPacket;
import net.swofty.commons.ServerType;
import net.swofty.commons.data.SwoftyData;
import net.swofty.commons.skyblock.CoopLinks;
import net.swofty.commons.skyblock.SkyBlockPlayerProfiles;
import net.swofty.proxyapi.PlayerTransferDataCache;
import net.swofty.type.generic.HypixelConst;
import net.swofty.type.generic.data.datapoints.DatapointString;
import net.swofty.type.generic.data.datapoints.DatapointStringList;
import net.swofty.type.generic.data.domain.DomainKey;
import net.swofty.type.generic.data.domain.PlayerDataDomain;
import net.swofty.type.generic.data.domain.PlayerDataService;
import net.swofty.type.generic.data.mongodb.ProfilesDatabase;
import net.swofty.type.generic.data.mongodb.UserDatabase;
import net.swofty.type.generic.event.HypixelEventHandler;
import net.swofty.type.generic.user.HypixelPlayer;
import net.swofty.type.generic.user.categories.CustomGroups;
import net.swofty.type.generic.user.categories.Rank;
import net.swofty.type.generic.utility.MathUtility;
import net.swofty.type.skyblockgeneric.data.datapoints.DatapointUUID;
import net.swofty.type.skyblockgeneric.data.datapoints.DatapointPetData;
import net.swofty.type.skyblockgeneric.entity.FishingHook;
import net.swofty.type.skyblockgeneric.item.handlers.interactable.InteractableRegistry;
import net.swofty.type.skyblockgeneric.item.updater.PlayerItemOrigin;
import net.swofty.type.generic.gui.v2.ViewNavigator;
import net.minestom.server.entity.GameMode;
import net.swofty.type.skyblockgeneric.data.monogdb.CoopDatabase;
import net.swofty.type.skyblockgeneric.event.custom.PlayerRegionChangeEvent;
import net.swofty.type.skyblockgeneric.region.SkyBlockRegion;
import net.swofty.type.skyblockgeneric.user.ProfileMode;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;
import net.swofty.type.skyblockgeneric.user.SkyBlockScoreboard;
import net.swofty.type.skyblockgeneric.user.island.SkyBlockIsland;
import net.swofty.type.skyblockgeneric.warps.TravelScrollIslands;
import org.bson.Document;

import org.tinylog.Logger;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class SkyBlockDomain implements PlayerDataDomain<SkyBlockDataHandler> {
    public static final DomainKey<SkyBlockDataHandler> KEY = new DomainKey<>("skyblock-profile", SkyBlockDataHandler.class);

    private static final Map<UUID, UUID> linkedCoops = new ConcurrentHashMap<>();

    @Override
    public DomainKey<SkyBlockDataHandler> key() {
        return KEY;
    }

    @Override
    public boolean appliesTo(ServerType type) {
        return type.isSkyBlock();
    }

    @Override
    public int order() {
        return 10;
    }

    @Override
    public void load(UUID uuid) {
        if (PlayerDataService.isLoaded(KEY, uuid)) return;

        UUID profileId = loadProfiles(uuid).getCurrentlySelected();
        SkyBlockDataHandler handler = SkyBlockDataHandler.initUserWithDefaultData(uuid, profileId);
        UUID coopId = resolveCoopId(profileId);
        SwoftyData.profile().link(profileId, CoopLinks.COOP, coopId);
        linkedCoops.put(uuid, coopId);

        String transferred = PlayerTransferDataCache.takeProfileDocument(uuid);
        if (transferred != null) {
            handler.loadFromTransferDocument(Document.parse(transferred));
        } else {
            handler.loadFromApi();
        }

        DatapointUUID islandDatapoint = handler.get(SkyBlockDataHandler.Data.ISLAND_UUID, DatapointUUID.class);
        if (islandDatapoint.getValue() == null) islandDatapoint.setValue(profileId);

        DatapointString profileNameDatapoint = handler.get(SkyBlockDataHandler.Data.PROFILE_NAME, DatapointString.class);
        if (Objects.equals(profileNameDatapoint.getValue(), "null")) {
            profileNameDatapoint.setValue(SkyBlockPlayerProfiles.getRandomName());
        }

        PlayerDataService.store(KEY, uuid, handler);
    }

    @Override
    public void attach(HypixelPlayer player) {
        SkyBlockDataHandler handler = PlayerDataService.get(KEY, player.getUuid());
        UUID islandUuid = handler.get(SkyBlockDataHandler.Data.ISLAND_UUID, DatapointUUID.class).getValue();
        ProfileMode mode = ProfileMode.fromStored(handler.get(SkyBlockDataHandler.Data.PROFILE_MODE, DatapointString.class).getValue());
        ((SkyBlockPlayer) player).setSkyBlockIsland(SkyBlockIsland.getOrCreate(islandUuid, handler.getCurrentProfileId(), mode));
    }

    @Override
    public void applyToPlayer(HypixelPlayer player) {
        SkyBlockPlayer sbp = (SkyBlockPlayer) player;
        sbp.resetVitality();
        sbp.getAbilityHandler().clearShadowWarp();
        TravelScrollIslands destination = TravelScrollIslands.getFromType(HypixelConst.getTypeLoader().getType());
        if (destination != null && !destination.ensureCanAccess(sbp)) {
            sbp.sendTo(TravelScrollIslands.PRIVATE_ISLAND.getServerType());
            return;
        }
        sbp.getStatistics().resetProfileStatistics();
        sbp.clearEffects();
        if (sbp.getGameMode() == GameMode.SURVIVAL || sbp.getGameMode() == GameMode.ADVENTURE) {
            sbp.setFlying(false);
            sbp.setAllowFlying(false);
        }
        PlayerItemOrigin.clearCache(player.getUuid());
        SkyBlockScoreboard.removeCache(sbp);
        PlayerDataService.get(KEY, player.getUuid()).runOnLoad(sbp);
        InteractableRegistry.reapplyPersistentBuffs(sbp);
        scheduleRegionRefresh(sbp);
        sendProfileIntro(sbp);
    }

    @Override
    public void save(HypixelPlayer player) {
        SkyBlockDataHandler handler = PlayerDataService.find(KEY, player.getUuid()).orElse(null);
        if (handler == null) return;
        handler.runOnSave((SkyBlockPlayer) player);
        handler.saveToApi();
    }

    @Override
    public void cleanup(HypixelPlayer player) {
        ViewNavigator.remove(player);
        SkyBlockPlayer sbp = (SkyBlockPlayer) player;
        sbp.clearWitherShield();
        sbp.clearHealingWand();
        net.swofty.type.skyblockgeneric.item.handlers.ability.abilities.PowerOrbAbility.clear(sbp);
        FishingHook hook = FishingHook.getFishingHookForOwner(sbp);
        if (hook != null) hook.remove();
        PlayerDataService.find(KEY, player.getUuid()).ifPresent(handler ->
                handler.get(SkyBlockDataHandler.Data.PET_DATA, DatapointPetData.class)
                        .getValue().updatePetEntityImpl(null));
    }

    @Override
    public void unload(UUID uuid) {
        SkyBlockDataHandler handler = PlayerDataService.find(KEY, uuid).orElse(null);
        if (handler != null) SwoftyData.profile().unload(handler.getCurrentProfileId());
        PlayerDataService.evict(KEY, uuid);
        releaseCoopLink(uuid);
    }

    public static boolean isProfileHosted(UUID profileId) {
        for (SkyBlockDataHandler handler : PlayerDataService.loaded(KEY)) {
            if (profileId.equals(handler.getCurrentProfileId())) return true;
        }
        return false;
    }

    private static void releaseCoopLink(UUID uuid) {
        UUID coopId = linkedCoops.remove(uuid);
        if (coopId == null || linkedCoops.containsValue(coopId)) return;
        try {
            SwoftyData.profile().unloadLink(CoopLinks.COOP, coopId);
        } catch (Exception e) {
            Logger.error(e, "Failed to release coop link container {}", coopId);
        }
    }

    public static String transferDocument(SkyBlockPlayer player) {
        SkyBlockDataHandler handler = PlayerDataService.find(KEY, player.getUuid()).orElse(null);
        if (handler == null) throw new IllegalStateException("SkyBlock profile data is not loaded");

        SwoftyData.profile().flush(handler.getCurrentProfileId());

        UUID selectedProfileId = player.getProfiles().getCurrentlySelected();
        if (!handler.getCurrentProfileId().equals(selectedProfileId)) {
            Document selectedDocument = new ProfilesDatabase(selectedProfileId.toString()).getDocument();
            if (selectedDocument == null) {
                throw new IllegalStateException("Selected SkyBlock profile does not exist: " + selectedProfileId);
            }
            return selectedDocument.toJson();
        }

        return handler.toProfileDocument().toJson();
    }

    private static UUID resolveCoopId(UUID profileId) {
        CoopDatabase.Coop coop = CoopDatabase.getFromMemberProfile(profileId);
        return coop != null ? coop.coopUUID() : profileId;
    }

    private static SkyBlockPlayerProfiles loadProfiles(UUID uuid) {
        UserDatabase userDatabase = new UserDatabase(uuid);
        SkyBlockPlayerProfiles profiles = userDatabase.getProfiles();

        if (profiles.getCurrentlySelected() == null) {
            UUID profileId = UUID.randomUUID();
            profiles.setCurrentlySelected(profileId);
            profiles.addProfile(profileId);
            userDatabase.saveProfiles(profiles);
        }

        return profiles;
    }

    private static void scheduleRegionRefresh(SkyBlockPlayer player) {
        SkyBlockDataHandler profile = player.getSkyblockDataHandler();
        MathUtility.delay(() -> {
            if (!player.isOnline() || SkyBlockDataHandler.getUser(player) != profile) return;
            SkyBlockRegion playerRegion = player.getRegion();
            if (playerRegion != null) {
                HypixelEventHandler.callCustomEvent(new PlayerRegionChangeEvent(player, null, playerRegion.getType()));
            }
        }, 50);
    }

    private static void sendProfileIntro(SkyBlockPlayer player) {
        SkyBlockDataHandler profile = player.getSkyblockDataHandler();
        player.sendMessage("");

        Rank rank = player.getRank();
        if (rank.isStaff()) {
            CustomGroups.staffMembers.add(player);
        }

        player.sendMessage("<7> ");
        player.sendMessage("<a>You are playing on profile: <e>{}", profile.get(
                SkyBlockDataHandler.Data.PROFILE_NAME, DatapointString.class).getValue());
        player.sendMessage("<8>Profile ID: {}", profile.getCurrentProfileId());

        UUID islandUuid = profile.get(SkyBlockDataHandler.Data.ISLAND_UUID, DatapointUUID.class).getValue();
        if (!islandUuid.equals(profile.getCurrentProfileId())) {
            player.sendMessage("<8>Island ID: {}", islandUuid);
        }
        player.sendMessage(" ");

        player.health = player.getMaxHealth();
        player.sendPacket(new UpdateHealthPacket((player.health / player.getMaxHealth()) * 20, 20, 20));

        // Minestom's bulk removal drops viewers without sending a removal packet to the connected client.
        MinecraftServer.getBossBarManager().getPlayerBossBars(player).forEach(player::hideBossBar);
        MathUtility.delay(() -> {
            if (!player.isOnline() || SkyBlockDataHandler.getUser(player) != profile) return;
            player.getPetData().updatePetEntityImpl(player);
        }, 20);

        TravelScrollIslands island = TravelScrollIslands.getFromType(HypixelConst.getTypeLoader().getType());
        if (island != null) {
            List<String> visitedIslands = profile.get(SkyBlockDataHandler.Data.VISITED_ISLANDS, DatapointStringList.class).getValue();
            if (!visitedIslands.contains(island.getInternalName())) {
                visitedIslands.add(island.getInternalName());
                profile.get(SkyBlockDataHandler.Data.VISITED_ISLANDS, DatapointStringList.class).setValue(visitedIslands);
            }
        }
    }
}
