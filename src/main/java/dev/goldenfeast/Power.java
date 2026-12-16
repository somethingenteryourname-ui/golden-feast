package dev.goldenfeast;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/** Special powers that only the enchanted golden foods have. Runs on the server. */
public enum Power {
    /** Enchanted Golden Cookie: a burst of experience. */
    SCHOLAR("scholar") {
        @Override
        void apply(ServerWorld world, LivingEntity user) {
            if (user instanceof PlayerEntity player) {
                player.addExperience(40);
            }
            world.playSound(null, user.getX(), user.getY(), user.getZ(),
                SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, SoundCategory.PLAYERS, 0.8F, 0.9F);
        }
    },

    /** Enchanted Golden Melon Slice: heals players and tamed pets around you. */
    SHARED_FEAST("shared_feast") {
        @Override
        void apply(ServerWorld world, LivingEntity user) {
            for (LivingEntity e : world.getEntitiesByClass(LivingEntity.class, user.getBoundingBox().expand(8.0), Entity::isAlive)) {
                if (e == user) continue;
                boolean friend = e instanceof PlayerEntity || (e instanceof TameableEntity t && t.isTamed());
                if (!friend) continue;
                e.heal(6.0F);
                e.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 200, 0), user);
                world.spawnParticles(ParticleTypes.HEART, e.getX(), e.getY() + e.getHeight() + 0.3, e.getZ(), 4, 0.3, 0.2, 0.3, 0.0);
            }
        }
    },

    /** Enchanted Golden Glow Berries: every hostile mob nearby glows through walls. */
    REVEALING_LIGHT("revealing_light") {
        @Override
        void apply(ServerWorld world, LivingEntity user) {
            for (HostileEntity mob : world.getEntitiesByClass(HostileEntity.class, user.getBoundingBox().expand(32.0), Entity::isAlive)) {
                mob.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING, 600, 0), user);
            }
            world.playSound(null, user.getX(), user.getY(), user.getZ(),
                SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 1.0F, 0.7F);
        }
    },

    /** Enchanted Golden Pufferfish: spikes poison the hostile mobs right around you. */
    SPIKE_BURST("spike_burst") {
        @Override
        void apply(ServerWorld world, LivingEntity user) {
            for (HostileEntity mob : world.getEntitiesByClass(HostileEntity.class, user.getBoundingBox().expand(6.0), Entity::isAlive)) {
                mob.addStatusEffect(new StatusEffectInstance(StatusEffects.POISON, 160, 1), user);
            }
            world.playSound(null, user.getX(), user.getY(), user.getZ(),
                SoundEvents.ENTITY_PUFFER_FISH_BLOW_UP, SoundCategory.PLAYERS, 1.0F, 1.0F);
            world.spawnParticles(ParticleTypes.CRIT, user.getX(), user.getY() + 1.0, user.getZ(), 40, 2.5, 0.8, 2.5, 0.2);
        }
    },

    /** Enchanted Golden Chorus Fruit: teleports you to where you are looking (up to 48 blocks). */
    ENDER_BLINK("ender_blink") {
        @Override
        void apply(ServerWorld world, LivingEntity user) {
            Vec3d from = user.getEntityPos();
            HitResult hit = user.raycast(48.0, 1.0F, false);
            Vec3d target;
            if (hit instanceof BlockHitResult bhr && hit.getType() == HitResult.Type.BLOCK) {
                BlockPos pos = bhr.getBlockPos().offset(bhr.getSide());
                target = Vec3d.ofBottomCenter(pos);
            } else {
                target = hit.getPos();
            }

            boolean moved = user.teleport(target.x, target.y, target.z, true)
                || user.teleport(target.x, target.y + 1.0, target.z, true);
            if (moved) {
                user.onLanding();
                world.playSound(null, from.x, from.y, from.z, SoundEvents.ITEM_CHORUS_FRUIT_TELEPORT, SoundCategory.PLAYERS, 1.0F, 1.0F);
                world.playSound(null, user.getX(), user.getY(), user.getZ(), SoundEvents.ENTITY_ENDERMAN_TELEPORT, SoundCategory.PLAYERS, 1.0F, 1.2F);
                world.spawnParticles(ParticleTypes.PORTAL, from.x, from.y + 1.0, from.z, 40, 0.4, 0.8, 0.4, 0.3);
            }
        }
    },

    /** Enchanted Golden Honey Bottle: cures every bad effect (the cure itself is in the consumable). */
    PURIFY("purify") {
        @Override
        void apply(ServerWorld world, LivingEntity user) {
            world.spawnParticles(ParticleTypes.WAX_OFF, user.getX(), user.getY() + 1.0, user.getZ(), 15, 0.4, 0.5, 0.4, 0.5);
        }
    };

    private final String id;

    Power(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    abstract void apply(ServerWorld world, LivingEntity user);
}
