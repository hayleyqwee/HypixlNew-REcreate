package net.swofty.type.skyblockgeneric.gui.inventories.sbmenu.profiles;

import lombok.SneakyThrows;
import net.minestom.server.inventory.InventoryType;
import net.minestom.server.item.Material;
import net.swofty.commons.skyblock.SkyBlockPlayerProfiles;
import net.swofty.commons.text.Text;
import net.swofty.type.generic.data.datapoints.DatapointString;
import net.swofty.type.generic.data.mongodb.UserDatabase;
import net.swofty.type.generic.gui.inventory.ItemStacks;
import net.swofty.type.generic.gui.v2.*;
import net.swofty.type.generic.gui.v2.context.ViewContext;
import net.swofty.type.skyblockgeneric.data.ProfileSwitcher;
import net.swofty.type.skyblockgeneric.data.SkyBlockDataHandler;
import net.swofty.type.skyblockgeneric.data.datapoints.DatapointUUID;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import net.swofty.commons.data.SwoftyData;
import net.swofty.commons.skyblock.CoopLinks;
import net.swofty.type.generic.data.domain.PlayerDataService;
import org.tinylog.Logger;

public class GUIProfileCreate extends StatelessView {
    private final net.swofty.type.skyblockgeneric.user.ProfileMode mode;

    public GUIProfileCreate(net.swofty.type.skyblockgeneric.user.ProfileMode mode) {
        this.mode = mode;
    }

    @Override
    public ViewConfiguration<DefaultState> configuration() {
        String title = switch (mode) {
            case IRONMAN -> "Create an Ironman Profile";
            case STRANDED -> "Create a Stranded Profile";
            case CLASSIC -> "Create a Profile";
        };
        return new ViewConfiguration<>(title, InventoryType.CHEST_3_ROW);
    }

    @SneakyThrows
    @Override
    public void layout(ViewLayout<DefaultState> layout, DefaultState state, ViewContext ctx) {
        Components.fill(layout);

        String profileName = SkyBlockPlayerProfiles.getRandomName();
        AtomicBoolean creating = new AtomicBoolean();

        layout.slot(11, (s, c) -> ItemStacks.item(Material.GREEN_TERRACOTTA, 1, """
                        <a>Create New Profile
                        <7>You are creating a new SkyBlock
                        <7>profile.

                        <7>Profile name: <e>{}
                        <7>Mode: {}

                        <7>You won't lose any progress.
                        <7>You can switch between profiles.

                        <b>You are creating a SOLO profile!
                        <b>Use /coopadd \\<name> to play with friends!
                        <e>Click to confirm new profile!""",
                        profileName, mode.getDisplayName()),
                (click, c) -> {
                    SkyBlockPlayer player = (SkyBlockPlayer) c.player();
                    if (!creating.compareAndSet(false, true)) return;
                    player.closeInventory();
                    Thread.startVirtualThread(() -> {
                        AtomicReference<UUID> created = new AtomicReference<>();
                        try {
                            PlayerDataService.runLifecycleTransition(player.getUuid(), () -> {
                                if (!player.isOnline()) return;
                                UserDatabase database = new UserDatabase(player.getUuid());
                                SkyBlockPlayerProfiles profiles = database.getProfiles();
                                if (profiles.getProfiles().size() >= 5) return;
                                UUID profileId = UUID.randomUUID();
                                SwoftyData.profile().link(profileId, CoopLinks.COOP, profileId);
                                try {
                                    SkyBlockDataHandler handler = SkyBlockDataHandler.initUserWithDefaultData(player.getUuid(), profileId);
                                    handler.get(SkyBlockDataHandler.Data.PROFILE_NAME, DatapointString.class).setValue(profileName);
                                    handler.get(SkyBlockDataHandler.Data.PROFILE_MODE, DatapointString.class).setValue(mode.name());
                                    handler.get(SkyBlockDataHandler.Data.ISLAND_UUID, DatapointUUID.class).setValue(profileId);
                                    handler.saveToApi();
                                    SwoftyData.profile().flush(profileId);
                                    profiles.addProfile(profileId);
                                    database.saveProfiles(profiles);
                                    created.set(profileId);
                                } finally {
                                    try {
                                        SwoftyData.profile().unload(profileId);
                                    } finally {
                                        SwoftyData.profile().unloadLink(CoopLinks.COOP, profileId);
                                    }
                                }
                            });
                            if (created.get() != null) ProfileSwitcher.switchTo(player, created.get());
                        } catch (Exception exception) {
                            Logger.error(exception, "Failed to create profile for {}", player.getUuid());
                            player.sendMessage("<c>Failed to create profile. Please try again.");
                        } finally {
                            creating.set(false);
                        }
                    });
                });

        layout.slot(15, (s, c) -> ItemStacks.item(Material.RED_TERRACOTTA, 1, Text.key("gui_sbmenu.profiles.create.cancel"), List.of()),
                (click, c) -> c.player().openView(mode == net.swofty.type.skyblockgeneric.user.ProfileMode.CLASSIC
                        ? new GUIProfileSelectMode() : new GUIProfileSelectSpecialMode()));
    }
}
