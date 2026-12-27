package net.swofty.type.skyblockgeneric.entity;

import lombok.Getter;
import net.minestom.server.entity.Player;
import net.swofty.type.generic.entity.drop.VanillaItemEntity;
import net.swofty.type.skyblockgeneric.data.SkyBlockDataHandler;
import net.swofty.type.skyblockgeneric.data.datapoints.DatapointUUID;
import net.swofty.type.skyblockgeneric.item.SkyBlockItem;
import net.swofty.type.skyblockgeneric.item.updater.NonPlayerItemUpdater;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Getter
public class DroppedItemEntityImpl extends VanillaItemEntity {
    @Getter
    private static final Map<SkyBlockPlayer, List<DroppedItemEntityImpl>> droppedItems = new HashMap<>();
    private final SkyBlockPlayer player;
    private final UUID profileId;
    private final UUID islandId;

    public DroppedItemEntityImpl(SkyBlockItem item, SkyBlockPlayer player) {
        super(new NonPlayerItemUpdater(item.getItemStack()).getUpdatedItem().build());

        this.player = player;
        this.profileId = player.getSkyblockDataHandler().getCurrentProfileId();
        this.islandId = player.isCoop()
                ? player.getSkyblockDataHandler().get(SkyBlockDataHandler.Data.ISLAND_UUID, DatapointUUID.class).getValue()
                : null;

        updateViewableRule(this::canPickUp);

        droppedItems.computeIfPresent(player, (key, value) -> {
            if (value.size() > 50) {
                value.getFirst().remove();
            }
            value.add(this);
            return value;
        });
        droppedItems.putIfAbsent(player, new ArrayList<>(List.of(this)));
    }

    @Override
    protected boolean canMergeWith(VanillaItemEntity other) {
        return other instanceof DroppedItemEntityImpl dropped
                && dropped.player.getUuid().equals(player.getUuid()) && profileId.equals(dropped.profileId)
                && Objects.equals(islandId, dropped.islandId);
    }

    public boolean canPickUp(SkyBlockPlayer candidate) {
        var data = candidate.getSkyblockDataHandler();
        if (data == null) return false;
        if (player.getUuid().equals(candidate.getUuid()) && profileId.equals(data.getCurrentProfileId())) return true;
        return islandId != null && candidate.isCoop()
                && islandId.equals(data.get(SkyBlockDataHandler.Data.ISLAND_UUID).getValue());
    }

    @Override
    public boolean canPickUp(Player candidate) {
        return candidate instanceof SkyBlockPlayer skyblockPlayer && canPickUp(skyblockPlayer);
    }

    public SkyBlockItem getItem() {
        return new SkyBlockItem(getItemStack());
    }
}
