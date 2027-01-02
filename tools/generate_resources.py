#!/usr/bin/env python3
"""Writes the textures, models, recipes, loot tables and tags of Starter's Delight for every Minecraft version.

Run from the project folder: python3 tools/generate_resources.py   (needs Pillow)
Textures are placeholder pixel art. To replace one, delete its line here and put your own PNG in its place.

A file that is the same for every version ends up in common/src/main/resources, all others in the overlay folders
that versions/*.properties list. That sorting is automatic, see write_everything().
"""
import io
import json
import random
from pathlib import Path

from PIL import Image

from translations import LANGUAGES

COMMON = Path(__file__).resolve().parent.parent / "common/src"
MOD = "startersdelight"
MOODS = ["water", "batter", "happy", "hungry", "sour", "asleep"]  # order of JarContents.Mood after EMPTY

TARGETS = ["1.20.1", "1.21.1", "26.1", "26.2", "26.3", "26.4"]
OVERLAYS = {  # biggest first, keep in sync with versions/*.properties
    "main": set(TARGETS),
    "from_1.21": set(TARGETS) - {"1.20.1"},
    "before_26": {"1.20.1", "1.21.1"},
    "mc26": {"26.1", "26.2", "26.3", "26.4"},
    "from_26.2": {"26.2", "26.3", "26.4"},
    "mc26.1_to_26.3": {"26.1", "26.2", "26.3"},
    "from_26.3": {"26.3", "26.4"},
    "mc26.1_to_26.2": {"26.1", "26.2"},
    **{f"mc{target}": {target} for target in TARGETS},
}
files = {target: {} for target in TARGETS}  # target -> path inside of resources/ -> bytes


def write(path, content, targets=TARGETS):
    for target in targets:
        assert path not in files[target], f"{path} is written twice for {target}"
        files[target][path] = content


def write_json(path, value, targets=TARGETS):
    write(path, (json.dumps(value, indent=2, ensure_ascii=False) + "\n").encode("utf-8"), targets)


def asset(path, value, targets=TARGETS):
    write_json(f"assets/{MOD}/{path}.json", value, targets)


def save(image, name, targets=TARGETS):
    buffer = io.BytesIO()
    image.save(buffer, "PNG", optimize=True)
    write(f"assets/{MOD}/textures/{name}.png", buffer.getvalue(), targets)


def write_everything():
    """Puts every file into the biggest overlay whose versions all have exactly the same content."""
    layout = {}
    for path in sorted({path for target in TARGETS for path in files[target]}):
        missing = {target for target in TARGETS if path in files[target]}
        for overlay, versions in OVERLAYS.items():
            if versions <= missing and len({files[version][path] for version in versions}) == 1:
                layout[COMMON / overlay / "resources" / path] = files[min(versions)][path]
                missing -= versions
        assert not missing
    for overlay in OVERLAYS:  # drop what is no longer generated
        for kind in (f"assets/{MOD}", "assets/emi", "data"):
            for old in (COMMON / overlay / "resources" / kind).rglob("*"):
                if old.is_file() and old not in layout:
                    old.unlink()
    for path, content in layout.items():
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_bytes(content)
    for overlay in OVERLAYS:
        for folder in sorted((COMMON / overlay / "resources").rglob("*"), reverse=True):
            if folder.is_dir() and not any(folder.iterdir()):
                folder.rmdir()
    print("Wrote", len(layout), "files for", ", ".join(TARGETS))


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
    write_json(f"assets/{MOD}/textures/block/jar_happy.png.mcmeta", {"animation": {"frametime": 12, "interpolate": True}})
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
    # The pancakes take the color of the strain, the bowl in front and the butter on top do not.
    save(draw([
        "................",
        "....hhhhhhhh....",
        "...hccccccccm...",
        "..mccccccccccd..",
        "..ddmmmmmmmmdd..",
        "..lllllllllllm..",
        "..ddmmmmmmmmdd..",
        "..lllllllllllm..",
        "...dmmmmmmmdd...",
        "................",
        "................",
        "................",
        "................",
        "................",
        "................",
        "................",
    ], {"h": (255, 222, 170), "c": (246, 200, 140), "m": (212, 150, 92), "d": (150, 94, 52), "l": (255, 240, 208)}), "item/sourdough_pancakes")
    save(draw([
        "......yyy.......",
        "......yyyu......",
        ".......uuu......",
        "................",
        "................",
        "................",
        "..o..........o..",
        ".oh..........ho.",
        ".ohh........hbo.",
        ".obhhhhhhhhhbdo.",
        "..obbbbbbbbbdo..",
        "..obbbbbbbbddo..",
        "...odbbbbbddo...",
        "....odddddoo....",
        ".....oooooo.....",
        "................",
    ], {**bowl, "y": (255, 232, 132), "u": (236, 196, 88)}), "item/sourdough_pancakes_bowl")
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
    save(draw([
        "..................",
        "..................",
        "......y....y......",
        ".....y....y.......",
        "......y....y......",
        ".....y....y.......",
        "..................",
        ".....oooooooo.....",
        "...oohhhchhccoo...",
        "..ohhcchhcchccco..",
        ".ohhcccccccccccdo.",
        ".ohcccccccccccddo.",
        ".occcccccccccdddo.",
        ".oddccccccccddddo.",
        "..odddddddddddoo..",
        "...oooooooooooo...",
        "..................",
        "..................",
    ], {"y": (250, 224, 150), "o": (120, 72, 36), "h": (252, 224, 166), "c": (222, 160, 96), "d": (176, 114, 66)}), "mob_effect/hearty")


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


