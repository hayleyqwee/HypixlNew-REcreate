package net.swofty.type.skyblockgeneric.item.handlers.interactable;

import net.minestom.server.coordinate.Point;
import net.minestom.server.coordinate.Pos;
import net.swofty.type.generic.data.datapoints.DatapointLong;
import net.swofty.type.skyblockgeneric.data.SkyBlockDataHandler;
import net.swofty.type.generic.HypixelConst;
import net.swofty.type.generic.entity.hologram.ServerHolograms;
import net.swofty.type.generic.entity.npc.HypixelNPC;
import net.swofty.type.skyblockgeneric.gui.inventories.sbmenu.GUISkyBlockMenu;
import net.swofty.type.skyblockgeneric.potion.PotionEffectCategory;
import net.swofty.type.skyblockgeneric.potion.PotionEffectType;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;
import net.swofty.type.skyblockgeneric.user.island.SkyBlockIsland;
import net.swofty.type.skyblockgeneric.utility.JerryInformation;

import java.util.HashMap;
import java.util.Map;

public class InteractableRegistry {
    private static final Map<String, InteractableItemConfig> REGISTERED_HANDLERS = new HashMap<>();

    public static void applyGodPotionBuffs(SkyBlockPlayer player, long durationMs) {
        for (PotionEffectType type : PotionEffectType.values()) {
            if (type.getCategory() == PotionEffectCategory.BUFF || type.getCategory() == PotionEffectCategory.UTILITY) {
                if (type == PotionEffectType.INVISIBILITY
                        || type == PotionEffectType.KNOCKBACK
                        || type == PotionEffectType.STUN
                        || type == PotionEffectType.BURNING) {
                    continue;
                }
                type.getHandler().applyToPlayer(player, type.getMaxLevel(), durationMs);
            }
        }
    }

    public static void applyCookieBuffs(SkyBlockPlayer player, long durationMs) {
        PotionEffectType.MAGIC_FIND.getHandler().applyToPlayer(player, 2, durationMs);
        PotionEffectType.ALCHEMY_XP_BOOST.getHandler().applyToPlayer(player, 3, durationMs);
        PotionEffectType.COMBAT_XP_BOOST.getHandler().applyToPlayer(player, 3, durationMs);
        PotionEffectType.ENCHANTING_XP_BOOST.getHandler().applyToPlayer(player, 3, durationMs);
        PotionEffectType.FARMING_XP_BOOST.getHandler().applyToPlayer(player, 3, durationMs);
        PotionEffectType.FISHING_XP_BOOST.getHandler().applyToPlayer(player, 3, durationMs);
        PotionEffectType.FORAGING_XP_BOOST.getHandler().applyToPlayer(player, 3, durationMs);
        PotionEffectType.MINING_XP_BOOST.getHandler().applyToPlayer(player, 3, durationMs);
        if (HypixelConst.isIslandServer() || HypixelConst.isGarden()) {
            player.setAllowFlying(true);
        }
    }

    public static void reapplyPersistentBuffs(SkyBlockPlayer player) {
        long godPotionUntil = player.getSkyblockDataHandler()
                .get(SkyBlockDataHandler.Data.GOD_POTION_EXPIRATION_DATE, DatapointLong.class).getValue();
        player.getStatistics().refreshPersistentBuffs(godPotionUntil, player.getBoosterCookieExpirationDate());
    }

