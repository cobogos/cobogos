# Icons

## Drawing rules

A Brise icon is a single stroke of one weight, with rounded ends, no fill, and no color of its own. It takes the color of the text around it.

## System icons

The system adopts an open, freely licensed stroke icon set as its base, and redraws for Brise the icons that define the identity: system navigation, home, quick controls, and the Settings categories. Redrawn icons follow the same grid and stroke weight as the base set.

The base set is [Lucide](https://lucide.dev), chosen by comparing four sets on the screens of the prototype ([explorations](./explorations.md#base-icon-set)). It follows the drawing rules above, and its stroke weight can be set, so base icons and redrawn ones sit side by side. The icons in use are in [`brise/icons/`](../../brise/icons/README.md), by name. System navigation is already drawn for Brise.

### Gradual migration

Base-set icons are migrated to Brise-drawn icons over time, not in one pass. When a change touches a System Surface, the base icons on that surface are replaced by Brise-drawn ones in the same change, or in a follow-up tracked against that surface. Each build therefore carries more of Brise's own icons than the last.

The Surface Inventory records, per surface, whether its icons are still from the base set.

## App icons on Tiles

A Tile shows a flat, single-color symbol over its fill. The symbol is resolved in three levels:

1. The monochrome icon the app itself provides, where it provides one.
2. Otherwise, a symbol from a community set of monochrome app icons bundled with the system.
3. Only as a last resort, the app's own color icon.

The user can change the icon of any Tile, in the same place the Tile's color is changed.

Lawnicons is the set of level 2, confirmed by the maintainer. It is under the Apache License 2.0, which allows bundling it with its license and credit, and its README, contribution guide, and design guidelines, read on 2026-12-30, add no other condition. It must be credited: those symbols are other apps' marks redrawn by that community, not CobogOS's work.
