# Navigation

## Inside a System Surface

### Pivot

Sections of a screen are a Pivot. It keeps the large lowercase title and the sideways swipe of the Windows Phone 8.1 pivot, and removes its two real problems: not knowing how many sections exist, and being text only.

- The page title is set in the Display role and always fits the screen; it is never cut at the edge. A title too long for the Display size steps down in size until the whole word shows, and never goes below the Pivot size.
- The line above the title names the app when the title does not. A title that already says it, as in Phone, has no line above.
- Below it, every section is visible at once, each with a one-word label and, at the top of the content, an icon. The active section is marked with the Accent.
- Swiping sideways switches section.
- A screen has at most four sections. A screen that needs more is split.

As content scrolls, the title shrinks to the Pivot size, and the line above it and the icons of the sections fade. The labels stay, so where you are and where you can go are always on screen. At the top, everything is back. How it moves is in [Motion](./motion.md).

### Command Bar

The actions of a screen live in a Command Bar at the bottom of the screen, within reach of the thumb. No actions sit at the top.

### Back

Native surfaces have no back arrow on screen. Going back is the system gesture or the system button. Adapted surfaces keep the arrow they inherited.

### Settings

The root of Settings is a list of categories, each with an icon, a name, and a short description, plus search. Inside a category, sections are a Pivot. Search looks through every setting, not only the categories, and opens the section the setting is in.

A control in Settings changes the system at once, with no button to apply. A choice among a few values is a row of buttons with the chosen one in the Accent; a color is a row of swatches.

There are ten categories, each with at most four sections:

| Category | Sections |
|---|---|
| Network | Wi-Fi, Mobile, Bluetooth, Sharing |
| Personalization | Theme, Colors, Home, Sounds |
| Display | Screen, Text, Night |
| Notifications | Apps, Quiet, Lock screen |
| Apps | Installed, Defaults |
| Battery | Battery, Usage |
| Privacy | Lock, Permissions, Emergency |
| Accessibility | Seeing, Hearing, Touch |
| System | General, Updates, Storage, Reset |
| About | One page, with the mark and the version |

- A Quick Control and its switch in Settings are the same control: changing one changes the other.
- How much is left of the battery, or used of the storage, is one block of the Accent, as in the timer of [Clock](./clock.md). What makes it up is a list of bars below.
- A switch has a second line only when its name does not say enough.
- What cannot be undone is in a section of its own, and asks first.

What each section holds is a first proposal. Where each of the many settings of Android goes is still to be decided.

### System dialog

A dialog appears over whatever is on screen, which steps back behind a scrim of the background color. It has a title, one line of explanation, and its actions side by side: the confirming action filled with the Accent, the other outlined. The back action cancels it.

## System navigation

- Navigation buttons are the factory default: back, home, and multitasking, in that order, with icons drawn for Brise in one stroke style. The home button carries the CobogOS mark. All three take the system's text color: off-white in the dark theme, the dark text tone in the light theme. The bar of buttons is part of the heritage, and the first thing that makes the system feel like the original.
- Gestures are an option, and they are Android's own, unchanged, so nobody relearns them:

  | Gesture | Does |
  |---|---|
  | Swipe up from the bottom | Home |
  | Swipe up from the bottom and hold | Multitasking |
  | Swipe in from the left or right edge | Back |
  | Swipe sideways along the bottom | Switch to the previous app |

  A thin handle at the bottom of the screen marks where the home gesture starts. Where a gesture has to be learned, it is taught with an illustration.
- With gestures on, the edges of the screen belong to the back gesture. Brise swipes sideways a great deal (the Pivot, the pages of Home, the row of cards in multitasking), so a sideways swipe that starts at the very edge goes back instead of moving the content. This is Android's known trade-off, and one more reason buttons are the default. How each of those surfaces behaves at the edge with gestures on is settled when it is built.
- The multitasking icon is two overlapping squares. Alternatives were drawn because it resembles the common drawing for "copy", and it was preferred to all of them.
- Holding the home button opens the Shelf's search.

The third button is multitasking, not search as it was in Windows 10 Mobile. Search has its own place in the Shelf, and there multitasking was hidden behind holding the back button, which few people discovered.

First-run setup teaches the sideways swipe of the Pivot, and that going back is the back button, because people coming from stock Android look for a back arrow at the top of the screen. Whoever turns gestures on is taught the gestures then.

Both modes are in the prototype, which has a setting to switch between them.

## Home

