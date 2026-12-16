package dev.goldenfeast;

import static dev.goldenfeast.GoldenFoods.fx;
import static dev.goldenfeast.GoldenFoods.instant;

import java.util.List;

import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.Item;
import net.minecraft.item.Items;

/**
 * The ores a food can be infused with. Ingot form (8 around a food) makes a normal
 * infused food; block form makes an enchanted one. The color tints the texture.
 */
public enum Material {
    GOLD("gold", Items.GOLD_INGOT, Items.GOLD_BLOCK, 0xFFD94A),
    IRON("iron", Items.IRON_INGOT, Items.IRON_BLOCK, 0xE4E6EA),
    COPPER("copper", Items.COPPER_INGOT, Items.COPPER_BLOCK, 0xF4A070),
    COAL("coal", Items.COAL, Items.COAL_BLOCK, 0x7A7A84),
    REDSTONE("redstone", Items.REDSTONE, Items.REDSTONE_BLOCK, 0xFF4A3C),
    LAPIS("lapis", Items.LAPIS_LAZULI, Items.LAPIS_BLOCK, 0x5C84FF),
    QUARTZ("quartz", Items.QUARTZ, Items.QUARTZ_BLOCK, 0xFFF6EC),
    EMERALD("emerald", Items.EMERALD, Items.EMERALD_BLOCK, 0x5CF58E),
    DIAMOND("diamond", Items.DIAMOND, Items.DIAMOND_BLOCK, 0x8CF6EE),
    NETHERITE("netherite", Items.NETHERITE_INGOT, Items.NETHERITE_BLOCK, 0x9E8A93);

    public final String id;
    public final Item ingot;
    public final Item block;
    public final int color;

    Material(String id, Item ingot, Item block, int color) {
        this.id = id;
        this.ingot = ingot;
        this.block = block;
        this.color = color;
    }

    public static Material byId(String id) {
        for (Material m : values()) if (m.id.equals(id)) return m;
        return null;
    }

    public static Material byIngot(Item item) {
        for (Material m : values()) if (m.ingot == item) return m;
        return null;
    }

    public static Material byBlock(Item item) {
        for (Material m : values()) if (m.block == item) return m;
        return null;
    }

    /** What this material adds to a food. */
    public List<StatusEffectInstance> effects(boolean enchanted) {
        return switch (this) {
            case GOLD -> enchanted
                ? List.of(fx(StatusEffects.ABSORPTION, 120, 3), fx(StatusEffects.REGENERATION, 20, 2))
                : List.of(fx(StatusEffects.ABSORPTION, 60, 1));
            case IRON -> enchanted
                ? List.of(fx(StatusEffects.RESISTANCE, 180, 2))
                : List.of(fx(StatusEffects.RESISTANCE, 60, 1));
            case COPPER -> enchanted
                ? List.of(fx(StatusEffects.HASTE, 180, 2), fx(StatusEffects.SPEED, 120, 2))
                : List.of(fx(StatusEffects.HASTE, 60, 1), fx(StatusEffects.SPEED, 30, 1));
            case COAL -> enchanted
                ? List.of(instant(StatusEffects.SATURATION, 5), fx(StatusEffects.HASTE, 120, 2), fx(StatusEffects.FIRE_RESISTANCE, 60, 1))
                : List.of(instant(StatusEffects.SATURATION, 2), fx(StatusEffects.HASTE, 30, 1));
            case REDSTONE -> enchanted
                ? List.of(fx(StatusEffects.SPEED, 180, 3), fx(StatusEffects.HASTE, 180, 2))
                : List.of(fx(StatusEffects.SPEED, 60, 2));
            case LAPIS -> enchanted
                ? List.of(fx(StatusEffects.WATER_BREATHING, 480, 1), fx(StatusEffects.CONDUIT_POWER, 180, 1), fx(StatusEffects.NIGHT_VISION, 300, 1))
                : List.of(fx(StatusEffects.WATER_BREATHING, 180, 1), fx(StatusEffects.NIGHT_VISION, 60, 1));
            case QUARTZ -> enchanted
                ? List.of(fx(StatusEffects.REGENERATION, 30, 2), fx(StatusEffects.NIGHT_VISION, 480, 1), fx(StatusEffects.JUMP_BOOST, 120, 2))
                : List.of(fx(StatusEffects.REGENERATION, 15, 1), fx(StatusEffects.NIGHT_VISION, 120, 1));
            case EMERALD -> enchanted
                ? List.of(fx(StatusEffects.HERO_OF_THE_VILLAGE, 600, 1), fx(StatusEffects.LUCK, 600, 2))
                : List.of(fx(StatusEffects.LUCK, 180, 1), fx(StatusEffects.HERO_OF_THE_VILLAGE, 60, 1));
            case DIAMOND -> enchanted
                ? List.of(fx(StatusEffects.STRENGTH, 180, 2), fx(StatusEffects.RESISTANCE, 180, 2), fx(StatusEffects.HEALTH_BOOST, 180, 2))
                : List.of(fx(StatusEffects.STRENGTH, 60, 1), fx(StatusEffects.RESISTANCE, 60, 1));
            case NETHERITE -> enchanted
                ? List.of(fx(StatusEffects.FIRE_RESISTANCE, 480, 1), fx(StatusEffects.RESISTANCE, 120, 3), fx(StatusEffects.STRENGTH, 120, 1))
                : List.of(fx(StatusEffects.FIRE_RESISTANCE, 180, 1), fx(StatusEffects.RESISTANCE, 60, 1));
        };
    }

    /** Experience given on eating (lapis is the enchanting ore). */
    public int experience(boolean enchanted) {
        return this == LAPIS ? (enchanted ? 50 : 15) : 0;
    }
}
