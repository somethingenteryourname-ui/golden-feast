"""Writes recipes, recipe-unlock advancements, item models and the English names.

Run from the repo root:  python3 tools/gen_data.py
"""
import json
import os
import re
import sys

sys.path.insert(0, os.path.dirname(__file__))
from foods import FOODS, POWERS, INFUSE_FOODS, MATERIALS, INFUSE_PARTS  # noqa: E402

NS = "goldenfeast"
RES = "src/main/resources"
ASSETS = f"{RES}/assets/{NS}"
DATA = f"{RES}/data/{NS}"

GOLD = {"snack": ("minecraft:gold_nugget", "minecraft:gold_ingot"),
        "meal": ("minecraft:gold_ingot", "minecraft:gold_block")}


def write(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w") as f:
        json.dump(obj, f, indent=2)
        f.write("\n")


def recipe(result, center, ring):
    return {
        "type": "minecraft:crafting_shaped",
        "category": "misc",
        "pattern": ["###", "#X#", "###"],
        "key": {"#": ring, "X": center},
        "result": {"id": result, "count": 1},
    }


def unlock(recipe_id, item):
    return {
        "parent": "minecraft:recipes/root",
        "criteria": {
            "has_item": {"trigger": "minecraft:inventory_changed",
                         "conditions": {"items": [{"items": item}]}},
            "has_the_recipe": {"trigger": "minecraft:recipe_unlocked",
                               "conditions": {"recipe": recipe_id}},
        },
        "requirements": [["has_item", "has_the_recipe"]],
        "rewards": {"recipes": [recipe_id]},
    }


def model_def(model):
    return {"model": {"type": "minecraft:model", "model": model}}


def add(lang, name, golden_id, base_item, center_for_enchanted, tier, model, enchanted_only=False):
    ring_g, ring_e = GOLD[tier]
    if not enchanted_only:
        rid = f"{NS}:{golden_id}"
        write(f"{DATA}/recipe/{golden_id}.json", recipe(rid, f"minecraft:{base_item}", ring_g))
        write(f"{DATA}/advancement/recipes/food/{golden_id}.json", unlock(rid, f"minecraft:{base_item}"))
        write(f"{ASSETS}/items/{golden_id}.json", model_def(model))
        lang[f"item.{NS}.{golden_id}"] = f"Golden {name}"
    eid = "enchanted_" + golden_id
    rid = f"{NS}:{eid}"
    write(f"{DATA}/recipe/{eid}.json", recipe(rid, center_for_enchanted, ring_e))
    write(f"{DATA}/advancement/recipes/food/{eid}.json", unlock(rid, center_for_enchanted))
    write(f"{ASSETS}/items/{eid}.json", model_def(model))
    lang[f"item.{NS}.{eid}"] = f"Enchanted Golden {name}"


def main():
    lang = {}
    for suffix, base, _tex, name, tier in FOODS:
        gid = "golden_" + suffix
        model = f"{NS}:item/{gid}"
        write(f"{ASSETS}/models/item/{gid}.json",
              {"parent": "minecraft:item/generated", "textures": {"layer0": model}})
        add(lang, name, gid, base, f"{NS}:{gid}", tier, model)

    # vanilla already has the golden carrot; we only add the enchanted one (same look + glint)
    add(lang, "Carrot", "golden_carrot", "carrot", "minecraft:golden_carrot", "snack",
        "minecraft:item/golden_carrot", enchanted_only=True)

    lang["tooltip.goldenfeast.when_eaten"] = "When Eaten:"
    lang["tooltip.goldenfeast.cures_poison"] = "Cures Poison"
    lang["tooltip.goldenfeast.cures_all"] = "Cures all bad effects"
    lang["tooltip.goldenfeast.random_teleport"] = "Teleports you randomly"
    for pid, (title, desc) in POWERS.items():
        lang[f"power.{NS}.{pid}"] = title
        lang[f"power.{NS}.{pid}.desc"] = desc
    # ---- ore infusions ----
    write(f"{DATA}/recipe/infusion.json", {"type": f"{NS}:infusion", "category": "misc"})
    for fid, _tex, name in INFUSE_FOODS:
        for part in INFUSE_PARTS:
            write(f"{ASSETS}/models/item/infused/{fid}_{part}.json",
                  {"parent": "minecraft:item/generated",
                   "textures": {"layer0": f"{NS}:item/infused/{fid}_{part}"}})

        def tinted(part, i):
            return {"type": "minecraft:model", "model": f"{NS}:item/infused/{fid}_{part}",
                    "tints": [{"type": "minecraft:custom_model_data", "index": i, "default": 0xFFFFFF}]}
        fixed = {"type": "minecraft:model", "model": f"{NS}:item/infused/{fid}_fixed"}
        one = {"type": "minecraft:composite", "models": [tinted("full", 0), fixed]}
        two = {"type": "minecraft:composite", "models": [tinted("m2_0", 0), tinted("m2_1", 1), fixed]}
        three = {"type": "minecraft:composite",
                 "models": [tinted("m3_0", 0), tinted("m3_1", 1), tinted("m3_2", 2), fixed]}
        write(f"{ASSETS}/items/infused_{fid}.json", {"model": {
            "type": "minecraft:select", "property": "minecraft:custom_model_data", "index": 0,
            "cases": [{"when": "2", "model": two}, {"when": "3", "model": three}],
            "fallback": one}})
        lang[f"item.{NS}.infused_{fid}"] = f"Infused {name}"
        lang[f"food.{NS}.{fid}"] = name
    for mid, mname, _c in MATERIALS:
        lang[f"material.{NS}.{mid}"] = mname
    lang[f"name.{NS}.infused"] = "%s %s"
    lang[f"name.{NS}.infused_enchanted"] = "Enchanted %s %s"
    lang[f"tooltip.{NS}.experience"] = "+%s Experience"
    lang[f"tooltip.{NS}.alloy"] = "Triple alloy bonus"
    lang[f"itemGroup.{NS}"] = "Golden Feast"

    write(f"{ASSETS}/lang/en_us.json", lang)

    # sanity check: every item the Java code registers has a name, model and recipe
    java = open("src/main/java/dev/goldenfeast/GoldenFoods.java").read()
    ids = set(re.findall(r'(?:food|enchantedOnly)\("([a-z_]+)"', java))
    expected = {s for s, *_ in FOODS} | {"carrot"}
    if ids != expected:
        sys.exit(f"Java and tools/foods.py disagree: {sorted(ids ^ expected)}")
    mat_java = re.findall(r'^    ([A-Z]+)\("([a-z]+)"', open("src/main/java/dev/goldenfeast/Material.java").read(), re.M)
    if [m for _, m in mat_java] != [m for m, *_ in MATERIALS]:
        sys.exit("Material.java and tools/foods.py MATERIALS disagree")
    print(f"ok: {len([k for k in lang if k.startswith('item.')])} items")


if __name__ == "__main__":
    main()