OLD, NEW = ["1.20.1", "1.21.1"], ["26.1", "26.2", "26.3", "26.4"]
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
    asset("models/block/starter_jar", shell)

    def contents(mood, height):
        return box([4.5, 0.5, 4.5], [11.5, height, 11.5], around("contents", up="contents"), tint=mood not in ("water", "batter"))

    parts = [{"apply": {"model": f"{MOD}:block/starter_jar"}}]
    for mood in MOODS:
        for fill in range(1, 5):
            # A happy starter doubles in size, a sour one collapses.
            height = {"happy": 2 + fill * 1.8, "sour": 1 + fill * 0.9}.get(mood, 1.5 + fill * 1.4)
            name = f"starter_jar_{mood}_{fill}"
            asset(f"models/block/jar/{name}", {
                "textures": {"particle": f"{MOD}:block/jar_{mood}", "contents": f"{MOD}:block/jar_{mood}"},
                "elements": [contents(mood, round(height, 1))],
            })
            parts.append({"when": {"mood": mood, "fill": str(fill)}, "apply": {"model": f"{MOD}:block/jar/{name}"}})
    asset("blockstates/starter_jar", {"multipart": parts})

    # Item: the same jar, bigger in the inventory slot, filled according to its mood.
    display = {"gui": {"rotation": [30, 225, 0], "translation": [0, 1.5, 0], "scale": [0.95, 0.95, 0.95]}}
    variants = []
    for index, mood in enumerate(MOODS, start=1):
        name = f"starter_jar_{mood}"
        asset(f"models/item/{name}", {
            **shell, "display": display, "elements": [glass, *cloth, contents(mood, 6.5)],
            "textures": {**textures, "contents": f"{MOD}:block/jar_{mood}"},
        })
        variants.append((index / 10, name))
    item_model("starter_jar", {"parent": f"{MOD}:block/starter_jar", "display": display}, "mood", variants, tints=["jar", "cloth"],
               property_type={"type": "minecraft:range_dispatch", "property": f"{MOD}:mood"})


def item_model(name, model, predicate=None, variants=(), tints=(), property_type=None):
    """The model of an item, and how it picks a variant: overrides before Minecraft 26, an item definition since then."""
    overrides = {"overrides": [{"predicate": {f"{MOD}:{predicate}": value}, "model": f"{MOD}:item/{variant}"} for value, variant in variants]}
    asset(f"models/item/{name}", {**model, **(overrides if variants else {})}, OLD)
    asset(f"models/item/{name}", model, NEW)

    def definition(model_name):
        # Constant white for layers that keep their own color
        colors = [{"type": f"{MOD}:starter", "part": tint} if tint else {"type": "minecraft:constant", "value": -1} for tint in tints]
        return {"type": "minecraft:model", "model": f"{MOD}:item/{model_name}", **({"tints": colors} if colors else {})}

    chosen = definition(name)
    if property_type and property_type["type"] == "minecraft:range_dispatch":
        chosen = {**property_type, "entries": [{"threshold": value, "model": definition(variant)} for value, variant in variants], "fallback": chosen}
    elif property_type:
        chosen = {**property_type, "on_true": definition(variants[0][1]), "on_false": chosen}
    asset(f"items/{name}", {"model": chosen}, NEW)


