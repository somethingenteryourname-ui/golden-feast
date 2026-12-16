package dev.goldenfeast;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ConsumableComponent;
import net.minecraft.component.type.ConsumableComponents;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.item.consume.ApplyEffectsConsumeEffect;
import net.minecraft.item.consume.RemoveEffectsConsumeEffect;
import net.minecraft.item.consume.TeleportRandomlyConsumeEffect;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.entry.RegistryEntryList;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.Rarity;

/**
 * Every golden food in the mod. Each vanilla food gets a golden version and an
 * enchanted golden version (like the golden apple), with its own effects.
 * Enchanted versions also have a special power (see {@link Power}).
 */
public final class GoldenFoods {
    private GoldenFoods() {}

    /** All items in creative-tab order (golden, enchanted, golden, enchanted ...). */
    public static final List<Item> ALL = new ArrayList<>();
    public static final List<Item> GOLDEN = new ArrayList<>();
    public static final List<Item> ENCHANTED = new ArrayList<>();

    private enum Kind { FOOD, STEW, HONEY, CHORUS }

    // ---- small helpers -------------------------------------------------

    /** effect for N seconds at level L (1 = no number, 2 = II ...). */
    private static StatusEffectInstance fx(RegistryEntry<StatusEffect> effect, int seconds, int level) {
        return new StatusEffectInstance(effect, Math.max(1, seconds * 20), level - 1);
    }

    /** instant effects (instant health, saturation). */
    private static StatusEffectInstance instant(RegistryEntry<StatusEffect> effect, int level) {
        return new StatusEffectInstance(effect, 1, level - 1);
    }

    private static List<StatusEffectInstance> of(StatusEffectInstance... e) {
        return List.of(e);
    }

    private static final List<RegistryEntry<StatusEffect>> HARMFUL = List.of(
        StatusEffects.POISON, StatusEffects.WITHER, StatusEffects.HUNGER, StatusEffects.NAUSEA,
        StatusEffects.BLINDNESS, StatusEffects.DARKNESS, StatusEffects.WEAKNESS, StatusEffects.SLOWNESS,
        StatusEffects.MINING_FATIGUE, StatusEffects.LEVITATION, StatusEffects.UNLUCK
    );

    // ---- registration --------------------------------------------------

