"""The food list shared by the data generator and the texture generator.

Each entry: (mod id suffix, vanilla item it is made from, vanilla texture name,
English name, tier). Tier "snack" = gold nuggets / gold ingots,
"meal" = gold ingots / gold blocks (like the old enchanted golden apple).
"""

FOODS = [
    ("bread",          "bread",           "bread",           "Bread",            "meal"),
    ("cookie",         "cookie",          "cookie",          "Cookie",           "snack"),
    ("baked_potato",   "baked_potato",    "baked_potato",    "Baked Potato",     "meal"),
    ("beetroot",       "beetroot",        "beetroot",        "Beetroot",         "snack"),
    ("melon_slice",    "melon_slice",     "melon_slice",     "Melon Slice",      "snack"),
    ("sweet_berries",  "sweet_berries",   "sweet_berries",   "Sweet Berries",    "snack"),
    ("glow_berries",   "glow_berries",    "glow_berries",    "Glow Berries",     "snack"),
    ("pumpkin_pie",    "pumpkin_pie",     "pumpkin_pie",     "Pumpkin Pie",      "meal"),
    ("steak",          "cooked_beef",     "cooked_beef",     "Steak",            "meal"),
    ("porkchop",       "cooked_porkchop", "cooked_porkchop", "Porkchop",         "meal"),
    ("chicken",        "cooked_chicken",  "cooked_chicken",  "Chicken",          "meal"),
    ("mutton",         "cooked_mutton",   "cooked_mutton",   "Mutton",           "meal"),
    ("rabbit",         "cooked_rabbit",   "cooked_rabbit",   "Rabbit",           "meal"),
    ("cod",            "cooked_cod",      "cooked_cod",      "Cod",              "meal"),
    ("salmon",         "cooked_salmon",   "cooked_salmon",   "Salmon",           "meal"),
    ("tropical_fish",  "tropical_fish",   "tropical_fish",   "Tropical Fish",    "snack"),
    ("pufferfish",     "pufferfish",      "pufferfish",      "Pufferfish",       "snack"),
    ("dried_kelp",     "dried_kelp",      "dried_kelp",      "Dried Kelp",       "snack"),
    ("chorus_fruit",   "chorus_fruit",    "chorus_fruit",    "Chorus Fruit",     "meal"),
    ("rotten_flesh",   "rotten_flesh",    "rotten_flesh",    "Rotten Flesh",     "snack"),
    ("mushroom_stew",  "mushroom_stew",   "mushroom_stew",   "Mushroom Stew",    "meal"),
    ("beetroot_soup",  "beetroot_soup",   "beetroot_soup",   "Beetroot Soup",    "meal"),
    ("rabbit_stew",    "rabbit_stew",     "rabbit_stew",     "Rabbit Stew",      "meal"),
    ("honey_bottle",   "honey_bottle",    "honey_bottle",    "Honey Bottle",     "meal"),
]

# containers: keep the vanilla container pixels (bowl / glass) and only gild the food
CONTAINER = {
    "mushroom_stew": "bowl",
    "beetroot_soup": "bowl",
    "rabbit_stew": "bowl",
    "honey_bottle": "glass_bottle",
}

POWERS = {
    "scholar": ("Power: Scholar", "Gives you a burst of experience"),
    "shared_feast": ("Power: Shared Feast", "Heals players and tamed pets near you"),
    "revealing_light": ("Power: Revealing Light", "Hostile mobs within 32 blocks glow for 30s"),
    "spike_burst": ("Power: Spike Burst", "Poisons hostile mobs right around you"),
    "ender_blink": ("Power: Ender Blink", "Teleports you where you look (48 blocks)"),
    "purify": ("Power: Purify", "Cures every bad effect"),
}

# foods that can be ore-infused: every food above, plus apple and carrot
# (vanilla already has their golden versions). (id, vanilla texture, English name)
INFUSE_FOODS = [("apple", "apple", "Apple")] + \
    [(s, t, n) for s, _b, t, n, _tier in FOODS[:2]] + [("carrot", "carrot", "Carrot")] + \
    [(s, t, n) for s, _b, t, n, _tier in FOODS[2:]]

# ores, in the same order as Material.java, with their tint colours
MATERIALS = [
    ("gold", "Gold", 0xFFD94A),
    ("iron", "Iron", 0xE4E6EA),
    ("copper", "Copper", 0xF4A070),
    ("coal", "Coal", 0x7A7A84),
    ("redstone", "Redstone", 0xFF4A3C),
    ("lapis", "Lapis", 0x5C84FF),
    ("quartz", "Quartz", 0xFFF6EC),
    ("emerald", "Emerald", 0x5CF58E),
    ("diamond", "Diamond", 0x8CF6EE),
    ("netherite", "Netherite", 0x9E8A93),
]

# texture layers per infused food: one full layer, 2 bands, 3 bands, and the untinted rest
INFUSE_PARTS = ["full", "m2_0", "m2_1", "m3_0", "m3_1", "m3_2", "fixed"]
