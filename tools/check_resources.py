#!/usr/bin/env python3
"""Finds broken references: missing textures, models, blockstates, translations and unknown items."""
import itertools
import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
RES = ROOT / "src/main/resources"
ASSETS = RES / "assets/startersdelight"
CODE = "\n".join(p.read_text(encoding="utf-8") for p in (ROOT / "src/main/java").rglob("*.java"))
problems = []


def need(condition, message):
    if not condition:
        problems.append(message)


def own(reference):
    namespace, _, path = reference.partition(":")
    return path if namespace == "startersdelight" else None


files = {p: json.loads(p.read_text(encoding="utf-8")) for p in RES.rglob("*.json")}

# Models and textures
for path, model in files.items():
    if "models" not in path.parts:
        continue
    textures = model.get("textures", {})
    for texture in textures.values():
        if own(texture):
            need((ASSETS / f"textures/{own(texture)}.png").exists(), f"{path.name}: texture {texture} is missing")
    for reference in [model.get("parent", "")] + [o["model"] for o in model.get("overrides", [])]:
        if own(reference):
            need((ASSETS / f"models/{own(reference)}.json").exists(), f"{path.name}: model {reference} is missing")
    for element in model.get("elements", []):
        for face in element["faces"].values():
            need(face["texture"][1:] in textures, f"{path.name}: {face['texture']} is not defined")
            need(all(0 <= v <= 16 for v in face["uv"]), f"{path.name}: UV outside of the texture {face['uv']}")
        need(all(a < b for a, b in zip(element["from"], element["to"])), f"{path.name}: inside-out box")

# Blockstates cover every combination
facings = ["north", "east", "south", "west"]
expected = {
    "raw_sourdough_loaf": {f"facing={f},rise={r}" for f, r in itertools.product(facings, range(3))},
    "sourdough_loaf": {f"eaten={e},facing={f}" for f, e in itertools.product(facings, range(4))},
}
for name, keys in expected.items():
    need(set(files[ASSETS / f"blockstates/{name}.json"]["variants"]) == keys, f"{name}: blockstate variants do not match")
moods = re.search(r"EMPTY\(\"empty\"\),(.*?);", CODE, re.S).group(1)
moods = re.findall(r"\(\"(\w+)\"\)", moods)
parts = files[ASSETS / "blockstates/starter_jar.json"]["multipart"]
covered = {(p["when"]["mood"], p["when"]["fill"]) for p in parts if "when" in p}
need(covered == set(itertools.product(moods, "1234")), "starter_jar: some mood and fill combinations have no model")
for path, state in files.items():
    if "blockstates" in path.parts:
        entries = list(state.get("variants", {}).values()) + [p["apply"] for p in state.get("multipart", [])]
        for entry in entries:
            need((ASSETS / f"models/{own(entry['model'])}.json").exists(), f"{path.name}: model {entry['model']} is missing")
overrides = files[ASSETS / "models/item/starter_jar.json"]["overrides"]
need([o["model"].rsplit("_", 1)[1] for o in overrides] == moods, "starter_jar item: overrides do not follow the order of Mood")

# Everything registered has assets, a name and a loot table
items = re.findall(r'register(?:Simple)?Item\("(\w+)"', CODE)
blocks = re.findall(r'registerBlock\("(\w+)"', CODE)
lang = files[ASSETS / "lang/en_us.json"]
need(len(items) == 8 and len(blocks) == 3, f"found {items} and {blocks}")
for item in items:
    need((ASSETS / f"models/item/{item}.json").exists(), f"{item}: no item model")
    need(f"{'block' if item in blocks else 'item'}.startersdelight.{item}" in lang, f"{item}: no name")
for block in blocks:
    need((RES / f"data/startersdelight/loot_table/blocks/{block}.json").exists(), f"{block}: no loot table")

entities = re.findall(r'REGISTER\.register\("(\w+)",\s+id -> EntityType', CODE)
need(entities == ["dough_blob"], f"found entities {entities}")
for entity in entities:
    need((RES / f"data/startersdelight/loot_table/entities/{entity}.json").exists(), f"{entity}: no loot table")
    need(f"entity.startersdelight.{entity}" in lang, f"{entity}: no name")
for texture in re.findall(r'id\("(textures/[\w/.]+)"\)', CODE):
    need((ASSETS / texture).exists(), f"missing {texture}")

# Recipes and loot only mention our own things if they exist
serializers = set(re.findall(r'REGISTER\.register\("(\w+)"', CODE))
components = set(re.findall(r'registerComponentType\(\s*"(\w+)"', CODE))
known = set(items) | set(blocks) | serializers | components | set(re.findall(r'StartersDelight\.id\("(\w+)"\)', CODE))
for path, value in files.items():
    if "data" in path.parts and "advancement" not in path.parts:
        for reference in re.findall(r'"#?startersdelight:([\w/]+)"', json.dumps(value)):
            need(reference in known, f"{path.name}: unknown reference {reference}")

# Translations used by the code
used = set(re.findall(r'"((?:message|tooltip|screen|starter|strain|itemGroup)\.startersdelight(?:\.[\w]+)*)"', CODE))
for key in used:
    need(key in lang, f"missing translation {key}")
for mood in moods:
    need(f"message.startersdelight.status.{mood}" in lang, f"missing status text for {mood}")
need("message.startersdelight.status.restless" in lang, "missing status text for restless")
strains = re.findall(r'^\s+[A-Z]+\("(\w+)", 0x', CODE, re.M)
need(len(strains) == 4, f"strains found: {strains}")
for strain in strains:
    need(f"strain.startersdelight.{strain}" in lang and f"strain.startersdelight.{strain}.trait" in lang, f"missing text for {strain}")
mutations = re.findall(r'^\s+[A-Z]+\("(\w+)"', next((ROOT / "src/main/java").rglob("Mutation.java")).read_text(encoding="utf-8"), re.M)
need(len(mutations) == 3, f"mutations found: {mutations}")
for mutation in mutations:
    need(f"mutation.startersdelight.{mutation}" in lang and f"mutation.startersdelight.{mutation}.description" in lang, f"missing text for {mutation}")
for option in re.findall(r'\.define(?:InRange)?\("(\w+)"', CODE):
    need(f"startersdelight.configuration.{option}" in lang, f"config option {option} has no name")
for path, value in files.items():
    if "advancement" in path.parts:
        for criterion in value["criteria"].values():
            if own(criterion["trigger"]):
                need(own(criterion["trigger"]) in serializers, f"{path.name}: unknown trigger {criterion['trigger']}")
for path, value in files.items():
    if "recipes" in path.parts:
        for recipe in value["rewards"]["recipes"]:
            need((RES / f"data/startersdelight/recipe/{own(recipe)}.json").exists(), f"{path.name}: unlocks unknown recipe {recipe}")
    elif "advancement" in path.parts:
        need(value["display"]["title"]["translate"] in lang, f"{path.name}: no title")
        need(value["display"]["description"]["translate"] in lang, f"{path.name}: no description")

print("\n".join(problems) or f"OK: checked {len(files)} files, {len(used)} translations in code")
sys.exit(bool(problems))
