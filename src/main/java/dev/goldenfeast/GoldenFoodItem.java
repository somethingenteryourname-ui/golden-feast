package dev.goldenfeast;

import org.jetbrains.annotations.Nullable;

import net.minecraft.entity.LivingEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.world.World;

/** A golden food. Effects come from the consumable component; enchanted ones also run a {@link Power}. */
public class GoldenFoodItem extends Item {
    @Nullable
    private final Power power;
    private final boolean enchanted;

    public GoldenFoodItem(Settings settings, @Nullable Power power, boolean enchanted) {
        super(settings);
        this.power = power;
        this.enchanted = enchanted;
    }

    @Override
    public ItemStack finishUsing(ItemStack stack, World world, LivingEntity user) {
        ItemStack result = super.finishUsing(stack, world, user);
        if (world instanceof ServerWorld serverWorld) {
            if (power != null) {
                power.apply(serverWorld, user);
            }
            sparkle(serverWorld, user, enchanted);
        }
        return result;
    }

    /** A little golden shimmer when you finish eating, brighter for enchanted foods. */
    static void sparkle(ServerWorld world, LivingEntity user, boolean enchanted) {
        double x = user.getX(), y = user.getY() + user.getHeight() * 0.6, z = user.getZ();
        world.spawnParticles(ParticleTypes.WAX_ON, x, y, z, enchanted ? 18 : 7, 0.35, 0.45, 0.35, 0.4);
        if (enchanted) {
            world.spawnParticles(ParticleTypes.END_ROD, x, y, z, 6, 0.3, 0.4, 0.3, 0.02);
            world.playSound(null, x, y, z, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 0.9F, 1.3F);
        }
    }
}
