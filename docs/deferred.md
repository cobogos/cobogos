# Deferred and out of scope

Everything decided not to be in the first version, with the reason, so the roadmap can be built without leaving anything behind. Each deferred item must end up either in a roadmap milestone or in the out-of-scope list.

## Deferred

| Item | Why it is not in the first version | What it waits for |
|---|---|---|
| Android app widgets, on the Shelf | Hosting widgets (resizing, permissions, background updates) is considerable work that does not differentiate CobogOS, and Derived Tiles cover most of what widgets are used for | Real use showing what Derived Tiles do not cover |
| Rewriting the other core apps in Brise (messages, contacts, calculator, files, gallery, browser) | Complete apps, each with years of edge cases; Phone, Settings, Camera, and Clock come first ([ADR-0012](./adr/0012-four-core-apps-rewritten-for-1-0.md)) | The first version shipping with them Adapted; order of rewrite set by use |
| Choosing which app supplies the detail line of the lock screen | The next event is what the line is most useful for, and choosing needs a way for apps to offer theirs | The lock screen being Native, and the tile API in use by other apps |
| CobogOS's own core sounds | They have to be chosen by ear, by the maintainer. Until then the image plays those of LineageOS, which is a Leak that is heard. | The maintainer choosing them |
| A wallpaper of its own for each version, starting with one that refers to Olinda, for 1.0 | Asked for by the maintainer on 2026-12-31, to think about later. It starts from the default wallpaper of LineageOS, whose origin and license are to be recorded with it. Until then the image shows the one of LineageOS. | The maintainer choosing the design, before 1.0 |
| Personalization inside Settings | Decided by the maintainer on 2026-12-31: in the final image everything in Personalization is in Settings. Home keeps its own screen, hidden in the image and shown when Home is installed as an ordinary app, so that it is ready if CobogOS publishes its launcher. Until then the image shows it as an app. | Settings being Brise |
| Toggles that follow the Corner Style in the clock, messages, calendar, gallery, music, recorder, browser, and camera | These apps are built apart from the platform, and cannot read its radii safely. Their toggles have the corners of the factory choice, Modern, so they are a Leak in Classic and in Soft. | Each app being Adapted, with overlays of its own |
| Usage statistics of its own | Asked for by the maintainer on 2026-12-31, for later. The image sends nothing: the sending of LineageOS, which goes to its own servers and is on by default, is off, and its option is gone. CobogOS has no server to receive any, and what to collect, how to ask, and how long to keep it are all to be decided. | A first release with users, and those decisions by the maintainer |
| Adding and removing Quick Controls | The Action Center shows all of them on expanding, and the user orders them. The editor of Android was left out with the second stage it belonged to. | Settings being Brise, which is where it would live |
| Testing on the Redmi 12 | The emulator is enough to build the 0.x milestones | The phone being at hand with its bootloader unlocked |
| Tile folders | Not needed to prove the Tile Grid, and they add a second level of arrangement to design and test | The Tile Grid being stable in use |
| Device-specific build for the Redmi 12 (`fire`) | It would make the project maintainer of a device port before any UI exists (ADR-0001) | The GSI proving inadequate on the device, or the community trees maturing |
| On-demand cloud machine for system builds | For the first months almost all work is in the app tier; a full image is only built occasionally | The forks changing often enough that the weekly rebase needs an always-available machine |
| Migration to the next Android major version | The project starts on the current LineageOS branch (ADR-0006) | Upstream publishing the next branch; scheduled as a dated milestone |

| In-system updater | A GSI has no generic way to update itself; installing depends on each device, which is the work the GSI was chosen to avoid | A device-specific build existing for some phone, or a viable generic mechanism |
| Panorama (wide screen with a parallax background) | Costly to build, and only meaningful inside rewritten apps | The first core app rewrite |
| Hubs (aggregated People, Photos, Music screens) | Same as Panorama | The first core app rewrite |

## Out of scope

These are not deferred. They are decided against, and are not candidates for the roadmap.

| Item | Why |
|---|---|
| Workarounds for Play Integrity checks | An arms race that would make the project depend on tricks that break monthly (ADR-0005) |
| Personal content of the creator in the system image | The system is for anyone; the creator's taste lives in the design and the defaults |
| Android app widgets on the Tile Grid | They draw themselves, which breaks the screen that most defines the project (ADR-0003) |
| A free slider for corner radius, or a free color picker for the Accent | Closed, validated presets guarantee that no combination is ugly or illegible, and keep verification finite. Tile Transparency is the one deliberate exception: it is a slider, as in Windows 10 Mobile. |
| Guessing a brand color for a Derived Tile from the app's icon | It would turn the Tile Grid into a rainbow |
| Dragging the pages of Home and the Pivot sideways with a mouse, in the prototype | The system is used by touch, and the maintainer used the prototype on a phone. With a mouse, the icons under the Tiles and the sections of the Pivot reach the same places. |
| Assets, typefaces, or names from Windows Phone or Windows 10 Mobile | They belong to Microsoft |
