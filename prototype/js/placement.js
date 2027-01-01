// Where the Tiles go: the rules of docs/brise/tile-grid.md, as the real Home has them in
// home/src/main/kotlin/org/cobogos/home/grid/Placement.kt. Nothing here draws.
// A layout is a Map from the id of a Tile to its cell: { column, row, across, down }, in units.

window.brisePlacement = (() => {
  const SIZES = { small: [1, 1], medium: [2, 2], wide: [4, 2], large: [4, 4] };
  const PUSHING = 0.5;   // how much further a place may be and still win over one where the others must go down
  const STAYING = 0.2;   // how much nearer another place must be to win over the one already aimed at

  const overlaps = (a, b) => a.column < b.column + b.across && b.column < a.column + a.across && a.row < b.row + b.down && b.row < a.row + a.down;
  const holds = (a, b) => b.column >= a.column && b.column + b.across <= a.column + a.across && b.row >= a.row && b.row + b.down <= a.row + a.down;
  const rows = (layout) => Math.max(0, ...[...layout.values()].map((cell) => cell.row + cell.down));
  const inOrder = (layout) => new Map([...layout].sort(([, a], [, b]) => a.row - b.row || a.column - b.column));
  const without = (layout, ids) => new Map([...layout].filter(([id]) => !ids.includes(id)));
  const ODD = 0.25;      // how much further an aligned place may be and still win over one that leaves a strip only Small Tiles fit in
  const step = (across) => (across > 1 ? 2 : 1);   // where a Tile goes by itself: the user can also leave a strip, and the grid never does
  const leavesStrip = (column, across) => across > 1 && column % 2 === 1;
  const away = (a, b) => Math.hypot(a.column - b.column, a.row - b.row);

  /** The first free place from a row on, looking at the columns one by one or as the Tile starts. */
  function firstFree(layout, [across, down], units, from, by) {
    for (let row = from; ; row++) {
      for (let column = 0; column + across <= units; column += by) {
        const cell = { column, row, across, down };
        if (![...layout.values()].some((other) => overlaps(other, cell))) return cell;
      }
    }
  }

  /** Each Tile goes down until it is clear of the ones before it, and no further. */
  function settled(layout) {
    const done = new Map();
    for (const [id, wanted] of layout) {
      const cell = { ...wanted };
      for (let under; (under = [...done.values()].filter((other) => overlaps(other, cell))).length;) cell.row = Math.max(...under.map((other) => other.row + other.down));
      done.set(id, cell);
    }
    return done;
  }

  function withoutEmptyRows(layout) {
    const used = new Set([...layout.values()].flatMap((cell) => Array.from({ length: cell.down }, (_, at) => cell.row + at)));
    const above = (row) => Array.from({ length: row }, (_, at) => at).filter((at) => !used.has(at)).length;
    return new Map([...layout].map(([id, cell]) => [id, { ...cell, row: cell.row - above(cell.row) }]));
  }

  /** A Tile is where the user left it. A grid nobody has arranged at this width is a mosaic without gaps. */
  function layoutOf(tiles, units) {
    let layout = new Map();
    if (!tiles.some((tile) => tile.spots?.[units])) {
      for (const tile of tiles) layout.set(tile.id, firstFree(layout, SIZES[tile.size], units, 0, 1));
      return inOrder(layout);
    }
    for (const tile of tiles) {
      const spot = tile.spots?.[units];
      const [across, down] = SIZES[tile.size];
      if (spot) layout.set(tile.id, { column: Math.min(spot[0], units - across), row: spot[1], across, down });
    }
    layout = withoutEmptyRows(settled(inOrder(layout)));
    for (const tile of tiles) {
      if (layout.has(tile.id)) continue;
      const lowest = [...layout.values()].reduce((low, cell) => (!low || cell.row + cell.down > low.row + low.down ? cell : low), null);
      layout.set(tile.id, firstFree(layout, SIZES[tile.size], units, lowest?.row || 0, step(SIZES[tile.size][0])));
    }
    return inOrder(layout);
  }

  /** Whether the Tiles under a dropped one fit, as they are, in the place it left, and that place is beside it or right above or below. */
  const trades = (from, to, under) => !overlaps(from, to) && to.row <= from.row + from.down && to.row + to.down >= from.row && under.every((cell) => holds(to, cell));

  /** Where the Tiles under a dropped one go, the largest first: into the place it left, or to the nearest free one. Those that find none are left out. */
  function roomFor(others, under, from, to, units) {
    const taken = [...without(others, [...under.keys()]).values(), to];
    const lowest = Math.max(rows(others), from.row + from.down);
    const reach = Math.max(to.down, 2);
    const found = new Map();
    for (const [id, cell] of [...under].sort(([, a], [, b]) => b.across * b.down - a.across * a.down)) {
      let best = null;
      for (let row = Math.max(0, cell.row - reach); row <= Math.min(lowest - cell.down, cell.row + reach); row++) {
        for (let column = 0; column + cell.across <= units; column++) {
          if (leavesStrip(column, cell.across) && column !== cell.column) continue;
          const place = { ...cell, column, row };
          if (taken.some((other) => overlaps(other, place))) continue;
          const score = (holds(from, place) ? 0 : 1000) + away(place, cell);
          if (!best || score < best.score) best = { score, place };
        }
      }
      if (best) { found.set(id, best.place); taken.push(best.place); }
    }
    return found;
  }

  const beneath = (others, to) => new Map([...others].filter(([, cell]) => overlaps(to, cell)));

  /** The place a dragged Tile is aimed at: the nearest, but rather one that is free or trades, and rather the current one. */
  function nearest(layout, id, across, down, units, current) {
    const from = layout.get(id);
    const others = without(layout, [id]);
    const [lastColumn, lastRow] = [units - from.across, rows(others)];
    const x = Math.min(Math.max(across, 0), lastColumn);
    const y = Math.min(Math.max(down, 0), lastRow);
    const left = Math.floor(x);
    let best = null;
    for (let row = Math.floor(y) - 1; row <= Math.floor(y) + 2; row++) {
      for (const column of [left, left + 1]) {
        if (column > lastColumn || row < 0 || row > lastRow) continue;
        const to = { ...from, column, row };
        const under = beneath(others, to);
        const cells = [...under.values()];
        const pushes = !trades(from, to, cells) && (!cells.every((cell) => holds(to, cell)) || roomFor(others, under, from, to, units).size < under.size);
        const score = Math.hypot(column - x, row - y) + (pushes ? PUSHING : 0) + (leavesStrip(column, from.across) ? ODD : 0) - (current?.column === column && current.row === row ? STAYING : 0);
        if (!best || score < best.score) best = { score, spot: { column, row } };
      }
    }
    return best.spot;
  }

  /** What the grid becomes with a Tile dropped at a spot. Nobody moves but the Tiles under it. */
  function dropped(layout, id, spot, units) {
    const from = layout.get(id);
    const to = { ...from, ...spot };
    const others = without(layout, [id]);
    const under = beneath(others, to);
    if (trades(from, to, [...under.values()])) {
      const traded = [...under].map(([other, cell]) => [other, { ...cell, column: cell.column - to.column + from.column, row: cell.row - to.row + from.row }]);
      return inOrder(new Map([...others, ...traded, [id, to]]));
    }
    const placed = inOrder(new Map([...others, ...roomFor(others, under, from, to, units)]));
    return inOrder(settled(new Map([[id, to], ...placed])));
  }

  /** What the grid becomes with a Tile of another size in the same place. */
  function resized(layout, id, size, units) {
    const cell = layout.get(id);
    const [across, down] = SIZES[size];
    const column = Math.min(across > 1 && across !== cell.across ? Math.floor(cell.column / 2) * 2 : cell.column, units - across);
    return inOrder(withoutEmptyRows(settled(new Map([[id, { column, row: cell.row, across, down }], ...without(layout, [id])]))));
  }

  return { layoutOf, nearest, dropped, resized, withoutEmptyRows };
})();
