package com.hollow;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

// One half arm. First hit: bleeding. Hit again while bleeding: he goes inside you.
public class HunterEntity extends Monster {
    private static final EntityDataAccessor<Boolean> DYING =
        SynchedEntityData.defineId(HunterEntity.class, EntityDataSerializers.BOOLEAN);
    private int dyingTime;

    public HunterEntity(EntityType<? extends Monster> type, Level level) { super(type, level); }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 40).add(Attributes.ATTACK_DAMAGE, 3)
            .add(Attributes.MOVEMENT_SPEED, 0.29).add(Attributes.FOLLOW_RANGE, 48).add(Attributes.STEP_HEIGHT, 1.1);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DYING, false);
    }

    public boolean dying() { return entityData.get(DYING); }
    void startDying() { entityData.set(DYING, true); }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.1, true));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.7));
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, false));
    }

    @Override
    protected boolean isImmobile() { return dying() || super.isImmobile(); }

    @Override
    public boolean doHurtTarget(Entity target) {
        if (dying()) return false;
        if (!(target instanceof ServerPlayer player) || player.hasEffect(HollowMod.POSSESSED)) return false;
        boolean wasBleeding = player.hasEffect(HollowMod.BLEEDING);
        if (!super.doHurtTarget(target) || !player.isAlive()) return true;
        if (wasBleeding) {
            Possession.start(player);
            discard();                       // he is inside the body now
        } else {
            player.addEffect(new MobEffectInstance(HollowMod.BLEEDING, 600));
        }
        return true;
    }

    @Override
    public void aiStep() {
        updateSwingTime();
        super.aiStep();
        if (level().isClientSide) return;
        if (dying() && ++dyingTime > 50) discard();
        else if (!dying() && level().isDay() && tickCount % 40 == 0) discard();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return !dying() && super.hurt(source, amount);
    }
}