def has(data):
    return {"type": "minecraft:condition", "property": "minecraft:has_component", "component": f"{MOD}:{data}"}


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
        asset(f"models/block/raw_sourdough_loaf_{rise}", {
            "parent": "minecraft:block/block",
            "textures": {"particle": f"{MOD}:block/raw_loaf_top", "top": f"{MOD}:block/raw_loaf_top", "side": f"{MOD}:block/raw_loaf_side"},
            "elements": [box(a, b, around("side", up="top", down="top"), tint=True) for a, b in boxes],
        })
    asset("blockstates/raw_sourdough_loaf", {"variants": {
        f"facing={facing},rise={rise}": state(f"raw_sourdough_loaf_{rise}", facing) for facing in rotation for rise in range(3)}})

    for eaten in range(4):
        edge = 2 + 3 * eaten  # keep in sync with BakedLoafBlock.cutEdge
        lower = around("side", up="top", down="bottom")
        upper = around("side", up="top")
        if eaten:
            lower["west"] = upper["west"] = "crumb"
        asset(f"models/block/sourdough_loaf_{eaten}", {
            "parent": "minecraft:block/block",
            "textures": {"particle": f"{MOD}:block/loaf_top", **{k: f"{MOD}:block/loaf_{k}" for k in ("top", "side", "bottom", "crumb")}},
            "elements": [
                box([edge, 0, 2], [14, 6, 14], lower, tint={"top", "side", "bottom"}),
                box([max(3, edge), 6, 3], [13, 8, 13], upper, tint={"top", "side", "bottom"}),
            ],
        })
    asset("blockstates/sourdough_loaf", {"variants": {
        f"eaten={eaten},facing={facing}": state(f"sourdough_loaf_{eaten}", facing) for facing in rotation for eaten in range(4)}})

    display = {"gui": {"rotation": [30, 225, 0], "translation": [0, 2.5, 0], "scale": [0.8, 0.8, 0.8]}}
    asset("models/item/raw_sourdough_loaf_risen", {"parent": f"{MOD}:block/raw_sourdough_loaf_2", "display": display})
    item_model("raw_sourdough_loaf", {"parent": f"{MOD}:block/raw_sourdough_loaf_0", "display": display}, "risen",
               [(1, "raw_sourdough_loaf_risen")], tints=["raw_loaf"], property_type=has("risen"))
    item_model("sourdough_loaf", {"parent": f"{MOD}:block/sourdough_loaf_0", "display": display}, tints=["loaf"])


