# Keyboard

The keyboard is Android's own, LatinIME, drawn in Brise. It keeps what it does well: suggestions, typing by sliding, and dozens of languages. What changes is how it looks, which looks back at Windows 10 Mobile: rectangular keys close to each other, and the Accent under the finger.

| Part | Drawn |
|---|---|
| Background, and the keys that are not letters | The surface color |
| Keys of letters | The raised surface color |
| A key being pressed, and the letter shown over it | The Accent |
| Enter, search, send, and the like | The Accent, always, as the confirming button of a dialog |
| Corners | The Control radius, so they follow the Corner Style |
| Icons | Drawn for Brise, or from the base set ([icons](./icons.md)) |

The theme, the Accent, and the Corner Style reach it by themselves. So it offers no look of its own to choose.

The gaps are only in the drawing. A key answers to the space around it too, so closer keys are no harder to hit.

## How it is built

Only resources, put in when the image is built, by `vendor_cobogos` (`overlay/static/packages/inputmethods/LatinIME/`). The corners are overlays applied on the phone, which Home turns on with the Corner Style, as it does for Settings; their radii are in `brise/platform/roles.json`. The keyboard is built apart from the platform, so its colors are the ones Android makes public, and not the private names other surfaces use. No code of the keyboard is changed, and there is no fork of it, so it costs nothing more than before in processor, memory, or battery.

## Open

- The typeface. The keyboard writes its letters in the default typeface of Android, by code, and Brise changes the typeface only where an app asks for one by name. Changing it means a fork of the keyboard, or Source Sans 3 as the default of every app.
- The pages of its settings, and the page of emoji, which has icons of Android for its categories.
- The small dot of Windows 10 Mobile that moved the cursor. Sliding along the space bar does the same here.