    static {
        register("JUMBO_BACKPACK_UPGRADE_INTERACT", InteractableItemConfig.builder().rightClickHandler(
                ((player, skyBlockItem) -> player.sendMessage("<e>Combine this upgrade with a <6>Greater Backpack <e>in an Anvil to craft a <5>Jumbo Backpack<e>!"))
        ).build());

        register("SKYBLOCK_MENU_INTERACT", InteractableItemConfig.builder().rightClickHandler(
                ((skyBlockPlayer, skyBlockItem) -> skyBlockPlayer.openView(new GUISkyBlockMenu()))
        ).leftClickHandler(
                ((skyBlockPlayer, skyBlockItem) -> skyBlockPlayer.openView(new GUISkyBlockMenu()))
        ).inventoryInteractHandler(
                ((skyBlockPlayer, skyBlockItem) -> {
                    skyBlockPlayer.openView(new GUISkyBlockMenu());
                    return false;
                })
        ).build());

        register("GOD_POTION_INTERACT", InteractableItemConfig.builder().rightClickHandler(
                ((player, skyBlockItem) -> {
                    long durationMs = 24L * 60L * 60L * 1000L;
                    player.getSkyblockDataHandler()
                            .get(SkyBlockDataHandler.Data.GOD_POTION_EXPIRATION_DATE, DatapointLong.class)
                            .setValue(System.currentTimeMillis() + durationMs);
                    reapplyPersistentBuffs(player);
                    player.setItemInHand(null);
                    player.sendMessage("<a><l>GOD POTION! <r><e>You have been granted all positive potion effects for <b>24 hours<e>!");
                })
        ).build());

        register("BOOSTER_COOKIE_INTERACT", InteractableItemConfig.builder().rightClickHandler(
                ((player, skyBlockItem) -> {
                    long durationMs = 4L * 24L * 60L * 60L * 1000L;
                    long baseTime = Math.max(System.currentTimeMillis(), player.getBoosterCookieExpirationDate());
                    long until = baseTime + durationMs;
                    player.setBoosterCookieExpirationDate(until);
                    reapplyPersistentBuffs(player);
                    player.addBits(4800);
                    player.setItemInHand(null);
                    player.sendMessage("<d><l>BOOSTER COOKIE! <r><e>You consumed a <6>Booster Cookie<e>! Granted <b>+4,800 Bits<e>, <3>+20 Wisdom<e>, <b>+25 Magic Find <e>& Flight!");
                })
        ).build());

        register("MOVE_JERRY_INTERACT", InteractableItemConfig.builder().rightClickHandler(
                ((player, skyBlockItem) -> {
                    if (!HypixelConst.isIslandServer() && !HypixelConst.isGarden()) {
                        player.sendMessage("<c>You can't move Jerry here! He doesn't belong here!");
                        return;
                    }

                    Point position = player.getTargetBlockPosition(5);
                    if (position == null) {
                        return;
                    }

                    position = position.add(0.5, 1, 0.5);

                    SkyBlockIsland island = player.getSkyBlockIsland();
                    JerryInformation jerryInformation = island.getJerryInformation();

                    ServerHolograms.ExternalHologram hologram = jerryInformation.getHologram();
                    ServerHolograms.removeExternalHologram(hologram);

                    jerryInformation.setJerryPosition(new Pos(position).withLookAt(player.getPosition()));
                    jerryInformation.getJerry().teleport(jerryInformation.getJerryPosition());
                    jerryInformation.getJerry().lookAt(player.getPosition().add(0, 1.4, 0));

                    hologram = ServerHolograms.ExternalHologram.builder()
                            .text(hologram.getText())
                            .instance(hologram.getInstance())
                            .pos(jerryInformation.getJerryPosition().add(0, 1, 0))
                            .build();

                    ServerHolograms.addExternalHologram(hologram);
                    jerryInformation.setHologram(hologram);
                    skyBlockItem.setAmount(0);
                })
        ).build());

        register("MOVE_SAM_INTERACT", InteractableItemConfig.builder().rightClickHandler(
                ((player, skyBlockItem) -> {
                    if (!HypixelConst.isIslandServer()) {
                        player.sendMessage("<c>You can't move Sam here! She doesn't belong here!");
                        return;
                    }

                    Point position = player.getTargetBlockPosition(5);
                    if (position == null || player.getSkyBlockIsland() == null) {
                        return;
                    }

                    position = position.add(0.5, 1, 0.5);
                    player.getSkyBlockIsland().setSamPosition(new Pos(position).withLookAt(player.getPosition()));
                    HypixelNPC.updateForPlayer(player);
                    skyBlockItem.setAmount(0);
                })
        ).build());
    }

    public static void register(String id, InteractableItemConfig handler) {
        REGISTERED_HANDLERS.put(id, handler);
    }

    public static InteractableItemConfig getHandler(String id) {
        return REGISTERED_HANDLERS.get(id);
    }
}
