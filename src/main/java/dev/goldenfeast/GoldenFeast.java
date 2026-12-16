package dev.goldenfeast;

import java.util.Set;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.item.Items;
import net.minecraft.loot.LootPool;
import net.minecraft.loot.LootTable;
import net.minecraft.loot.LootTables;
import net.minecraft.loot.condition.RandomChanceLootCondition;
import net.minecraft.loot.entry.ItemEntry;
import net.minecraft.loot.provider.number.ConstantLootNumberProvider;
import net.minecraft.item.ItemStack;
import net.minecraft.recipe.SpecialCraftingRecipe;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public class GoldenFeast implements ModInitializer {
    public static final String MOD_ID = "goldenfeast";

    /** Chests where golden foods can show up, like enchanted golden apples do in vanilla. */
    private static final Set<RegistryKey<LootTable>> CHESTS = Set.of(
        LootTables.SIMPLE_DUNGEON_CHEST,
        LootTables.ABANDONED_MINESHAFT_CHEST,
        LootTables.DESERT_PYRAMID_CHEST,
        LootTables.JUNGLE_TEMPLE_CHEST,
        LootTables.RUINED_PORTAL_CHEST,
        LootTables.BASTION_TREASURE_CHEST,
        LootTables.ANCIENT_CITY_CHEST,
        LootTables.WOODLAND_MANSION_CHEST
    );

    @Override
    public void onInitialize() {
        GoldenFoods.init();
        InfusedFoods.init();

        // the ore infusion crafting recipe (data/goldenfeast/recipe/infusion.json uses it)
        InfusionRecipe.SERIALIZER = Registry.register(Registries.RECIPE_SERIALIZER,
            Identifier.of(MOD_ID, "infusion"), new SpecialCraftingRecipe.SpecialRecipeSerializer<>(InfusionRecipe::new));

        // our own creative tab with every golden food and every single-ore infusion
        Registry.register(Registries.ITEM_GROUP, Identifier.of(MOD_ID, "golden_feast"), FabricItemGroup.builder()
            .displayName(Text.translatable("itemGroup.goldenfeast"))
            .icon(() -> new ItemStack(GoldenFoods.ENCHANTED.get(0)))
            .entries((context, entries) -> {
                for (Item item : GoldenFoods.ALL) entries.add(item);
                for (ItemStack stack : InfusedFoods.creativeStacks()) entries.add(stack);
            })
            .build());

        // creative tab: right after the vanilla enchanted golden apple
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.FOOD_AND_DRINK).register(entries ->
            entries.addAfter(Items.ENCHANTED_GOLDEN_APPLE, GoldenFoods.ALL.toArray(new Item[0])));

        // chest loot: 20% chance per chest of one golden food, enchanted ones are rare
        LootTableEvents.MODIFY.register((key, table, source, registries) -> {
            if (!source.isBuiltin() || !CHESTS.contains(key)) return;
            LootPool.Builder pool = LootPool.builder()
                .rolls(ConstantLootNumberProvider.create(1.0F))
                .conditionally(RandomChanceLootCondition.builder(0.2F));
            for (Item item : GoldenFoods.GOLDEN) pool.with(ItemEntry.builder(item).weight(12));
            for (Item item : GoldenFoods.ENCHANTED) pool.with(ItemEntry.builder(item).weight(1));
            table.pool(pool);
        });
    }
}
