# Starter's Delight

A Farmer's Delight addon about a living sourdough starter. Catch wild yeast, name it, feed it, bake with it and pass it on.

**Prototype 0.2.1** for Minecraft 1.21.1, NeoForge 21.1.219 or newer, and Farmer's Delight 1.3 or newer.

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

### Merging starters

Stir a scoop into another starter to merge them. The first click tells you what will happen, the second one does it.

- The starter in the jar keeps its name and main strain. The main strain of the scoop becomes its second strain, which works half as strong in bread.
- The result has the average age of both, so think twice before merging an heirloom with a young one.
- There is a 10% chance of a mutation, which is passed on in later merges: **Hardy** (copes twice as long without food), **Lively** (dough rises twice as fast) or **Potent** (bread effects are 50% stronger).
- Starters remember their parents, where they were caught and who gave them away.

### Dough Blobs

A starter that gets no food for 9 days climbs out of its jar and becomes a **Dough Blob**. On the last day you can hear and see it pushing at the lid.

- It keeps its strains, age, name and family. If it dies, it leaves some dough and a scoop of itself, so you can start it again in a jar of water and flour. The scoop does not burn or despawn, but it can fall into the void.
- It hops after flour, dough, wheat and bread, and eats them from the ground (unless `mobGriefing` is off).
- Three meals calm it down. Then use an empty Starter Jar on it to bring it home.
- A jar with a block on every side keeps it in. So does ice. Jars in your inventory are safe too.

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
./gradlew runVisualTestStarters   # scripted playthrough: catching, merging, dough blobs
./gradlew runVisualTestBaking     # scripted playthrough: rising, carving, baking, eating
```

The playthroughs save screenshots in `run-visual-*/screenshots`.

`./gradlew runGameTestServer` runs the tests in `StartersDelightGameTests` on a headless server.
They compile but have not been run yet, so expect to adjust them.

- `culture/` holds the rules (strains, ageing, hunger), without any world access.
- `block/`, `entity/`, `item/`, `recipe/`, `effect/` connect the rules to the game. `client/` has the carving screen and rendering.
- `tools/generate_resources.py` writes every texture, model, recipe and translation. The textures are placeholders.
- `tools/check_resources.py` finds missing textures, models and translations.

## Not in the prototype yet

Dried flakes, village heirlooms, the lush cave and deep dark strains, and toppings.
