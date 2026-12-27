package com.hollow;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(HollowMod.ID)
public class HollowMod {
    public static final String ID = "hollow";
    static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, ID);
    static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, ID);

    public static final DeferredHolder<EntityType<?>, EntityType<HollowEntity>> STALKER = ENTITIES.register("stalker",
        () -> EntityType.Builder.of(HollowEntity::new, MobCategory.MONSTER).sized(0.7F, 2.1F).clientTrackingRange(10).updateInterval(1).build("stalker"));
    public static final DeferredHolder<SoundEvent, SoundEvent> MUSIC = SOUNDS.register("boss_music",
        () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(ID, "boss_music")));

    static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, ID);
    public static final DeferredHolder<MobEffect, MobEffect> TRICK = EFFECTS.register("trick",
        () -> new MobEffect(MobEffectCategory.HARMFUL, 0) {});

    public static final DeferredHolder<SoundEvent, SoundEvent> MENU_MUSIC = SOUNDS.register("menu_music",
        () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(ID, "menu_music")));

    public static final DeferredHolder<EntityType<?>, EntityType<MimicEntity>> MIMIC = ENTITIES.register("mimic",
        () -> EntityType.Builder.of(MimicEntity::new, MobCategory.MONSTER).sized(0.6F, 1.8F).clientTrackingRange(10).build("mimic"));
    public static final DeferredHolder<MobEffect, MobEffect> FREEZE = EFFECTS.register("freeze",
        () -> new MobEffect(MobEffectCategory.HARMFUL, 0) {});

    public static final DeferredHolder<EntityType<?>, EntityType<PeekerEntity>> PEEKER = ENTITIES.register("peeker",
        () -> EntityType.Builder.<PeekerEntity>of(PeekerEntity::new, MobCategory.MISC).sized(0.6F, 2.2F).clientTrackingRange(8).build("peeker"));

    public static final DeferredHolder<EntityType<?>, EntityType<VisionEntity>> VISION_NPC = ENTITIES.register("vision",
        () -> EntityType.Builder.of(VisionEntity::new, MobCategory.MISC).sized(0.9F, 3.0F).clientTrackingRange(8).build("vision"));
    public static final DeferredHolder<MobEffect, MobEffect> VISION = EFFECTS.register("vision",
        () -> new MobEffect(MobEffectCategory.HARMFUL, 0) {});
    public static final DeferredHolder<SoundEvent, SoundEvent> VISION_IDLE = SOUNDS.register("vision_idle",
        () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(ID, "vision_idle")));

    public static final DeferredHolder<SoundEvent, SoundEvent> GLITCH = SOUNDS.register("glitch",
        () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(ID, "glitch")));

    public static final DeferredHolder<EntityType<?>, EntityType<HunterEntity>> HUNTER = ENTITIES.register("hunter",
        () -> EntityType.Builder.of(HunterEntity::new, MobCategory.MONSTER).sized(0.6F, 1.8F).clientTrackingRange(10).updateInterval(1).build("hunter"));
    public static final DeferredHolder<MobEffect, MobEffect> BLEEDING = EFFECTS.register("bleeding",
        () -> new MobEffect(MobEffectCategory.HARMFUL, 0x8B0000) {});
    public static final DeferredHolder<MobEffect, MobEffect> POSSESSED = EFFECTS.register("possessed",
        () -> new MobEffect(MobEffectCategory.HARMFUL, 0) {});
    public static final DeferredHolder<SoundEvent, SoundEvent> HUNTER_SOUND = SOUNDS.register("hunter",
        () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(ID, "hunter")));

    public HollowMod(IEventBus bus) {
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(QuietWorld::join);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(QuietWorld::spawn);
        bus.addListener((EntityAttributeCreationEvent e) -> e.put(HUNTER.get(), HunterEntity.attributes().build()));
        bus.addListener((net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent e) ->
            e.registrar("1").playToServer(EscapePayload.TYPE, EscapePayload.CODEC, (payload, context) ->
                context.enqueueWork(() -> Possession.press((net.minecraft.server.level.ServerPlayer) context.player()))));
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(Possession::tick);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(HunterSpawner::tick);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(HunterSpawner::commands);
        bus.addListener((EntityAttributeCreationEvent e) -> e.put(VISION_NPC.get(), VisionEntity.attributes().build()));
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(PeekerSpawner::tick);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(PeekerSpawner::commands);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(CaveHaunt::tick);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(CaveHaunt::commands);
        bus.addListener((EntityAttributeCreationEvent e) -> e.put(MIMIC.get(), MimicEntity.attributes().build()));
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(MimicSpawner::tick);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(MimicSpawner::commands);
        EFFECTS.register(bus);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(Trick::tick);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(Trick::commands);
        ENTITIES.register(bus);
        SOUNDS.register(bus);
        bus.addListener((EntityAttributeCreationEvent e) -> e.put(STALKER.get(), HollowEntity.attributes().build()));
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(Ritual::use);
    }
}