def flat_items():
    def flat(*layers):
        return {"parent": "minecraft:item/generated", "textures": {f"layer{i}": f"{MOD}:item/{layer}" for i, layer in enumerate(layers)}}

    item_model("flour", flat("flour"))
    item_model("starter_bowl", flat("starter_bowl", "starter_bowl_contents"), tints=[None, "bowl"])
    item_model("sourdough_slice", flat("sourdough_slice", "sourdough_slice_crumb"), tints=["loaf"])
    item_model("sourdough_pancakes", flat("sourdough_pancakes", "sourdough_pancakes_bowl"), tints=["loaf"])
    asset("models/item/scoring_stencil_filled", flat("scoring_stencil_filled"))
    item_model("scoring_stencil", flat("scoring_stencil"), "filled", [(1, "scoring_stencil_filled")], property_type=has("stencil"))
    # Spawn eggs have a picture of their own since Minecraft 1.21.5
    asset("models/item/dough_blob_spawn_egg", {"parent": "minecraft:item/template_spawn_egg"}, OLD)
    asset("models/item/dough_blob_spawn_egg", flat("dough_blob_spawn_egg"), NEW)
    asset("items/dough_blob_spawn_egg", {"model": {"type": "minecraft:model", "model": f"{MOD}:item/dough_blob_spawn_egg"}}, NEW)
    save(draw([
        "................",
        "......oooo......",
        ".....occcco.....",
        "....occccsso....",
        "...occhccccso...",
        "...ohhhhhhhho...",
        "..ohhhhhhhhhso..",
        "..ohhehhhhehso..",
        "..ohhehhhhehso..",
        "..ohhhhmmhhhso..",
        "..ohphhhhhhpso..",
        "..ohhhhhhhhsso..",
        "...ohhhhhhsso...",
        "....osssssso....",
        ".....oooooo.....",
        "................",
    ], {"o": (150, 120, 78), "c": (236, 232, 224), "h": (250, 243, 228), "s": (224, 208, 176), "e": (74, 54, 44), "m": (120, 84, 64), "p": (246, 184, 164)}),
        "item/dough_blob_spawn_egg", NEW)


# ---------------------------------------------------------------- data

def data(target, folder, name, value, namespace=MOD):
    """Data folders lost their plural in Minecraft 1.21."""
    if target == "1.20.1":
        folder = {"recipe": "recipes", "loot_table": "loot_tables", "advancement": "advancements",
                  "tags/item": "tags/items", "tags/block": "tags/blocks"}.get(folder, folder)
    write_json(f"data/{namespace}/{folder}/{name}.json", value, [target])


def recipes(target):
    before_components, before_26 = target == "1.20.1", target in OLD

    def ingredient(name):
        if not before_26:
            return name
        return {"tag": name[1:]} if name.startswith("#") else {"item": name}

    def result(name, count=1):
        amount = {"count": count} if count > 1 else {}
        return {"item": name, **amount} if before_components else {"id": name, **amount}

    def shapeless(name, output, *ingredients, count=1, **extra):
        data(target, "recipe", name, {"type": "minecraft:crafting_shapeless", "category": "misc", **extra,
                                      "ingredients": [ingredient(i) for i in ingredients], "result": result(output, count)})

    shapeless("flour", f"{MOD}:flour", f"#{MOD}:wheat")
    data(target, "recipe", "starter_jar", {
        "type": "minecraft:crafting_shaped", "category": "misc", "pattern": ["SLS", "G G", "GGG"],
        "key": {"S": ingredient("minecraft:string"), "L": ingredient(f"#{MOD}:jar_lids"), "G": ingredient(f"#{MOD}:glass_panes")},
        "result": result(f"{MOD}:starter_jar")})
    shapeless("scoring_stencil", f"{MOD}:scoring_stencil", "minecraft:paper", "minecraft:honeycomb")
    for count in range(1, 5):
        shapeless(f"raw_sourdough_loaf_{count}", f"{MOD}:raw_sourdough_loaf", f"{MOD}:starter_bowl", *[f"#{MOD}:loaf_dough"] * count,
                  count=count, type=f"{MOD}:levain", group="raw_sourdough_loaf")
    for dough, baked in {"raw_sourdough_loaf": "sourdough_loaf", "starter_bowl": "sourdough_pancakes"}.items():
        for method, time in {"smelting": 200, "smoking": 100, "campfire": 600}.items():
            data(target, "recipe", f"{baked}_{method}", {
                "type": f"{MOD}:loaf_{method}", "category": "food", "ingredient": ingredient(f"{MOD}:{dough}"),
                "result": f"{MOD}:{baked}" if before_components else result(f"{MOD}:{baked}"), "experience": 0.35, "cookingtime": time})


def holding(target, item):
    """Fulfilled once the player has this item or an item with this tag."""
    if target != "1.20.1":
        wanted = {"items": item}
    else:
        wanted = {"tag": item[1:]} if item.startswith("#") else {"items": [item]}
    return {"trigger": "minecraft:inventory_changed", "conditions": {"items": [wanted]}}


