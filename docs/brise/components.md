# Components

The components of Brise as they are built in the prototype. Their values are Brise Tokens, in [`brise/tokens/`](../../brise/tokens/README.md), and that is their source: this page describes anatomy and behavior, and gives values only to orient the reader.

The reference implementation is [`prototype/css/brise.css`](../../prototype/css/brise.css), which uses tokens and nothing else.

## Rules for every component

- A touch target is at least 44 × 44. The alphabet at the side of the App List is the one exception: it is a continuous control, slid along rather than aimed at.
- An icon-only control carries an accessible label.
- Text contrast is at least 4.5:1, or 3:1 at 24 sp and above. Tests check this for every Accent in both themes.
- Every radius is one of the three steps of the Radius Scale, so every component follows the user's Corner Style. A toggle, a slider thumb, and a quick control are square in Classic.
- Pressing a component makes it lean in (Tilt): it shrinks slightly under the finger.

## Tile

See [Tile Grid](./tile-grid.md) for sizes, templates, and arrangement.

| Part | Description |
|---|---|
| Fill | The Accent, or the color chosen for that Tile, as transparent as the user's Tile Transparency says |
| Radius | Surface |
| Text | The text-on-Accent tone |
| Name | Caption role, at the bottom left, cut with an ellipsis when it does not fit |
| Count | Light, at the bottom right; as a small badge at the top right on a Small tile |
| Tile Action | A 44 × 44 target with the Control radius, on a translucent fill of the text color |
| Held | Lifted slightly, outlined in the text color, with Unpin at its top corner and Resize at its bottom corner |

## Button

Height 44, Control radius, label in the Body role and Semibold, sentence case. Filled: the Accent, with the text-on-Accent tone. Outlined: transparent, with a border.

## Choice

A choice among a few values is a row of outlined buttons; the chosen one is filled with the Accent. A color choice is a row of square swatches; the chosen one is outlined in the text color.

## Several

A row of square buttons of one letter each, of which any number may be chosen, as the days of an alarm. A chosen one is filled with the Accent; the others have an outline. What the choice adds up to is written in words near it, and a screen reader says the whole name of each.

## Wheel

One value out of many, turned with the finger, in the Display role. Three lines are in sight, and the ones above and below the chosen one fade out. It stops only on a value. Tapping a line brings it to the middle.

## Emptying block

How much is left of something, as one block of the Accent that empties from the top.

## Toggle

A track 52 × 28 with a 20 thumb. On: the track takes the Accent and the thumb moves to the right, settling with a slight overshoot. Alone, its name comes after it. In a list, the name comes first, with a second line when it does not say enough, and the track is at the end.

## Slider

A thin track with a 20 thumb in the Accent, in a row 44 tall.

## Field

Height 44, Control radius, a border, and the background color. On focus the border takes the Accent's text form.

## List item

A title in the Title role, with a value or description below it in the Caption role and the secondary color.

## Pivot

See [Navigation](./navigation.md). A page title in the Display role that always fits; below it, up to four sections in equal columns, each an icon above a one-word label; the active one in the primary color with a bar in the Accent below it. The pages are swiped sideways. As a page scrolls, the title shrinks to the Pivot size and the icons leave, and only the labels and the bar stay below it.

## Command Bar

A bar 60 tall at the bottom of the screen, on the surface color, holding the actions of the screen. An action is an icon with a label beside it; when there are several, the label goes below the icon.

## Dialog

Over whatever is on screen, which steps back behind a scrim of the background color. Surface radius, a title in the Title role, one line of explanation in the secondary color, and the actions side by side with equal width: the confirming one filled, the other outlined.

## Status bar

28 tall, with no background of its own. Signal, Wi-Fi, and battery at the left as 16 icons; the clock at the right in the Caption role, the hour in Semibold and the rest in Light.

## Quick control

A Small tile holding an icon and a label of one or two words. A longer name breaks into two lines and never leaves the tile. On: the Accent. Off: the raised surface color with the primary text color.

## Notification

A card with the Surface radius on the surface color: a title in the Title role and one line in the Caption role. Cards of one app sit under a heading 44 tall with the app's icon and name in the Overline role.

A card with actions has a 44 × 44 arrow at its right, with a 24 icon in the secondary color, which turns over when the card is expanded. The actions are a row of buttons below the text: 44 tall, Control radius, on the raised surface color, label in the Caption role. A reply replaces them with a Field and a 44 × 44 send button in the Accent, neutral until something is written.

## App row

An icon with no box, in the primary text color, and the app's name in the Title role.

## Multitasking card

A thumbnail of the app's screen, 228 wide, with a hairline border and the Surface radius. The app's icon and name sit above it in the Caption role. Held, it is lifted and outlined like a held Tile, and the other cards recede.

## Keypad

Twelve keys in three columns with the gap of the Tile Grid, 64 tall, Control radius, on the surface color. The digit is in the Pivot role with its letters below in the Caption role. During a call the keys are a darker tone of the Accent. See [Phone](./phone.md).

## Steps

A row of thin segments, one per page, those reached filled with the Accent. See [First-run setup](./first-run.md).

## System navigation

Buttons: a bar 48 tall with back, home, and multitasking, each a 44 × 44 target with a 24 icon. Gestures: a strip 24 tall with a thin handle.

## Icon button

A 44 × 44 target with a 24 icon and the Control radius. Outlined where it stands alone; with no box where it is secondary, as under the Tiles.
