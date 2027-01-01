#!/usr/bin/env node
/*
 * Renders every branding image from the HTML sources in ./src. Pages that move become GIFs, all others PNGs.
 *
 *   node render.js            render everything
 *   node render.js header     render only outputs whose path contains "header"
 *
 * Needs Chromium: npm install && npx playwright install chromium
 */
const path = require('path');
const fs = require('fs');
const { chromium } = require('playwright');
const { GIFEncoder } = require('gifenc');
const { PNG } = require('pngjs');

const ROOT = __dirname;
const REPO = path.resolve(ROOT, '..');
const FRAME_MS = 80;

const headers = [
  ['about', 'About', 'jar'],
  ['features', 'Features', 'star'],
  ['first-loaf', 'Your first loaf', 'loaf'],
  ['strains', 'Four strains', 'blob'],
  ['dough-blob', 'Dough Blobs', 'escape'],
  ['recipes', 'Recipes', 'scroll'],
  ['installation', 'Installation', 'arrow'],
  ['configuration', 'Configuration', 'gear'],
  ['compatibility', 'Compatibility', 'puzzle'],
  ['faq', 'FAQ', 'question'],
  ['building', 'Building from source', 'hammer'],
  ['support', 'Support', 'bubble'],
];

const badges = [
  ['curseforge', 'platform', { platform: 'curseforge' }],
  ['github', 'platform', { platform: 'github' }],
  ['fabric', 'loader', { loader: 'fabric' }],
  ['forge', 'loader', { loader: 'forge' }],
  ['neoforge', 'loader', { loader: 'neoforge' }],
  ['farmers-delight', 'optional', { name: "Farmer's Delight" }],
  ['minecraft', 'minecraft', { versions: '1.20.1 · 1.21.1 · 26.x' }],
  ['lts', 'lts', {}],
];

const items = ['flour', 'starter_jar', 'starter_bowl', 'raw_loaf', 'loaf', 'slice', 'pancakes', 'scoring_stencil', 'dough_blob'];

const jobs = [
  { page: 'icon.html', query: { scale: 16 }, out: 'icon.gif' },
  { page: 'icon.html', query: { scale: 16, still: 1 }, out: 'icon.png' },
  { page: 'icon.html', query: { scale: 8, still: 1 }, out: '../common/src/main/resources/startersdelight.png' },
  { page: 'banner.html', out: 'banner.gif' },
  { page: 'life.html', out: 'life.gif' },
  { page: 'first-loaf.html', out: 'first-loaf.gif' },
  { page: 'strains.html', out: 'strains.gif' },
  { page: 'blob.html', out: 'blob.gif' },
  { page: 'footer.html', out: 'footer.gif' },
  ...headers.map(([file, title, icon]) => ({ page: 'header.html', query: { title, icon }, out: `headers/${file}.gif` })),
  ...items.map((item) => ({ page: 'item.html', query: { item }, out: `items/${item}.png` })),
  ...badges.map(([file, kind, query]) => ({ page: 'badge.html', query: { kind, ...query }, out: `badges/${file}.png` })),
];

/** All frames as one looping GIF. Pixels that stay the same are left out, which keeps the files small. */
function gif(frames, delay) {
  const { width, height } = frames[0];
  // One palette for everything, or the dithering would flicker. Index 0 is "same as before" and see-through.
  const seen = new Map();
  for (const { data } of frames) for (let i = 0; i < data.length; i += 4) {
    if (data[i + 3] > 127) { const rgb = (data[i] << 16) | (data[i + 1] << 8) | data[i + 2]; seen.set(rgb, (seen.get(rgb) || 0) + 1); }
  }
  let palette, find;
  if (seen.size <= 255) {
    const colors = [...seen.keys()], index = new Map(colors.map((rgb, i) => [rgb, i + 1]));
    palette = [[0, 0, 0], ...colors.map((rgb) => [rgb >> 16, (rgb >> 8) & 255, rgb & 255])];
    find = (rgb) => index.get(rgb);
  } else {
    // Too many because of smooth letters: keep the 255 most used and send the rest to their nearest neighbour.
    const colors = [...seen.entries()].sort((a, b) => b[1] - a[1]).slice(0, 255).map(([rgb]) => rgb), index = new Map(colors.map((rgb, i) => [rgb, i + 1]));
    palette = [[0, 0, 0], ...colors.map((rgb) => [rgb >> 16, (rgb >> 8) & 255, rgb & 255])];
    find = (rgb) => {
      if (!index.has(rgb)) {
        const [r, g, b] = [rgb >> 16, (rgb >> 8) & 255, rgb & 255];
        let best = 1, distance = Infinity;
        for (let i = 1; i < palette.length; i++) {
          const d = (palette[i][0] - r) ** 2 + (palette[i][1] - g) ** 2 + (palette[i][2] - b) ** 2;
          if (d < distance) { distance = d; best = i; }
        }
        index.set(rgb, best);
      }
      return index.get(rgb);
    };
  }
  const encoder = GIFEncoder();
  let shown = null;
  frames.forEach(({ data }, number) => {
    const full = new Uint8Array(width * height);
    for (let p = 0; p < full.length; p++) {
      const i = p * 4;
      full[p] = data[i + 3] > 127 ? find((data[i] << 16) | (data[i + 1] << 8) | data[i + 2]) : 0;
    }
    const changed = shown ? full.map((color, p) => (color === shown[p] ? 0 : color)) : full;
    shown = full;
    encoder.writeFrame(changed, width, height, { palette: number ? undefined : palette, delay, transparent: true, transparentIndex: 0, dispose: 1, repeat: 0 });
  });
  encoder.finish();
  return Buffer.from(encoder.bytes());
}

(async () => {
  const filter = process.argv[2];
  // File access lets the pages read the mod's own textures from common/.
  const browser = await chromium.launch({ args: ['--allow-file-access-from-files'] });
  let failed = false;
  const queue = jobs.filter((job) => !filter || job.out.includes(filter));
  const work = async () => {
    const page = await browser.newPage({ viewport: { width: 2000, height: 1200 }, deviceScaleFactor: 1 });
    page.on('pageerror', (e) => { failed = true; console.error('page error:', e.message); });
    page.on('console', (m) => { if (m.type() === 'error') { failed = true; console.error('console:', m.text()); } });
    for (let job; (job = queue.shift());) {
      const url = new URL('file://' + path.join(ROOT, 'src', job.page));
      for (const [key, value] of Object.entries(job.query || {})) url.searchParams.set(key, value);
      await page.goto(url.href);
      await page.waitForSelector('body[data-ready="1"]', { timeout: 15000 });
      const out = path.resolve(ROOT, job.out);
      fs.mkdirSync(path.dirname(out), { recursive: true });
      const art = page.locator('#art');
      const count = job.out.endsWith('.gif') ? await page.evaluate(() => window.FRAMES) : 1;
      const shots = [];
      for (let frame = 0; frame < count; frame++) {
        await page.evaluate((number) => window.renderFrame(number), frame);
        shots.push(await art.screenshot({ omitBackground: true }));
      }
      fs.writeFileSync(out, job.out.endsWith('.gif') ? gif(shots.map((shot) => PNG.sync.read(shot)), FRAME_MS) : shots[0]);
      console.log('rendered', path.relative(REPO, out), `(${count > 1 ? count + ' frames, ' : ''}${Math.ceil(fs.statSync(out).size / 1024)} KB)`);
    }
  };
  await Promise.all([work(), work()]);
  await browser.close();
  if (failed) process.exit(1);
})().catch((e) => {
  console.error(e);
  process.exit(1);
});