    public static void init() {
        // id, (vanilla food), nutrition, golden effects, enchanted effects, power, kind

        food("bread", 7,
            of(fx(StatusEffects.REGENERATION, 10, 1), fx(StatusEffects.ABSORPTION, 60, 1), instant(StatusEffects.SATURATION, 2)),
            of(fx(StatusEffects.REGENERATION, 20, 2), fx(StatusEffects.ABSORPTION, 120, 3), fx(StatusEffects.HEALTH_BOOST, 180, 2), instant(StatusEffects.SATURATION, 5)),
            null, Kind.FOOD);

        food("cookie", 4,
            of(fx(StatusEffects.HASTE, 60, 1), fx(StatusEffects.SPEED, 30, 1)),
            of(fx(StatusEffects.HASTE, 180, 3), fx(StatusEffects.SPEED, 60, 2), fx(StatusEffects.LUCK, 300, 1)),
            Power.SCHOLAR, Kind.FOOD);

        // golden carrot already exists in vanilla, so only the enchanted one is added
        enchantedOnly("carrot", 8,
            of(fx(StatusEffects.NIGHT_VISION, 600, 1), fx(StatusEffects.SPEED, 180, 1), fx(StatusEffects.ABSORPTION, 120, 2)),
            null);

        food("baked_potato", 7,
            of(fx(StatusEffects.HEALTH_BOOST, 120, 1), fx(StatusEffects.REGENERATION, 10, 1)),
            of(fx(StatusEffects.HEALTH_BOOST, 300, 4), fx(StatusEffects.REGENERATION, 20, 2), fx(StatusEffects.RESISTANCE, 180, 1)),
            null, Kind.FOOD);

        food("beetroot", 3,
            of(fx(StatusEffects.STRENGTH, 30, 1), fx(StatusEffects.SPEED, 30, 1)),
            of(fx(StatusEffects.STRENGTH, 120, 2), fx(StatusEffects.HASTE, 120, 2), fx(StatusEffects.SPEED, 120, 1)),
            null, Kind.FOOD);

        food("melon_slice", 4,
            of(instant(StatusEffects.INSTANT_HEALTH, 1), fx(StatusEffects.REGENERATION, 8, 1)),
            of(instant(StatusEffects.INSTANT_HEALTH, 2), fx(StatusEffects.REGENERATION, 15, 2)),
            Power.SHARED_FEAST, Kind.FOOD);

        food("sweet_berries", 4,
            of(fx(StatusEffects.SPEED, 45, 2)),
            of(fx(StatusEffects.SPEED, 120, 3), fx(StatusEffects.JUMP_BOOST, 120, 2), fx(StatusEffects.RESISTANCE, 60, 1)),
            null, Kind.FOOD);

        food("glow_berries", 4,
            of(fx(StatusEffects.NIGHT_VISION, 180, 1)),
            of(fx(StatusEffects.NIGHT_VISION, 480, 1), fx(StatusEffects.SPEED, 60, 1)),
            Power.REVEALING_LIGHT, Kind.FOOD);

        food("pumpkin_pie", 10,
            of(fx(StatusEffects.ABSORPTION, 60, 2), fx(StatusEffects.LUCK, 180, 1)),
            of(fx(StatusEffects.HERO_OF_THE_VILLAGE, 600, 1), fx(StatusEffects.ABSORPTION, 120, 4), fx(StatusEffects.LUCK, 600, 1)),
            null, Kind.FOOD);

        food("steak", Items.COOKED_BEEF, 10,
            of(fx(StatusEffects.STRENGTH, 60, 1), fx(StatusEffects.RESISTANCE, 60, 1)),
            of(fx(StatusEffects.STRENGTH, 180, 2), fx(StatusEffects.RESISTANCE, 180, 2), fx(StatusEffects.ABSORPTION, 120, 2)),
            null, Kind.FOOD);

        food("porkchop", Items.COOKED_PORKCHOP, 10,
            of(fx(StatusEffects.ABSORPTION, 120, 2), fx(StatusEffects.REGENERATION, 10, 1)),
            of(fx(StatusEffects.ABSORPTION, 180, 4), fx(StatusEffects.RESISTANCE, 300, 1), fx(StatusEffects.REGENERATION, 20, 2)),
            null, Kind.FOOD);

        food("chicken", Items.COOKED_CHICKEN, 8,
            of(fx(StatusEffects.SLOW_FALLING, 60, 1), fx(StatusEffects.JUMP_BOOST, 60, 1)),
            of(fx(StatusEffects.SLOW_FALLING, 300, 1), fx(StatusEffects.JUMP_BOOST, 180, 3), fx(StatusEffects.SPEED, 180, 1)),
            null, Kind.FOOD);

        food("mutton", Items.COOKED_MUTTON, 8,
            of(fx(StatusEffects.FIRE_RESISTANCE, 120, 1), fx(StatusEffects.RESISTANCE, 30, 1)),
            of(fx(StatusEffects.FIRE_RESISTANCE, 480, 1), fx(StatusEffects.RESISTANCE, 180, 2), fx(StatusEffects.REGENERATION, 30, 1)),
            null, Kind.FOOD);

        food("rabbit", Items.COOKED_RABBIT, 7,
            of(fx(StatusEffects.JUMP_BOOST, 60, 2), fx(StatusEffects.SPEED, 60, 1)),
            of(fx(StatusEffects.JUMP_BOOST, 180, 3), fx(StatusEffects.SPEED, 180, 2), fx(StatusEffects.LUCK, 300, 1)),
            null, Kind.FOOD);

        food("cod", Items.COOKED_COD, 7,
            of(fx(StatusEffects.WATER_BREATHING, 180, 1), fx(StatusEffects.DOLPHINS_GRACE, 30, 1)),
            of(fx(StatusEffects.WATER_BREATHING, 600, 1), fx(StatusEffects.DOLPHINS_GRACE, 120, 1), fx(StatusEffects.CONDUIT_POWER, 180, 1)),
            null, Kind.FOOD);

        food("salmon", Items.COOKED_SALMON, 8,
            of(fx(StatusEffects.DOLPHINS_GRACE, 60, 1), fx(StatusEffects.SPEED, 60, 1)),
            of(fx(StatusEffects.DOLPHINS_GRACE, 180, 1), fx(StatusEffects.CONDUIT_POWER, 300, 1), fx(StatusEffects.NIGHT_VISION, 300, 1)),
            null, Kind.FOOD);

        food("tropical_fish", 3,
            of(fx(StatusEffects.WATER_BREATHING, 120, 1), fx(StatusEffects.LUCK, 120, 1)),
            of(fx(StatusEffects.WATER_BREATHING, 600, 1), fx(StatusEffects.CONDUIT_POWER, 300, 1), fx(StatusEffects.LUCK, 600, 2)),
            null, Kind.FOOD);

        food("pufferfish", 3,
            of(fx(StatusEffects.WATER_BREATHING, 180, 1), fx(StatusEffects.NAUSEA, 5, 1)),
            of(fx(StatusEffects.WATER_BREATHING, 480, 1), fx(StatusEffects.RESISTANCE, 120, 2), fx(StatusEffects.CONDUIT_POWER, 180, 1)),
            Power.SPIKE_BURST, Kind.FOOD);

        food("dried_kelp", 3,
            of(fx(StatusEffects.WATER_BREATHING, 60, 1)),
            of(fx(StatusEffects.WATER_BREATHING, 300, 1), fx(StatusEffects.DOLPHINS_GRACE, 60, 1), fx(StatusEffects.NIGHT_VISION, 300, 1)),
            null, Kind.FOOD);

        food("chorus_fruit", 6,
            of(fx(StatusEffects.SLOW_FALLING, 30, 1)),
            of(fx(StatusEffects.SLOW_FALLING, 30, 1), fx(StatusEffects.RESISTANCE, 10, 1)),
            Power.ENDER_BLINK, Kind.CHORUS);

        food("rotten_flesh", 6,
            of(fx(StatusEffects.STRENGTH, 60, 1)),
            of(fx(StatusEffects.STRENGTH, 120, 2), fx(StatusEffects.RESISTANCE, 120, 1), fx(StatusEffects.REGENERATION, 20, 1)),
            null, Kind.FOOD);

        food("mushroom_stew", 8,
            of(fx(StatusEffects.REGENERATION, 20, 1), instant(StatusEffects.SATURATION, 2)),
            of(fx(StatusEffects.REGENERATION, 30, 2), fx(StatusEffects.HEALTH_BOOST, 300, 2), instant(StatusEffects.SATURATION, 4)),
            null, Kind.STEW);

        food("beetroot_soup", 8,
            of(fx(StatusEffects.STRENGTH, 60, 1), fx(StatusEffects.HASTE, 60, 1)),
            of(fx(StatusEffects.STRENGTH, 180, 2), fx(StatusEffects.HASTE, 180, 2), fx(StatusEffects.RESISTANCE, 180, 1)),
            null, Kind.STEW);

        food("rabbit_stew", 12,
            of(fx(StatusEffects.SPEED, 120, 1), fx(StatusEffects.JUMP_BOOST, 120, 1), instant(StatusEffects.SATURATION, 1)),
            of(fx(StatusEffects.SPEED, 300, 2), fx(StatusEffects.JUMP_BOOST, 300, 3), fx(StatusEffects.HEALTH_BOOST, 300, 2), fx(StatusEffects.LUCK, 300, 1)),
            null, Kind.STEW);

        food("honey_bottle", 8,
            of(fx(StatusEffects.REGENERATION, 10, 1), fx(StatusEffects.ABSORPTION, 60, 1)),
            of(fx(StatusEffects.REGENERATION, 20, 2), fx(StatusEffects.RESISTANCE, 60, 1)),
            Power.PURIFY, Kind.HONEY);
    }

