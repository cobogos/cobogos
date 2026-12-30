# Open decisions

Settled decisions live in the documents below. This page lists only what is still open.

| Topic | Where it is settled |
|---|---|
| What CobogOS is, and its known limitations | [README](../README.md) |
| How the system is put together, builds, targets, repositories | [architecture.md](./architecture.md) |
| Decisions with real trade-offs, and what was rejected | [adr/](./adr/) |
| The design language | [brise/](./brise/README.md) |
| Names, mark, wordmark | [brand.md](./brand.md) |
| Vocabulary | [CONTEXT.md](../CONTEXT.md) |
| Contribution rules and licensing | [CONTRIBUTING.md](../CONTRIBUTING.md), [TRADEMARKS.md](../TRADEMARKS.md) |
| Tests and the Surface Inventory | [testing.md](./testing.md) |
| Versions, codenames, signing, updates | [releases.md](./releases.md) |
| Order of work | [roadmap.md](./roadmap.md) |
| What is postponed or decided against | [deferred.md](./deferred.md) |

## Open

Nothing here blocks the specification. Each item is assigned to the [roadmap](./roadmap.md) step where it is settled, so none is left behind.

| Item | Settled at |
|---|---|
| A version of the mark drawn for the pixel grid at 16 px | Brand identity, when a designer refines the mark |
| The Android boot animation rendered as frames from the boot sequence | 0.5 System image |
| The gray steps for surfaces, borders, and secondary text, and the semantic colors (error, warning, success) | Brise prototype, before it is closed |
| How the platform's recents service works in the current LineageOS branch, to size Home providing multitasking | 0.1 Foundation |
| The options shown when a card is held in multitasking | Brise prototype, before it is closed |
| How a notification's own actions (reply, mark as read) are shown | Brise prototype, before it is closed |
| On the lock screen: the PIN and biometric step, whether notification content shows, who supplies the detail line, and media controls | 0.6 SystemUI |
| The Settings categories other than Personalization | 0.7 Settings |
| What the Shelf shows before a search, beyond recent apps | 0.3 Home |
| The lowest value the Tile Opacity slider allows, and whether the wallpaper is darkened behind the grid at low values | 0.3 Home, with real wallpapers |
| With gestures on, how the Pivot, Home, and multitasking behave when a sideways swipe starts at the screen edge | 0.3 Home |
| The fields of each Tile Template as the API will expose them | 0.4 Live tiles |
| Tuning the motion values by eye, and how the Pivot title shrinks on scroll | Brise prototype, before it is closed; again on a real device at 0.3 Home |
| The base icon set. The prototype draws its own few icons by hand. | 0.1 Foundation |
| Confirmation that Lawnicons may be bundled, after reading its license and usage policy | 0.1 Foundation |
| The exact prefix that marks a CobogOS commit in a fork | 0.1 Foundation |
| Whether 0.x versions carry a codename | 0.1 Foundation |
| Whether the workstation can be used and extended for full builds | 0.1 Foundation, which requires the first full build |
| Sourcing and selecting the core sounds | 0.5 System image |
| Bootloader unlock path for the test phone | Before 0.5, once the creator has the phone back |
| An on-demand build machine, a possible home server, and the monthly infrastructure budget | 0.6 SystemUI, when the first fork starts changing often |
| The smoothness threshold | 0.3 Home, the first milestone with something to measure |