Home is three pages side by side, swiped sideways. See [Tile Grid](./tile-grid.md) for the central page.

| Position | Page | Content |
|---|---|---|
| Left | Shelf | Universal search (apps, people, settings, web); widgets later |
| Center | Tile Grid | The user's pinned Tiles; where the home action always lands |
| Right | App List | Every installed app, alphabetically |

- The home action always lands on the Tile Grid, at its top, whichever page Home was on.
- The back action on the Shelf or the App List returns to the Tile Grid. Back from an app returns to the page of Home it was opened from.
- Two icons come after the last Tile, search at the left and an arrow at the right, so each side page can be reached with a tap as well as a swipe. They are part of the scrolling content, not a fixed bar: when the Tiles do not fill the page they rest at its bottom, and when the Tiles run long they appear at the end. They carry no box or outline. The sideways swipe is the main way to change page; the icons are there for whoever looks for something to tap.

### App List

The App List is typographic: the type organizes it, with no boxes.

- A large lowercase title, in the Display role.
- Apps grouped under their first letter, set loose in the Pivot role and the Accent.
- Each app is its icon, with no box behind it, and its name.
- The alphabet runs down the right edge. Tapping a letter, or sliding along the edge, jumps to it. Letters with no apps are dimmed.
- Tapping an app opens it.
- Holding an app selects it, the same gesture as holding a Tile, and the Command Bar offers to pin it to the Tile Grid, or to unpin it if it is already there. A newly pinned app arrives as a Small tile in the Icon template.
- The Command Bar also opens the page Android has about the app, and offers to uninstall it, when it can be: an app that came with the phone does not have the option. Android asks for confirmation. The app's Tiles leave the Tile Grid with it.

### Shelf

- One field searches apps, people, and settings together, with results grouped under those headings.
- Before anything is typed, the Shelf shows the most recent apps.
- The web comes last: one row with what was typed, which opens it in Google, in the browser. It is there for every search, so a search never ends in nothing.
- What is typed stays on the phone until that row is chosen. There are no suggestions from the web as the user types, because each letter would be sent to Google.
- Pressing enter opens the first result, which is the web when nothing on the phone matches.

## Multitasking

The screen for switching between recent apps is a System Surface.

### Arrangement

Recent apps are a row of cards. One large card sits in the center with the edge of its neighbors showing, and the row is swiped sideways. It is the arrangement of Windows Phone 8.1, and it moves the way everything else in Brise moves: sideways, like the Pivot and Home.

- The card is large enough to recognize the screen, which is faster than recognizing a name.
- The app's icon and name sit above its card.
- The Command Bar at the bottom holds the action to close every app.

### Behavior

| Action | How |
|---|---|
| Open an app | Tap its card |
| Close an app | Swipe its card up |
| Close every app | The action in the Command Bar |
| See an app's options | Hold its card: app information, split screen. The same gesture as holding a Tile. |

- Multitasking opens with the previous app in the center, not the current one. Entering it is almost always to switch, so opening it and tapping alternates between the last two apps.
- While a card is held it stands out as a held Tile does, the others recede, and its options take the place of "Close all" in the Command Bar. Tapping another card holds that one instead. Tapping outside the cards or pressing back finishes, and "Close all" returns.
- With no recent apps, the screen shows one line of text and nothing else.
- The background is the system's own, with no wallpaper, so the cards hold the attention.
- Opening multitasking shrinks the current screen into its card, and choosing a card grows it into the screen. This is the Shrink motion (see [Motion](./motion.md)).
- While the current screen shrinks, the other apps arrive from the left, one just after another, nearest first. This is the Feather motion.
- Leaving mirrors it: while the chosen card grows, the other apps move away from it, those on its left to the left and those on its right to the right.

Closing by swiping up departs from Windows Phone 8.1, where it was down. Up is the gesture people already know, and fidelity here would cost relearning for no gain.

### Who provides it

Home provides multitasking and draws it itself, so the surface is Native from the first version.

In current Android the recent-apps screen is provided by the system launcher, not by SystemUI: the framework binds to a service in the package named by the platform's recents configuration, which by default is the upstream launcher. Since Home replaces the launcher, Home implements that service. The alternative, keeping the upstream launcher in the image only as the provider with its fallback overview Adapted, was rejected: it would deliver Android's arrangement in Brise's colors instead of the row of cards, on a screen used dozens of times a day.

This was read in the source of LineageOS 24. How the two connect is in [architecture.md](../architecture.md#how-systemui-reaches-multitasking).
