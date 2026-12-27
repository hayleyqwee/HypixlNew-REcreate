package net.swofty.type.skyblockgeneric.event.actions.custom;

import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.GameMode;
import net.minestom.server.event.player.PlayerBlockBreakEvent;
import net.minestom.server.instance.block.Block;
import net.minestom.server.instance.block.BlockFace;
import net.minestom.server.item.Material;
import net.minestom.server.network.packet.client.play.ClientPlayerActionPacket;
import net.minestom.server.network.packet.server.play.BlockBreakAnimationPacket;
import net.minestom.server.timer.TaskSchedule;
import net.swofty.type.generic.event.EventNodes;
import net.swofty.type.generic.event.HypixelEventClass;
import net.swofty.type.generic.event.phase.EventPhase;
import net.swofty.type.generic.event.phase.PhasedEvent;
import net.swofty.type.skyblockgeneric.event.custom.PlayerDamageSkyBlockBlockEvent;
import net.swofty.type.skyblockgeneric.item.handlers.pet.abstr.PetEvent;
import net.swofty.type.skyblockgeneric.item.SkyBlockItem;
import net.swofty.type.skyblockgeneric.region.SkyBlockRegion;
import net.swofty.type.skyblockgeneric.region.mining.BreakingTask;
import net.swofty.type.skyblockgeneric.region.mining.MineableBlock;
import net.swofty.type.skyblockgeneric.region.mining.handler.SkyBlockMiningHandler;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class ActionPlayerDamageBlock implements HypixelEventClass {
    public static final Map<UUID, BreakingTask> CLICKING = new HashMap<>();

    private static Material resolveMaterial(Block block) {
        if (block.compare(Block.CARROTS)) return Material.CARROT;
        if (block.compare(Block.POTATOES)) return Material.POTATO;
        if (block.compare(Block.COCOA)) return Material.COCOA_BEANS;
        if (block.compare(Block.BEETROOTS)) return Material.BEETROOT;
        if (block.compare(Block.NETHER_WART)) return Material.NETHER_WART;
        return Material.fromKey(block.key());
    }

    @PhasedEvent(node = EventNodes.CUSTOM, requireDataLoaded = true, phase = EventPhase.GAMEPLAY)
    public void run(PlayerDamageSkyBlockBlockEvent event) {
        SkyBlockPlayer player = (SkyBlockPlayer) event.getPlayer();
        SkyBlockRegion region = SkyBlockRegion.getRegionOfPosition(event.getBlockPosition());
        if (!player.getInstance().isChunkLoaded(event.getBlockPosition())) return;
        Block targetBlock = player.getInstance().getBlock(event.getBlockPosition());
        Material resolvedMat = resolveMaterial(targetBlock);

        if (event.getStatus() != ClientPlayerActionPacket.Status.STARTED_DIGGING
                || region == null
                || region.getType().getMiningHandler() == null
                || resolvedMat == null
                || !region.getType().getMiningHandler().getMineableBlocks(player.getInstance(), event.getBlockPosition()).contains(resolvedMat)
                || player.getGameMode().equals(GameMode.CREATIVE)) {

            BreakingTask prev = CLICKING.get(player.getUuid());
            if (prev != null)
                prev.cancel();
            CLICKING.remove(player.getUuid());

            MinecraftServer.getSchedulerManager().scheduleTask(() -> {
                BlockBreakAnimationPacket breakAnim = new BlockBreakAnimationPacket(player.getEntityId(),
                        event.getBlockPosition(),
                        (byte) -1);
                player.sendPacket(breakAnim);
            }, TaskSchedule.tick(2), TaskSchedule.stop());
            return;
        }

        SkyBlockItem item = new SkyBlockItem(player.getItemInMainHand());
        MineableBlock mineableBlock = MineableBlock.get(targetBlock);
        if (mineableBlock != null) {
            SkyBlockMiningHandler handler = mineableBlock.getMiningHandler();
            if (handler.breaksInstantly()) {
                MinecraftServer.getGlobalEventHandler().call(new PlayerBlockBreakEvent(
                        player,
                        player.getInstance(),
                        targetBlock,
                        targetBlock,
                        event.getBlockPosition().asBlockVec(),
                        BlockFace.BOTTOM));
                return;
            }
            if (!handler.canToolBreak(item)) {
                return;
            }
        }

        player.getPetData().dispatch(new PetEvent.BlockMining(
                player, player.getPetData().getEnabledPet(), resolvedMat, event.getBlockPosition()));

        BreakingTask active = CLICKING.remove(player.getUuid());
        if (active != null) active.cancel();

        BreakingTask task = new BreakingTask(
                player,
                new BreakingTask.PositionedBlock(
                        targetBlock,
                        event.getBlockPosition().asPos()),
                item,
                event.getSequence());
        MinecraftServer.getSchedulerManager().submitTask(task::run);
        CLICKING.put(player.getUuid(), task);
    }
}
