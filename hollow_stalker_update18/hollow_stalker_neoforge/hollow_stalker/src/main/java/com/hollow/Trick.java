package com.hollow;

import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

// Every 5 minutes there is a 45% chance that ??? types in chat.
public class Trick {
    private static int clock, script = -1;

    public static void tick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (++clock >= 6000) {
            clock = 0;
            if (server.overworld().random.nextInt(100) < 45) script = 0;
        }
        if (script < 0) return;
        if (script == 0) say(server, "<???> Hello");
        if (script == 40) say(server, "<???> Wanna see a trick?");
        if (script++ == 80) {
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                p.addEffect(new MobEffectInstance(HollowMod.TRICK, 200, 0, false, false, false));
            }
            script = -1;
        }
    }

    private static void say(MinecraftServer server, String text) {
        server.getPlayerList().broadcastSystemMessage(Component.literal(text), false);
    }

    public static void commands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("hollowtrick")
            .requires(source -> source.hasPermission(2))
            .executes(context -> { script = 0; return 1; }));
    }
}
