package dev.goldenfeast;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.jetbrains.annotations.Nullable;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.CustomModelDataComponent;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.Rarity;

/**
 * Ore-infused foods. There is one item per food ("infused_steak"); which ores it has
 * (1 to 3, any mix) and whether it is enchanted are stored on the stack, and the
 * name, effects, tooltip and texture colors are all built from that.
 */
public final class InfusedFoods {
    private InfusedFoods() {}

    public static final int MAX_MATERIALS = 3;
    private static final String KEY_MATS = "goldenfeast_materials";
    private static final String KEY_ENCH = "goldenfeast_enchanted";

    /** food id -> infused item */
    public static final Map<String, Item> ITEMS = new LinkedHashMap<>();

    /** What a stack is, for the infusion recipe. */
    public record Info(GoldenFoods.FoodDef def, Set<Material> materials, boolean enchanted) {}

    public static void init() {
        for (GoldenFoods.FoodDef def : GoldenFoods.DEFS.values()) {
            String name = "infused_" + def.id();
            RegistryKey<Item> key = RegistryKey.of(RegistryKeys.ITEM, Identifier.of(GoldenFeast.MOD_ID, name));
            Item.Settings settings = new Item.Settings()
                .registryKey(key)
                .food(food(def, 0), GoldenFoods.consumable(def.id(), def.kind(), List.of(), false));
            switch (def.kind()) {
                case STEW -> settings.maxCount(1).useRemainder(Items.BOWL);
                case HONEY -> settings.recipeRemainder(Items.GLASS_BOTTLE).useRemainder(Items.GLASS_BOTTLE).maxCount(16);
                default -> { }
            }
            ITEMS.put(def.id(), Registry.register(Registries.ITEM, key, new InfusedFoodItem(settings, def)));
        }
    }

    private static FoodComponent food(GoldenFoods.FoodDef def, int materials) {
        return new FoodComponent.Builder()
            .nutrition(def.nutrition() + materials)
            .saturationModifier(1.2F)
            .alwaysEdible()
            .build();
    }

    // ---- reading stacks ------------------------------------------------

    /** Works for plain vanilla foods, golden foods and infused foods. Null if the stack isn't a food we know. */
    @Nullable
    public static Info info(ItemStack stack) {
        for (GoldenFoods.FoodDef def : GoldenFoods.DEFS.values()) {
            if (stack.isOf(def.base())) return new Info(def, EnumSet.noneOf(Material.class), false);
            if (stack.isOf(def.goldenItem())) return new Info(def, EnumSet.of(Material.GOLD), false);
            if (stack.isOf(def.enchantedItem())) return new Info(def, EnumSet.of(Material.GOLD), true);
            if (stack.isOf(ITEMS.get(def.id()))) {
                return new Info(def, materials(stack), enchanted(stack));
            }
        }
        return null;
    }

    public static Set<Material> materials(ItemStack stack) {
        Set<Material> set = EnumSet.noneOf(Material.class);
        NbtComponent data = stack.get(DataComponentTypes.CUSTOM_DATA);
        if (data == null) return set;
        String list = data.copyNbt().getString(KEY_MATS, "");
        for (String id : list.split(",")) {
            Material m = Material.byId(id);
            if (m != null) set.add(m);
        }
        return set;
    }

    public static boolean enchanted(ItemStack stack) {
        NbtComponent data = stack.get(DataComponentTypes.CUSTOM_DATA);
        return data != null && data.copyNbt().getBoolean(KEY_ENCH, false);
    }

    // ---- making stacks -------------------------------------------------