    private static void food(String id, int nutrition, List<StatusEffectInstance> golden,
                             List<StatusEffectInstance> enchanted, Power power, Kind kind) {
        food(id, null, nutrition, golden, enchanted, power, kind);
    }

    private static void food(String id, Item base, int nutrition, List<StatusEffectInstance> golden,
                             List<StatusEffectInstance> enchanted, Power power, Kind kind) {
        Item g = register("golden_" + id, nutrition, golden, null, kind, false);
        Item e = register("enchanted_golden_" + id, nutrition, enchanted, power, kind, true);
        GOLDEN.add(g);
        ENCHANTED.add(e);
        ALL.add(g);
        ALL.add(e);
    }

    private static void enchantedOnly(String id, int nutrition, List<StatusEffectInstance> enchanted, Power power) {
        Item e = register("enchanted_golden_" + id, nutrition, enchanted, power, Kind.FOOD, true);
        ENCHANTED.add(e);
        ALL.add(e);
    }

    private static Item register(String name, int nutrition, List<StatusEffectInstance> effects,
                                 Power power, Kind kind, boolean enchanted) {
        RegistryKey<Item> key = RegistryKey.of(RegistryKeys.ITEM, Identifier.of(GoldenFeast.MOD_ID, name));

        FoodComponent food = new FoodComponent.Builder()
            .nutrition(nutrition)
            .saturationModifier(1.2F)
            .alwaysEdible()
            .build();

        ConsumableComponent.Builder use = kind == Kind.HONEY
            ? ConsumableComponents.drink().consumeSeconds(2.0F).sound(SoundEvents.ITEM_HONEY_BOTTLE_DRINK)
            : ConsumableComponents.food();
        if (!effects.isEmpty()) {
            use.consumeEffect(new ApplyEffectsConsumeEffect(effects));
        }

        // a few foods also take bad effects away
        if (kind == Kind.HONEY) {
            use.consumeEffect(enchanted
                ? new RemoveEffectsConsumeEffect(RegistryEntryList.of(HARMFUL))
                : new RemoveEffectsConsumeEffect(StatusEffects.POISON));
        }
        if (name.endsWith("rotten_flesh")) {
            use.consumeEffect(new RemoveEffectsConsumeEffect(enchanted
                ? RegistryEntryList.of(List.of(StatusEffects.HUNGER, StatusEffects.POISON, StatusEffects.WEAKNESS))
                : RegistryEntryList.of(List.of(StatusEffects.HUNGER))));
        }
        if (name.endsWith("pufferfish") && enchanted) {
            use.consumeEffect(new RemoveEffectsConsumeEffect(StatusEffects.POISON));
        }
        // the golden chorus fruit still teleports you randomly, like the normal one
        if (kind == Kind.CHORUS && !enchanted) {
            use.consumeEffect(new TeleportRandomlyConsumeEffect());
        }

        Item.Settings settings = new Item.Settings()
            .registryKey(key)
            .food(food, use.build())
            .component(DataComponentTypes.LORE, buildLore(effects, power, kind, enchanted));

        switch (kind) {
            case STEW -> settings.maxCount(1).useRemainder(Items.BOWL);
            case HONEY -> settings.recipeRemainder(Items.GLASS_BOTTLE).useRemainder(Items.GLASS_BOTTLE).maxCount(16);
            default -> { }
        }

        if (enchanted) {
            settings.rarity(Rarity.RARE).component(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true);
        }

        return Registry.register(Registries.ITEM, key, new GoldenFoodItem(settings, power, enchanted));
    }

