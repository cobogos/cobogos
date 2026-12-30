# Color

The values on this page are recorded in [`brise/tokens/`](../../brise/tokens/README.md), which is their source. Where this page and the token files differ, the token files are right and this page is to be corrected.

Brise uses a background, text, and one Accent. Color is always flat: no shadows, no gradients.

## Themes

Two themes, chosen by the user, with optional switching by time of day.

| Theme | Background | Status |
|---|---|---|
| Dark (factory default) | Absolute black | The face of the system; saves power on OLED displays |
| Light | Warm white `#F4F2EF` | Required for legibility in sunlight and for accessibility |

### Light tones

Pure white is too harsh on an absolute black background, so Brise has two light tones, each with one role.

| Token role | Value | Used for | Contrast |
|---|---|---|---|
| Text on background | `#EAE6DF` (off-white) | Text over the black background of the dark theme | 16.9 on black |
| Text on Accent | `#F4F2EF` (warm white) | Text over any Accent fill: tiles, buttons | At least 4.6 on all twelve Accents |

The warm white is the softest tone that passes 4.5:1 on every Accent with margin; the limit is set by Mata, the Accent with the least contrast. The off-white fails on Accent fills (4.3 on Cobogó, 4.1 on Mata) and is never used there.

### Light theme

The background is the warm white, surfaces are the off-white, and text is near-black `#0B0B0D`. The warm white is the background because all twelve Accent fills read as text on it (at least 4.6:1); on the off-white the Cobogó fill does not (4.3:1). In the light theme Accent-colored text therefore uses the fill itself.

### Grays

The grays for surfaces, borders, and secondary text are warm, of the same family as the light tones. Their values are in the token files. Neutral and cool grays were compared with them at the same luminance (see [Explorations](./explorations.md)).

## Accent

The user picks one Accent from a closed palette. Every color is validated in advance, so no choice can make text illegible. "Follow the wallpaper" is offered as one more entry in the list: it selects the palette color closest to the image, so the result is always a validated color.

| Name | Fill | Contrast with pure white |
|---|---|---|
| Cobogó (factory default) | `#B4491F` | 5.4 |
| Cobalto | `#0063B1` | 6.1 |
| Anil | `#3949AB` | 7.7 |
| Açaí | `#6B3FA0` | 7.4 |
| Pitanga | `#C2185B` | 5.9 |
| Urucum | `#C62828` | 5.6 |
| Caramelo | `#9A5B13` | 5.4 |
| Ipê | `#856A00` | 5.2 |
| Mata | `#2E7D32` | 5.1 |
| Jade | `#00796B` | 5.3 |
| Maré | `#00728F` | 5.5 |
| Grafite | `#546E7A` | 5.4 |

Names are Brazilian and are kept untranslated in every locale. Cobogó is the fired-clay color of the ceramic block the system is named after.

### Two forms per Accent

Each Accent has two tokens:

- **Fill**: the value in the table, used as a background with the text-on-Accent tone on top (tiles, buttons, toggles).
- **On-dark text**: a lightened version used only for Accent-colored text on the dark background (links). None of the twelve fills reaches 4.5:1 as text on black; they range from 2.7 to 4.1.

The on-dark text value of each Accent is calculated: the fill lightened towards the warm white until it reaches 5.5:1 on black. The values are in the palette of `base.tokens.json`, and a test checks them. They were seen in the prototype and approved.

## Tile color

Every Tile is born in the Accent. Its color changes only by choice:

- the user changes the color of that Tile; or
- the app adopts the tile API and declares a color, which is a suggestion the user can turn off per Tile or for all Tiles at once.

A Derived Tile never changes color by itself: the system does not guess a brand color from an app's icon. Any chosen color is adjusted to the nearest tone that passes contrast.

When a Tile shows an image across its whole area (album artwork, a photo, a contact picture), the image is content and the fill is simply not visible.

## Semantic colors

Red, yellow, and green exist only for error, warning, and success.

- The error red must be clearly more vivid than the Cobogó and Urucum accents, so an error is never mistaken for an ordinary element.
- State is never conveyed by color alone: it always comes with an icon and text.

| State | Dark theme | Light theme |
|---|---|---|
| Error | `#FF4545` | `#CC0022` |
| Warning | `#FFC21A` | `#805300` |
| Success | `#2ECC5A` | `#00752B` |

They are used for icons, text, and borders. Each reaches at least 4.5:1 on the background and on the surface color. On the raised surface the error red does not (4.3 in the dark theme, 4.0 in the light), nor does the light theme's success green (4.0), so small text there does not take them.

In the light theme the error red is only slightly more vivid than Urucum, because it has to be dark enough to read. There the icon and the text carry the difference.

## Rules

- One Accent on screen at a time. There are no derived secondary or tertiary palettes.
- Text contrast is at least 4.5:1, or 3:1 at 24 sp and above.
