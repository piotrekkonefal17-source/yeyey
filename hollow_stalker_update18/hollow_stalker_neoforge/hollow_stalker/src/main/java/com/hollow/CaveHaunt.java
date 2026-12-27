package com.hollow;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

// After 7 minutes in a cave: someone mining and placing blocks, and footsteps that stop when you look.
public class CaveHaunt {
    private static final class State {
        int cave, outside, noiseWait = 100, stepWait = 300, hits, steps;
        Vec3 noise, walker;
    }
    private static final Map<UUID, State> STATES = new HashMap<>();

    public static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.isSpectator()) return;
        State s = STATES.computeIfAbsent(player.getUUID(), id -> new State());
        BlockPos head = BlockPos.containing(player.getEyePosition());
        boolean inCave = player.level().dimension() == Level.OVERWORLD && head.getY() < 60
            && player.level().getBrightness(LightLayer.SKY, head) <= 3;
        if (!inCave) {
            if (++s.outside > 200) { s.cave = 0; s.steps = 0; s.hits = 0; }
            return;
        }
        s.outside = 0;
        if (++s.cave < 8400) return;
        RandomSource random = player.getRandom();
        blocks(player, s, random);
        footsteps(player, s, random);
    }

    private static void blocks(ServerPlayer player, State s, RandomSource random) {
        if (s.hits > 0) {
            if (player.tickCount % 5 != 0) return;
            play(player, --s.hits == 0 ? SoundEvents.STONE_BREAK : SoundEvents.STONE_HIT, s.noise, 1.2F, 0.8F);
            return;
        }
        if (--s.noiseWait > 0) return;
        s.noiseWait = 200 + random.nextInt(500);
        double angle = random.nextDouble() * Math.PI * 2, far = 6 + random.nextDouble() * 6;
        s.noise = player.position().add(Math.cos(angle) * far, random.nextInt(3) - 1, Math.sin(angle) * far);
        if (random.nextInt(3) == 0) play(player, SoundEvents.STONE_PLACE, s.noise, 1.2F, 0.9F);
        else s.hits = 6 + random.nextInt(8);
    }

    private static void footsteps(ServerPlayer player, State s, RandomSource random) {
        if (s.steps > 0) {
            Vec3 toward = s.walker.subtract(player.position()).multiply(1, 0, 1).normalize();
            Vec3 look = player.getViewVector(1).multiply(1, 0, 1).normalize();
            if (look.dot(toward) > 0.6) { s.steps = 0; return; }        // looked that way: silence
            if (player.tickCount % 8 != 0) return;
            s.steps--;
            if (s.walker.distanceTo(player.position()) > 2.5) s.walker = s.walker.subtract(toward.scale(0.6));
            play(player, SoundEvents.STONE_STEP, s.walker, 1.0F, 0.85F);
            return;
        }
        if (--s.stepWait > 0) return;
        s.stepWait = 300 + random.nextInt(600);
        Vec3 behind = player.getViewVector(1).multiply(1, 0, 1).normalize().scale(-9);
        s.walker = player.position().add(behind);
        s.steps = 30;
    }

    private static void play(ServerPlayer player, SoundEvent sound, Vec3 at, float volume, float pitch) {
        player.connection.send(new ClientboundSoundPacket(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(sound),
            SoundSource.PLAYERS, at.x, at.y, at.z, volume, pitch, player.getRandom().nextLong()));
    }

    // for testing: skips the 7 minute wait (you still have to be in a cave)
    public static void commands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("hollowcave")
            .requires(source -> source.hasPermission(2))
            .executes(context -> {
                State s = STATES.computeIfAbsent(context.getSource().getPlayerOrException().getUUID(), id -> new State());
                s.cave = 8400;
                s.noiseWait = 20;
                s.stepWait = 60;
                return 1;
            }));
    }
}
