package com.hollow;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.joml.Vector3f;

// Bleeding, and the game character being walked toward danger until SPACE is pressed 7 times.
public class Possession {
    private static final class State {
        int presses;
        double fallen;
        BlockPos danger;
    }
    private static final Map<UUID, State> STATES = new HashMap<>();

    static void start(ServerPlayer player) {
        STATES.put(player.getUUID(), new State());
        player.stopRiding();
        player.removeEffect(HollowMod.BLEEDING);
        player.addEffect(new MobEffectInstance(HollowMod.POSSESSED, MobEffectInstance.INFINITE_DURATION, 0, false, false, false));
        player.playNotifySound(SoundEvents.WARDEN_ROAR, SoundSource.HOSTILE, 1, 1.4F);
    }

    static void press(ServerPlayer player) {
        State state = STATES.get(player.getUUID());
        if (state == null || !player.isAlive()) return;
        player.playNotifySound(SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 2, 1 + state.presses * 0.1F);
        if (++state.presses < 7) return;
        STATES.remove(player.getUUID());
        player.removeEffect(HollowMod.POSSESSED);
        player.clearFire();
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 100, 4, false, false, false));
        ServerLevel level = player.serverLevel();
        HunterEntity corpse = HollowMod.HUNTER.get().create(level);       // thrown out of the body, and dies
        if (corpse != null) {
            corpse.moveTo(player.getX() + 1, player.getY(), player.getZ() + 1, player.getYRot() + 180, 0);
            corpse.startDying();
            level.addFreshEntity(corpse);
        }
        level.sendParticles(ParticleTypes.SOUL, player.getX(), player.getY() + 1, player.getZ(), 60, 0.4, 0.6, 0.4, 0.08);
    }

    public static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        ServerLevel level = player.serverLevel();
        if (player.hasEffect(HollowMod.BLEEDING)) {
            if (player.tickCount % 4 == 0) {
                level.sendParticles(new DustParticleOptions(new Vector3f(0.45F, 0, 0), 1.0F),
                    player.getX(), player.getY() + 0.8, player.getZ(), 3, 0.2, 0.3, 0.2, 0);
            }
            if (player.tickCount % 40 == 0 && player.getHealth() > 2) player.hurt(player.damageSources().magic(), 1);
        }
        State state = STATES.get(player.getUUID());
        if (state == null) {
            if (player.hasEffect(HollowMod.POSSESSED)) player.removeEffect(HollowMod.POSSESSED);   // after a restart
            return;
        }
        if (!player.isAlive() || player.isSpectator()) {
            STATES.remove(player.getUUID());
            player.removeEffect(HollowMod.POSSESSED);
            return;
        }
        walk(player, level, state);
    }

    // lava, or a long drop
    private static BlockPos findDanger(ServerPlayer player, ServerLevel level) {
        BlockPos feet = player.blockPosition();
        for (int radius = 1; radius <= 14; radius++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) continue;
                    BlockPos pos = feet.offset(dx, 0, dz);
                    if (level.getFluidState(pos.below()).is(FluidTags.LAVA)) return pos;
                    int depth = 0;
                    while (depth < 8 && level.getBlockState(pos.below(depth + 1)).getCollisionShape(level, pos.below(depth + 1)).isEmpty()) depth++;
                    if (depth >= 6) return pos;
                }
            }
        }
        return null;
    }

    private static boolean free(ServerPlayer player, ServerLevel level, Vec3 at) {
        return level.noCollision(player, player.getBoundingBox().move(at.subtract(player.position())).deflate(0.01));
    }

    private static void walk(ServerPlayer player, ServerLevel level, State state) {
        if (player.tickCount % 40 == 1 || state.danger == null) state.danger = findDanger(player, level);
        Vec3 at = player.position();
        Vec3 heading = state.danger != null
            ? Vec3.atBottomCenterOf(state.danger).subtract(at).multiply(1, 0, 1).normalize()
            : new Vec3(Math.cos(player.tickCount / 45.0), 0, Math.sin(player.tickCount / 45.0));
        Vec3 next = at.add(heading.scale(0.12));
        if (!free(player, level, next)) next = free(player, level, next.add(0, 1, 0)) ? next.add(0, 1, 0) : at;

        double drop = 0.5;                       // gravity, since the player is not steering
        if (free(player, level, next.add(0, -drop, 0))) {
            next = next.add(0, -drop, 0);
            state.fallen += drop;
        } else {
            next = new Vec3(next.x, Math.floor(next.y + 0.001), next.z);
            if (!free(player, level, next)) next = at;
            if (state.fallen > 3) player.hurt(player.damageSources().fall(), (float) state.fallen - 3);
            state.fallen = 0;
        }
        float yaw = (float) (Math.atan2(heading.z, heading.x) * 180 / Math.PI) - 90;
        player.connection.teleport(next.x, next.y, next.z, yaw, 25);
        // nothing dangerous nearby: the thing hurts the body itself
        if (state.danger == null && player.tickCount % 30 == 0) {
            player.hurt(player.damageSources().magic(), 2);
        }
        if (player.tickCount % 30 == 0) {
            player.displayClientMessage(Component.literal("\u00a74PRESS SPACE  " + state.presses + " / 7"), true);
        }
    }
}
