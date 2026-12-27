package com.hollow;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

// Hold flint and steel on a wither rose for 2 seconds.
public class Ritual {
    private record Progress(BlockPos pos, long start, long last) {}
    private static final Map<UUID, Progress> ACTIVE = new HashMap<>();

    public static void use(PlayerInteractEvent.RightClickBlock event) {
        BlockPos pos = event.getPos();
        if (!event.getItemStack().is(Items.FLINT_AND_STEEL) || !event.getLevel().getBlockState(pos).is(Blocks.WITHER_ROSE)) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (!(event.getLevel() instanceof ServerLevel level)) return;

        long now = level.getGameTime();
        UUID id = event.getEntity().getUUID();
        Progress p = ACTIVE.get(id);
        if (p == null || !p.pos().equals(pos) || now - p.last() > 8) p = new Progress(pos, now, now);
        ACTIVE.put(id, new Progress(pos, p.start(), now));
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, pos.getX() + 0.5, pos.getY() + 0.4, pos.getZ() + 0.5, 12, 0.2, 0.3, 0.2, 0.01);
        if (now - p.start() < 40) return;

        ACTIVE.remove(id);
        level.removeBlock(pos, false);
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (bolt != null) {
            bolt.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
            bolt.setVisualOnly(true);
            level.addFreshEntity(bolt);
        }
        HollowEntity boss = HollowMod.STALKER.get().create(level);
        if (boss != null) {
            boss.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0, 0);
            level.addFreshEntity(boss);
            boss.greet();
        }
    }
}
