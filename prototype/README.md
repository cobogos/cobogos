# Brise prototype

An HTML prototype of the first version of Brise. It is specification you can touch: every value on the phone comes from a Brise Token, and the six user preferences are the real ones.

Open `index.html` in a browser. Nothing needs to be installed or built to look at it.

## What is here

| Path | What it is |
|---|---|
| `index.html` | The phone, and the panel with the six preferences |
| `generated/tokens.css` | The Brise Tokens as CSS custom properties. Generated; never edited. |
| `css/brise.css` | The Brise components. It may use only tokens. |
| `css/shell.css` | The prototype's own chrome: the page, the device frame, the panel. Not part of Brise. |
| `generated/icons.js`, `js/icons.js` | The icons, generated from [`brise/icons/`](../brise/icons/README.md), and what draws them by name |
| `js/preferences.js` | Sets one data attribute on the page per preference |
| `js/multitasking.js` | Which surface is on screen, the navigation buttons, and multitasking |
| `js/placement.js` | Where the Tiles go when one is dropped or changes size, by the same rules as [the real Home](../home/README.md) |
| `js/home.js` | The Tile Grid: drawing each Tile from data, live content, and arrangement |
| `js/home-pages.js` | The Shelf and the App List, and paging between the three pages of Home |
| `js/action-center.js` | The status bar, quick controls, and notifications |
| `js/lock.js` | The lock screen |
| `wallpapers/` | Light copies of the [wallpapers](../brand/wallpapers/README.md) |
| `js/pivot.js` | The Pivot, used by Settings, Phone, and Clock |
| `js/settings.js` | Settings, with Personalization, and the system dialog |
| `js/settings-pages.js` | The other categories of Settings |
| `js/phone.js` | Phone, and the screen of a call |
| `js/unlock.js` | What the lock screen asks: PIN, pattern, or password |
| `js/clock.js` | Clock, and the screen of an alarm that sounds |
| `js/camera.js` | Camera, over a wallpaper |
| `js/setup.js` | First-run setup |
| `js/boot.js` | Starting the phone: loading, the boot sequence, and the lock screen |
| `fonts/` | Source Sans 3 by Adobe, under the SIL Open Font License ([license](./fonts/LICENSE.md)) |

## How a preference works

Each preference is a data attribute on the page: `data-corner`, `data-theme`, `data-accent`, `data-density`, `data-motion`. The system navigation setting, buttons or gestures, works the same way through `data-navigation`. Tile Transparency is a slider, so it sets the value of its token directly. The generated token file defines the default values on `:root` and each other choice under its attribute. Nothing else in the prototype knows which choice is active.

## Changing a value

Edit the token files in [`brise/tokens/`](../brise/tokens/), then regenerate:

```
python3 tools/tokens/brise_tokens.py build
python3 -m unittest discover tools/tokens
```

The tests fail if the generated file is out of date, if a token breaks the format, or if a color combination is not legible.

## Checking a change

`tools/prototype/drive.sh <name> '<javascript>'` opens the prototype in headless Chrome, runs the JavaScript in the page, and writes a screenshot. Its header explains what a screenshot can and cannot show.

## Surfaces

| Surface | State |
|---|---|
| Sample: type, list, tiles, toggle, dialog | Built, as the first slice |
| System navigation: back, home, and multitasking buttons, or a gesture handle | Built |
| Status bar: signal, Wi-Fi, battery, and the clock | Built |
| Action center: quick controls that expand and reorder by holding and dragging, brightness, notifications grouped by app, dismissed one by one or a whole app at a time, their actions behind an arrow, clear all | Built. A reply is written on the card. Call back and Message do nothing. The shortcut to Settings is to come with Settings. |
| Notifications tied to the Tiles: dismissing one lowers the Tile's count | Built |
| Boot: the loading mark, the boot sequence, then the lock screen | Built. The prototype starts with it, and "Restart the phone" in the panel plays it again. `index.html#home` skips it. How long it loads is made up: two turns of the mark. |
| Lock screen: time, date, next event, and a count per app; swipe up to unlock | Built. "Lock the phone" in the panel shows it. |
| Home: the Tile Grid, with the eight Tile Templates in the four Tile Sizes, both Grid Densities, full-screen wallpaper, live content (a timer counting, text turning over with Flip, media and workout actions), and arrangement by holding and dragging | Built |
| Opening an app from a Tile, with Turnstile | Built |
| Home: the Shelf, searching apps, people, and settings together | Built |
| Home: the App List, with holding an app to pin or unpin it | Built |
| Settings: a root of categories with search; Personalization as a Pivot of four sections, whose controls are the real preferences; the title shrinks and the icons leave as a section scrolls | Built. Sounds is the section long enough to scroll, with sample content. In the other categories the Quick Controls, the navigation, and the motion are real, and the rest is sample content. |
| System dialog: asked before the Tile Grid is reset, from Settings | Built |
| First-run setup: eight pages, whose choices of color, shape, and navigation are the real preferences | Built. "Set up the phone" in the panel starts it. The networks are made up, and choosing a lock only marks it. |
| A notification arriving over an app | Built. "Send a notification" in the panel makes one arrive. A reply goes nowhere: sending it dismisses the notification. |
| Phone: recent calls, the keypad, and people, and the screen of a call, incoming and active | Built. "Ring the phone" in the panel makes a call arrive, as a band in use and as a screen when locked. People and numbers are made up. Mute, Speaker, Hold, and Add call only mark themselves. |
| Multitasking: row of cards, swiped by finger or dragged with a mouse, open, swipe up to close, close all, hold for a card's options, Shrink | Built. App information and split screen have no screens here: choosing one only puts the card back. |
| Sample apps (Sample, Messages, Music, Notes) | Built, only to give Home and multitasking something to open |

## Arranging the Tile Grid

Hold a Tile to enter arrangement mode. The held Tile gains Unpin and Resize at its corners, and the Command Bar offers Color, Icon, Static, and Hide. Drag a Tile to move it: it lands where it is dropped, and the ones under it make room by the rules of [the Tile Grid](../docs/brise/tile-grid.md). Tap another Tile to select it, and tap outside the Tiles or press back to finish. From the keyboard: Space on a focused Tile selects it, Escape finishes, Enter opens its app.

Cards in multitasking are held the same way, by pointer or with Space, and Escape finishes. Delete closes a card.

The arrangement is kept in the browser. "Reset the tiles" in the panel restores the starting grid.
