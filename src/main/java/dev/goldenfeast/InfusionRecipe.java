package dev.goldenfeast;

import java.util.EnumSet;
import java.util.Set;

import org.jetbrains.annotations.Nullable;

import net.minecraft.item.ItemStack;
import net.minecraft.recipe.RecipeSerializer;
import net.minecraft.recipe.SpecialCraftingRecipe;
import net.minecraft.recipe.book.CraftingRecipeCategory;
import net.minecraft.recipe.input.CraftingRecipeInput;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.world.World;

/**
 * Food in the middle, 8 ores around it.
 * <ul>
 *   <li>Ingots / gems / dust around it: infuses the food with those ores (normal).</li>
 *   <li>Ore blocks around it: infuses and enchants it.</li>
 *   <li>The 8 can be any mix of ores, and an infused food can be infused again,
 *       up to 3 different ores in total.</li>
 * </ul>
 * Pure gold is left to the normal golden-food recipes.
 */
public class InfusionRecipe extends SpecialCraftingRecipe {
    public static RecipeSerializer<InfusionRecipe> SERIALIZER;

    public InfusionRecipe(CraftingRecipeCategory category) {
        super(category);
    }

    private record Result(GoldenFoods.FoodDef def, Set<Material> materials, boolean enchanted) {}

    @Nullable
    private static Result compute(CraftingRecipeInput input) {
        if (input.getWidth() != 3 || input.getHeight() != 3) return null;

        InfusedFoods.Info center = InfusedFoods.info(input.getStackInSlot(4));
        if (center == null || center.enchanted()) return null;

        Set<Material> ring = EnumSet.noneOf(Material.class);
        Boolean blocks = null;
        for (int i = 0; i < 9; i++) {
            if (i == 4) continue;
            ItemStack s = input.getStackInSlot(i);
            if (s.isEmpty()) return null;
            Material ingot = Material.byIngot(s.getItem());
            Material block = Material.byBlock(s.getItem());
            boolean isBlock = block != null;
            if (ingot == null && block == null) return null;
            if (blocks != null && blocks != isBlock) return null; // don't mix ingots and blocks
            blocks = isBlock;
            ring.add(isBlock ? block : ingot);
        }

        Set<Material> mats = EnumSet.noneOf(Material.class);
        mats.addAll(center.materials());
        mats.addAll(ring);
        if (mats.size() > InfusedFoods.MAX_MATERIALS) return null;
        if (mats.equals(EnumSet.of(Material.GOLD))) return null; // golden foods have their own recipes
        if (!blocks && mats.equals(center.materials())) return null; // nothing new added

        return new Result(center.def(), mats, blocks);
    }

    @Override
    public boolean matches(CraftingRecipeInput input, World world) {
        return compute(input) != null;
    }

    @Override
    public ItemStack craft(CraftingRecipeInput input, RegistryWrapper.WrapperLookup registries) {
        Result r = compute(input);
        return r == null ? ItemStack.EMPTY : InfusedFoods.create(r.def(), r.materials(), r.enchanted());
    }

    @Override
    public RecipeSerializer<InfusionRecipe> getSerializer() {
        return SERIALIZER;
    }
}
