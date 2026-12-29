/*
 * The cast of Starter's Delight: jars, loaves, Dough Blobs, the oven, and icons for section headers.
 * Sprites that move take their pose as a parameter, so a page only has to say what happens in which frame.
 */
(function (PX) {
  'use strict';
  const { C, S, rng, px, rect, sprite, bevel, mask, draw, shaded, dither } = PX;

  const DOUGH = {
    meadow: { fill: C.meadow, light: C.meadowLight, dark: C.meadowDark },
    frost: { fill: C.frost, light: C.frostLight, dark: C.frostDark },
    bog: { fill: C.bog, light: C.bogLight, dark: C.bogDark },
    ember: { fill: C.ember, light: C.emberLight, dark: C.emberDark },
    sour: { fill: C.sour, light: C.sourLight, dark: C.sourDark },
  };
  PX.DOUGH = DOUGH;

  // --------------------------------------------------------------- creatures
  /**
   * A Dough Blob standing on `ground`, centred on `cx`. w and h are its size (change them to squash and stretch it),
   * mood is 'calm', 'wild' or 'blink'.
   */
  S.blob = (c, cx, ground, { w = 18, h = 15, dough = DOUGH.meadow, mood = 'calm', look = 0 } = {}) => {
    const x0 = Math.round(cx - w / 2), y0 = Math.round(ground - h);
    const inside = (x, y) => {
      const u = Math.abs((x + 0.5) / w * 2 - 1), v = (y + 0.5) / h;
      // Round shoulders, heavy at the bottom
      const half = v < 0.45 ? Math.pow(1 - Math.pow(1 - v / 0.45, 3.4), 0.5) * 0.92 : 0.92 + (v - 0.45) * 0.2;
      return u <= half && !(v > 0.93 && u > half - 0.12);
    };
    const body = bevel(w, h, inside, { ...dough, outline: C.ink, paint: (x, y, col) => {
      if (col === dough.fill && y > h * 0.8) return dough.dark;
      if (col === dough.fill && x > w * 0.82) return dither(x, y, 0.6, dough.fill, dough.dark);
      return null;
    } });
    draw(c, body, x0 - 1, y0 - 1);

    // The lid of its jar still sits on its head, askew
    const lid = Math.max(8, Math.round(w * 0.66)), lx = Math.round(cx - lid / 2), tip = (i) => Math.round((i / (lid - 1)) * 2 - 1);
    for (let i = -1; i <= lid; i++) rect(c, lx + i, y0 - 3 + tip(i), 1, i < 0 || i === lid ? 3 : 5, C.ink);
    for (let i = 0; i < lid; i++) {
      px(c, lx + i, y0 - 2 + tip(i), C.canvasLight);
      px(c, lx + i, y0 - 1 + tip(i), i > lid * 0.75 ? C.canvasDark : C.canvas);
      px(c, lx + i, y0 + tip(i), C.string);
    }

    // Face
    const eye = Math.round(h * 0.45) + y0, gap = Math.max(2, Math.round(w * 0.17)), mid = Math.round(cx) + look;
    [mid - gap - 1, mid + gap - 1].forEach((x) => {
      if (mood === 'blink') rect(c, x, eye + 1, 2, 1, C.ink);
      else { rect(c, x, eye, 2, 2, C.ink); px(c, x, eye, C.white); }
    });
    if (mood === 'wild') { px(c, mid - gap - 2, eye - 2, C.ink); px(c, mid - gap - 1, eye - 1, C.ink); px(c, mid + gap, eye - 1, C.ink); px(c, mid + gap + 1, eye - 2, C.ink); }
    if (w > 11) {
      if (mood === 'wild') { rect(c, mid - 2, eye + 3, 4, 2, C.ink); rect(c, mid - 1, eye + 4, 2, 1, C.berry); } else rect(c, mid - 1, eye + 3, 2, 1, C.ink);
      px(c, mid - gap - 3, eye + 2, C.berryLight);
      px(c, mid + gap + 2, eye + 2, C.berryLight);
    }
  };

  /** How a blob hops: t from 0 to 1 is one hop. Returns { lift, w, h } to add to its position and size. */
  PX.hop = (t, height = 8) => {
    if (t < 0.16) return { lift: 0, w: 2, h: -2 };            // crouch
    if (t > 0.86) return { lift: 0, w: 2, h: -2 };            // land
    const k = (t - 0.16) / 0.7;
    return { lift: Math.round(height * 4 * k * (1 - k)), w: k < 0.3 || k > 0.75 ? -1 : 0, h: k < 0.3 || k > 0.75 ? 1 : 0 };
  };

  // --------------------------------------------------------------- the jar
  /**
   * A preserving jar with a canvas lid, standing on `ground`. fill is how full it is (0..1, more than 1 for up to
   * the brim), bubbles are
   * [x 0..1, progress 0..1] pairs, lift raises the lid. wallsOnly draws the
   * glass over something that sits inside.
   */
  S.jar = (c, x0, ground, { w = 24, h = 27, fill = 0.6, dough = DOUGH.meadow, bubbles = [], lift = 0, slosh = 0, water = false, lid = true, wallsOnly = false } = {}) => {
    const y0 = ground - h, small = w < 14, neck = small ? 1 : h < 20 ? 2 : 3;
    const inside = (x, y) => {
      if (y < neck) return small ? x >= 1 && x < w - 1 : x >= 2 && x < w - 2;
      const r = small ? 1 : h < 20 ? 2 : 3, cx = x < r ? r : x >= w - r ? w - 1 - r : x, cy = y < neck + r ? neck + r : y >= h - r ? h - 1 - r : y;
      return Math.hypot(x - cx, y - cy) <= r;
    };
    const top = Math.max(0, h - 2 - Math.round((h - neck - (small ? 2 : 5)) * fill));
    for (let y = -1; y <= h; y++) for (let x = -1; x <= w; x++) {
      const on = (a, b) => a >= 0 && b >= 0 && a < w && b < h && inside(a, b);
      if (on(x, y)) {
        const wall = !on(x - 1, y) || !on(x + 1, y) || !on(x, y + 1);
        if (wallsOnly && !wall) continue;
        const surface = top + Math.round(slosh * Math.sin((x / w) * Math.PI * 2));
        let col;
        if (wall) col = x < w / 2 ? C.glass : C.glassDim;
        else if (fill > 0 && y >= surface) {
          if (y === surface) col = water ? '#dff4ff' : dough.light;
          else if (water) col = dither(x, y, (y - surface) / (h - surface), '#8cc6df', '#5b9fc4');
          else col = x > w * 0.72 ? dither(x, y, 0.5, dough.fill, dough.dark) : y > h - 5 ? dither(x, y, 0.45, dough.fill, dough.dark) : dough.fill;
        } else col = dither(x, y, 0.35, C.b3, C.b4);
        px(c, x0 + x, y0 + y, col);
      } else if (on(x - 1, y) || on(x + 1, y) || on(x, y - 1) || on(x, y + 1)) px(c, x0 + x, y0 + y, C.ink);
    }
    // Bubbles grow on their way up
    bubbles.forEach(([u, t]) => {
      const bx = x0 + 3 + Math.round(u * (w - 8)), by = Math.round(y0 + h - 4 - t * (h - 5 - top));
      const big = t > 0.45;
      if (by <= y0 + top) return;
      px(c, bx, by, dough.light);
      if (!big) px(c, bx, by + 1, dough.dark);
      if (big) { px(c, bx + 1, by, dough.light); px(c, bx, by + 1, dough.dark); px(c, bx + 1, by + 1, dough.dark); }
    });
    // Light on the glass
    for (let y = neck + (small ? 1 : 3); y < h - (small ? 3 : 6); y++) if (small || y % 9 !== 7) px(c, x0 + (small ? 2 : 3), y0 + y, y < h / 2 ? C.white : C.glass);
    if (!small) px(c, x0 + 4, y0 + neck + 3, C.white);
    if (lid) S.lid(c, x0, y0 - lift, w);
  };

  /** The canvas lid: a flat slab with a smaller one on top, tied with brown string. */
  S.lid = (c, x0, y0, w) => {
    if (w < 14) {
      rect(c, x0, y0 - 4, w, 1, C.ink);
      rect(c, x0 - 1, y0 - 3, w + 2, 4, C.ink);
      for (let x = 0; x < w; x++) {
        px(c, x0 + x, y0 - 3, C.canvasLight);
        px(c, x0 + x, y0 - 2, x > w * 0.7 ? C.canvasDark : C.canvas);
        px(c, x0 + x, y0 - 1, C.string);
      }
      return;
    }
    rect(c, x0 + 2, y0 - 6, w - 4, 2, C.ink);
    rect(c, x0 - 2, y0 - 4, w + 4, 6, C.ink);
    rect(c, x0 + 3, y0 - 5, w - 6, 1, C.canvasLight);
    for (let x = -1; x <= w; x++) {
      const shade = x > w * 0.78;
      px(c, x0 + x, y0 - 4, x < 2 || x > w - 3 ? C.ink : C.canvasDark);
      px(c, x0 + x, y0 - 3, C.canvasLight);
      px(c, x0 + x, y0 - 2, shade ? C.canvasDark : (x * 5) % 7 < 2 ? C.canvasLight : C.canvas);
      px(c, x0 + x, y0 - 1, C.string);
      px(c, x0 + x, y0, x % 5 === 3 ? C.ink : shade ? C.canvasDark : C.canvas);
    }
    // Bow
    [[-7, -2], [-3, -2], [-5, -1], [-7, 0], [-6, 0], [-4, 0], [-3, 0]].forEach(([x, y]) => px(c, x0 + w + x, y0 + y, y === -1 ? C.wheat : C.crustDark));
  };

  // ----------------------------------------------------------------- bread
  /** The patterns the carving screen comes with. */
  const CUTS = {
    cross: ['...##...', '...##...', '...##...', '########', '########', '...##...', '...##...', '...##...'],
    wheat: ['.......#', '.#....#.', '..#..#..', '#..##..#', '.#.##.#.', '..####..', '...##...', '...##...'],
    ring: ['...##...', '.##..##.', '.#....#.', '#..##..#', '#..##..#', '.#....#.', '.##..##.', '...##...'],
    heart: ['.##..##.', '########', '########', '########', '.######.', '..####..', '...##...', '........'],
  };
  PX.CUTS = CUTS;

  /**
   * A loaf standing on `ground`, seen from slightly above so that its pattern shows. bake goes from 0 (raw) to 1
   * (golden), rise from 0 (flat) to 1, cells is how many of the 64 cells of the pattern are carved so far.
   */
  S.loaf = (c, cx, ground, { size = 2, bake = 1, rise = 1, cut = 'wheat', cells = 64, crust = null } = {}) => {
    const mix = (a, b) => '#' + [1, 3, 5].map((i) => Math.round(parseInt(a.slice(i, i + 2), 16) * (1 - bake) + parseInt(b.slice(i, i + 2), 16) * bake).toString(16).padStart(2, '0')).join('');
    const baked = crust || { fill: C.crust, light: C.crustLight, dark: C.crustDark, deep: C.crustDeep };
    const fill = mix('#f3e6cc', baked.fill), light = mix(C.flour, baked.light), dark = mix('#cdb48c', baked.dark), deep = mix('#a98a5d', baked.deep), open = mix('#a5793f', '#fdeecb');
    const face = 8 * size, w = face + 6, top = Math.round(4 * size) + 2, front = Math.round((1 + 1.6 * rise) * size) + 1, h = top + front, x0 = Math.round(cx - w / 2), y0 = ground - h;
    const inside = (x, y) => {
      if (x < 0 || y < 0 || x >= w || y >= h) return false;
      const slant = y < top ? Math.round(Math.pow(1 - y / top, 2) * (size + 2)) : 0;
      return Math.min(x - slant, w - 1 - slant - x) >= (y === h - 1 ? size - 1 : 0);
    };
    for (let y = -1; y <= h; y++) for (let x = -1; x <= w; x++) {
      if (!inside(x, y)) {
        if (inside(x - 1, y) || inside(x + 1, y) || inside(x, y - 1) || inside(x, y + 1)) px(c, x0 + x, y0 + y, C.ink);
        continue;
      }
      let col;
      if (y < top) {
        const column = Math.floor((x - 3) / size), row = Math.floor((y - 1) / (top - 1.5) * 8);
        col = !inside(x, y - 1) || !inside(x - 1, y) ? light : (x * 7 + y * 5) % 13 < 2 ? light : x > w * 0.86 ? dither(x, y, 0.5, fill, dark) : fill;
        if (x >= 3 && column < 8 && y > 0 && row >= 0 && row < 8 && CUTS[cut] && CUTS[cut][row][column] === '#' && row * 8 + column < cells) col = open;
      } else if (y === top) col = dark;
      else if (y === h - 1) col = deep;
      else col = x > w * 0.75 ? dither(x, y, 0.6, fill, dark) : y > top + front * 0.55 ? dither(x, y, 0.5, fill, dark) : fill;
      px(c, x0 + x, y0 + y, col);
    }
  };

  /** Steam rising from (x, y): t is the time in the loop. */
  S.steam = (c, x, y, t, color = C.creamDim, height = 12) => {
    for (let i = 0; i < 3; i++) {
      const k = (t + i / 3) % 1, h = Math.round(k * height), sway = Math.round(Math.sin((k * 2 + i * 0.4) * Math.PI) * 1.5);
      const len = k < 0.2 ? 1 : k < 0.7 ? 3 : 2;
      if (k > 0.92) continue;
      for (let j = 0; j < len; j++) if (k < 0.6 || (j + h) % 2) px(c, x + sway + (j === 1 ? 1 : 0) + (i - 1) * 4, y - h - j, color);
    }
  };

  // ------------------------------------------------------------------ fire
  /** Flames w wide on `ground`. frame of frames, always loops. */
  S.fire = (c, x0, ground, w, h, frame, frames, seed = 1) => {
    const rand = rng(seed), tongues = [];
    for (let i = 0; i < Math.ceil(w / 3); i++) tongues.push([rand(), 1 + Math.floor(rand() * 2) * 2 + Math.floor(rand() * 2), 0.55 + rand() * 0.45]);
    for (let x = 0; x < w; x++) {
      const edge = Math.sin(((x + 0.5) / w) * Math.PI);
      const [phase, speed, tall] = tongues[Math.floor(x / 3)];
      const flicker = 0.75 + 0.25 * Math.sin(2 * Math.PI * (frame * speed * 2 / frames + phase));
      const top = Math.round(h * Math.pow(edge, 0.6) * tall * flicker - (x % 3 === 1 ? 0 : 1));
      for (let y = 0; y < top; y++) {
        const k = y / Math.max(1, top) + (1 - edge) * 0.5;
        px(c, x0 + x, ground - 1 - y, k < 0.25 ? C.flameCore : k < 0.55 ? C.flameHot : k < 0.85 ? C.flame : C.spark);
      }
    }
  };

  /** Smell lines above something that has gone sour. */
  S.stink = (c, x, y, t) => {
    [0, 5, 10].forEach((dx, i) => {
      const k = (t + i * 0.37) % 1;
      for (let j = 0; j < 4; j++) if (k < 0.85) px(c, x + dx + (((j + Math.floor(k * 8)) >> 1) & 1), y - Math.round(k * 7) - j, k < 0.5 ? C.leafLight : C.leafDark);
    });
  };

  // ----------------------------------------------------------------- icons
  S.star = () => mask([
    '....#....', '....#....', '...###...', '..#####..', '#########', '..#####..', '...###...', '....#....', '....#....',
  ], { fill: C.wheat, light: C.wheatLight, dark: C.wheatDark, outline: C.ink });

  /** An ear of wheat. */
  S.wheat = () => sprite([
    '.......oo..',
    '......ohwo.',
    '....oohwdo.',
    '...ohwowoo.',
    '...owdohwo.',
    '..ooohwdo..',
    '.ohwowoo...',
    '.owdohwo...',
    '..oohwdo...',
    '...osoo....',
    '..oso......',
    '.oso.......',
    'oso........',
    'oo.........',
  ], { o: C.ink, h: C.wheatLight, w: C.wheat, d: C.wheatDark, s: C.wheatDark });

  /** A paper sack of flour. */
  S.flourBag = () => sprite([
    '..oooooooo..',
    '.offffffffo.',
    '..obbbbbbo..',
    '.offffffcco.',
    'offfffffffco',
    'offfwwfffcco',
    'offwwwwffcco',
    'offwwwwffcco',
    'offfwwfffcco',
    'offffffffcco',
    'offfffffccco',
    '.occcccccco.',
    '..oooooooo..',
  ], { o: C.ink, f: C.flour, c: C.creamDim, b: C.berry, w: C.wheat });

  /** A wooden bowl with a scoop of starter in it. */
  S.bowl = (c, cx, ground, dough = DOUGH.meadow, wobble = 0) => {
    draw(c, sprite([
      '....ooooooo.....',
      '..oolllfffoo....',
      '.olllffffffdoo..',
      'oWWWWWWWWWWWWWo.',
      'owwwwwwwwwwwwso.',
      '.owwwwwwwwwwso..',
      '..owwwwwwwsso...',
      '...oosssssoo....',
      '.....ooooo......',
    ].map((r) => r.slice(0, 15)), { o: C.ink, l: dough.light, f: dough.fill, d: dough.dark, W: C.w5, w: C.w4, s: C.w3 }), Math.round(cx - 7), ground - 9 - wobble);
  };

  /** A kitchen knife, blade down on the left. */
  S.knife = () => sprite([
    '..........ooo.',
    '.........owwdo',
    '........owwdo.',
    '.......owwdo..',
    '......osddo...',
    '....oolsoo....',
    '...ollsso.....',
    '..ollsso......',
    '.ollsso.......',
    'ollsso........',
    'olsso.........',
    'osoo..........',
    '.o............',
  ], { o: C.ink, w: C.w5, d: C.w3, l: C.white, s: C.stoneLight });

  S.arrow = () => mask([
    '..#####..', '..#####..', '..#####..', '..#####..', '#########', '.#######.', '..#####..', '...###...', '....#....',
  ], { fill: C.crust, light: C.crustPale, dark: C.crustDark, outline: C.ink });

  S.tray = () => mask(['#.........#', '#.........#', '###########'], { fill: C.cream, light: C.white, dark: C.creamDark, outline: C.ink });

  S.next = () => mask([
    '....#...', '....##..', '#######.', '########', '#######.', '....##..', '....#...',
  ], { fill: C.cream, light: C.white, dark: C.creamDark, outline: C.ink });

  S.question = () => mask([
    '.#####.', '###.###', '##...##', '....###', '...###.', '..###..', '..##...', '.......', '..##...', '..##...',
  ], { fill: C.cream, light: C.white, dark: C.creamDark, outline: C.ink });

  /** A cog wheel, turned by `angle`. */
  S.gear = (d = 15, angle = 0) => {
    const c = d / 2;
    return bevel(d, d, (x, y) => {
      const dx = x + 0.5 - c, dy = y + 0.5 - c, r = Math.hypot(dx, dy);
      const tooth = (((Math.atan2(dy, dx) + angle) / (Math.PI / 4)) % 1 + 1) % 1 < 0.5;
      return r >= d * 0.16 && (r <= d * 0.36 || (r <= d * 0.5 && tooth));
    }, { fill: C.crust, light: C.crustPale, dark: C.crustDark, outline: C.ink });
  };

  S.puzzle = () => mask([
    '....####........', '...######.......', '...######.......', '....####........', '############....', '############....', '############....', '############.##.',
    '..##############', '..##############', '..##############', '..##############', '############.##.', '############....', '############....', '############....',
  ], { fill: C.leaf, light: C.leafLight, dark: C.leafDark, outline: C.ink });

  /** A speech bubble with `dots` of its three dots written so far. */
  S.bubble = (dots = 3) => bevel(15, 12, (x, y) => {
    const X = x + 0.5, Y = y + 0.5;
    const box = X >= 1 && X <= 14 && Y <= 9 && !((X < 2 || X > 13) && (Y < 1 || Y > 8));
    return box || (Y > 9 && Y <= 12 && X >= 3 && X <= 3 + (12 - Y) * 1.4 + 0.5);
  }, { fill: C.cream, light: C.white, dark: C.creamDark, outline: C.ink,
    paint: (x, y) => ((y === 4 || y === 5) && [4, 7, 10].slice(0, dots).some((k) => x === k || x === k + 1) ? C.b4 : null) });

  S.hammer = () => {
    const head = mask(['.##########.', '############', '############', '.##########.'], { fill: C.stone, light: C.stoneLight, dark: C.stoneDark, outline: C.ink });
    const handle = mask(Array(8).fill('##'), { fill: C.w4, light: C.w5, dark: C.w3, outline: C.ink });
    return PX.compose(head.w, head.h + handle.h - 1, [[handle, 5, head.h - 1], [head, 0, 0]]);
  };

  /** A sheet of paper with a scribbled recipe. */
  S.scroll = () => sprite([
    '.oooooooooooo.', 'oBbbbbbbbbbbbo', 'obwwwwwwwwwwdo', 'obwkkkwkkkkwdo', 'obwwwwwwwwwwdo', 'obwkkkkkwkkwdo', 'obwwwwwwwwwwdo',
    'obwkkwkkkkkwdo', 'obwwwwwwwwwwdo', 'obwkkkkwkkwwdo', 'obwwwwwwwwwwdo', 'oBddddddddddDo', '.oooooooooooo.',
  ], { o: C.ink, B: C.creamDim, b: C.white, w: C.flour, d: C.creamDark, D: C.creamDeep, k: C.creamDeep });

  // --------------------------------------------------------------- scenery
  /** A brick wall with dithered light: light(x, y) from 0 (dark) to 1. */
  PX.bricks = (c, x0, y0, w, h, light, allowed = () => true) => {
    const ramp = [C.b0, C.b1, C.b2, C.b3, C.b4, C.b5];
    for (let y = y0; y < y0 + h; y++) for (let x = x0; x < x0 + w; x++) {
      if (!allowed(x, y)) continue;
      const row = Math.floor(y / 5), shift = row % 2 ? 6 : 0, col = Math.floor((x + shift) / 12);
      const joint = y % 5 === 4 || (x + shift) % 12 === 11;
      const own = ((row * 7 + col * 13) % 5) / 5 * 0.5 - 0.25; // every brick is a little different
      const f = Math.max(0, Math.min(4.99, light(x, y) * 4 + own + (joint ? -1.1 : y % 5 === 0 ? 0.35 : 0)));
      px(c, x, y, dither(x, y, f % 1, ramp[Math.floor(f)], ramp[Math.floor(f) + 1]));
    }
  };

  /** A wooden counter top from `y` down. */
  PX.counter = (c, x0, y, w, h, allowed = () => true) => {
    for (let j = 0; j < h; j++) for (let x = x0; x < x0 + w; x++) {
      if (!allowed(x, y + j)) continue;
      const plank = Math.floor((x + 7) / 23), seam = (x + 7) % 23 === 0;
      let col = j === 0 ? C.w5 : j === 1 ? C.w4 : j === 2 ? C.ink : (x * 3 + j * 11 + plank * 5) % 17 < 3 ? C.w1 : C.w2;
      if (seam && j > 2) col = C.w0;
      px(c, x, y + j, col);
    }
  };

  /** Flour dust: motes drift up and to the side, fading in and out. */
  PX.motes = (c, x0, y0, w, h, count, frame, frames, seed, allowed = () => true, colors = [C.creamDark, C.cream, C.white]) => {
    const rand = rng(seed);
    for (let i = 0; i < count; i++) {
      const x = rand() * w, y = rand() * h, phase = rand(), rise = 5 + rand() * 7, sway = rand() * 2;
      const k = PX.loop(frame, frames, 1, phase), glow = Math.sin(k * Math.PI);
      const X = Math.round(x0 + x + Math.sin(k * Math.PI * 2) * sway), Y = Math.round(y0 + y - k * rise);
      if (glow > 0.2 && allowed(X, Y)) px(c, X, Y, colors[Math.min(colors.length - 1, Math.floor(glow * colors.length))]);
    }
  };
})(PX);