    /** Builds the finished stack: name, effects, tooltip, glint and texture colors. */
    public static ItemStack create(GoldenFoods.FoodDef def, Set<Material> materials, boolean enchanted) {
        List<Material> mats = new ArrayList<>(EnumSet.copyOf(materials)); // fixed order
        ItemStack stack = new ItemStack(ITEMS.get(def.id()));

        NbtCompound nbt = new NbtCompound();
        nbt.putString(KEY_MATS, String.join(",", mats.stream().map(m -> m.id).toList()));
        nbt.putBoolean(KEY_ENCH, enchanted);
        stack.set(DataComponentTypes.CUSTOM_DATA, NbtComponent.of(nbt));

        // name: "Diamond-Redstone Steak" / "Enchanted Diamond-Redstone Steak"
        MutableText matNames = Text.empty();
        for (int i = 0; i < mats.size(); i++) {
            if (i > 0) matNames.append("-");
            matNames.append(Text.translatable("material.goldenfeast." + mats.get(i).id));
        }
        stack.set(DataComponentTypes.ITEM_NAME, Text.translatable(
            enchanted ? "name.goldenfeast.infused_enchanted" : "name.goldenfeast.infused",
            matNames, Text.translatable("food.goldenfeast." + def.id())));

        List<StatusEffectInstance> effects = effects(def, mats, enchanted);
        stack.set(DataComponentTypes.FOOD, food(def, mats.size()));
        stack.set(DataComponentTypes.CONSUMABLE, GoldenFoods.consumable(def.id(), def.kind(), effects, enchanted));

        LoreComponent lore = GoldenFoods.buildLore(effects, enchanted ? def.power() : null, def.kind(), enchanted);
        int xp = mats.stream().mapToInt(m -> m.experience(enchanted)).sum();
        if (xp > 0) {
            lore = lore.with(Text.translatable("tooltip.goldenfeast.experience", xp)
                .styled(s -> s.withItalic(false).withColor(Formatting.GREEN)));
        }
        if (mats.size() == MAX_MATERIALS) {
            lore = lore.with(Text.translatable("tooltip.goldenfeast.alloy")
                .styled(s -> s.withItalic(false).withColor(Formatting.LIGHT_PURPLE)));
        }
        stack.set(DataComponentTypes.LORE, lore);

        // texture: how many color bands, and the color of each
        stack.set(DataComponentTypes.CUSTOM_MODEL_DATA, new CustomModelDataComponent(
            List.of(), List.of(), List.of(String.valueOf(mats.size())),
            mats.stream().map(m -> m.color).toList()));

        if (enchanted) {
            stack.set(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true);
            stack.set(DataComponentTypes.RARITY, mats.size() >= 2 ? Rarity.EPIC : Rarity.RARE);
        } else {
            stack.set(DataComponentTypes.RARITY, mats.size() >= 2 ? Rarity.RARE : Rarity.UNCOMMON);
        }
        return stack;
    }

    /**
     * The food's own effects plus every ore's. When two sources give the same effect it
     * gets one level stronger and keeps the longest time. A full 3-ore alloy also adds
     * Health Boost.
     */
    static List<StatusEffectInstance> effects(GoldenFoods.FoodDef def, List<Material> mats, boolean enchanted) {
        List<StatusEffectInstance> all = new ArrayList<>(enchanted ? def.enchanted() : def.golden());
        for (Material m : mats) all.addAll(m.effects(enchanted));
        if (mats.size() == MAX_MATERIALS) {
            all.add(GoldenFoods.fx(StatusEffects.HEALTH_BOOST, enchanted ? 300 : 120, enchanted ? 3 : 1));
        }

        Map<RegistryEntry<StatusEffect>, int[]> merged = new LinkedHashMap<>(); // {amplifier, duration, sources}
        for (StatusEffectInstance e : all) {
            int[] cur = merged.get(e.getEffectType());
            if (cur == null) {
                merged.put(e.getEffectType(), new int[] {e.getAmplifier(), e.getDuration(), 1});
            } else {
                cur[0] = Math.max(cur[0], e.getAmplifier());
                cur[1] = Math.max(cur[1], e.getDuration());
                cur[2]++;
            }
        }

        List<StatusEffectInstance> out = new ArrayList<>();
        for (var entry : merged.entrySet()) {
            int[] v = entry.getValue();
            int amp = v[0] + (v[2] > 1 ? 1 : 0);
            int cap = entry.getKey() == StatusEffects.RESISTANCE ? 2 : 4; // Resistance V would make you immune
            out.add(new StatusEffectInstance(entry.getKey(), v[1], Math.min(amp, cap)));
        }
        return out;
    }

    /** Creative tab entries: every food with every single ore, normal and enchanted. */
    public static List<ItemStack> creativeStacks() {
        List<ItemStack> list = new ArrayList<>();
        for (GoldenFoods.FoodDef def : GoldenFoods.DEFS.values()) {
            for (Material m : Material.values()) {
                if (m == Material.GOLD) continue; // the golden ones are their own items
                list.add(create(def, EnumSet.of(m), false));
                list.add(create(def, EnumSet.of(m), true));
            }
        }
        return list;
    }
}