def recipe_unlocks(target):
    """Shows recipes in the recipe book once the player holds the item that makes them interesting."""
    def unlock(name, item, *names):
        data(target, "advancement", f"recipes/{name}", {
            "parent": "minecraft:recipes/root", "criteria": {"has_item": holding(target, item)},
            "rewards": {"recipes": [f"{MOD}:{recipe}" for recipe in names]}})

    unlock("flour", f"#{MOD}:wheat", "flour")
    unlock("starter_jar", f"{MOD}:flour", "starter_jar")
    unlock("raw_sourdough_loaf", f"{MOD}:starter_bowl", *[f"raw_sourdough_loaf_{count}" for count in range(1, 5)])
    unlock("sourdough_pancakes", f"{MOD}:starter_bowl", *[f"sourdough_pancakes_{m}" for m in ("smelting", "smoking", "campfire")])
    unlock("sourdough_loaf", f"{MOD}:raw_sourdough_loaf", "scoring_stencil", *[f"sourdough_loaf_{m}" for m in ("smelting", "smoking", "campfire")])


def loot(target):
    newest = target in ("26.3", "26.4")  # Loot tables were renovated in Minecraft 26.3

    def function(name, condition=None, **values):
        return {"type" if newest else "function": name, **values, **when(condition)}

    def when(condition):
        if not condition:
            return {}
        return {"condition": condition} if newest else {"conditions": [condition]}

    def state(block, **properties):
        if newest:
            return {"type": "minecraft:match_block", "blocks": f"{MOD}:{block}", "state": properties}
        return {"condition": "minecraft:block_state_property", "block": f"{MOD}:{block}", "properties": properties}

    def item(name, *functions, condition=None):
        return {"type": "minecraft:item", "name": name, **when(condition), **({"modifier" if newest else "functions": list(functions)} if functions else {})}

    def block(name, *entries, survives=True):
        condition = {"type" if newest else "condition": "minecraft:survives_explosion"} if survives else None
        data(target, "loot_table", f"blocks/{name}", {"type": "minecraft:block", "pools": [{"rolls": 1, **when(condition), "entries": list(entries)}]})

    copy = function(f"{MOD}:copy_block_data")
    # Like a shulker box: no explosion may cost a player a starter that took months to raise
    block("starter_jar", item(f"{MOD}:starter_jar", copy), survives=False)
    block("raw_sourdough_loaf", item(f"{MOD}:raw_sourdough_loaf", copy))
    slices = [item(f"{MOD}:sourdough_slice", function("minecraft:set_count", count=4 - eaten), copy, condition=state("sourdough_loaf", eaten=str(eaten)))
              for eaten in range(1, 4)]
    block("sourdough_loaf", {"type": "minecraft:alternatives", "children": [
        item(f"{MOD}:sourdough_loaf", copy, condition=state("sourdough_loaf", eaten="0")), *slices]}, survives=False)

    # A blob that burns to death is bread.
    amount = function("minecraft:set_count", count={"type": "minecraft:uniform", "min": 1, "max": 3})
    bonus = {"count": {"type": "minecraft:uniform", "min": 0, "max": 1}} if target != "1.20.1" else {"count": {"min": 0, "max": 1}}
    looting = function("minecraft:looting_enchant", **bonus) if target == "1.20.1" else function("minecraft:enchanted_count_increase", enchantment="minecraft:looting", **bonus)
    burning = {"type" if newest else "condition": "minecraft:entity_properties", "entity": "this",
               "predicate": {"flags" if target in (*OLD, "26.1") else "minecraft:flags": {"is_on_fire": True}}}
    data(target, "loot_table", "entities/dough_blob", {"type": "minecraft:entity", "pools": [{"rolls": 1, "entries": [
        {"type": "minecraft:alternatives", "children": [item("minecraft:bread", amount, looting, condition=burning), item(f"{MOD}:flour", amount, looting)]}]}]})


