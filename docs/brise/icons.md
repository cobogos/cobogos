# Icons

## Drawing rules

A Brise icon is a single stroke of one weight, with rounded ends, no fill, and no color of its own. It takes the color of the text around it.

The status bar is the one exception, below.

## Status bar icons

They are on screen all day, so they are where CobogOS is recognized at a glance. They are drawn for Brise, solid, from the pieces of [the mark](../brand.md): flat blocks and quarter discs, separated by a gap.

- The box is 16 × 16, the size they are shown at, so nothing is lost by scaling.
- A part is either solid or off, at 30% of the same color. What is off stays in place, so a level is read against its whole.
- Corners are sharp in every Corner Style, as in the mark.
- They take the color of the text around them.

| Icon | How it says it |
|---|---|
| `signal0` to `signal4` | Four blocks, one more solid at each level |
| `wifi0` to `wifi3` | A quarter disc and two bands around it. Android has four levels, and its two strongest are both whole |
| `signal0error` to `signal3error`, `wifi0error` to `wifi3error` | Connected, with no internet: an exclamation mark takes the place of the last block, or of the right half of the bands |
| `battery`, `charging` | One block, solid as far as the charge goes, with a whole bolt beside it while charging. A bolt cut out of the block read as "47" at its real size. |
| `vibrate`, `silent` | The phone between its own shaking; a speaker cut by a line |
| `airplane`, `alarm`, `dnd` | A plane, a clock with two bells, a disc with a bar |
| `bluetooth`, `hotspot`, `cast`, `display`, `headset`, `headsetmic` | What the phone is connected to |
| `vpn`, `ethernet`, `ethernet0`, `firewall`, `datasaver`, `roaming` | How it is connected. A VPN with no internet is `vpnerror`; the wall of the firewall is a cobogó |
| `record`, `record1` to `record3`, `portrait`, `landscape`, `tty`, `sensorsoff`, `alarmdim` | The screen being recorded and its countdown, the rotation, a text telephone, the sensors off, an alarm that do not disturb silences |

They are in [`brise/icons/status/`](../../brise/icons/README.md), and cover every icon SystemUI has for the bar of a phone. The letters of the mobile network, such as 5G, and the chip that shows an app using the camera, the microphone, or the location are still Android's. The three directions compared are in [explorations](./explorations.md#status-bar-icons).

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
