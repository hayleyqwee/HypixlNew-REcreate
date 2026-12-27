package net.swofty.type.skyblockgeneric.resourcepack;

import net.minestom.server.MinecraftServer;
import net.minestom.server.component.DataComponents;
import net.minestom.server.entity.Metadata;
import net.minestom.server.event.player.PlayerPacketOutEvent;
import net.minestom.server.item.ItemStack;
import net.minestom.server.network.packet.server.ServerPacket;
import net.minestom.server.network.packet.server.play.*;
import net.swofty.commons.config.Settings;
import net.swofty.packer.HypixelPackBuilder;
import net.swofty.packer.packs.skyblock.SkyblockPackDefinition;
import net.swofty.type.generic.resourcepack.HypixelResourcePack;
import net.swofty.type.generic.resourcepack.ResourcePackManager;
import net.swofty.type.generic.user.HypixelPlayer;

import org.tinylog.Logger;

import team.unnamed.creative.BuiltResourcePack;

import java.util.HashMap;

public class SkyblockPack implements HypixelResourcePack {
    private static final SkyblockPackDefinition DEFINITION = SkyblockPackDefinition.INSTANCE;

    private final String packUrl;
    private final String packHash;

    public SkyblockPack(String serverUrl, String hash) {
        this.packHash = hash;
        this.packUrl = serverUrl + "/" + hash + ".zip";
    }

    public static SkyblockPack fromConfig() {
        Settings.ResourcePackSettings settings = HypixelResourcePack.getConfigFor(DEFINITION.getPackName());

        Logger.info("Building resource pack '{}' from {}...", DEFINITION.getPackName(), DEFINITION.getPackDirectory());
        HypixelPackBuilder builder = new HypixelPackBuilder(DEFINITION);
        BuiltResourcePack built = builder.build();
        Logger.info("Resource pack '{}' built. Hash: {}", DEFINITION.getPackName(), built.hash());

        return new SkyblockPack(settings.getServerUrl(), built.hash());
    }

    @Override
    public String getPackName() {
        return DEFINITION.getPackName();
    }

    @Override
    public String getPackUrl() {
        return packUrl;
    }

    @Override
    public String getPackHash() {
        return packHash;
    }

    @Override
    public boolean isRequired() {
        return false;
    }

    @Override
    public void initialize() {
        MinecraftServer.getGlobalEventHandler().addListener(PlayerPacketOutEvent.class, event -> {
            ResourcePackManager manager = ResourcePackManager.getInstance();
            if (manager != null && manager.isPackLoaded(event.getPlayer())) return;
            ServerPacket fallback = withoutPack(event.getPacket());
            if (fallback != event.getPacket()) {
                event.setCancelled(true);
                event.getPlayer().sendPacket(fallback);
            }
        });
    }

    static ItemStack withoutPack(ItemStack item) {
        String model = item.get(DataComponents.ITEM_MODEL);
        String tooltip = item.get(DataComponents.TOOLTIP_STYLE);
        if (model != null && model.startsWith("hypixel_skyblock:"))
            item = item.with(DataComponents.ITEM_MODEL, item.material().key().asString());
        if (tooltip != null && tooltip.startsWith("hypixel_skyblock:")) item = item.without(DataComponents.TOOLTIP_STYLE);
        return item;
    }

    static ServerPacket withoutPack(ServerPacket packet) {
        return switch (packet) {
            case WindowItemsPacket p -> {
                var items = p.items().stream().map(SkyblockPack::withoutPack).toList();
                var carried = withoutPack(p.carriedItem());
                yield items.equals(p.items()) && carried == p.carriedItem() ? p
                        : new WindowItemsPacket(p.windowId(), p.stateId(), items, carried);
            }
            case SetSlotPacket p -> {
                var item = withoutPack(p.itemStack());
                yield item == p.itemStack() ? p : new SetSlotPacket(p.windowId(), p.stateId(), p.slot(), item);
            }
            case SetPlayerInventorySlotPacket p -> {
                var item = withoutPack(p.itemStack());
                yield item == p.itemStack() ? p : new SetPlayerInventorySlotPacket(p.slot(), item);
            }
            case SetCursorItemPacket p -> {
                var item = withoutPack(p.itemStack());
                yield item == p.itemStack() ? p : new SetCursorItemPacket(item);
            }
            case EntityEquipmentPacket p -> {
                var equipment = new HashMap<>(p.equipments());
                equipment.replaceAll((slot, item) -> withoutPack(item));
                yield equipment.equals(p.equipments()) ? p : new EntityEquipmentPacket(p.entityId(), equipment);
            }
            case EntityMetaDataPacket p -> {
                var entries = new HashMap<>(p.entries());
                entries.replaceAll((index, entry) -> {
                    if (!(entry.value() instanceof ItemStack item)) return entry;
                    ItemStack fallback = withoutPack(item);
                    return fallback == item ? entry : Metadata.ItemStack(fallback);
                });
                yield entries.equals(p.entries()) ? p : new EntityMetaDataPacket(p.entityId(), entries);
            }
            default -> packet;
        };
    }

    @Override
    public void onPlayerJoin(HypixelPlayer player) {
    }

    @Override
    public void onPlayerQuit(HypixelPlayer player) {
    }
}
