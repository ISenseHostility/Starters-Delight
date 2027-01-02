#!/usr/bin/env python3
"""Finds broken references for every Minecraft version: missing textures, models, translations and unknown items."""
import itertools
import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
FACINGS = ["north", "east", "south", "west"]
problems = []


def own(reference):
    """The path of a reference to something of this mod, or None if it is from Minecraft or another mod."""
    namespace, _, path = reference.lstrip("#").partition(":")
    return path if namespace == "startersdelight" else None


def models_in(definition):
    """All models an item definition (Minecraft 26) can show, however deep they are nested."""
    if isinstance(definition, dict):
        if isinstance(definition.get("model"), str):
            yield definition["model"]
        definition = list(definition.values())
    if isinstance(definition, list):
        for value in definition:
            yield from models_in(value)


def check(target, overlays):
    def need(condition, message):
        if not condition:
            problems.append(f"{target}: {message}")

    old = target == "1.20.1"          # folder names became singular in 1.21
    new = not target.startswith("1.")  # item definitions instead of model overrides
    folders = [ROOT / "common/src" / name for name in ["main", *overlays]]
    paths = {}
    for folder in folders:
        for path in (folder / "resources").rglob("*"):
            if path.is_file():
                name = path.relative_to(folder / "resources").as_posix()
                need(name not in paths, f"{name} exists twice")
                paths[name] = path
    code = "\n".join(p.read_text(encoding="utf-8") for f in folders for p in sorted((f / "java").rglob("*.java")))
    code += "\n".join(p.read_text(encoding="utf-8") for loader in ("fabric", "forge", "neoforge") for p in sorted((ROOT / loader / "src").rglob("*.java")))
    files = {name: json.loads(path.read_text(encoding="utf-8")) for name, path in paths.items() if name.endswith(".json")}
    assets = {name.removeprefix("assets/startersdelight/"): value for name, value in files.items() if name.startswith("assets/startersdelight/")}
    data = {name.removeprefix("data/startersdelight/"): value for name, value in files.items() if name.startswith("data/startersdelight/")}
    has_model = lambda reference: own(reference) is None or f"models/{own(reference)}.json" in assets
    has_texture = lambda reference: own(reference) is None or f"assets/startersdelight/textures/{own(reference)}.png" in paths

    # Models and textures
    for name, model in assets.items():
        if name.startswith("models/"):
            textures = model.get("textures", {})
            for texture in textures.values():
                need(has_texture(texture), f"{name}: texture {texture} is missing")
            for reference in [model.get("parent", "")] + [o["model"] for o in model.get("overrides", [])]:
                need(has_model(reference), f"{name}: model {reference} is missing")
            for element in model.get("elements", []):
                for face in element["faces"].values():
                    need(face["texture"][1:] in textures, f"{name}: {face['texture']} is not defined")
                    need(all(0 <= v <= 16 for v in face["uv"]), f"{name}: UV outside of the texture {face['uv']}")
                need(all(a < b for a, b in zip(element["from"], element["to"])), f"{name}: inside-out box")
        elif name.startswith("blockstates/"):
            for entry in list(model.get("variants", {}).values()) + [part["apply"] for part in model.get("multipart", [])]:
                need(has_model(entry["model"]), f"{name}: model {entry['model']} is missing")
        elif name.startswith("items/"):
            found = [m for m in models_in(model["model"])]
            need(found, f"{name}: shows no model")
            for reference in found:
                need(has_model(reference), f"{name}: model {reference} is missing")

    # Blockstates cover every combination
    for name, keys in {
        "raw_sourdough_loaf": {f"facing={f},rise={r}" for f, r in itertools.product(FACINGS, range(3))},
        "sourdough_loaf": {f"eaten={e},facing={f}" for f, e in itertools.product(FACINGS, range(4))},
    }.items():
        need(set(assets[f"blockstates/{name}.json"]["variants"]) == keys, f"{name}: blockstate variants do not match")
    moods = re.findall(r'\w+\("(\w+)"\)', re.search(r'EMPTY\("empty"\),(.*?);', code, re.S).group(1))
    covered = {(p["when"]["mood"], p["when"]["fill"]) for p in assets["blockstates/starter_jar.json"]["multipart"] if "when" in p}
    need(covered == set(itertools.product(moods, "1234")), "starter_jar: some mood and fill combinations have no model")
    if new:
        jar = [entry["model"]["model"] for entry in assets["items/starter_jar.json"]["model"]["entries"]]
    else:
        jar = [override["model"] for override in assets["models/item/starter_jar.json"]["overrides"]]
    need([model.rsplit("_", 1)[1] for model in jar] == moods, "starter_jar item: models do not follow the order of Mood")

    # Everything registered has assets, a name and a loot table
    lang = assets["lang/en_us.json"]
    items = re.findall(r'= item\("(\w+)"', code)
    registered = {kind: re.findall(rf'RegistryEntry\.of\(Registries\.{kind},\s*"(\w+)"', code) for kind in ("BLOCK", "ENTITY_TYPE", "MOB_EFFECT")}
    blocks, entities, effects = registered.values()
    need(len(items) == 9 and len(blocks) == 3, f"found the items {items} and blocks {blocks}")
    need(entities == ["dough_blob"] and sorted(effects) == ["frostproof", "hearty"], f"found the entities {entities} and effects {effects}")
    loot = "loot_tables" if old else "loot_table"
    for item in items:
        need(f"{'items' if new else 'models/item'}/{item}.json" in assets, f"{item}: no item model")
        need(f"{'block' if item in blocks else 'item'}.startersdelight.{item}" in lang, f"{item}: no name")
    for block in blocks:
        need(f"{loot}/blocks/{block}.json" in data, f"{block}: no loot table")
    for entity in entities:
        need(f"{loot}/entities/{entity}.json" in data and f"entity.startersdelight.{entity}" in lang, f"{entity}: no loot table or name")
    for effect in effects:
        need(has_texture(f"startersdelight:mob_effect/{effect}") and f"effect.startersdelight.{effect}.description" in lang, f"{effect}: no icon or text")
    for texture in re.findall(r'"(textures/[\w/.]+)"', code):
        need(f"assets/startersdelight/{texture}" in paths, f"missing {texture}")

    # Tags the code asks for exist, and data files only mention our own things if they exist
    tag_folders = {"ITEM": "tags/items" if old else "tags/item", "BLOCK": "tags/blocks" if old else "tags/block", "BIOME": "tags/worldgen/biome"}
    for kind, tag in re.findall(r'Mc\.tag\(Registries\.(\w+), "(\w+)"\)', code):
        need(f"{tag_folders[kind]}/{tag}.json" in data, f"tag {tag} is missing")
    tags = {name.rsplit("/", 1)[1].removesuffix(".json") for name in data if name.startswith("tags/")}
    literals = set(re.findall(r'"(\w+)"', code))  # recipe types, triggers and components are registered in many ways
    for name, value in data.items():
        if "advancement" in name:
            continue
        for sign, reference in re.findall(r'"(#?)startersdelight:([\w/]+)"', json.dumps(value)):
            need(reference in (tags if sign else {*items, *blocks, *tags, *literals}), f"{name}: unknown reference {reference}")

    for name in re.findall(r'Registries\.DISPENSE_BEHAVIOR, Mc\.id\("(\w+)"\)', code):
        need(f"dispense_behavior/{name}.json" in data, f"nothing says what dispensers do with {name}")

    # Advancements
    recipes = {name.split("/", 1)[1].removesuffix(".json") for name in data if name.startswith(("recipe/", "recipes/"))}
    need(len(recipes) >= 13, f"only {len(recipes)} recipes")
    for name, value in data.items():
        if not name.startswith("advancement"):
            continue
        for criterion in value["criteria"].values():
            trigger = own(criterion["trigger"])
            need(trigger is None or trigger in literals, f"{name}: unknown trigger {trigger}")
        if "/recipes/" in name:
            for recipe in value["rewards"]["recipes"]:
                need(own(recipe) in recipes, f"{name}: unlocks unknown recipe {recipe}")
        else:
            need(all(value["display"][key]["translate"] in lang for key in ("title", "description")), f"{name}: no title or description")

    # Every language has the same texts, with the same values to fill in
    fills = lambda text: re.findall(r"%(?:\d\$)?s", text.replace("%%", ""))
    languages = {name: value for name, value in assets.items() if name.startswith("lang/")}
    need(len(languages) == 6, f"found the languages {sorted(languages)}")
    for name, texts in languages.items():
        for key in sorted(lang.keys() | texts.keys()):
            need(bool(texts.get(key, "").strip()) and key in lang, f"{name}: {key} is missing or unknown")
            need(len(fills(texts.get(key, ""))) == len(fills(lang.get(key, ""))), f"{name}: {key} does not use the same values")
            if key.startswith(("tooltip.", "mood.")):
                need(len(texts.get(key, "")) <= 64, f"{name}: {key} is too long for a tooltip, Fabric 1.20.1 does not wrap it")
            if name != "lang/en_us.json":
                need("%" not in re.sub(r"%%|%(?:\d\$)?s", "", texts.get(key, "")), f"{name}: {key} has a stray percent sign")

    # Pages for EMI, which only exists for these versions
    guides = {name: value for name, value in files.items() if name.startswith("assets/emi/recipe/additions/")}
    need(len(guides) == (0 if new else 5), f"found the EMI pages {sorted(guides)}")
    for name, page in guides.items():
        need(own(page["stacks"].removeprefix("item:")) in items, f"{name}: unknown item {page['stacks']}")
        need(page["text"] and all(key in lang for key in page["text"]), f"{name}: no text")
    told = {key for page in guides.values() for key in page["text"]}
    need(new or told == {key for key in lang if key.startswith("guide.")}, "some texts of the guide are on no page")

    # Translations used by the code
    used = set(re.findall(r'"((?:message|tooltip|screen|starter|strain|itemGroup)\.startersdelight(?:\.[\w]+)*)"', code))
    for key in used:
        need(key in lang, f"missing translation {key}")
    for mood in [*moods, "restless"]:
        need(f"message.startersdelight.status.{mood}" in lang, f"missing status text for {mood}")
    strains = re.findall(r'^\s+[A-Z]+\("(\w+)", 0x', code, re.M)
    mutations = re.findall(r'^\s+[A-Z]+\("(\w+)"', (ROOT / "common/src/main/java/dev/startersdelight/culture/Mutation.java").read_text(encoding="utf-8"), re.M)
    need(len(strains) == 4 and len(mutations) == 3, f"found the strains {strains} and mutations {mutations}")
    for key in [f"strain.startersdelight.{s}{end}" for s in strains for end in ("", ".trait")] + [f"mutation.startersdelight.{m}{end}" for m in mutations for end in ("", ".description")]:
        need(key in lang, f"missing translation {key}")
    need("startersdelight.png" in paths, "the icon is missing")
    print(f"{target}: checked {len(files)} files, {len(recipes)} recipes, {len(tags)} tags and {len(used)} translations")


for properties in sorted((ROOT / "versions").glob("*.properties")):
    overlays = re.search(r"^overlays=(.+)$", properties.read_text(encoding="utf-8"), re.M).group(1)
    check(properties.stem, overlays.split(","))
print("\n".join(problems) or "OK")
sys.exit(bool(problems))
