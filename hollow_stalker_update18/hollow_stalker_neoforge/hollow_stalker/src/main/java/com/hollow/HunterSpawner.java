package com.hollow;

import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

// At night, every 2 minutes there is a 40% chance he comes.
public class HunterSpawner {
    private static int clock;

    public static void tick(ServerTickEvent.Post event) {
        if (++clock < 2400) return;
        clock = 0;
        var overworld = event.getServer().getLevel(Level.OVERWORLD);
        if (overworld == null || overworld.isDay()) return;
        for (ServerPlayer player : overworld.players()) {
            boolean near = !overworld.getEntitiesOfClass(HunterEntity.class, player.getBoundingBox().inflate(64)).isEmpty();
            if (!near && !player.isCreative() && !player.isSpectator() && player.getRandom().nextInt(100) < 40) spawn(player);
        }
    }

    static void spawn(ServerPlayer player) {
        var level = player.serverLevel();
        double angle = player.getRandom().nextDouble() * Math.PI * 2;
        int x = (int) Math.floor(player.getX() + Math.cos(angle) * 20), z = (int) Math.floor(player.getZ() + Math.sin(angle) * 20);
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        if (Math.abs(y - player.getY()) > 12) y = (int) player.getY();
        HunterEntity hunter = HollowMod.HUNTER.get().create(level);
        if (hunter == null) return;
        hunter.moveTo(x + 0.5, y, z + 0.5, 0, 0);
        level.addFreshEntity(hunter);
    }

    public static void commands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("hollowhunter")
            .requires(source -> source.hasPermission(2))
            .executes(context -> { spawn(context.getSource().getPlayerOrException()); return 1; }));
    }
}
