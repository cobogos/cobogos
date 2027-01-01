# Tile Grid

The Tile Grid is built from one basic unit, the Small tile. Every other Tile Size is a multiple of it.

## Tile Sizes

| Tile Size | Units | Holds |
|---|---|---|
| Small | 1 × 1 | An icon, or a single piece of live data (a timer, a count). Always a shortcut: it never has Tile Actions. |
| Medium | 2 × 2 | Icon, count, and two lines of text |
| Wide | 4 × 2 | Image with text and actions; the size of the media tile |
| Large | 4 × 4 | A list, a large image, long text |

All four sizes are part of the first version.

## Tile Templates

The system draws every Tile in one of eight Tile Templates. This set is the contract of the public tile API: an app picks a template and fills its fields. Templates are only ever added, never removed.

| Tile Template | Shows | Small | Medium | Wide | Large | Tile Actions | Example |
|---|---|---|---|---|---|---|---|
| Icon | The app's icon and name | Icon only | Yes | Yes | Yes | None | Any app with no live content; what a static Tile uses |
| Count | Icon and a count | Yes | Yes | Yes | No | None | Phone, with missed calls |
| Text | Lines of text, name, and count | No | 2 lines | 3 lines | 5 lines | None | Messages, mail |
| Value | One large value and a short label | Yes | Yes | Yes | No | Up to 1, from Medium up | Timer, temperature, battery |
| Image | An image across the whole Tile, with the name over it | Yes | Yes | Yes | Yes | None | Photos, a contact |
| Media | Artwork, track, artist | No | Artwork across the Tile and 1 action | Artwork, text, 3 actions | Large artwork, text, 3 actions | Up to 3 | Music, podcasts |
| Progress | Label, current step, and a bar | No | Yes | Yes | No | Up to 2: the main action of the current step and a secondary one | A delivery, a ride, a workout in progress |
| List | Several rows of title and detail | No | No | 2 rows | 4 or 5 rows | None | The day's agenda, the week's forecast |

An app may change template as its state changes: a workout app shows Text before the session, Progress during it, and Value for the rest timer.

A Tile Action is declared by the app as a short label or an icon, and drawn by the system in the fixed position of the template, as a target of at least 44 × 44. Tapping anywhere else on the Tile opens the app.

### Derived Tiles

| Source | Tile Template |
|---|---|
| Ordinary notifications | Count or Text, by Tile Size |
| Media session | Media |
| Live progress | Progress |
| None of these | Icon |

A Derived Tile takes its Tile Actions from the buttons the notification or media session already carries.

### At Grid Density six

At six units a Small tile is about 47 dp across, too small for a value in any role of the type scale.

- A Small tile shows an icon, or an icon with a count. The Value template is not available on it; whoever wants the value makes the Tile Medium.
- Every line limit above drops by one: Medium shows 1 line of text, Wide 2, Large 4.
- Tile Actions drop by one as well: a Wide media Tile shows two actions instead of three. A Medium Tile keeps only the one over an artwork: under text, a target of 44 does not fit it.

A smaller type size for this one case was rejected, because it would be a size outside the type scale.

## Grid Density

The width of the grid is a user preference with two closed values.

| Grid Density | Units across | For |
|---|---|---|
| Four (factory default) | 4 | Legible live text on Medium tiles |
| Six | 6 | More tiles per screen, with less text on each |

Changing the Grid Density reorganizes the user's layout.

## Tile Transparency

How much of the wallpaper shows through the Tiles is a user preference set with a slider, as it was in Windows 10 Mobile. The factory value is 15%, which is a fill 85% opaque.

This is the one preference that is not a closed set of values. The others (Corner Style, Accent, Grid Density, Motion Level) are closed so that no choice can be ugly or illegible; here the freedom of the original was preferred.

The cost is legibility: the more transparent the Tiles, the more a bright or busy wallpaper competes with a Tile's text. So the slider goes all the way to 100%, and the system pays that cost: past the factory value it darkens the wallpaper behind the Tile Grid, evenly, up to a limit it reaches at 30%. With that, a Tile over the worst wallpaper there is, a white one, never reads worse than the factory value allows. The two values are the tokens `tile.scrim` and `tile.scrimFullAt`, and a test holds the rule for every Accent.

