package com.hollow;

import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

// Every 7 minutes: 35% he appears, 65% nothing happens.
public class MimicSpawner {
    private static int clock;

    public static void tick(ServerTickEvent.Post event) {
        if (++clock < 8400) return;
        clock = 0;
        MinecraftServer server = event.getServer();
        var random = server.overworld().random;
        if (random.nextInt(100) >= 35) return;
        var players = server.getPlayerList().getPlayers().stream().filter(p -> !p.isCreative() && !p.isSpectator()).toList();
        if (!players.isEmpty()) spawn(players.get(random.nextInt(players.size())), random.nextBoolean());
    }

    static boolean spawn(ServerPlayer target, boolean run) {
        ServerLevel level = target.serverLevel();
        var all = level.getServer().getPlayerList().getPlayers();
        var others = all.stream().filter(p -> p != target).toList();
        ServerPlayer disguise = others.isEmpty() ? target : others.get(level.random.nextInt(others.size()));
        Vec3 back = target.getViewVector(1).multiply(1, 0, 1).normalize().scale(-1);
        for (int distance = run ? 18 : 6; distance >= 3; distance--) {
            Vec3 at = target.position().add(back.scale(distance));
            for (int dy = 3; dy >= -5; dy--) {
                BlockPos pos = BlockPos.containing(at.x, target.getY() + dy, at.z);
                if (level.getBlockState(pos.below()).getCollisionShape(level, pos.below()).isEmpty()) continue;
                MimicEntity mimic = HollowMod.MIMIC.get().create(level);
                if (mimic == null) return false;
                mimic.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0, 0);
                if (!level.noCollision(mimic)) continue;
                level.addFreshEntity(mimic);
                mimic.start(target, disguise, run);
                return true;
            }
        }
        return false;
    }

    public static void commands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("hollowmimic")
            .requires(source -> source.hasPermission(2))
            .executes(context -> { spawn(context.getSource().getPlayerOrException(), false); return 1; })
            .then(Commands.literal("run")
                .executes(context -> { spawn(context.getSource().getPlayerOrException(), true); return 1; })));
    }
}
