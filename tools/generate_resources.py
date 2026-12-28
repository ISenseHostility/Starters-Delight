#!/usr/bin/env python3
"""Writes the textures, models, recipes, loot tables and tags of Starter's Delight.

Run from the project folder: python3 tools/generate_resources.py   (needs Pillow)
Textures are placeholder pixel art. To replace one, delete its line here and put your own PNG in its place.
"""
import json
import random
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parent.parent / "src/main/resources"
ASSETS = ROOT / "assets/startersdelight"
DATA = ROOT / "data/startersdelight"
MOD = "startersdelight"
MOODS = ["water", "batter", "happy", "hungry", "sour", "asleep"]  # order of JarContents.Mood after EMPTY


def write_json(path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")


def save(image, name):
    path = ASSETS / "textures" / f"{name}.png"
    path.parent.mkdir(parents=True, exist_ok=True)
    image.save(path)


# ---------------------------------------------------------------- textures

def shade(color, amount):
    return tuple(max(0, min(255, c + amount)) for c in color[:3]) + (255,)


def noise(seed, palette, size=(16, 16)):
    """Blocky noise: each pixel copies a neighbour half of the time, which gives small clumps instead of static."""
    rng = random.Random(seed)
    image = Image.new("RGBA", size)
    for y in range(size[1]):
        for x in range(size[0]):
            if x and rng.random() < 0.35:
                color = image.getpixel((x - 1, y))
            elif y and rng.random() < 0.35:
                color = image.getpixel((x, y - 1))
            else:
                color = tuple(rng.choice(palette)) + (255,)
            image.putpixel((x, y), color)
    return image


def draw(rows, colors):
    """Pixel art from text. '.' is transparent."""
    image = Image.new("RGBA", (len(rows[0]), len(rows)), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        assert len(row) == len(rows[0]), f"row {y} has the wrong length: {row}"
        for x, key in enumerate(row):
            if key != ".":
                image.putpixel((x, y), tuple(colors[key]) + (255,))
    return image


def bubbles(image, spots, light, dark):
    for x, y, big in spots:
        cells = [(0, 0), (1, 0), (0, 1), (1, 1)] if big else [(0, 0)]
        for dx, dy in cells:
            image.putpixel(((x + dx) % 16, y + dy), dark)
        image.putpixel((x % 16, y), light)
    return image


def textures():
    # Jar: clear glass with bright edges.
    glass = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for x in range(4, 12):
        for y in range(6, 16):
            edge = x in (4, 11) or y in (6, 15)
            glass.putpixel((x, y), (214, 236, 240, 190) if edge else (206, 232, 238, 46))
    for x, y in [(6, 8), (6, 9), (6, 10), (7, 8)]:
        glass.putpixel((x, y), (244, 252, 254, 150))
    for x in range(4, 12):  # top and bottom faces
        for y in range(0, 6):
            glass.putpixel((x, y), (206, 232, 238, 46))
    save(glass, "block/jar_glass")
    cloth = noise(3, [(236, 232, 224), (228, 222, 212), (242, 239, 232)])
    for x in range(16):
        for y in range(0, 16, 3):
            cloth.putpixel((x, y), shade(cloth.getpixel((x, y)), -16))
        cloth.putpixel((x, 13), (150, 104, 62, 255))  # string
    save(cloth, "block/jar_cloth")

    dough = [(250, 244, 230), (244, 236, 218), (238, 228, 208)]
    save(noise(5, [(66, 118, 214), (72, 128, 222), (60, 110, 204)]), "block/jar_water")
    save(noise(6, [(232, 224, 206), (226, 216, 196), (238, 231, 216)]), "block/jar_batter")
    light, dark = (255, 253, 246, 255), (205, 190, 160, 255)
    frames = Image.new("RGBA", (16, 64))
    spots = [(2, 3, True), (7, 6, True), (12, 2, False), (5, 11, False), (10, 12, True), (14, 8, False), (1, 9, False), (8, 1, False)]
    for frame in range(4):
        moved = [(x, (y - frame * 4) % 15, big) for x, y, big in spots]
        frames.paste(bubbles(noise(7, dough), moved, light, dark), (0, frame * 16))
    save(frames, "block/jar_happy")
    write_json(ASSETS / "textures/block/jar_happy.png.mcmeta", {"animation": {"frametime": 12, "interpolate": True}})
    save(bubbles(noise(8, [(222, 212, 188), (214, 202, 176), (230, 221, 200)]), [(4, 5, False), (11, 10, False)], light, dark), "block/jar_hungry")
    sour = noise(9, [(150, 142, 120), (140, 132, 110), (160, 152, 130)])
    for x in range(16):
        for y in range(16):
            if (x * 7 + y * 5) % 23 == 0:
                sour.putpixel((x, y), (104, 98, 84, 255))
    save(sour, "block/jar_sour")
    save(noise(10, [(226, 230, 232), (216, 222, 226), (234, 238, 240)]), "block/jar_asleep")

    # Loaves. They are tinted by strain, so everything here stays a little lighter than the final look.
    raw = [(252, 246, 236), (247, 240, 228), (255, 251, 244)]
    raw_top = noise(11, raw)
    raw_side = noise(12, raw)
    for x in range(16):
        raw_side.putpixel((x, 15), shade(raw_side.getpixel((x, 15)), -34))
        raw_side.putpixel((x, 14), shade(raw_side.getpixel((x, 14)), -16))
    save(raw_top, "block/raw_loaf_top")
    save(raw_side, "block/raw_loaf_side")

    crust = [(214, 150, 92), (204, 139, 82), (222, 160, 102)]
    crust_top = noise(13, crust)
    rng = random.Random(14)
    for _ in range(12):  # flour dust
        crust_top.putpixel((rng.randrange(2, 14), rng.randrange(2, 14)), (240, 204, 160, 255))
    crust_side = noise(15, crust)
    for x in range(16):
        for y, amount in [(8, -4), (13, -14), (14, -30), (15, -48)]:
            crust_side.putpixel((x, y), shade(crust_side.getpixel((x, y)), amount))
    save(crust_top, "block/loaf_top")
    save(crust_side, "block/loaf_side")
    save(noise(16, [(176, 114, 66), (166, 106, 60), (184, 122, 72)]), "block/loaf_bottom")
    crumb = noise(17, [(250, 236, 206), (245, 229, 196), (253, 242, 217)])
    rng = random.Random(18)
    for _ in range(20):  # holes
        crumb.putpixel((rng.randrange(16), rng.randrange(8, 16)), (222, 198, 154, 255))
    save(crumb, "block/loaf_crumb")
    save(noise(19, [(196, 168, 128), (188, 160, 120), (203, 176, 137)]), "block/score_raw")
    save(noise(20, [(250, 232, 190), (244, 223, 176), (254, 240, 206)]), "block/score_baked")

    # Items.
    save(draw([
        "................",
        "................",
        "................",
        ".......ww.......",
        "......wwww......",
        ".....wwffww.....",
        "....wwffffww....",
        "....wffwfffw....",
        "...wwfffffsww...",
        "...wffwfffssw...",
        "..wwfffffwfsww..",
        "..wfffwffffssw..",
        "..sffffffwfsss..",
        "...ssfffffsss...",
        "................",
        "................",
    ], {"w": (255, 253, 247), "f": (243, 236, 222), "s": (212, 200, 178)}), "item/flour")
    bowl = {"o": (75, 49, 24), "b": (150, 107, 62), "d": (112, 77, 42), "h": (176, 130, 80)}
    save(draw([
        "................",
        "................",
        "................",
        "................",
        "................",
        "................",
        "..oooooooooooo..",
        ".oh..........ho.",
        ".ohh........hbo.",
        ".obhhhhhhhhhbdo.",
        "..obbbbbbbbbdo..",
        "..obbbbbbbbddo..",
        "...odbbbbbddo...",
        "....odddddoo....",
        ".....oooooo.....",
        "................",
    ], bowl), "item/starter_bowl")
    save(draw([
        "................",
        "................",
        "................",
        "................",
        "......ll.l......",
        "....llwwlwll....",
        "................",
        "...wwdwwwwwdw...",
        "....wwwwdwww....",
        "................",
        "................",
        "................",
        "................",
        "................",
        "................",
        "................",
    ], {"l": (255, 253, 246), "w": (246, 238, 220), "d": (212, 197, 168)}), "item/starter_bowl_contents")
    save(draw([
        "................",
        "................",
        "....oooooooo....",
        "..oocccccccccoo.",
        ".occ.........cco",
        ".oc...........co",
        ".oc...........co",
        ".occ.........cco",
        "..oc.........co.",
        "..oc.........co.",
        "..oc.........co.",
        "..oc.........co.",
        "..occccccccccco.",
        "...ooooooooooo..",
        "................",
        "................",
    ], {"o": (150, 96, 52), "c": (214, 150, 92)}), "item/sourdough_slice")
    save(draw([
        "................",
        "................",
        "................",
        "................",
        "....wwwwhwwww...",
        "...wwhwwwwwwhw..",
        "...wwwwwhwwwww..",
        "....wwwwwwhww...",
        "....whwwwwwww...",
        "....wwwwhwwww...",
        "....wwhwwwwhw...",
        "....wwwwwwwww...",
        "................",
        "................",
        "................",
        "................",
    ], {"w": (251, 238, 210), "h": (224, 201, 158)}), "item/sourdough_slice_crumb")
    sheet = [
        "................",
        "..oooooooooooo..",
        "..opppppppppqo..",
        "..opppppppppqo..",
        "..opppppppppqo..",
        "..opppppppppqo..",
        "..opppppppppqo..",
        "..opppppppppqo..",
        "..opppppppppqo..",
        "..opppppppppqo..",
        "..opppppppppqo..",
        "..opppppppppqo..",
        "..opppppppppqo..",
        "..oqqqqqqqqqqo..",
        "..oooooooooooo..",
        "................",
    ]
    paper = {"o": (166, 128, 74), "p": (240, 219, 170), "q": (222, 196, 142), "x": (112, 80, 44)}
    save(draw(sheet, paper), "item/scoring_stencil")
    leaf = ["...xx...", "..xxxx..", ".x.xx.x.", "..xxxx..", ".x.xx.x.", "..xxxx..", "...xx...", "...xx..."]
    filled = [list(row) for row in sheet]
    for y, row in enumerate(leaf):
        for x, key in enumerate(row):
            if key == "x":
                filled[4 + y][4 + x] = "x"
    save(draw(["".join(row) for row in filled], paper), "item/scoring_stencil_filled")
    save(draw([
        "..................",
        "........w.........",
        "......w.w.w.......",
        ".......www........",
        "..w.....w.....w...",
        "...w....w....w....",
        ".www....w....www..",
        "....w..ooo..w.....",
        ".....woyyyow......",
        "......oyryo.......",
        ".....woyyyow......",
        "....w..ooo..w.....",
        ".www....w....www..",
        "...w....w....w....",
        "..w.....w.....w...",
        ".......www........",
        "......w.w.w.......",
        "........w.........",
    ], {"w": (191, 227, 242), "o": (214, 128, 52), "y": (250, 196, 92), "r": (255, 236, 170)}), "mob_effect/frostproof")


# ---------------------------------------------------------------- models

def box(start, end, faces, tint=False, tint_index=0):
    """A cuboid. faces maps direction to texture key; UVs follow the position of the cuboid."""
    x0, y0, z0 = start
    x1, y1, z1 = end
    uvs = {
        "up": [x0, z0, x1, z1], "down": [x0, 16 - z1, x1, 16 - z0],
        "north": [16 - x1, 16 - y1, 16 - x0, 16 - y0], "south": [x0, 16 - y1, x1, 16 - y0],
        "west": [z0, 16 - y1, z1, 16 - y0], "east": [16 - z1, 16 - y1, 16 - z0, 16 - y0],
    }
    result = {}
    for direction, texture in faces.items():
        result[direction] = {"uv": uvs[direction], "texture": f"#{texture}"}
        if tint is True or (tint and texture in tint):
            result[direction]["tintindex"] = tint_index
        if direction == "down" and y0 == 0:
            result[direction]["cullface"] = "down"
    return {"from": start, "to": end, "faces": result}


SIDES = ["north", "south", "west", "east"]


def around(side, up=None, down=None):
    faces = {direction: side for direction in SIDES}
    if up:
        faces["up"] = up
    if down:
        faces["down"] = down
    return faces


def blob_textures():
    """Unfolded model from DoughBlobModel: the front of the dough is at x 10-19, y 10-16."""
    faces = {
        "dough_blob": ["..........", "..DD..DD..", "..DL..DL..", "..........", "...DDDD...", "...DRRD...", "....DD...."],
        "dough_blob_calm": ["..........", "..........", ".D..D.D..D", "..DD...DD.", "P........P", "....DDD...", ".........."],
    }
    colors = {"D": (74, 54, 44), "L": (250, 246, 238), "R": (196, 92, 84), "P": (246, 184, 164)}
    for name, face in faces.items():
        image = Image.new("RGBA", (64, 32), (0, 0, 0, 0))
        dough = noise(41, [(252, 246, 234), (246, 238, 222), (255, 251, 242)], (64, 32))
        for y in range(27):
            for x in range(40 if y < 17 else 32):
                image.putpixel((x, y), shade(dough.getpixel((x, y)), {15: -14, 16: -30}.get(y, 0)))
        for x, y in [(3, 12), (4, 12), (26, 13), (33, 11), (34, 11), (23, 4), (13, 3), (16, 6), (12, 20), (18, 19)]:  # bubbles
            image.putpixel((x, y), (222, 206, 176, 255))
        image.alpha_composite(draw(face, colors), (10, 10))
        cloth = noise(42, [(236, 232, 224), (228, 222, 212), (242, 239, 232)], (28, 8))
        for x in range(28):
            cloth.putpixel((x, 7), (150, 104, 62, 255))  # string
            for y in (1, 4):
                cloth.putpixel((x, y), shade(cloth.getpixel((x, y)), -18))
        image.paste(cloth, (32, 17))
        save(image, f"entity/{name}")


def jar_models():
    glass = box([4, 0, 4], [12, 10, 12], around("glass", down="glass"))
    cloth = [
        box([3.5, 9, 3.5], [12.5, 10.5, 12.5], around("cloth", up="cloth", down="cloth"), tint=True, tint_index=1),
        box([4.5, 10.5, 4.5], [11.5, 11, 11.5], around("cloth", up="cloth"), tint=True, tint_index=1),
    ]
    textures = {"particle": f"{MOD}:block/jar_glass", "glass": f"{MOD}:block/jar_glass", "cloth": f"{MOD}:block/jar_cloth"}
    shell = {"parent": "minecraft:block/block", "render_type": "minecraft:translucent", "textures": textures, "elements": [glass, *cloth]}
    write_json(ASSETS / "models/block/starter_jar.json", shell)

    def contents(mood, height):
        return box([4.5, 0.5, 4.5], [11.5, height, 11.5], around("contents", up="contents"), tint=mood not in ("water", "batter"))

    parts = [{"apply": {"model": f"{MOD}:block/starter_jar"}}]
    for mood in MOODS:
        for fill in range(1, 5):
            # A happy starter doubles in size, a sour one collapses.
            height = {"happy": 2 + fill * 1.8, "sour": 1 + fill * 0.9}.get(mood, 1.5 + fill * 1.4)
            name = f"starter_jar_{mood}_{fill}"
            write_json(ASSETS / f"models/block/jar/{name}.json", {
                "textures": {"particle": f"{MOD}:block/jar_{mood}", "contents": f"{MOD}:block/jar_{mood}"},
                "elements": [contents(mood, round(height, 1))],
            })
            parts.append({"when": {"mood": mood, "fill": str(fill)}, "apply": {"model": f"{MOD}:block/jar/{name}"}})
    write_json(ASSETS / "blockstates/starter_jar.json", {"multipart": parts})

    # Item: the same jar, bigger in the inventory slot, filled according to its mood.
    display = {"gui": {"rotation": [30, 225, 0], "translation": [0, 1.5, 0], "scale": [0.95, 0.95, 0.95]}}
    overrides = []
    for index, mood in enumerate(MOODS, start=1):
        name = f"starter_jar_{mood}"
        write_json(ASSETS / f"models/item/{name}.json", {
            **shell, "display": display, "elements": [glass, *cloth, contents(mood, 6.5)],
            "textures": {**textures, "contents": f"{MOD}:block/jar_{mood}"},
        })
        overrides.append({"predicate": {f"{MOD}:mood": index / 10}, "model": f"{MOD}:item/{name}"})
    write_json(ASSETS / "models/item/starter_jar.json", {"parent": f"{MOD}:block/starter_jar", "display": display, "overrides": overrides})


def loaf_models():
    rotation = {"north": 0, "east": 90, "south": 180, "west": 270}

    def state(model, facing):
        return {"model": f"{MOD}:block/{model}", **({"y": rotation[facing]} if rotation[facing] else {})}

    raw_boxes = [
        [([3, 0, 3], [13, 3, 13]), ([4, 3, 4], [12, 4, 12])],
        [([3, 0, 3], [13, 5, 13]), ([4, 5, 4], [12, 6, 12])],
        [([2, 0, 2], [14, 6, 14]), ([3, 6, 3], [13, 8, 13])],
    ]
    for rise, boxes in enumerate(raw_boxes):
        write_json(ASSETS / f"models/block/raw_sourdough_loaf_{rise}.json", {
            "parent": "minecraft:block/block",
            "textures": {"particle": f"{MOD}:block/raw_loaf_top", "top": f"{MOD}:block/raw_loaf_top", "side": f"{MOD}:block/raw_loaf_side"},
            "elements": [box(a, b, around("side", up="top", down="top"), tint=True) for a, b in boxes],
        })
    write_json(ASSETS / "blockstates/raw_sourdough_loaf.json", {"variants": {
        f"facing={facing},rise={rise}": state(f"raw_sourdough_loaf_{rise}", facing) for facing in rotation for rise in range(3)}})

    for eaten in range(4):
        edge = 2 + 3 * eaten  # keep in sync with BakedLoafBlock.cutEdge
        lower = around("side", up="top", down="bottom")
        upper = around("side", up="top")
        if eaten:
            lower["west"] = upper["west"] = "crumb"
        write_json(ASSETS / f"models/block/sourdough_loaf_{eaten}.json", {
            "parent": "minecraft:block/block",
            "textures": {"particle": f"{MOD}:block/loaf_top", **{k: f"{MOD}:block/loaf_{k}" for k in ("top", "side", "bottom", "crumb")}},
            "elements": [
                box([edge, 0, 2], [14, 6, 14], lower, tint={"top", "side", "bottom"}),
                box([max(3, edge), 6, 3], [13, 8, 13], upper, tint={"top", "side", "bottom"}),
            ],
        })
    write_json(ASSETS / "blockstates/sourdough_loaf.json", {"variants": {
        f"eaten={eaten},facing={facing}": state(f"sourdough_loaf_{eaten}", facing) for facing in rotation for eaten in range(4)}})

    display = {"gui": {"rotation": [30, 225, 0], "translation": [0, 2.5, 0], "scale": [0.8, 0.8, 0.8]}}
    write_json(ASSETS / "models/item/raw_sourdough_loaf.json", {
        "parent": f"{MOD}:block/raw_sourdough_loaf_0", "display": display,
        "overrides": [{"predicate": {f"{MOD}:risen": 1}, "model": f"{MOD}:item/raw_sourdough_loaf_risen"}]})
    write_json(ASSETS / "models/item/raw_sourdough_loaf_risen.json", {"parent": f"{MOD}:block/raw_sourdough_loaf_2", "display": display})
    write_json(ASSETS / "models/item/sourdough_loaf.json", {"parent": f"{MOD}:block/sourdough_loaf_0", "display": display})


def item_models():
    def flat(name, *layers, **extra):
        write_json(ASSETS / f"models/item/{name}.json", {
            "parent": "minecraft:item/generated",
            "textures": {f"layer{i}": f"{MOD}:item/{layer}" for i, layer in enumerate(layers)}, **extra})

    flat("flour", "flour")
    flat("starter_bowl", "starter_bowl", "starter_bowl_contents")
    flat("sourdough_slice", "sourdough_slice", "sourdough_slice_crumb")
    flat("scoring_stencil_filled", "scoring_stencil_filled")
    write_json(ASSETS / "models/item/dough_blob_spawn_egg.json", {"parent": "minecraft:item/template_spawn_egg"})
    flat("scoring_stencil", "scoring_stencil",
         overrides=[{"predicate": {f"{MOD}:filled": 1}, "model": f"{MOD}:item/scoring_stencil_filled"}])


# ---------------------------------------------------------------- data

def recipes():
    def recipe(name, value):
        write_json(DATA / f"recipe/{name}.json", value)

    recipe("flour", {"type": "minecraft:crafting_shapeless", "category": "misc",
                     "ingredients": [{"tag": "c:crops/wheat"}], "result": {"id": f"{MOD}:flour"}})
    recipe("starter_jar", {
        "type": "minecraft:crafting_shaped", "category": "misc", "pattern": ["SPS", "G G", "GGG"],
        "key": {"S": {"item": "minecraft:string"}, "P": {"item": "farmersdelight:canvas"}, "G": {"tag": "c:glass_panes"}},
        "result": {"id": f"{MOD}:starter_jar"}})
    recipe("scoring_stencil", {"type": "minecraft:crafting_shapeless", "category": "misc",
                               "ingredients": [{"item": "minecraft:paper"}, {"item": "minecraft:honeycomb"}],
                               "result": {"id": f"{MOD}:scoring_stencil"}})
    for count in range(1, 5):
        recipe(f"raw_sourdough_loaf_{count}", {
            "type": f"{MOD}:levain", "category": "misc", "group": "raw_sourdough_loaf",
            "ingredients": [{"item": f"{MOD}:starter_bowl"}] + [{"tag": "c:foods/dough/wheat"}] * count,
            "result": {"id": f"{MOD}:raw_sourdough_loaf", "count": count}})
    for method, time in {"smelting": 200, "smoking": 100, "campfire": 600}.items():
        recipe(f"sourdough_loaf_{method}", {
            "type": f"{MOD}:loaf_{method}", "category": "food", "ingredient": {"item": f"{MOD}:raw_sourdough_loaf"},
            "result": {"id": f"{MOD}:sourdough_loaf"}, "experience": 0.35, "cookingtime": time})


def recipe_unlocks():
    """Shows recipes in the recipe book once the player holds the item that makes them interesting."""
    def unlock(name, item, *names):
        write_json(DATA / f"advancement/recipes/{name}.json", {
            "parent": "minecraft:recipes/root",
            "criteria": {"has_item": {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": item}]}}},
            "rewards": {"recipes": [f"{MOD}:{recipe}" for recipe in names]}})

    unlock("flour", "#c:crops/wheat", "flour")
    unlock("starter_jar", f"{MOD}:flour", "starter_jar")
    unlock("raw_sourdough_loaf", f"{MOD}:starter_bowl", *[f"raw_sourdough_loaf_{count}" for count in range(1, 5)])
    unlock("sourdough_loaf", f"{MOD}:raw_sourdough_loaf", "scoring_stencil", *[f"sourdough_loaf_{m}" for m in ("smelting", "smoking", "campfire")])


def loot():
    def copy(*components):
        return {"function": "minecraft:copy_components", "source": "block_entity", "include": list(components)}

    def table(block, *entries, survives=True):
        pool = {"rolls": 1, "entries": list(entries)}
        if survives:
            pool["conditions"] = [{"condition": "minecraft:survives_explosion"}]
        write_json(DATA / f"loot_table/blocks/{block}.json", {"type": "minecraft:block", "pools": [pool]})

    def when(block, **properties):
        return [{"condition": "minecraft:block_state_property", "block": f"{MOD}:{block}", "properties": properties}]

    table("starter_jar", {"type": "minecraft:item", "name": f"{MOD}:starter_jar",
                          "functions": [copy(f"{MOD}:jar", "minecraft:custom_name")]})
    table("raw_sourdough_loaf", {
        "type": "minecraft:item", "name": f"{MOD}:raw_sourdough_loaf", "functions": [
            copy(f"{MOD}:loaf"),
            {"function": "minecraft:set_components", "components": {f"{MOD}:risen": {}}, "conditions": when("raw_sourdough_loaf", rise="2")},
        ]})
    slices = [{"type": "minecraft:item", "name": f"{MOD}:sourdough_slice", "conditions": when("sourdough_loaf", eaten=str(eaten)),
               "functions": [{"function": "minecraft:set_count", "count": 4 - eaten}, copy(f"{MOD}:loaf"), {
                   # Slices never carry a pattern, so the ones cut with a knife stack with these.
                   "function": f"{MOD}:forget_pattern"}]} for eaten in range(1, 4)]
    table("sourdough_loaf", {"type": "minecraft:alternatives", "children": [
        {"type": "minecraft:item", "name": f"{MOD}:sourdough_loaf", "conditions": when("sourdough_loaf", eaten="0"),
         "functions": [copy(f"{MOD}:loaf")]}, *slices]}, survives=False)

    write_json(DATA / "loot_table/entities/dough_blob.json", {"type": "minecraft:entity", "pools": [{"rolls": 1, "entries": [{
        "type": "minecraft:item", "name": "farmersdelight:wheat_dough", "functions": [
            {"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": 1, "max": 3}},
            {"function": "minecraft:enchanted_count_increase", "enchantment": "minecraft:looting", "count": {"type": "minecraft:uniform", "min": 0, "max": 1}},
            # A blob that burns to death is bread.
            {"function": "minecraft:furnace_smelt", "conditions": [
                {"condition": "minecraft:entity_properties", "entity": "this", "predicate": {"flags": {"is_on_fire": True}}}]},
        ]}]}]})


def tags():
    def tag(namespace, path, *values):
        write_json(ROOT / f"data/{namespace}/tags/{path}.json", {"values": list(values)})

    tag("c", "item/flours", "#c:flours/wheat")
    tag("c", "item/flours/wheat", f"{MOD}:flour")
    # Only whole loaves count as bread in other recipes. Slices would make four breads out of one loaf.
    tag("c", "item/foods/bread", f"{MOD}:sourdough_loaf")
    tag("c", "item/foods/edible_when_placed", f"{MOD}:sourdough_loaf")
    tag(MOD, "item/starter_food", "#c:flours")
    # No sourdough in here: it does not eat its own family.
    tag(MOD, "item/dough_blob_food", f"#{MOD}:starter_food", "#c:foods/dough", "minecraft:wheat", "minecraft:bread")
    tag("farmersdelight", "block/mineable/knife", f"{MOD}:raw_sourdough_loaf", f"{MOD}:sourdough_loaf")


def advancements():
    def advancement(name, icon, parent=None, custom_trigger=None, **display):
        done = {"trigger": f"{MOD}:{custom_trigger}"} if custom_trigger else {
            "trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": icon}]}}
        value = {
            "display": {"icon": {"id": icon}, "title": {"translate": f"advancements.{MOD}.{name}.title"},
                        "description": {"translate": f"advancements.{MOD}.{name}.description"}, **display},
            "criteria": {"done": done},
        }
        if parent:
            value["parent"] = f"{MOD}:{parent}"
        write_json(DATA / f"advancement/{name}.json", value)

    advancement("root", f"{MOD}:flour", background="farmersdelight:textures/block/rich_soil.png", show_toast=False, announce_to_chat=False)
    advancement("starter_jar", f"{MOD}:starter_jar", "root")
    advancement("starter_bowl", f"{MOD}:starter_bowl", "starter_jar")
    advancement("sourdough_loaf", f"{MOD}:sourdough_loaf", "starter_bowl")
    advancement("scoring_stencil", f"{MOD}:scoring_stencil", "sourdough_loaf")
    advancement("merged_starters", f"{MOD}:starter_bowl", "starter_bowl", "merged_starters")
    advancement("starter_mutated", "minecraft:experience_bottle", "merged_starters", "starter_mutated", hidden=True)
    advancement("caught_dough_blob", f"{MOD}:starter_jar", "starter_bowl", "caught_dough_blob", hidden=True)


