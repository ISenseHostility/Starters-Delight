/* A row of equally wide panels on one shared counter, separated by arrows if they are steps. */
(function (PX) {
  'use strict';
  const { C, S, px, rect, frame, still, draw } = PX;

  /**
   * panels: [{ name, text, back(c, x0, x1, inner), paint(c, middle, frame) }]. `floor` is the height everything stands on.
   * Returns nothing; the renderer takes over.
   */
  PX.panels = ({ height, floor, frames, panels, arrows = false }) => {
    const W = 200, step = W / panels.length;
    document.getElementById('art').style.height = height * 8 + 'px';
    const row = document.querySelector('.panels');
    panels.forEach(({ name, text }) => {
      const panel = document.createElement('div');
      panel.className = 'panel';
      panel.innerHTML = '<b></b><span></span>';
      panel.children[0].textContent = name;
      panel.children[1].innerHTML = text;
      row.append(panel);
    });
    row.style.top = (floor + 5) * 8 + 'px';
    let inside;
    const inner = (x, y) => inside(x, y) && x > 0 && y > 0 && x < W - 1 && y < height - 1;
    const back = still(W, height, (c) => {
      inside = frame(c, W, height, 4, C.ink, null);
      for (let y = 0; y < height; y++) for (let x = 0; x < W; x++) if (inner(x, y)) px(c, x, y, y >= floor + 3 ? C.b1 : C.b2);
      panels.forEach((panel, i) => {
        const x0 = Math.round(i * step), x1 = Math.round((i + 1) * step);
        panel.back(c, x0, x1, inner);
        if (i) for (let y = 1; y < floor + 3; y++) { px(c, x0 - 1, y, C.ink); px(c, x0, y, C.ink); }
      });
      for (let x = 1; x < W - 1; x++) px(c, x, floor + 3, C.ink);
      frame(c, W, height, 4, C.ink, null);
    });
    return PX.show(W, height, 8, (c, f) => {
      back(c);
      panels.forEach((panel, i) => panel.paint(c, Math.round((i + 0.5) * step), f));
      if (arrows) for (let i = 1; i < panels.length; i++) {
        const spr = S.next(), x = Math.round(i * step - spr.w / 2);
        draw(c, spr, x + (Math.sin(2 * Math.PI * (f / frames * 2 - i * 0.2)) > 0.4 ? 1 : 0), Math.round(floor / 2) - 2);
      }
      frame(c, W, height, 4, C.ink, null);
    }, frames);
  };

  /** The usual backdrop: a warm brick wall and a counter. */
  PX.kitchen = (floor, warm = 0.75) => (c, x0, x1, inner) => {
    const mid = (x0 + x1) / 2, inPanel = (x, y) => inner(x, y) && x >= x0 && x < x1;
    PX.bricks(c, x0, 0, x1 - x0, floor, (x, y) => warm - Math.hypot(x - mid, (y - floor * 0.6) * 1.1) / 44, inPanel);
    for (let x = x0; x < x1; x++) for (let y = floor; y < floor + 3; y++) if (inPanel(x, y)) px(c, x, y, [C.w5, C.w4, C.w2][y - floor]);
  };
})(PX);
