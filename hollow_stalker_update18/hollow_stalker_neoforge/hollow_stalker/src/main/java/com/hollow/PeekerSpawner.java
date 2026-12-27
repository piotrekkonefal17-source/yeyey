package com.hollow;

import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

// Every 3 minutes, a 50% chance to find a doorway or wall edge and peek from behind it.
public class PeekerSpawner {
    private static int clock;

    public static void tick(ServerTickEvent.Post event) {
        if (++clock < 3600) return;
        clock = 0;
        for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) {
            if (!player.isSpectator() && player.getRandom().nextBoolean()) spawn(player);
        }
    }

    private static boolean solid(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos).isSolidRender(level, pos);
    }

    private static boolean empty(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
    }

    static boolean spawn(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        var random = player.getRandom();
        for (int attempt = 0; attempt < 1500; attempt++) {
            Direction away = Direction.Plane.HORIZONTAL.getRandomDirection(random);
            Direction side = random.nextBoolean() ? away.getClockWise() : away.getCounterClockWise();
            BlockPos wall = player.blockPosition().relative(away, 6 + random.nextInt(11))
                .relative(side, random.nextInt(13) - 6).above(random.nextInt(3) - 1);
            BlockPos open = wall.relative(side);       // the doorway or the space past the corner
            BlockPos spot = open.relative(away);       // where he stands, behind the wall
            if (!solid(level, wall) || !solid(level, wall.above())) continue;
            if (!empty(level, open) || !empty(level, open.above())) continue;
            if (!empty(level, spot) || !empty(level, spot.above()) || empty(level, spot.below())) continue;

            // straddle the edge, so the wall hides about half of him
            Vec3 at = new Vec3(spot.getX() + 0.5 - side.getStepX() * 0.45, spot.getY(), spot.getZ() + 0.5 - side.getStepZ() * 0.45);
            Vec3 visible = at.add(side.getStepX() * 0.55, 1.9, side.getStepZ() * 0.55);
            HitResult hit = level.clip(new ClipContext(player.getEyePosition(), visible,
                ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, player));
            if (hit.getType() != HitResult.Type.MISS) continue;

            PeekerEntity peeker = HollowMod.PEEKER.get().create(level);
            if (peeker == null) return false;
            peeker.moveTo(at.x, at.y, at.z, 0, 0);
            peeker.watched = player.getUUID();
            peeker.setOpenSide(side);
            level.addFreshEntity(peeker);
            return true;
        }
        return false;
    }

    public static void commands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("hollowpeek")
            .requires(source -> source.hasPermission(2))
            .executes(context -> {
                if (!spawn(context.getSource().getPlayerOrException())) {
                    context.getSource().sendFailure(Component.literal("No doorway or wall edge nearby"));
                }
                return 1;
            }));
    }
}