def tags(target):
    def tag(folder, name, *values, namespace=MOD, maybe=()):
        """maybe: tags and items of other mods and loaders, skipped if they do not exist."""
        data(target, f"tags/{folder}", name, {"values": [*values, *({"id": value, "required": False} for value in maybe)]}, namespace)

    tag("item", "wheat", "minecraft:wheat", maybe=["#c:crops/wheat", "#forge:crops/wheat"])
    tag("item", "glass_panes", "minecraft:glass_pane", maybe=["#c:glass_panes", "#forge:glass_panes"])
    tag("item", "jar_lids", "#minecraft:wool_carpets", maybe=["farmersdelight:canvas"])
    tag("item", "loaf_dough", f"{MOD}:flour", maybe=["farmersdelight:wheat_dough", "#c:foods/dough/wheat", "#c:foods/doughs/wheat", "#forge:dough/wheat"])
    tag("item", "carving_tools", "minecraft:shears", maybe=["#farmersdelight:tools/knives", "#c:tools/knives", "#c:tools/knife", "#forge:tools/knives"])
    tag("item", "starter_food", f"{MOD}:flour", maybe=["#c:flours", "#c:flour", "#forge:flour"])
    # No sourdough in here: it does not eat its own family.
    tag("item", "dough_blob_food", f"#{MOD}:starter_food", "minecraft:wheat", "minecraft:bread",
        maybe=["farmersdelight:wheat_dough", "#c:foods/dough", "#c:foods/doughs", "#c:dough", "#forge:dough"])
    tag("block", "heat_sources", "minecraft:magma_block", "minecraft:lava", "minecraft:furnace", "minecraft:smoker", "minecraft:blast_furnace",
        "#minecraft:campfires", "#minecraft:fire", maybe=["#farmersdelight:heat_sources"])
    tag("worldgen/biome", "bog_biomes", "minecraft:swamp", "minecraft:mangrove_swamp", maybe=["#c:is_swamp", "#c:swamp", "#forge:is_swamp"])
    tag("block", "mineable/knife", f"{MOD}:raw_sourdough_loaf", f"{MOD}:sourdough_loaf", namespace="farmersdelight")

    # What other mods may find our items under. Only whole loaves count as bread: slices would make four breads out of one loaf.
    if target == "1.20.1":
        for namespace, names in {"forge": {"flour": f"#forge:flour/wheat", "flour/wheat": f"{MOD}:flour", "bread": "#forge:bread/wheat", "bread/wheat": f"{MOD}:sourdough_loaf"},
                                 "c": {"flour": f"{MOD}:flour", "bread": f"{MOD}:sourdough_loaf"}}.items():
            for name, value in names.items():
                tag("item", name, value, namespace=namespace)
    else:
        tag("item", "flours", "#c:flours/wheat", namespace="c")
        tag("item", "flours/wheat", f"{MOD}:flour", namespace="c")
        tag("item", "foods/bread", f"{MOD}:sourdough_loaf", namespace="c")
        tag("item", "foods/edible_when_placed", f"{MOD}:sourdough_loaf", namespace="c")


def dispensing(target):
    """What dispensers do with flour. Older versions have this in Dispensing.java."""
    if target == "26.4":
        # Without a jar in front, the same as other items
        data(target, "dispense_behavior", "flour", [{"type": name} for name in (f"{MOD}:feed_starter", "minecraft:equip_sulfur_cube", "minecraft:drop_item")])


def guide():
    """Pages for the recipe viewer EMI about everything that has no recipe. It only reads them from its own namespace."""
    for name, texts in {"starter_jar": ["catch", "feed", "blob"], "starter_bowl": ["share"], "raw_sourdough_loaf": ["rise"],
                        "sourdough_slice": ["slice"], "scoring_stencil": ["stencil"]}.items():
        write_json(f"assets/emi/recipe/additions/{MOD}/{name}.json",
                   {"type": "emi:info", "stacks": f"item:{MOD}:{name}", "text": [f"guide.{MOD}.{text}" for text in texts]}, OLD)


