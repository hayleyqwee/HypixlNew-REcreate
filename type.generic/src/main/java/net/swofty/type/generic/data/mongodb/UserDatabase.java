package net.swofty.type.generic.data.mongodb;

import com.mongodb.client.MongoClient;
import net.swofty.PlayerField;
import net.swofty.commons.data.ProfileIndexes;
import net.swofty.commons.data.SwoftyData;
import net.swofty.commons.skyblock.SkyBlockPlayerProfiles;

import java.util.UUID;
import java.util.stream.Collectors;

public class UserDatabase {
    private static final PlayerField<String> PROFILES_INDEX = ProfileIndexes.SKYBLOCK;

    public UUID id;

    public UserDatabase(UUID id) {
        this.id = id;
    }

    public UserDatabase(String id) {
        this.id = UUID.fromString(id);
    }

    public static void connect(MongoClient client) {
    }

    public SkyBlockPlayerProfiles getProfiles() {
        String stored = SwoftyData.account().get(id, PROFILES_INDEX);
        SkyBlockPlayerProfiles profiles = new SkyBlockPlayerProfiles(id);
        profiles.setCurrentlySelected(ProfileIndexes.decodeSelected(stored));
        ProfileIndexes.decodeProfiles(stored).forEach(profiles::addProfile);
        if (profiles.getCurrentlySelected() != null) profiles.addProfile(profiles.getCurrentlySelected());
        if (profiles.getCurrentlySelected() == null && !profiles.getProfiles().isEmpty()) {
            profiles.setCurrentlySelected(profiles.getProfiles().getFirst());
        }
        return profiles;
    }

    public void deleteSelf() {
        SwoftyData.account().set(id, PROFILES_INDEX, null);
    }

    public void saveProfiles(SkyBlockPlayerProfiles profiles) {
        String selected = profiles.getCurrentlySelected() == null ? "" : profiles.getCurrentlySelected().toString();
        String list = profiles.getProfiles().stream().map(UUID::toString).collect(Collectors.joining(","));
        SwoftyData.account().set(id, PROFILES_INDEX, selected + ";" + list);
        SwoftyData.account().flush(id);
    }
}
