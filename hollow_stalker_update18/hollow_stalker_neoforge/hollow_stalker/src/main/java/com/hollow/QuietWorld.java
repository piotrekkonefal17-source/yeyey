package com.hollow;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.monster.Enemy;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;

// An empty world: only this mod's creatures, villagers, iron golems, a few rare animals and the Ender Dragon.
public class QuietWorld {
    private static final int ANIMAL_CHANCE = 15;   // percent of normal animal spawns that stay

    private static boolean ours(Mob mob) {
        return BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).getNamespace().equals(HollowMod.ID);
    }

    private static boolean animal(Mob mob) {
        return (mob instanceof Animal || mob instanceof WaterAnimal) && !(mob instanceof Enemy);
    }

    public static void join(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof Mob mob)) return;
        if (ours(mob) || animal(mob) || mob instanceof EnderDragon) return;
        if (mob instanceof net.minecraft.world.entity.npc.Villager
                || mob instanceof net.minecraft.world.entity.animal.IronGolem) return;
        if (mob.hasCustomName() || mob instanceof OwnableEntity pet && pet.getOwnerUUID() != null) return;
        event.setCanceled(true);
    }

    public static void spawn(FinalizeSpawnEvent event) {
        Mob mob = event.getEntity();
        var type = event.getSpawnType();
        boolean natural = type == MobSpawnType.NATURAL || type == MobSpawnType.CHUNK_GENERATION;
        if (natural && !ours(mob) && animal(mob) && mob.getRandom().nextInt(100) >= ANIMAL_CHANCE) {
            event.setSpawnCancelled(true);
        }
    }
}
