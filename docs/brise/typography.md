# Typography

Typography is the primary element of Brise: large, light titles do the work that icons and frames do in other systems.

## Typeface

**Source Sans 3**, licensed under the SIL Open Font License, which allows it to be bundled in the system image. It is a humanist sans with good light weights at large sizes, italics, and a variable version.

## Type scale

Six roles. A size outside the scale is an error.

| Role | Use | Size | Weight | Case |
|---|---|---|---|---|
| Display | Page title, lock-screen clock | 60 | Light (300) | Lowercase |
| Pivot | Side-to-side navigation tabs | 26 | Light (300) | Lowercase |
| Title | List item, dialog title | 21 | Regular (400) | Sentence case |
| Body | Running text, buttons | 16 | Regular (400); Semibold (600) on buttons | Sentence case |
| Caption | Secondary text, tile captions | 14 | Regular (400) | Sentence case |
| Overline | App name above the page title | 13 | Semibold (600) | Uppercase, letter-spaced |

Sizes are in sp and follow the user's font-size preference. Display has a ceiling so an enlarged title still fits the screen. A page title too long for the Display size steps down until the whole word shows, never below the Pivot size: a title is never cut at the edge.

## Case

Lowercase belongs to the two display roles, Display and Pivot, where it reads as style. Everything functional (buttons, lists, dialogs) is sentence case.

Case is authored by the translator, never applied by code. Forcing lowercase breaks languages: German nouns require capitals, and Turkish case conversion changes the letter. Each locale's strings arrive in the correct case, and the rule lives in the translation guide.
