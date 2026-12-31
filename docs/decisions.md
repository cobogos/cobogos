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
| On the lock screen: the app that supplies the temperature, and how the media controls are drawn | 0.6 SystemUI |
| The drawings of messages, contacts, calculator, files, gallery, and browser, one by one, and of the other apps the image carries (calendar, music, recorder) | Before 1.0 ([ADR-0012](./adr/0012-four-core-apps-rewritten-for-1-0.md)) |
| Where each setting of Android goes in the categories of Settings, whose sections are [proposed](./brise/navigation.md#settings) | 0.7 Settings |
| What the Shelf shows before a search, beyond recent apps | 0.3 Home |
| With gestures on, how the Pivot, Home, and multitasking behave when a sideways swipe starts at the screen edge | 0.3 Home |
| The fields of each Tile Template as the API will expose them | 0.4 Live tiles |
| Fine-tuning the motion values, accepted for the first version, on a real device | 0.3 Home |
| Whether the workstation can be used and extended for full builds | 0.1 Foundation, which requires the first full build |
| Sourcing and selecting the core sounds | No 0.x milestone waits for it. The maintainer chooses them. |
| Bootloader unlock path for the test phone | No 0.x milestone waits for it |
| An on-demand build machine, a possible home server, and the monthly infrastructure budget | 0.6 SystemUI, when the first fork starts changing often |
| How a notification arrives while the phone is in use: how it appears over the screen, how long it stays, how it is opened, answered, and dismissed, and what changes over a full-screen app, during a call, and with Do not disturb. Android draws its own until then. | 0.6 SystemUI, after it is drawn in the prototype |
| On first-run setup, chosen without a prototype: titles in the Pivot role, because a long word breaks in the Display role; no icon over the title; the Turnstile between pages. Still open: the pages there are and their order, whether the Accent and the Corner Style are chosen there, and the last page, which asks for a tap on a round button | The session on what V1 left open |
| On the volume panel, chosen without a prototype: it stays vertical at the right, with the slider of Brise and the icon of the sound below it | The session on what V1 left open |
| On the power menu, chosen without a prototype: each action is drawn as a Quick Control, two by two, and Emergency keeps the red of Android | The session on what V1 left open |
| On a dialog: actions go one above the other when their names do not fit, which the prototype does not show | The session on what V1 left open |
| Whether the pure black background of LineageOS stays as an option, in the setup and in Settings | The session on what V1 left open |
| The smoothness threshold | 0.3 Home, the first milestone with something to measure |

## Ideas to weigh

Seen on 2026-12-31 in two references the maintainer pointed to: [a comparison of Windows Phone 8.1 and Windows 10 Mobile](https://www.tudocelular.com/windows/noticias/n57610/windows-10-mobile-phone-8-1-comparativo.html) and [AzulejoOS](https://github.com/luisbaker/AzulejoOS). They are ideas, not decisions, and nothing is copied from either. The session on what V1 left open goes through them.

| Idea | Where it would go |
|---|---|
| The Pivot of the clock with an icon over each of its four sections | Clock |
| A Tile that fills like a gauge, for the battery | Tile Grid |
| Holding the home button brings the top of the screen down to the thumb | System navigation |
| Undoing instead of asking first, when what was done can be undone | Every System Surface |
