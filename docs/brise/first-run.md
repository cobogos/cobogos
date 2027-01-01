# First-run setup

The first thing anyone sees of CobogOS. It asks one thing per page, in a few words, and the phone changes as the choices are made.

Designed and built in the prototype, on 2026-12-31. The image runs the wizard of LineageOS, from our fork `android_packages_apps_SetupWizard`: the welcome page, the buttons, and the page of navigation are the ones of Brise, and the other pages keep their order and content. Its state is in the [Surface Inventory](../../surfaces/README.md).

## Pages

| Page | Asks | Can be skipped |
|---|---|---|
| welcome | Nothing. The mark, "welcome", "Let's get your phone ready.", the [name of the version](../releases.md#codenames) in small, Start, the language, and, in quiet words below, the emergency call and accessibility | |
| internet | A Wi-Fi network | Yes |
| color | The Accent and the theme | A choice is already made |
| shape | The Corner Style | A choice is already made |
| lock | PIN, pattern, or password | Yes |
| location | Whether location is on. It starts off | |
| move | Teaches the sideways swipe by doing it, and asks for buttons or gestures. Buttons are the default, and a line says what each one means | A choice is already made |
| all set | Nothing. The button leads to the Tile Grid, which plays its arrival | |

## Rules

- The title is one or two words in the Display role, with at most one line under it.
- What is seen stays under the title. What is chosen sits at the bottom, by the thumb.
- On color and shape, a corner of the Tile Grid shows the choice on real Tiles. The whole phone follows it, the wizard included.
- The name of the version is its codename, as in "CobogOS Olinda". A 0.x version has none ([releases](../releases.md)), so it shows its number.
- One button moves on. It says Skip, outlined, while the page has nothing chosen, and Next, filled, once it has.
- A line of segments over the button says how many pages there are and how many are behind.
- Going back is the system's back. Home and multitasking are not offered until the end.
- The theme chosen here also chooses the wallpaper the phone starts with, by day or at night ([the wallpaper](./tile-grid.md#the-wallpaper)).
- Pages change with the Turnstile.
- Nothing about the user is asked for CobogOS itself: there is no account and no usage data.

## Open

- Restoring a backup, and the SIM card, have no page in the prototype. The wizard of the image has a page to restore.
- The password of a Wi-Fi network, setting the PIN itself, and the fingerprint.
- The emergency call and accessibility are drawn and do nothing in the prototype.
