# Shape

Corner rounding is a system-wide user preference, the Corner Style. There are three closed presets and no free slider, so no ugly combination is possible and every System Surface can be verified in all three.

| Corner Style | Surface | Control | Inner | For |
|---|---|---|---|---|
| Classic | 0 | 0 | 0 | Exactly how it used to be |
| Soft | 4 | 3 | 2 | Square, with a finished edge |
| Modern (factory default) | 12 | 8 | 4 | The project's own look |

Values are in dp.

## The Radius Scale

Each Corner Style defines three radii. Every component uses exactly one of them.

| Step | Applies to |
|---|---|
| Surface | Tiles, dialogs, notification cards, sheets |
| Control | Buttons, text fields, toggles, Tile Actions |
| Inner | Elements nested inside a Surface: artwork, thumbnails |

Three steps exist because a single large radius looks wrong when rounded elements nest, and turns small controls into pills.

## Round

A circle is not a corner, so it is the same in the three Corner Styles. Windows Phone, square as it was, had round buttons too. It is for:

- A button that floats over a picture or a video, and has no surface around it: all of [Camera](./camera.md).
- What is round in the world: a shutter, the button that records, a lens.

A button on a surface, a Tile, a card, and a field are never round. They follow the Radius Scale.

## Rules

- A radius that is not one of the three steps of the active Corner Style is an error, unless it is [round](#round).
- The Corner Style applies to every System Surface, including Adapted ones.
- Elements at the edge of the screen keep enough margin not to collide with the display's own rounded corners.
