package net.swofty.type.skyblockgeneric.event.actions.custom;

import net.minestom.server.coordinate.Pos;
import net.minestom.server.event.player.PlayerUseItemEvent;
import net.minestom.server.item.ItemStack;
import net.swofty.commons.ServerType;
import net.swofty.commons.skyblock.item.ItemType;
import net.swofty.type.generic.HypixelConst;
import net.swofty.type.generic.event.EventNodes;
import net.swofty.type.generic.event.HypixelEventClass;
import net.swofty.type.generic.event.phase.EventPhase;
import net.swofty.type.generic.event.phase.PhasedEvent;
import net.swofty.type.skyblockgeneric.entity.mob.SkyBlockMob;
import net.swofty.type.skyblockgeneric.entity.mob.mobs.crimsonisle.MobMagmaBoss;
import net.swofty.type.skyblockgeneric.entity.mob.mobs.spidersden.MobBroodmother;
import net.swofty.type.skyblockgeneric.entity.mob.mobs.theend.MobEndstoneProtector;
import net.swofty.type.skyblockgeneric.event.custom.PlayerKilledSkyBlockMobEvent;
import net.swofty.type.skyblockgeneric.item.SkyBlockItem;
import net.swofty.type.skyblockgeneric.region.RegionType;
import net.swofty.type.skyblockgeneric.region.SkyBlockRegion;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class WorldBossSummoner implements HypixelEventClass {
    private static final Map<UUID, Integer> SPIDER_KILLS = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> CRIMSON_KILLS = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> NEST_KILLS = new ConcurrentHashMap<>();

    @PhasedEvent(node = EventNodes.CUSTOM, requireDataLoaded = true, phase = EventPhase.GAMEPLAY)
    public void onKill(PlayerKilledSkyBlockMobEvent event) {
        SkyBlockPlayer player = event.getPlayer();
        SkyBlockMob mob = event.getKilledMob();
        if (mob instanceof MobBroodmother || mob instanceof MobMagmaBoss || mob instanceof MobEndstoneProtector) return;
        ServerType srv = HypixelConst.getTypeLoader().getType();

        if (srv == ServerType.SKYBLOCK_SPIDERS_DEN) {
            int k = SPIDER_KILLS.merge(player.getUuid(), 1, Integer::sum);
            if (k >= 15) {
                SPIDER_KILLS.put(player.getUuid(), 0);
                summonBoss(player, new MobBroodmother(), mob.getPosition(), "<5><l>BROODMOTHER AWAKENS! <e>The Broodmother has spawned nearby!");
            } else if (k % 5 == 0) {
                player.sendMessage("<5>Broodmother Summon: <e>{}<7>/15 spider kills <8>(or right-click Arachne Fragment)", k);
            }
        } else if (srv == ServerType.SKYBLOCK_CRIMSON_ISLE) {
            int k = CRIMSON_KILLS.merge(player.getUuid(), 1, Integer::sum);
            if (k >= 10) {
                CRIMSON_KILLS.put(player.getUuid(), 0);
                summonBoss(player, new MobMagmaBoss(), mob.getPosition(), "<6><l>MAGMA BOSS AWAKENS! <e>The giant Magma Boss has spawned nearby!");
            } else if (k % 5 == 0) {
                player.sendMessage("<6>Magma Boss Summon: <e>{}<7>/10 kills <8>(or right-click 16x Magma Cream)", k);
            }
        } else if (srv == ServerType.SKYBLOCK_THE_END) {
            SkyBlockRegion reg = SkyBlockRegion.getRegionOfPosition(mob.getPosition());
            if (reg != null && reg.getType() == RegionType.DRAGONS_NEST) {
                int k = NEST_KILLS.merge(player.getUuid(), 1, Integer::sum);
                if (k >= 15) {
                    NEST_KILLS.put(player.getUuid(), 0);
                    summonBoss(player, new MobEndstoneProtector(), new Pos(-671, 10, -276), "<d><l>ENDSTONE PROTECTOR! <e>The Endstone Protector has risen in the Dragon's Nest!");
                } else if (k % 5 == 0) {
                    player.sendMessage("<d>Endstone Protector: <e>{}<7>/15 Dragon's Nest kills", k);
                }
            }
        }
    }

    @PhasedEvent(node = EventNodes.PLAYER, requireDataLoaded = true, phase = EventPhase.GAMEPLAY)
    public void onUseSummonItem(PlayerUseItemEvent event) {
        SkyBlockPlayer player = (SkyBlockPlayer) event.getPlayer();
        ItemStack stack = event.getItemStack();
        ItemType type = new SkyBlockItem(stack).getAttributeHandler().getPotentialType();
        if (type == null) return;
        ServerType srv = HypixelConst.getTypeLoader().getType();

        if (srv == ServerType.SKYBLOCK_SPIDERS_DEN && type == ItemType.ARACHNE_FRAGMENT) {
            event.setCancelled(true);
            player.setItemInHand(event.getHand(), stack.amount() > 1 ? stack.withAmount(stack.amount() - 1) : ItemStack.AIR);
            summonBoss(player, new MobBroodmother(), player.getPosition().add(2, 0, 2), "<5><l>BROODMOTHER SUMMONED! <e>You sacrificed an Arachne Fragment!");
        } else if (srv == ServerType.SKYBLOCK_CRIMSON_ISLE && type == ItemType.MAGMA_CREAM && stack.amount() >= 16) {
            event.setCancelled(true);
            player.setItemInHand(event.getHand(), stack.amount() > 16 ? stack.withAmount(stack.amount() - 16) : ItemStack.AIR);
            summonBoss(player, new MobMagmaBoss(), player.getPosition().add(3, 0, 3), "<6><l>MAGMA BOSS SUMMONED! <e>You sacrificed 16x Magma Cream!");
        }
    }

    private void summonBoss(SkyBlockPlayer player, SkyBlockMob boss, Pos pos, String msg) {
        if (player.getInstance() == null) return;
        boss.setInstance(player.getInstance(), pos);
        player.sendMessage(msg);
    }
}
