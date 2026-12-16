package dev.goldenfeast;

import java.util.Set;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.World;

/** An ore-infused food. Its effects are on the stack; this adds powers and experience. */
public class InfusedFoodItem extends Item {
    private final GoldenFoods.FoodDef def;

    public InfusedFoodItem(Settings settings, GoldenFoods.FoodDef def) {
        super(settings);
        this.def = def;
    }

    @Override
    public ItemStack finishUsing(ItemStack stack, World world, LivingEntity user) {
        // read before eating, since eating can shrink the stack to nothing
        Set<Material> mats = InfusedFoods.materials(stack);
        boolean enchanted = InfusedFoods.enchanted(stack);

        ItemStack result = super.finishUsing(stack, world, user);
        if (world instanceof ServerWorld serverWorld) {
            if (enchanted && def.power() != null) {
                def.power().apply(serverWorld, user);
            }
            int xp = mats.stream().mapToInt(m -> m.experience(enchanted)).sum();
            if (xp > 0 && user instanceof PlayerEntity player) {
                player.addExperience(xp);
            }
            GoldenFoodItem.sparkle(serverWorld, user, enchanted);
        }
        return result;
    }
}