def advancements(target):
    def advancement(name, icon, parent=None, custom_trigger=None, **display):
        done = {"trigger": f"{MOD}:{custom_trigger}"} if custom_trigger else holding(target, icon)
        value = {
            "display": {"icon": {"item" if target == "1.20.1" else "id": icon}, "title": {"translate": f"advancements.{MOD}.{name}.title"},
                        "description": {"translate": f"advancements.{MOD}.{name}.description"}, **display},
            "criteria": {"done": done},
        }
        if parent:
            value["parent"] = f"{MOD}:{parent}"
        data(target, "advancement", name, value)

    background = f"{MOD}:textures/block/loaf_bottom.png" if target in OLD else f"{MOD}:block/loaf_bottom"
    advancement("root", f"{MOD}:flour", background=background, show_toast=False, announce_to_chat=False)
    advancement("starter_jar", f"{MOD}:starter_jar", "root")
    advancement("starter_bowl", f"{MOD}:starter_bowl", "starter_jar")
    advancement("sourdough_loaf", f"{MOD}:sourdough_loaf", "starter_bowl")
    advancement("sourdough_pancakes", f"{MOD}:sourdough_pancakes", "starter_bowl")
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
    "item.startersdelight.sourdough_pancakes": "Sourdough Pancakes",
    "item.startersdelight.scoring_stencil": "Scoring Stencil",
    "block.startersdelight.starter_jar": "Starter Jar",
    "block.startersdelight.raw_sourdough_loaf": "Raw Sourdough Loaf",
    "block.startersdelight.sourdough_loaf": "Sourdough Loaf",
    "effect.startersdelight.frostproof": "Frostproof",
    "effect.startersdelight.frostproof.description": "Powder snow cannot freeze you.",
    "effect.startersdelight.hearty": "Hearty",
    "effect.startersdelight.hearty.description": "Slowly refills your saturation.",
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
    "tooltip.startersdelight.bowl_hint": "Craft with flour or dough, or bake into pancakes",
    "tooltip.startersdelight.bowl_hint_more": "Start a new jar, or stir into another starter",
    "tooltip.startersdelight.made_with": "Made with %s",
    "tooltip.startersdelight.loaf_strain": "%s %s sourdough",
    "tooltip.startersdelight.half_strength": "Half as strong as bread",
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
    "message.startersdelight.ready_to_score": "Risen! Carve it with a knife or shears, or pick it up and bake it.",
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
    "advancements.startersdelight.sourdough_pancakes.title": "Nothing Goes to Waste",
    "advancements.startersdelight.sourdough_pancakes.description": "Bake a leftover scoop of starter into pancakes",
    "advancements.startersdelight.scoring_stencil.title": "Signature Loaf",
    "advancements.startersdelight.scoring_stencil.description": "Make a stencil to carve every loaf the same way",
    "guide.startersdelight.catch": "Add water, then flour, and leave the jar where it is. After a while, wild yeast moves in. The place decides which strain you get: Frost in snowy biomes, Bog in swamps, Ember in the Nether, and Meadow everywhere else.",
    "guide.startersdelight.feed": "Feed it flour when it gets hungry. A sour starter needs 3 flour at once. If it gets nothing for too long, it climbs out of the jar. Next to ice it falls asleep and doesn't get hungry.",
    "guide.startersdelight.blob": "Has it already run away? Drop some flour, wheat or bread. After three meals it is calm, and you can catch it with an empty jar.",
    "guide.startersdelight.share": "Use an empty bowl on a jar with a happy starter to take a scoop. Put it into a jar of water and flour to start a copy, or stir it into another starter to merge them.",
    "guide.startersdelight.rise": "Put it down and let it rise. Next to something hot it goes faster, in the cold it takes longer. Once it has risen, you can carve it with shears or a knife. Then pick it up and bake it.",
    "guide.startersdelight.slice": "Put a Sourdough Loaf down and use shears or a knife on it. With Farmer's Delight, you can also slice a whole loaf on a Cutting Board.",
    "guide.startersdelight.stencil": "Use it on a carved loaf to copy its pattern, then on other risen loaves to carve them the same way. Sneak and use it in the air to clear it.",
}

if __name__ == "__main__":
    textures()
    blob_textures()
    jar_models()
    loaf_models()
    flat_items()
    for version in TARGETS:
        recipes(version)
        recipe_unlocks(version)
        loot(version)
        tags(version)
        dispensing(version)
        advancements(version)
    guide()
    asset("lang/en_us", LANG)
    for language, texts in LANGUAGES.items():
        asset(f"lang/{language}", {key: texts[key] for key in LANG})
    write_everything()
