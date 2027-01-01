# Brand

## Names

- **CobogOS** is the system. The cobogó is a hollow building block patented in Recife in 1929; its name joins the first syllables of its three creators' surnames, Coimbra, Boeckmann, and Góis. The plural, "cobogós", already ends in "OS".
- **Brise** is the design language, after the brise-soleil, the sun-breaker of modernist architecture.
- The project's domains are `cobogos.org` (primary) and `cobogos.dev`. Its home on GitHub is the `cobogos` organization. It is linked to no other brand.
- Version codenames follow the theme "Brasilidades". 1.0 is "Olinda": the Caixa d'Água de Olinda is cited as one of the first works built with cobogó.

## Mark

The working direction is a square, asymmetric block of three modules: a wide one on top, a square one below it, and a quarter-circle arc beside that. It is the Tile Grid in miniature (a Wide tile, a Medium tile) with the hollow curve of a cobogó.

The mark is also the home button icon, so it must stay recognizable at 24 and 16 px in a single color.

It is an idea prototype, drawn geometrically. A professional designer refines it later.

### Geometry

The working file is [`brand/mark.svg`](../brand/mark.svg). It is drawn on a 96 × 96 grid, in multiples of 4.

| Module | Position | Size |
|---|---|---|
| Wide | Top, full width | 96 × 44 |
| Square | Bottom left | 44 × 44 |
| Arc | Bottom right | A quarter disc of radius 44, centered on the module's top-left corner |

The gap between modules is 8. The mark is a single flat shape that takes the color of its context.

### Finish

The modules have sharp corners, and the arc is a full quarter disc. The arc is the mark's only curve.

The mark does not follow the user's Corner Style. It is the same for everyone, and sharp corners take no side between Classic, Soft, and Modern.

### What the mark avoids

- Four equal squares in a 2 × 2 grid, and any tilted four-pane window: both are Microsoft's.
- Any reference to the Android robot, which is Google's.

## Wordmark

Typography only, in Source Sans 3: "cobog" in Light and "OS" in Semibold, set as one word. The name is written **CobogOS** in text, and **cobogOS** only in the drawn wordmark.

## Forms

| Form | When |
|---|---|
| Mark alone | Where space is square or small: the home button, the tab icon, an avatar, the boot animation |
| Lockup: mark and wordmark side by side | The main form: the website, the README, the About screen |
| Stacked lockup: the mark above the wordmark | Where space is tall or square: the end of the boot animation, splash screens |
| Wordmark alone | In running text, and where the mark has already appeared nearby |

In the lockup the mark stands at the left, as tall as the wordmark's capital letters, one module's width away from it.

In the stacked lockup the wordmark is centered below the mark, with capitals three-tenths of the mark's height, and a gap of a third of the mark's height between them.

## Clear space and minimum size

- The space around the mark, equal to the side of one module, is kept free.
- The mark is never shown smaller than 16 px.
- The lockup is never shown less than 20 px tall. Below that, the mark is used alone.

## Color

Flat color only. No gradients, glass, or heavy shadows.

| Mark | Background | Wordmark |
|---|---|---|
| Cobogó `#B4491F` | Black `#000000` | Off-white `#EAE6DF` |
| Cobogó `#B4491F` | Off-white `#EAE6DF` | Near-black `#0B0B0D` |
| Off-white `#EAE6DF` | Black `#000000`, where color is not available | Off-white |
| Near-black `#0B0B0D` | Off-white `#EAE6DF`, where color is not available | Near-black |
| Off-white `#EAE6DF` | Cobogó `#B4491F` | Off-white |

Any other combination is outside the brand.

- **Outside the system the mark is always Cobogó**, or one of the single-color versions above, whatever Accent any one phone is set to.
- **Inside the system the home button takes the system's text color**: off-white in the dark theme, the dark text tone in the light theme, like the back and multitasking icons beside it.
- The mark uses one orange, the same as the system's. A more vivid orange was considered for the mark alone and rejected: two near-identical oranges invite the wrong one being used, and the vivid tone is weak on light backgrounds.
- The Caramelo accent in the palette is a quiet tribute to the creator's dog. It is the only one; the system carries no personal content.
- Off-white replaces pure white in brand material. It is also Brise's text color on the black background.

## Naming the inspiration

CobogOS says plainly where it comes from: the website and the README name Windows Phone as the starting point. Wherever the name appears in public material, the same page states that CobogOS is an independent project with no ties to Microsoft, and that Windows Phone is a trademark of Microsoft.

The name is used only to say what inspired the project. It is never used as part of CobogOS's own name, in its mark, or to suggest that the two are related or compatible.

## What is not done

- Rounding, tilting, outlining, or adding shadow or gradient to the mark.
- Changing its proportions or the gap between its modules.
- Recoloring it with another Accent outside the system.
- Writing the name any other way.

## Assets

The files are in [`brand/`](../brand/README.md), with their origin recorded there: the mark and wordmark, the lockups, avatars for the GitHub organization and social profiles, the website's icons, and covers for the GitHub repository and the website's link preview.

## Motion

The modules of the mark assemble themselves into the mark, using the Flip of the Tiles: a module turns over on its horizontal axis and comes back changed. It is used as the boot animation, in loading states, and on the website.

### Boot sequence

It plays at two paces. At boot it takes 1.2 s, because the user waits for it. In `intro.svg`, on the website and in the README, it takes 2.5 s.

| Step | What happens | At boot | In the intro |
|---|---|---|---|
| 1 | A small tile turns into view at the top left | 0 to 125 ms | 0 to 250 ms |
| 2 | A second small tile turns in beside it, then a third below | 75 to 275 ms | 150 to 550 ms |
| 3 | The top row turns over and comes back as one wide module | 375 to 675 ms | 750 to 1350 ms |
| 4 | The arc turns into view, slightly past its size, and settles | 600 to 800 ms | 1200 to 1600 ms |
| 5 | The name appears: rising into place just below the mark at boot, or arriving from the left beside it on the website and the README | 840 to 1200 ms | 1700 to 2500 ms |

The sequence reads as the Tile Grid forming: three Small tiles, two of which become a Wide one.

### Loading

The three modules turn over one after another, 180 ms apart, in a loop of 1.8 s.

### Rules

- With reduced motion requested, nothing animates and the mark is shown complete.
- The boot screen is black in both themes, with the mark in Cobogó and the name in the off-white, whatever Accent the user has chosen.
- The length of the sequence, of the loading loop, and of the delay between modules are Brise Tokens. The prototype plays both, one after the other: the loading modules turn away, and the boot sequence begins.
- The files are in [`brand/`](../brand/README.md). The Android boot animation, which the platform plays as a sequence of frames, is rendered from the same sequence at the system image milestone.
