package com.hollow;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WallClimberNavigation;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.ThrownEnderpearl;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public class HollowEntity extends Monster {
    private static final EntityDataAccessor<Integer> PHASE = SynchedEntityData.defineId(HollowEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ARMOR = SynchedEntityData.defineId(HollowEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> INTRO = SynchedEntityData.defineId(HollowEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> EXEC = SynchedEntityData.defineId(HollowEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> CLIMBING = SynchedEntityData.defineId(HollowEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> SLASH = SynchedEntityData.defineId(HollowEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> BLACK = SynchedEntityData.defineId(HollowEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> VICTIM = SynchedEntityData.defineId(HollowEntity.class, EntityDataSerializers.INT);

    private enum Move { NONE, COMBO, BLOCK, BOW, PEARL, MACE }
    private Move move = Move.NONE;
    private int moveTime, cooldown = 40, intro, execution;
    private Vec3 holdSpot = Vec3.ZERO;
    private Vec3 bossStart = Vec3.ZERO, playerStart = Vec3.ZERO, forward = Vec3.ZERO, side = Vec3.ZERO;
    private int greeting, eating, dodgeWait;
    private boolean ate;

    public HollowEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    public void greet() {
        greeting = 50;
        getServer().getPlayerList().broadcastSystemMessage(Component.literal("\u00a7e??? joined the game"), false);
    }

    private int introStart = Integer.MIN_VALUE, execStart = Integer.MIN_VALUE;
    public int introTime() { return introStart == Integer.MIN_VALUE ? -1 : tickCount - introStart; }
    public int execTime() { return execStart == Integer.MIN_VALUE ? -1 : tickCount - execStart; }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide) return;
        int in = entityData.get(INTRO), ex = entityData.get(EXEC);
        if (in < 0) introStart = Integer.MIN_VALUE;
        else if (introStart == Integer.MIN_VALUE) introStart = tickCount - in;
        if (ex < 0) execStart = Integer.MIN_VALUE;
        else if (execStart == Integer.MIN_VALUE) execStart = tickCount - ex;
    }

    private boolean inCutscene() { return intro > 0 || execution > 0; }
    private float lockYaw;
    private double lockX, lockZ;

    // frozen in place and untouchable while an animation plays
    @Override
    protected boolean isImmobile() { return inCutscene() || super.isImmobile(); }

    @Override
    public boolean isPushable() { return !inCutscene() && super.isPushable(); }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        if (inCutscene() && !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) return true;
        return super.isInvulnerableTo(source);
    }

    @Override
    public void knockback(double strength, double x, double z) {
        if (!inCutscene()) super.knockback(strength, x, z);
    }

    public int slash() { return entityData.get(SLASH); }

    @Override
    public boolean onClimbable() { return entityData.get(CLIMBING); }

    @Override
    protected PathNavigation createNavigation(Level level) { return new WallClimberNavigation(this, level); }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes()
            .add(Attributes.MAX_HEALTH, 40).add(Attributes.MOVEMENT_SPEED, 0.31).add(Attributes.STEP_HEIGHT, 1.1).add(Attributes.SAFE_FALL_DISTANCE, 20)
            .add(Attributes.ATTACK_DAMAGE, 9).add(Attributes.ARMOR, 4).add(Attributes.FOLLOW_RANGE, 40)
            .add(Attributes.KNOCKBACK_RESISTANCE, 0.6);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(PHASE, 1);
        builder.define(ARMOR, 0);
        builder.define(BLACK, false);
        builder.define(CLIMBING, false);
        builder.define(SLASH, 0);
        builder.define(INTRO, -1);
        builder.define(EXEC, -1);
        builder.define(VICTIM, -1);
    }

    public int phase() { return entityData.get(PHASE); }
    public int armorStage() { return entityData.get(ARMOR); }
    public boolean blackArmor() { return entityData.get(BLACK); }
    public int victimId() { return entityData.get(VICTIM); }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.3, true));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 24));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false));
    }

    private void hold(ItemStack main) {
        setItemSlot(EquipmentSlot.MAINHAND, main);
        setDropChance(EquipmentSlot.MAINHAND, 0);
    }

    private void sound(SoundEvent s) { playSound(s, 1.5F, 1.0F); }

    private void jumpAt(LivingEntity t, double power, double up) {
        Vec3 d = t.position().subtract(position()).multiply(1, 0, 1).normalize();
        setDeltaMovement(d.x * power, up, d.z * power);
        hurtMarked = true;
    }

    private void strike(LivingEntity t, float damage, double push, double range) {
        entityData.set(SLASH, (slash() + 1) % 3);
        swing(InteractionHand.MAIN_HAND);
        if (distanceTo(t) > range) return;
        t.invulnerableTime = 0;
        if (t.hurt(damageSources().mobAttack(this), damage)) {
            t.knockback(push, getX() - t.getX(), getZ() - t.getZ());
            t.hurtMarked = true;
            sound(SoundEvents.PLAYER_ATTACK_STRONG);
        }
    }

    @Override
    public void aiStep() {
        updateSwingTime();
        super.aiStep();
        if (!(level() instanceof ServerLevel server)) return;
        if (getMainHandItem().isEmpty() && intro == 0) {
            hold(new ItemStack(Items.IRON_SWORD));
            setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
            setDropChance(EquipmentSlot.OFFHAND, 0);
        }
        entityData.set(CLIMBING, horizontalCollision && getTarget() != null && getTarget().getY() > getY() + 1.2);
        if (dodgeWait > 0) dodgeWait--;
        if (greeting > 0 && --greeting == 0) {
            server.getServer().getPlayerList().broadcastSystemMessage(Component.literal("<???> Did you miss me?"), false);
        }
        if (execution > 0) { tickExecution(server); return; }
        if (intro > 0) { tickIntro(server); return; }
        if (phase() == 2 && !blackArmor() && getHealth() <= getMaxHealth() / 2) {
            entityData.set(BLACK, true);
            for (int i = 1; i <= 4; i++) wear(i, true);
            sound(SoundEvents.ARMOR_EQUIP_NETHERITE.value());
        }
        LivingEntity t = getTarget();
        if (t == null || !t.isAlive()) { endMove(); return; }
        if (eating > 0) {
            if (eating % 5 == 0) sound(SoundEvents.GENERIC_EAT);
            if (--eating == 0) { heal(16); hold(new ItemStack(Items.IRON_SWORD)); }
            return;
        }
        if (move != Move.NONE) { tickMove(server, t); return; }
        // like a player: back off and eat one golden apple per phase
        if (!ate && getHealth() < getMaxHealth() * 0.35F) {
            ate = true;
            eating = 30;
            hold(new ItemStack(Items.GOLDEN_APPLE));
            jumpAt(t, -1.0, 0.45);
            return;
        }
        if (t instanceof Player p && !p.isCreative() && !p.isSpectator() && p.getHealth() <= 10 && distanceTo(p) < 4) {
            startExecution(p);
            return;
        }
        if (--cooldown > 0) return;
        boolean rage = phase() == 2;
        Move[] choices;
        if (distanceTo(t) > 8) choices = rage ? new Move[]{Move.BOW, Move.PEARL} : new Move[]{Move.NONE};
        else choices = rage ? new Move[]{Move.COMBO, Move.COMBO, Move.BLOCK, Move.PEARL, Move.MACE}
                            : new Move[]{Move.COMBO, Move.BLOCK};
        move = choices[random.nextInt(choices.length)];
        moveTime = 0;
        cooldown = rage ? 6 : 16;
        if (move != Move.NONE) sound(SoundEvents.WARDEN_HEARTBEAT);
    }

    private void tickMove(ServerLevel server, LivingEntity t) {
        int time = ++moveTime;
        getLookControl().setLookAt(t, 30, 30);
        switch (move) {
            case COMBO -> {
                if (time == 1 || time == 20) jumpAt(t, 0.5, 0.42);
                if (time == 9 || time == 28) strike(t, 8, 0.3, 4);
                if (time >= 40) { strike(t, 11, 1.4, 4); endMove(); }
            }
            case BLOCK -> {
                if (time == 1) startUsingItem(InteractionHand.OFF_HAND);
                getNavigation().stop();
                if (time >= 40) endMove();
            }
            case BOW -> {
                if (time == 1) hold(new ItemStack(Items.BOW));
                getNavigation().stop();
                if (time == 20 || time == 35 || time == 50) {
                    Arrow arrow = new Arrow(server, this, new ItemStack(Items.ARROW), getMainHandItem());
                    double lead = distanceTo(t) / 1.7;
                    double dx = t.getX() + (t.getX() - t.xOld) * lead - getX(), dz = t.getZ() + (t.getZ() - t.zOld) * lead - getZ();
                    double dy = t.getY(0.33) - arrow.getY() + Math.sqrt(dx * dx + dz * dz) * 0.2;
                    arrow.shoot(dx, dy, dz, 1.9F, 1);
                    server.addFreshEntity(arrow);
                    sound(SoundEvents.ARROW_SHOOT);
                }
                if (time >= 55) endMove();
            }
            case PEARL -> {
                if (time == 5) {
                    ThrownEnderpearl pearl = new ThrownEnderpearl(server, this);
                    double dx = t.getX() - getX(), dz = t.getZ() - getZ();
                    pearl.shoot(dx, t.getY() - pearl.getY() + Math.sqrt(dx * dx + dz * dz) * 0.2, dz, 1.3F, 1);
                    server.addFreshEntity(pearl);
                    sound(SoundEvents.ENDER_PEARL_THROW);
                }
                if (time >= 30) endMove();
            }
            case MACE -> {
                if (time == 1) { hold(new ItemStack(Items.MACE)); jumpAt(t, 0.5, 1.1); }
                if (time == 14) jumpAt(t, 0.6, -0.9);
                if (time >= 22) {
                    strike(t, 18, 1.2, 4.5);
                    server.sendParticles(ParticleTypes.EXPLOSION, getX(), getY(), getZ(), 6, 1, 0.2, 1, 0);
                    sound(SoundEvents.MACE_SMASH_GROUND_HEAVY);
                    endMove();
                }
            }
            default -> endMove();
        }
    }

    private void endMove() {
        if (move == Move.NONE) return;
        move = Move.NONE;
        stopUsingItem();
        hold(new ItemStack(Items.IRON_SWORD));
    }

    private void startExecution(Player p) {
        endMove();
        stopUsingItem();
        execution = 110;
        entityData.set(VICTIM, p.getId());
        entityData.set(EXEC, 0);
        bossStart = position();
        forward = p.position().subtract(position()).multiply(1, 0, 1).normalize();
        side = new Vec3(-forward.z, 0, forward.x);
        playerStart = bossStart.add(forward.scale(2.4));
        setNoGravity(true);
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 160, 4, false, false));
        sound(SoundEvents.WARDEN_ROAR);
    }

    private static Vec3 glide(Vec3 a, Vec3 b, int t, int from, int to) {
        double k = Math.min(1, Math.max(0, (t - from) / (double) (to - from)));
        return a.lerp(b, k * k * (3 - 2 * k));
    }

    private void fx(ServerLevel server, net.minecraft.core.particles.ParticleOptions type, Vec3 at, int count, double spread) {
        server.sendParticles(type, at.x, at.y + 1.1, at.z, count, spread, spread, spread, 0.05);
    }

    // slash -> player dodges -> slash -> player blocks -> player fights back -> boss blinks behind -> lift -> finish
    private void tickExecution(ServerLevel server) {
        int t = 110 - --execution;
        getNavigation().stop();
        setDeltaMovement(Vec3.ZERO);
        if (!(server.getEntity(victimId()) instanceof ServerPlayer p) || !p.isAlive()) { stopExecution(); return; }
        entityData.set(EXEC, t);

        Vec3 dodged = playerStart.add(side.scale(1.6));
        Vec3 behind = dodged.add(forward.scale(1.3));
        Vec3 boss = glide(bossStart, bossStart.add(forward.scale(1.0)), t, 6, 14);
        Vec3 victim = glide(playerStart, dodged, t, 10, 17);
        if (t >= 24) boss = glide(bossStart.add(forward.scale(1.0)), dodged.subtract(forward.scale(1.5)), t, 24, 34);
        if (t >= 34) victim = glide(dodged, dodged.add(forward.scale(0.6)), t, 36, 42);
        if (t >= 48) boss = glide(dodged.subtract(forward.scale(1.5)), dodged.subtract(forward.scale(2.8)), t, 52, 58);
        if (t >= 64) boss = behind;
        if (t >= 74) victim = glide(victim, dodged.add(0, 0.8, 0), t, 74, 92);

        if (t == 8 || t == 34) { entityData.set(SLASH, t == 8 ? 0 : 1); swing(InteractionHand.MAIN_HAND); sound(SoundEvents.PLAYER_ATTACK_SWEEP); }
        if (t == 13) { fx(server, ParticleTypes.SWEEP_ATTACK, playerStart, 2, 0.2); fx(server, ParticleTypes.CLOUD, victim, 8, 0.3); }
        if (t == 38) { sound(SoundEvents.SHIELD_BLOCK); fx(server, ParticleTypes.CRIT, victim, 30, 0.3); p.swing(InteractionHand.OFF_HAND, true); }
        if (t == 50) p.swing(InteractionHand.MAIN_HAND, true);
        if (t == 54) sound(SoundEvents.PLAYER_ATTACK_NODAMAGE);
        if (t == 63) { fx(server, ParticleTypes.PORTAL, position(), 60, 0.5); sound(SoundEvents.ENDERMAN_TELEPORT); }
        if (t == 66) { fx(server, ParticleTypes.PORTAL, behind, 60, 0.5); sound(SoundEvents.WARDEN_HEARTBEAT); }
        if (t == 76 || t == 86) sound(SoundEvents.WARDEN_HEARTBEAT);

        Vec3 look = boss.subtract(victim);
        if (look.horizontalDistanceSqr() > 0.01) {
            float yaw = (float) (Math.atan2(look.z, look.x) * 180 / Math.PI) - 90;
            float bossYaw = yaw + 180;
            moveTo(boss.x, boss.y, boss.z, bossYaw, 0);
            setYBodyRot(bossYaw);
            setYHeadRot(bossYaw);
            if (t < 100) p.connection.teleport(victim.x, victim.y, victim.z, yaw, t >= 74 ? 15 : 5);
        }

        if (t == 100) {
            entityData.set(SLASH, 2);
            swing(InteractionHand.MAIN_HAND);
            server.sendParticles(new DustParticleOptions(new Vector3f(0.5F, 0, 0), 1.8F),
                p.getX(), p.getY() + 1.1, p.getZ(), 120, 0.4, 0.5, 0.4, 0);
            sound(SoundEvents.PLAYER_ATTACK_CRIT);
            p.removeEffect(MobEffects.DAMAGE_RESISTANCE);
            p.invulnerableTime = 0;
            p.hurt(damageSources().mobAttack(this), 1000);
        }
        if (execution == 0) stopExecution();
    }

    private void stopExecution() {
        execution = 0;
        cooldown = 40;
        setNoGravity(false);
        entityData.set(VICTIM, -1);
        entityData.set(EXEC, -1);
    }

    private void tickIntro(ServerLevel server) {
        int t = 65 - --intro;
        entityData.set(INTRO, intro > 0 ? t : -1);
        getNavigation().stop();
        setDeltaMovement(0, getDeltaMovement().y, 0);
        setPos(lockX, getY(), lockZ);
        setYRot(lockYaw);
        setYBodyRot(lockYaw);
        setYHeadRot(lockYaw);
        setXRot(0);
        clearFire();
        if (t == 4) sound(SoundEvents.ARMOR_EQUIP_DIAMOND.value());
        if (t == 24) sound(SoundEvents.WARDEN_HEARTBEAT);
        if (t == 42) {                       // draws the bow from behind his back
            hold(new ItemStack(Items.BOW));
            sound(SoundEvents.ARMOR_EQUIP_CHAIN.value());
        }
        if (intro == 0) {                    // go straight into a bow attack
            setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
            setDropChance(EquipmentSlot.OFFHAND, 0);
            move = Move.BOW;
            moveTime = 5;
        }
    }

    private void wear(int stage, boolean netherite) {
        EquipmentSlot slot = switch (stage) {
            case 1 -> EquipmentSlot.FEET;
            case 2 -> EquipmentSlot.LEGS;
            case 3 -> EquipmentSlot.CHEST;
            case 4 -> EquipmentSlot.HEAD;
            default -> null;
        };
        if (slot == null) return;
        var item = switch (stage) {
            case 1 -> netherite ? Items.NETHERITE_BOOTS : Items.DIAMOND_BOOTS;
            case 2 -> netherite ? Items.NETHERITE_LEGGINGS : Items.DIAMOND_LEGGINGS;
            case 3 -> netherite ? Items.NETHERITE_CHESTPLATE : Items.DIAMOND_CHESTPLATE;
            default -> netherite ? Items.NETHERITE_HELMET : Items.DIAMOND_HELMET;
        };
        setItemSlot(slot, new ItemStack(item));
        setDropChance(slot, 0);
    }

    private void startPhaseTwo() {
        entityData.set(PHASE, 2);
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(80);
        setHealth(getMaxHealth());
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.37);
        endMove();
        intro = 65;
        entityData.set(INTRO, 0);
        stopUsingItem();
        hold(ItemStack.EMPTY);                       // empty hands, like the animation
        setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
        getNavigation().stop();
        setDeltaMovement(Vec3.ZERO);
        clearFire();
        lockX = getX();
        lockZ = getZ();
        Player facing = level().getNearestPlayer(this, 40);
        lockYaw = facing == null ? getYRot()
            : (float) (Math.atan2(facing.getZ() - getZ(), facing.getX() - getX()) * 180 / Math.PI) - 90;
        level().getServer().getPlayerList().broadcastSystemMessage(Component.literal("<???> Well time to make this more fun."), false);
        entityData.set(ARMOR, 4);
        for (int i = 1; i <= 4; i++) wear(i, false);
        ate = false;
        eating = 0;
        sound(SoundEvents.WITHER_SPAWN);
        for (Player p : level().players()) {
            if (distanceTo(p) > 40) continue;
            p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 100));
        }
    }

    @Override
    public void die(DamageSource source) {
        if (!level().isClientSide && phase() == 1) {
            startPhaseTwo();
            return;
        }
        super.die(source);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if ((intro > 0 || execution > 0) && source.getEntity() != null) return false;
        if (!level().isClientSide && dodgeWait == 0 && source.getEntity() instanceof LivingEntity attacker
                && random.nextFloat() < (phase() == 2 ? 0.35F : 0.2F)) {
            dodgeWait = 30;
            Vec3 away = position().subtract(attacker.position()).multiply(1, 0, 1).normalize();
            double side = random.nextBoolean() ? 0.8 : -0.8;
            setDeltaMovement(-away.z * side, 0.35, away.x * side);
            hurtMarked = true;
            sound(SoundEvents.PLAYER_ATTACK_SWEEP);
            return false;
        }
        return super.hurt(source, amount);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("HollowPhase", phase());
        tag.putBoolean("HollowBlack", blackArmor());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setNoGravity(false);
        setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        if (tag.getInt("HollowPhase") == 2) {
            entityData.set(PHASE, 2);
            entityData.set(ARMOR, 4);
            entityData.set(BLACK, tag.getBoolean("HollowBlack"));
        }
    }
}
