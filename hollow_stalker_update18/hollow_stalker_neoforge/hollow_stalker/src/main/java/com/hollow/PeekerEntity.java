package com.hollow;

import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

// Just a head and neck watching from behind a wall. Gone when you stare or walk up.
public class PeekerEntity extends Entity {
    private static final net.minecraft.network.syncher.EntityDataAccessor<Integer> SIDE =
        SynchedEntityData.defineId(PeekerEntity.class, net.minecraft.network.syncher.EntityDataSerializers.INT);
    UUID watched;

    public net.minecraft.core.Direction openSide() { return net.minecraft.core.Direction.from2DDataValue(entityData.get(SIDE)); }
    void setOpenSide(net.minecraft.core.Direction side) { entityData.set(SIDE, side.get2DDataValue()); }

    public PeekerEntity(EntityType<?> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        var found = watched == null ? null : level().getPlayerByUUID(watched);
        if (!(found instanceof ServerPlayer player) || tickCount > 800) { discard(); return; }
        if (distanceTo(player) < 6) {          // too close: the hallucination starts
            VisionEntity.begin(player, position());
            discard();
        }
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) { builder.define(SIDE, 0); }
    @Override protected void readAdditionalSaveData(CompoundTag tag) {}
    @Override protected void addAdditionalSaveData(CompoundTag tag) {}
    @Override public boolean shouldBeSaved() { return false; }
}