Only the wallpaper behind the Tile Grid is darkened. The Shelf, the App List, and the lock screen stay as they are.

### The wallpaper

The system comes with five [wallpapers](../../brand/wallpapers/README.md) and starts with the one that goes with the theme chosen in the [first-run setup](./first-run.md): `mural_dark` in the dark theme, which is the factory one, and `mural` in the light. After the setup only the user changes it: changing the theme does not. Decided by the maintainer on 2027-01-01. **Beside them there is always Your picture: any image of the user's.** No setting, theme, or version takes that choice away. None of the five carries the name or the mark, which would sit under the Tiles and under the words of the lock screen.

The search and App List buttons, the status bar, and the navigation buttons sit straight on the wallpaper. They are dark or light according to the part of the wallpaper each is on, not to the theme, and always light once the wallpaper is darkened.

### Wallpaper Place

The wallpaper is **behind the Tiles**, filling the screen, which is the factory choice, or only **inside the Tiles**. Windows 10 Mobile had both, and the second is the one Windows Phone 8.1 began with. Decided by the maintainer on 2027-01-01.

Inside the Tiles:

- Everything around them is the background of the theme: black in dark, off-white in light. So are the Shelf and the App List.
- Each Tile is a window onto one picture, which stays still while the Tiles scroll over it.
- The page does not stretch when it is pulled past its end, as it does with the wallpaper behind. To stretch it, Android draws it in a layer of its own, and the Tiles there no longer show the wallpaper.
- The color of a Tile still counts: Tile Transparency says how much of it covers the picture. It has a value of its own here, 50% at the factory (`tile.opacityInside`), because at 15% the picture would hardly be seen.
- The picture is darkened in the Tiles by the same rule as behind them, so text reads as well.
- The status bar, the navigation buttons, and the two buttons take the colors of the theme, since they are no longer on the picture.

#### How it is drawn, and why

Home does not read or copy the picture. It paints the background and cuts the Tiles out of it, and the wallpaper, which Android draws under the window, is seen through the cuts. Any wallpaper works, a live one included.

The ways there were, compared by reading the source of Android 17 and of Skia, before any was measured:

| Way | Draws on each pixel of a Tile | What else it costs |
|---|---|---|
| **Cut, then one color** (chosen) | 3: background, cut, color | No memory and no texture. Nothing is recorded again while scrolling |
| Each Tile paints its part of the picture | 2, one of them a texture | The whole picture in memory, about 10 MB at 1080 × 2400 in four bytes a pixel, beside Android's own; every Tile recorded again at each frame of a scroll; no live wallpapers |
| Replace instead of cut (`Src`) | 2 | The soft edge of a round corner needs dual-source blending, and where the GPU has none, Skia blends in the shader instead (`BlendFormula.cpp`, `GrPorterDuffXferProcessor.cpp`) |
| Paint the background only around the Tiles | 1 | A path of every Tile, made again at each frame in which one moves or turns |

What keeps the chosen one light:

- The darkening and the color of a Tile are one color, worked out once, and not two draws.
- While the Tiles turn in and out, or recede, they have no buffer of their own each (`CompositingStrategy.ModulateAlpha`). Android gives one to anything see-through otherwise (`saveLayerAlpha` in `RenderNodeDrawable.cpp`).
- The wallpaper is drawn by Android once, in a surface of its own, and not again while the Tiles scroll (`ImageWallpaper.java`). That surface is there with the picture behind the Tiles too.

If measuring shows it is not enough, the next to try is the last of the table while the Tiles are still, and the chosen one while they move.

## Arrangement

- The grid scrolls vertically. It has no pages.
- A Tile stays where the user leaves it, with a gap beside it if that is where they want one. Until they arrange it, the grid is a mosaic with no gaps.
- A row with nothing in it goes away. So no Tile can be left far below the others, and the Tile Grid is never longer than what is on it.
- Tile folders are not part of the first version.

