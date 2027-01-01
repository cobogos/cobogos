// The rules of where the Tiles go, without a browser: the same cases as PlacementTest.kt of the real Home.
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import test from "node:test";
import { runInNewContext } from "node:vm";

const context = { window: {} };
runInNewContext(readFileSync(new URL("../../../prototype/js/placement.js", import.meta.url), "utf8"), context);
const { layoutOf, nearest, dropped, resized, withoutEmptyRows } = context.window.brisePlacement;

const grid = (units, ...tiles) => layoutOf(tiles.map(([id, size, column, row]) => ({ id, size, spots: { [units]: [column, row] } })), units);
const at = (layout) => Object.fromEntries([...layout].map(([id, { column, row }]) => [id, [column, row]]).sort());
const drop = (layout, id, column, row, units = 4) => withoutEmptyRows(dropped(layout, id, { column, row }, units));

test("two Medium Tiles go to the other side of a Large one that takes their place, and come back", () => {
  const start = grid(6, ["top", "wide", 0, 0], ["one", "medium", 0, 2], ["two", "medium", 0, 4], ["large", "large", 2, 2]);
  const there = drop(start, "large", 0, 2, 6);
  assert.deepEqual(at(there), { large: [0, 2], one: [4, 2], top: [0, 0], two: [4, 4] });
  assert.deepEqual(at(drop(there, "large", 2, 2, 6)), at(start));
});

test("Tiles under the one dropped go into the place it left before going down", () => {
  const side = grid(4, ["big", "medium", 0, 0], ["x", "small", 2, 1], ["y", "small", 3, 1], ["w", "wide", 0, 2]);
  assert.deepEqual(at(drop(side, "big", 2, 0)), { big: [2, 0], w: [0, 2], x: [0, 1], y: [1, 1] });
  const column = grid(4, ["big", "medium", 0, 0], ["m", "medium", 2, 0], ["x", "small", 0, 2], ["y", "small", 1, 2], ["n", "medium", 2, 2]);
  assert.deepEqual(at(drop(column, "big", 0, 1)), { big: [0, 1], m: [2, 0], n: [2, 2], x: [0, 0], y: [1, 0] });
});

test("a grid nobody arranged is a mosaic, and a Tile that grows pushes only those in its way", () => {
  const tiles = [{ id: "w", size: "wide" }, { id: "m", size: "medium" }, { id: "s", size: "small" }, { id: "t", size: "small" }];
  const mosaic = layoutOf(tiles, 4);
  assert.deepEqual(at(mosaic), { m: [0, 2], s: [2, 2], t: [3, 2], w: [0, 0] });
  assert.deepEqual(at(resized(mosaic, "s", "medium", 4)), { m: [0, 2], s: [2, 2], t: [3, 4], w: [0, 0] });
});

test("the aim keeps its place when the finger is between two", () => {
  const layout = grid(4, ["a", "small", 0, 0], ["b", "wide", 0, 1]);
  assert.deepEqual({ ...nearest(layout, "a", 1.5, 0, 4, { column: 1, row: 0 }) }, { column: 1, row: 0 });
  assert.deepEqual({ ...nearest(layout, "a", 1.5, 0, 4, { column: 2, row: 0 }) }, { column: 2, row: 0 });
});

test("at six across, a Wide Tile goes between two pairs of Small ones, and is left there only if aimed there", () => {
  const start = grid(6, ["a", "small", 0, 0], ["b", "small", 0, 1], ["w", "wide", 2, 0], ["c", "small", 0, 2], ["d", "small", 1, 2]);
  assert.deepEqual({ ...nearest(start, "w", 1.1, 0, 6) }, { column: 1, row: 0 });
  assert.deepEqual({ ...nearest(start, "w", 1.6, 0, 6) }, { column: 2, row: 0 });
  const moved = drop(start, "w", 1, 0, 6);
  assert.deepEqual(at(moved), { a: [0, 0], b: [0, 1], c: [0, 2], d: [1, 2], w: [1, 0] });
  const done = drop(drop(moved, "c", 5, 0, 6), "d", 5, 1, 6);
  assert.deepEqual(at(done), { a: [0, 0], b: [0, 1], c: [5, 0], d: [5, 1], w: [1, 0] });
  assert.deepEqual(at(resized(done, "w", "large", 6)).w, [1, 0], "and grows where it is");
});
