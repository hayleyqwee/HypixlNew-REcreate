package net.swofty.type.skyblockgeneric.commands;

import net.minestom.server.command.builder.arguments.ArgumentString;
import net.minestom.server.command.builder.arguments.ArgumentType;
import net.swofty.type.generic.command.CommandParameters;
import net.swofty.type.generic.command.HypixelCommand;
import net.swofty.type.generic.user.categories.Rank;
import net.swofty.type.skyblockgeneric.entity.mob.SkyBlockMob;
import net.swofty.type.skyblockgeneric.entity.mob.mobs.crimsonisle.MobMagmaBoss;
import net.swofty.type.skyblockgeneric.entity.mob.mobs.spidersden.MobBroodmother;
import net.swofty.type.skyblockgeneric.entity.mob.mobs.theend.MobEndstoneProtector;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;

@CommandParameters(labels = "spawnboss", description = "Spawns a world boss",
        usage = "/spawnboss <broodmother|magma|protector>",
        permission = Rank.STAFF, allowsConsole = false)
public class SpawnBossCommand extends HypixelCommand {
    @Override
    public void registerUsage(MinestomCommand command) {
        ArgumentString arg = ArgumentType.String("boss");
        command.addSyntax((sender, ctx) -> {
            if (!permissionCheck(sender)) return;
            SkyBlockPlayer p = (SkyBlockPlayer) sender;
            String b = ctx.get(arg).toLowerCase();
            SkyBlockMob mob = switch (b) {
                case "broodmother" -> new MobBroodmother();
                case "magma" -> new MobMagmaBoss();
                case "protector" -> new MobEndstoneProtector();
                default -> null;
            };
            if (mob == null) {
                p.sendMessage("<c>Use: /spawnboss <broodmother|magma|protector>");
                return;
            }
            mob.setInstance(p.getInstance(), p.getPosition());
            p.sendMessage("<a>Spawned <c>{}<a>!", mob.getDisplayName());
        }, arg);
    }
}