    // ---- tooltip -------------------------------------------------------

    /** Tooltip lines that look like the vanilla potion tooltip. */
    private static LoreComponent buildLore(List<StatusEffectInstance> effects, Power power, Kind kind, boolean enchanted) {
        List<Text> lines = new ArrayList<>();
        lines.add(Text.translatable("tooltip.goldenfeast.when_eaten")
            .styled(s -> s.withItalic(false).withColor(Formatting.GRAY)));

        for (StatusEffectInstance inst : effects) {
            StatusEffect type = inst.getEffectType().value();
            MutableText line = Text.translatable(type.getTranslationKey());
            if (inst.getAmplifier() > 0) {
                line = Text.translatable("potion.withAmplifier", line,
                    Text.translatable("potion.potency." + inst.getAmplifier()));
            }
            if (!type.isInstant() && inst.getDuration() > 20) {
                line = Text.translatable("potion.withDuration", line, Text.literal(time(inst.getDuration())));
            }
            Formatting color = type.getCategory().getFormatting();
            lines.add(line.styled(s -> s.withItalic(false).withColor(color)));
        }

        if (kind == Kind.HONEY) {
            lines.add(Text.translatable(enchanted ? "tooltip.goldenfeast.cures_all" : "tooltip.goldenfeast.cures_poison")
                .styled(s -> s.withItalic(false).withColor(Formatting.BLUE)));
        }
        if (kind == Kind.CHORUS && !enchanted) {
            lines.add(Text.translatable("tooltip.goldenfeast.random_teleport")
                .styled(s -> s.withItalic(false).withColor(Formatting.BLUE)));
        }

        if (power != null) {
            lines.add(Text.empty());
            lines.add(Text.translatable("power.goldenfeast." + power.id())
                .styled(s -> s.withItalic(false).withColor(Formatting.GOLD)));
            lines.add(Text.translatable("power.goldenfeast." + power.id() + ".desc")
                .styled(s -> s.withItalic(true).withColor(Formatting.YELLOW)));
        }
        return new LoreComponent(lines);
    }

    private static String time(int ticks) {
        int total = ticks / 20;
        return String.format("%d:%02d", total / 60, total % 60);
    }
}