LANG = {
    "itemGroup.startersdelight": "Starter's Delight",
    "item.startersdelight.flour": "Flour",
    "item.startersdelight.starter_bowl": "Bowl of Starter",
    "item.startersdelight.starter_bowl.named": "Bowl of %s",
    "item.startersdelight.dough_blob_spawn_egg": "Dough Blob Spawn Egg",
    "entity.startersdelight.dough_blob": "Dough Blob",
    "item.startersdelight.sourdough_slice": "Slice of Sourdough",
    "item.startersdelight.scoring_stencil": "Scoring Stencil",
    "block.startersdelight.starter_jar": "Starter Jar",
    "block.startersdelight.raw_sourdough_loaf": "Raw Sourdough Loaf",
    "block.startersdelight.sourdough_loaf": "Sourdough Loaf",
    "effect.startersdelight.frostproof": "Frostproof",
    "effect.startersdelight.frostproof.description": "Powder snow cannot freeze you.",
    "strain.startersdelight.meadow": "Meadow",
    "strain.startersdelight.meadow.trait": "Fills you up for longer",
    "strain.startersdelight.frost": "Frost",
    "strain.startersdelight.frost.trait": "Protects from freezing",
    "strain.startersdelight.bog": "Bog",
    "strain.startersdelight.bog.trait": "Shortens bad effects",
    "strain.startersdelight.ember": "Ember",
    "strain.startersdelight.ember.trait": "Brief fire resistance, rises very fast",
    "strain.startersdelight.pair": "%s-%s",
    "mutation.startersdelight.hardy": "Hardy",
    "mutation.startersdelight.hardy.description": "copes twice as long without food",
    "mutation.startersdelight.lively": "Lively",
    "mutation.startersdelight.lively.description": "dough rises twice as fast",
    "mutation.startersdelight.potent": "Potent",
    "mutation.startersdelight.potent.description": "bread effects are 50% stronger",
    "maturity.startersdelight.young": "Young",
    "maturity.startersdelight.mature": "Mature",
    "maturity.startersdelight.old": "Old",
    "maturity.startersdelight.heirloom": "Heirloom",
    "starter.startersdelight.unnamed": "The starter",
    "starter.startersdelight.wild": "a wild %s starter",
    "mood.startersdelight.water": "Filled with water",
    "mood.startersdelight.batter": "Flour and water, put it down to catch wild yeast",
    "mood.startersdelight.happy": "Happy and bubbling",
    "mood.startersdelight.hungry": "Hungry",
    "mood.startersdelight.sour": "Sour! Feed it 3 flour",
    "tooltip.startersdelight.jar_hint": "Add water, then flour, and wait",
    "tooltip.startersdelight.strain": "Strain: %s",
    "tooltip.startersdelight.age": "Age: day %s (%s)",
    "tooltip.startersdelight.origin": "Caught in %s",
    "tooltip.startersdelight.origin_by": "Caught in %s by %s",
    "tooltip.startersdelight.gift_from": "A gift from %s",
    "tooltip.startersdelight.parents": "Child of %s and %s",
    "tooltip.startersdelight.mutation": "%s: %s",
    "tooltip.startersdelight.second_trait": "%s (half as strong)",
    "tooltip.startersdelight.scooped_by": "Scooped by %s",
    "tooltip.startersdelight.bowl_hint": "Craft with dough, start a new jar, or stir into another starter",
    "tooltip.startersdelight.made_with": "Made with %s",
    "tooltip.startersdelight.loaf_strain": "%s %s sourdough",
    "tooltip.startersdelight.risen": "Risen and ready to bake",
    "tooltip.startersdelight.not_risen": "Put it down and let it rise",
    "tooltip.startersdelight.stencil_blank": "Use on a carved loaf to copy its pattern",
    "tooltip.startersdelight.stencil_filled": "Use on a risen loaf to carve it. Sneak-use to clear.",
    "message.startersdelight.jar_in_use": "There is already something in this jar",
    "message.startersdelight.needs_water": "Add water first",
    "message.startersdelight.already_batter": "Already mixed. Now wait for wild yeast.",
    "message.startersdelight.needs_batter": "Fill the jar with water and flour first",
    "message.startersdelight.no_starter": "There is no starter in here yet",
    "message.startersdelight.nothing_to_name": "There is nothing alive in here to name yet",
    "message.startersdelight.rescue": "%s has gone sour and needs %s flour at once",
    "message.startersdelight.full": "%s is full. Take a scoop with a bowl first.",
    "message.startersdelight.too_hungry_to_share": "%s is too hungry to share. Feed it first.",
    "message.startersdelight.too_little_to_share": "%s is too small to share. Feed it first.",
    "message.startersdelight.too_hungry_to_merge": "%s is too hungry to meet anyone. Feed it first.",
    "message.startersdelight.nothing_new": "%s has nothing to learn from this scoop",
    "message.startersdelight.confirm_merge": "Stir %s into %s? It will be day %s old. Use again to confirm.",
    "message.startersdelight.merged": "%s is now a %s starter",
    "message.startersdelight.mutated": "Something odd happened... %s is now %s!",
    "message.startersdelight.blob_too_wild": "%s squirms out of the jar. It wants %s more to eat.",
    "message.startersdelight.status.restless": "%s is pushing at the lid! Feed it 3 flour now! (day %s, %s)",
    "message.startersdelight.status.empty": "An empty jar. Add water, then flour.",
    "message.startersdelight.status.water": "Water. Add flour.",
    "message.startersdelight.status.batter": "Catching wild yeast... %s%%",
    "message.startersdelight.status.happy": "%s is happy and bubbling (day %s, %s)",
    "message.startersdelight.status.hungry": "%s is hungry (day %s, %s)",
    "message.startersdelight.status.sour": "%s has gone sour (day %s, %s)",
    "message.startersdelight.status.asleep": "%s is asleep on ice (day %s, %s)",
    "message.startersdelight.still_rising": "It has to finish rising first",
    "message.startersdelight.rising": "Rising... %s%%",
    "message.startersdelight.ready_to_score": "Risen! Carve it with a knife, or pick it up and bake it.",
    "message.startersdelight.ready_to_bake": "Risen and carved. Pick it up and bake it.",
    "message.startersdelight.already_scored": "This loaf is already carved",
    "message.startersdelight.stencil_blank": "The stencil is blank. Use it on a carved loaf first.",
    "message.startersdelight.stencil_copied": "Pattern copied",
    "message.startersdelight.stencil_cleared": "Stencil cleared",
    "message.startersdelight.nothing_to_copy": "This loaf has no pattern to copy",
    "screen.startersdelight.scoring": "Carve your loaf",
    "screen.startersdelight.mirror": "Mirror",
    "screen.startersdelight.preset": "Next preset",
    "screen.startersdelight.clear": "Clear",
    "screen.startersdelight.carve": "Carve",
    "startersdelight.configuration.title": "Starter's Delight",
    "startersdelight.configuration.section.startersdelight.server.toml": "World settings",
    "startersdelight.configuration.section.startersdelight.server.toml.title": "Starter's Delight: world settings",
    "startersdelight.configuration.catchDays": "Days to catch yeast",
    "startersdelight.configuration.hungryAfterDays": "Days until hungry",
    "startersdelight.configuration.sourAfterDays": "Days until sour",
    "startersdelight.configuration.riseDays": "Days for a loaf to rise",
    "startersdelight.configuration.mutationChance": "Mutation chance when merging",
    "startersdelight.configuration.doughBlobs": "Neglected starters escape",
    "startersdelight.configuration.escapeAfterDays": "Days until a starter escapes",
    "advancements.startersdelight.merged_starters.title": "Family Reunion",
    "advancements.startersdelight.merged_starters.description": "Stir a scoop of one starter into another",
    "advancements.startersdelight.starter_mutated.title": "Happy Accident",
    "advancements.startersdelight.starter_mutated.description": "Get a mutation while merging two starters",
    "advancements.startersdelight.caught_dough_blob.title": "Back in the Jar",
    "advancements.startersdelight.caught_dough_blob.description": "Feed a runaway starter until it calms down, then catch it with an empty jar",
    "advancements.startersdelight.root.title": "Starter's Delight",
    "advancements.startersdelight.root.description": "Grind wheat into flour",
    "advancements.startersdelight.starter_jar.title": "A Home for Yeast",
    "advancements.startersdelight.starter_jar.description": "Craft a Starter Jar, then add water and flour",
    "advancements.startersdelight.starter_bowl.title": "It's Alive!",
    "advancements.startersdelight.starter_bowl.description": "Take a scoop from a living starter with a bowl",
    "advancements.startersdelight.sourdough_loaf.title": "Worth the Wait",
    "advancements.startersdelight.sourdough_loaf.description": "Let a loaf rise, then bake it",
    "advancements.startersdelight.scoring_stencil.title": "Signature Loaf",
    "advancements.startersdelight.scoring_stencil.description": "Make a stencil to carve every loaf the same way",
}

if __name__ == "__main__":
    textures()
    blob_textures()
    jar_models()
    loaf_models()
    item_models()
    recipes()
    loot()
    tags()
    advancements()
    recipe_unlocks()
    write_json(ASSETS / "lang/en_us.json", LANG)
    print("Wrote", sum(1 for p in ROOT.rglob("*") if p.is_file()), "files")
