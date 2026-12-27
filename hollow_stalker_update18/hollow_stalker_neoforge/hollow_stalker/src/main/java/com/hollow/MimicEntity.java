package com.hollow;

import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

// Wears a player's skin and name. Either waits behind you, or runs up pretending to be a player.
public class MimicEntity extends Monster {
    private static final EntityDataAccessor<Optional<UUID>> SKIN =
        SynchedEntityData.defineId(MimicEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    private UUID victim;
    private boolean runner;
    private int age, seen;

    public MimicEntity(EntityType<? extends Monster> type, Level level) { super(type, level); }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 20)
            .add(Attributes.MOVEMENT_SPEED, 0.33).add(Attributes.STEP_HEIGHT, 1.1);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SKIN, Optional.empty());
    }

    public Optional<UUID> skin() { return entityData.get(SKIN); }

    void start(ServerPlayer target, ServerPlayer disguise, boolean run) {
        victim = target.getUUID();
        runner = run;
        entityData.set(SKIN, Optional.of(disguise.getUUID()));
        setCustomName(Component.literal(disguise.getGameProfile().getName()));
        setCustomNameVisible(true);
        if (!run) {
            String name = target.getGameProfile().getName();
            String nick = name.substring(0, Math.min(3, name.length()));
            target.sendSystemMessage(Component.literal("<" + disguise.getGameProfile().getName() + "> Turn around " + nick));
        }
    }

    // true if any part of the body is on the player's screen and not behind a wall
    private boolean seenBy(ServerPlayer player) {
        Vec3 eyes = player.getEyePosition(), look = player.getViewVector(1);
        for (double height : new double[]{0.1, 0.9, 1.7}) {
            Vec3 point = position().add(0, height, 0);
            if (point.subtract(eyes).normalize().dot(look) < 0.62) continue;
            HitResult hit = level().clip(new ClipContext(eyes, point, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, player));
            if (hit.getType() == HitResult.Type.MISS) return true;
        }
        return false;
    }

    private void freeze(ServerPlayer player) {
        player.addEffect(new MobEffectInstance(HollowMod.FREEZE, 140, 0, false, false, false));
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 160, 4, false, false, false));
        player.playNotifySound(SoundEvents.WARDEN_HEARTBEAT, getSoundSource(), 2, 0.7F);
    }

    private void vanish(ServerLevel server) {
        server.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 1, getZ(), 30, 0.3, 0.6, 0.3, 0.02);
        discard();
    }

    @Override
    public void aiStep() {
        updateSwingTime();
        super.aiStep();
        if (!(level() instanceof ServerLevel server)) return;
        ServerPlayer player = victim == null ? null : server.getServer().getPlayerList().getPlayer(victim);
        if (player == null || player.level() != server || !player.isAlive() || ++age > (runner ? 600 : 1200)) {
            discard();
            return;
        }
        getLookControl().setLookAt(player, 90, 90);
        if (!runner) {
            float yaw = (float) (Math.atan2(player.getZ() - getZ(), player.getX() - getX()) * 180 / Math.PI) - 90;
            setYRot(yaw);
            setYBodyRot(yaw);
            setYHeadRot(yaw);
            if (seen > 0 || seenBy(player)) {
                if (seen++ == 0) return;
                if (seen == 4) freeze(player);        // a moment so he is drawn before the freeze
                if (seen >= 8) discard();             // gone when the screen unfreezes
            }
            return;
        }
        getNavigation().moveTo(player, getMainHandItem().isEmpty() ? 1.15 : 1.3);
        if (onGround() && age % 12 == 0 && distanceTo(player) > 3) getJumpControl().jump();
        if (getMainHandItem().isEmpty() && distanceTo(player) < 5) {
            setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
            setDropChance(EquipmentSlot.MAINHAND, 0);
            playSound(SoundEvents.ARMOR_EQUIP_IRON.value(), 2, 0.8F);
        }
        if (!getMainHandItem().isEmpty() && distanceTo(player) < 2.2) {
            swing(InteractionHand.MAIN_HAND);
            if (player.hurt(damageSources().mobAttack(this), 6)) {
                freeze(player);
                vanish(server);
            }
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level() instanceof ServerLevel server && source.getEntity() != null) {
            vanish(server);
            return false;
        }
        return super.hurt(source, amount);
    }

    @Override
    public boolean shouldBeSaved() { return false; }
}
