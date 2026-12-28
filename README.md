# Starter's Delight

A Farmer's Delight addon about a living sourdough starter. Catch wild yeast, name it, feed it, bake with it and pass it on.

**Prototype 0.1.0** for Minecraft 1.21.1, NeoForge 21.1.219 or newer, and Farmer's Delight 1.3 or newer.

## How to play

1. Craft **Flour** from wheat, and a **Starter Jar** from 5 glass panes, 2 string and 1 canvas.
2. Use a water bottle on the jar, then flour. After 2 days it has caught wild yeast. The biome decides the strain.
3. Feed it flour. It gets hungry after 3 days and sour after 6. A sour starter needs 3 flour at once.
4. Take a scoop with an empty bowl. Craft it with 1 to 4 Wheat Dough to get as many raw loaves.
5. Put a loaf down and let it rise overnight. It rises faster next to heat and slower in the cold.
6. Use a knife on the risen loaf to carve a pattern, then pick it up and bake it in a furnace, smoker, campfire or stove.
7. Put the bread down and eat it slice by slice, or cut slices off with a knife.

| Strain | Caught in | One slice gives |
|---|---|---|
| Meadow | everywhere else | Nourishment |
| Frost | snowy and frozen biomes | Frostproof (powder snow cannot freeze you) |
| Bog | swamps | shortens harmful effects |
| Ember | the Nether | short Fire Resistance, and the dough rises 10 times as fast |

Older starters make stronger bread, with steps at 7, 30 and 100 days.

Good to know:
- A name tag names the starter. So does renaming the jar in an anvil.
- Next to ice a starter sleeps: it does not age and does not get hungry.
- A scoop in a jar of water and flour starts a copy with the same strain, age and name.
- A **Scoring Stencil** (paper and honeycomb) copies a pattern onto other loaves, so a batch stacks.
- Times can be changed per world in the mod's config screen.

## Development

```bash
./gradlew build           # jar in build/libs
./gradlew runClient       # play it
./gradlew test            # fast tests for the rules
./gradlew runVisualTest   # scripted playthrough, screenshots in run-visual/screenshots
```

`./gradlew runGameTestServer` runs the tests in `StartersDelightGameTests` on a headless server.
They compile but have not been run yet, so expect to adjust them.

- `culture/` holds the rules (strains, ageing, hunger), without any world access.
- `block/`, `item/`, `recipe/`, `effect/` connect the rules to the game. `client/` has the carving screen and rendering.
- `tools/generate_resources.py` writes every texture, model, recipe and translation. The textures are placeholders.
- `tools/check_resources.py` finds missing textures, models and translations.

## Not in the prototype yet

Merging two starters, the Dough Blob, dried flakes, village heirlooms, the lush cave and deep dark strains, and toppings.
