# Directives of the interface

What every screen of CobogOS follows, whoever writes it: SystemUI, the four apps rewritten for 1.0, an Adapted app, and any app that comes later. They were settled by the maintainer while the prototype was built, on 2026-12-30 and 31. A screen that breaks one is a Leak or needs a decision of its own.

The question behind them: **what if Windows Phone had been launched today?** Its essence, modernized, more beautiful and easier. Nothing confusing, nothing overlapping, and few words.

This page has the rules. How each is drawn and built is in the chapter it links to.

## Structure: the Pivot

1. **Every system app is a [Pivot](./navigation.md#pivot)**, unless it has a single section or its content is the whole screen, as in Camera. Sections side by side come before menus, tabs at the bottom, and drawers, which are not used.
2. **A Pivot has two to four sections**, all visible at once, each with an icon and one word. A fifth means the screen is two screens.
3. **Scrolling up makes room.** The title shrinks and the icons leave, following the finger. The labels stay.
4. **Dragging sideways changes section**, anywhere on the page, and so nothing else on a page is dragged sideways.
5. **The title is the name of the place**, large, light, and lowercase. The line above it appears only when the title does not say which app it is.

## Actions

1. **What is touched is at the bottom**, within reach of the thumb: the [Command Bar](./navigation.md#command-bar), the keys, the shutter. The top is for reading.
2. **A Command Bar belongs to its section**, and leaves with it.
3. **There is no back arrow.** Back is the gesture or the button of the system.
4. **A choice applies at once**, with no button to save it. Editing something that exists, such as an alarm, is saved by name.
5. **A screen does its whole job.** It never hands over to a screen LineageOS made. Where one still does, its page says so, and it is work owed.
6. **What cannot be undone asks first**, in a [dialog](./navigation.md#system-dialog), with the action named on the button.
7. **An action that reaches someone else has its own button.** Touching a name opens the person; it never calls.

## What a screen says

1. **One glance.** The most important thing is the largest, in light type. The rest is smaller, never boxed.
2. **One or two words** on a label. A second line only when the name does not say enough.
3. **A state is said in words or by a shape, never only by a color.**
4. **The user's own always fits.** Where the system offers a set of its own, such as wallpapers, there is a way to bring another.
5. **What sits on a picture is read on any picture.** It is dark or light by what is behind it, the [status bar](./status-and-actions.md) first of all.
6. **Nothing on top of anything.** Text over a picture has the picture darkened behind it, and what a picture shows is never under the text.
7. **Only what works now is shown.** While recording, or while waiting after a wrong PIN, the rest leaves.

## The block

The module of [the mark](../brand.md) is the only ornament, and it always means something:

1. **How much is left is a block that empties**: the battery in the status bar and in Settings, the storage, the timer.
2. **What is entered is a row or a wall of blocks**: the digits of a PIN, the pattern of the [lock screen](./lock-screen.md).
3. **What takes over the phone takes the whole screen, in the Accent**: a [call](./phone.md#a-call), an [alarm](./clock.md#an-alarm-that-sounds). It has one title, one line, and at most two answers.
4. **Not everything is a block.** What floats over a picture, and what is round in the world, is [round](./shape.md#round), as in [Camera](./camera.md).
5. **Color is flat**, and it is the Accent of the user. No shadow, no gradient, and no outline around what is already apart. The one exception is the darkening of a picture behind what is read on it.

## Icons

1. **In an app, one stroke**: a single weight, no fill, no color of its own ([drawing rules](./icons.md#drawing-rules)).
2. **In the status bar, solid blocks**, drawn for Brise and sharp in every Corner Style ([status bar icons](./icons.md#status-bar-icons)). It is the one place that is not a stroke.
3. **An icon goes with a word** the first time it matters: on a section, on a Command Bar. Alone, it is only for what everybody knows, such as erase.
4. **One meaning, one icon, by name.** An icon is taken from [`brise/icons/`](../../brise/icons/README.md), never drawn in an app.
5. **The icon of an app is one color on its Tile**, like every other ([app icons](./icons.md#app-icons-on-tiles)).

## How an app is drawn

1. The app is designed in the [prototype](../../prototype/README.md) first, looked at in dark and light and in the three Corner Styles, and shown to the maintainer.
2. Its page under `docs/brise/` says what each section holds, why, and what is open.
3. It is built from the Brise library. What the library lacks is added there, not in the app.
4. The real screen is compared with the prototype. The prototype is a guide: where it does not cover a case, the case is solved in the app and written on its page.

This is for every app of the system, not only the ones that are rewritten: each is redesigned, and none is left as LineageOS made it. An Adapted app may not reach all of its drawing. It takes at least the color, the type, the corners, and the icons, its page says where it differs, and its state is in the [Surface Inventory](../../surfaces/README.md).