## Arranging and configuring by hand

Holding a Tile and dragging it are core to the system, not an extra. They are how the Tile Grid becomes the user's own, and they are built with the Tile Grid from its first version.

### Holding a Tile

Holding a Tile picks it up: it lifts slightly and gains an outline, and the other Tiles step back.

| Where | Control |
|---|---|
| Top corner of the Tile | Unpin |
| Bottom corner of the Tile | Change Tile Size: each tap moves to the next size the Tile's content accepts |
| Command Bar, at the bottom of the screen | Color, icon, static, and hide content |

Moving needs no control: the Tile is dragged, the other Tiles make room for it, and an outline marks where it goes if it is let go. A Tile on its way disturbs none of those it passes, as on Windows Phone: when every Tile it crossed made room, the grid changed all the time and the place being aimed at moved away. So they wait until it has been over the same place for a moment, a Brise Token (`motion.duration.rest`). The finger does not have to be still: the first version waited for that, with a longer token, and on a phone it felt slow. Letting go before that drops the Tile there all the same.

The two actions used most sit on the Tile, where the finger already is, and the rest sit in the Command Bar, which is where Brise puts actions. The Command Bar is only there while a Tile is held. A floating menu beside the Tile was rejected because it covers the neighboring Tiles, which are where the Tile would be dropped; controls all around the Tile were rejected because they cover its content and do not fit a Small tile.

Where a Tile goes, decided by the maintainer on 2027-01-01 after using the first version on a phone, in which the grid closed every gap by itself and a Tile often ended where nobody had put it:

- **It lands where it is dropped, and nobody moves but the Tiles under it.** If they fit in the place it left, and that place is beside the new one or right above or below it, they trade with it. Otherwise each goes into what is free of the place it left, on the other side too, or else to the nearest free place, no more than about the height of the Tile away. Only a Tile that finds none goes down, as far as it must. Nobody is sent far away.
- **It aims for the place that disturbs least.** Between places about as near, one that is free or trades comes before one that pushes the others down. To go between two Tiles, it is taken right between them. Halfway between two places, it keeps the one it already had.
- **A Tile starts at any column, and rather at an aligned one.** A Tile wider than a Small one at an odd column leaves a strip beside it that only Small tiles fit in. The user may want it, as in a Wide Tile between two pairs of Small ones at six across, and gets it by taking the Tile right there. The grid never makes one by itself: what makes room, grows, or is pinned goes to an aligned column. Until 2027-01-01 the strip was not allowed at all.
- **The lowest place is the row right below the last Tile.**
- **Taking it back undoes it.** What the others do is worked out from the grid as it was when the Tile was picked up.
- **Changing its size keeps its place**, moved back inside if it would leave the grid. Going through the sizes and back to the first puts the others back too.
- **Unpinning leaves the gap.** An app pinned goes to the end, beside the lowest Tile or below it, and not into a gap far above, where it would be hard to find.
- **Each [Grid Density](#grid-density) keeps its own arrangement**, so trying the other one loses nothing.

On Windows Phone 8.1 the Tiles also stayed where they were left, and empty rows also went away. The prototype still closes gaps by itself.

### Arrangement mode

After a Tile is held, the Tile Grid stays in arrangement mode until the user leaves it, so the whole screen can be arranged in one pass.

- Holding or dragging another Tile moves the selection to it.
- Tapping anywhere outside the held Tile, on another Tile too, or the back action, ends arrangement mode. On a full grid there is hardly anything to tap between the Tiles.

## Per-tile controls

- Its Tile Size.
- Its color and its icon (see [Color](./color.md) and [Icons](./icons.md)).
- Any Tile can be locked to static, which turns it into a plain shortcut. Nothing is done for it any more: Home refuses what its app publishes before opening it, and [tells the app](../../tiles/README.md), so that the app can stop too. The same goes for an app with no Tile on the Tile Grid.
- With Home out of sight, no Tile turns over and no time is counted.
- A Tile showing derived notification text has a control to hide that content, and respects notifications marked sensitive.
