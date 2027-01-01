# Roadmap

Milestones are defined by a verifiable delivery, not by a date. Each milestone from 0.1 on corresponds to a 0.x version. Everything postponed is in [deferred.md](./deferred.md) and enters after 1.0, in the order real use shows.

## The goal beyond 1.0

The aspiration is for CobogOS to be stable enough to be the creator's daily system and to run on friends' different phones. That depends on factors outside the project (each manufacturer's bootloader policy, and app integrity checks), so it is an aspiration and not a requirement of any milestone.

## Before the first version number

These three come first because they are quick to make and settle the look of everything that follows.

| Step | State |
|---|---|
| Brand identity | Done at working level: mark, wordmark, lockups, avatars, covers, and the boot animation are in `brand/`. A designer's refinement is still to come. |
| Brise prototype | Every surface is built and navigable, on the real token source. Closed by the maintainer on 2026-12-30, after using it on a phone. The motion values are accepted for the first version and keep being tuned. |
| Website | Built, in its own repository beside this one (private): a single responsive page in English and Portuguese, light and dark, drawn with the Brise Tokens, with screens captured from the prototype in every Accent. Online at <https://cobogos.org> since 2026-12-30. |


| Step | Delivers | Done when |
|---|---|---|
| Brand identity | The CobogOS mark (also the home button icon), its colors, and how the name and mark are used. Explored as idea prototypes first; a professional designer refines it later, when that can be paid for. | A working mark exists in the forms the system and the site need: full size, 24 and 16 px in one color, and as the home button |
| Brise prototype | An HTML prototype that walks through the system: lock screen, status bar, Home with its three pages, the action center with notifications and quick controls, multitasking, Settings (root and one category with a Pivot), and a system dialog, with the real preference controls (Corner Style, theme, Accent, Grid Density, Tile Transparency, Motion Level). It lives in the `cobogos` repository, because it is specification. | Every surface listed is navigable, the motions are tuned, and the remaining Brise values are settled in it |
| Website | A single page at `cobogos.org`, in English and pt-BR, in light and dark: what CobogOS is, what it revives and what it modernizes, Brise and its rules, the origin of the names, and the state of the project. It goes live as a preview, before anything is installable. Pages for contributing, tutorials, and downloads come later. | The page is live |

The order is identity, then prototype, then website: the prototype uses the mark on the home button, and the website shows screens of the prototype.

## Milestones

| Milestone | Delivers | Done when |
|---|---|---|
| 0.1 Foundation | Repositories, contribution rules, basic CI, the Compose and XML outputs of the Brise Token generator (done), the remaining Brise values, the base icon set (Lucide), the Surface Inventory format | A token changed at the source shows up in Compose and in XML; an unmodified LineageOS 24 builds from the `manifest` and boots on the emulator |
| 0.2 Brise library | Components: Pivot, Command Bar, lists, buttons, dialogs, controls | All pass the screenshot matrix (three Corner Styles, two themes) and the token analysis |
| 0.3 Home | Tile Grid with the four Tile Sizes, Grid Density, and arrangement by holding and dragging, with each Tile configured in place; App List; Shelf with search; full-screen wallpaper mode; multitasking as a row of cards | Runs as an ordinary app on unmodified Android; multitasking is drawn and navigable, with the platform service behind an interface until the system image exists |
| 0.4 Live tiles | Tile service, Derived Tiles from the three sources, Tile Actions, the initial public tile API, wallpaper seen through the tiles | The media tile controls playback; a sample app publishes through the API |
| 0.5 System image | `vendor_cobogos`, framework theme, typeface, preferences applying system-wide | The image boots on the emulator with Home. Welcome but not required: the core sounds, and a first GSI test on the Redmi 12 |
| 0.6 SystemUI | Lock screen, status bar, notifications, quick controls, volume, power menu, navigation buttons | These surfaces are Native in the Surface Inventory |
| 0.7 Settings | Root in categories, screens in Brise, system dialogs, first-run setup | These surfaces are Native in the Surface Inventory |
| 1.0 Olinda | Phone, Camera, and Clock rewritten in Brise ([ADR-0012](./adr/0012-four-core-apps-rewritten-for-1-0.md)), every other app of the system redesigned in Brise and Adapted to that drawing, smoothness threshold measured, real-device checklist, signing keys, guides | Zero Leaks in the Surface Inventory |

## Choices built into this order

- **App tier before system tier.** Milestones 0.2 to 0.4 happen without building Android. That is where feedback is fast and where the identity shows first.
- **Home is tested privately at 0.3.** At that point there is an app that works as a launcher on any Android. It is shared with the creator's friends for testing and is not published, so that the first public announcement is of the system. CobogOS is not a launcher.
- **Full-screen wallpaper mode comes before the mode seen through the tiles**, which carried the performance risk. Both are written: the second cuts the Tiles out of the background, and needs no renderer of its own ([Wallpaper Place](./brise/tile-grid.md#wallpaper-place)). On the emulator both perform the same; a phone is still to be measured.
- **The emulator carries the project.** A test on the Redmi 12, and CobogOS's own sounds, are welcome whenever they come, and no 0.x milestone waits for them. Unlocking the phone's bootloader can take weeks and wipes it.
