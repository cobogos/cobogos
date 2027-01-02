# Motion

Motion is one of the four things that carry Brise's identity, and it weighs heavily on how the system is perceived. Brise keeps the motion vocabulary of Windows Phone, adds one motion of its own (Shrink), and gives it all a different rhythm: shorter, interruptible, and driven by spring physics rather than fixed curves. The intended feeling is "it is that, only fast".

## Vocabulary

| Motion | What it is | Where |
|---|---|---|
| Turnstile | The whole screen rotates like a door hinged on its left edge | Opening an app from a Tile, and returning |
| Feather | Items enter in a cascade, one just after another | Lists and the Tile Grid appearing; the other apps arriving from the left in multitasking |
| Tilt | The touched element leans towards the finger, as if physically pressed | Tiles, list items, buttons |
| Flip | A Tile turns over or slides to show new content | Live content changing on a Tile |
| Shrink | A whole screen shrinks into its card, and a card grows into a whole screen | Entering multitasking and choosing an app there |

## Arriving at the Tile Grid

Going to the Tile Grid plays the classic arrival: every Tile turns in from the left edge of the screen, like the Turnstile, one just after another, like the Feather. Tiles nearest the top and the left come first.

Opening an app from a Tile is the same in reverse, and the Tile that was tapped lingers: it is the last to leave. Home asks for the app when that Tile starts to go, because Android takes about as long to bring an app as the Tile takes to turn: one enters as the other leaves.

Coming back, the wallpaper is behind the Tiles from the first frame.

In the system image the app then turns in by the Turnstile, and so does every screen that opens or closes over another, in any app. Android can stretch the window of an app but not turn it in depth, so there the door is drawn as seen from the front: hinged on the left edge, and as wide as its angle leaves it.

Only the Tiles on screen take part, so the length of the grid does not lengthen the motion.

## Motion Level

A user preference with two closed values.

| Motion Level | Behavior |
|---|---|
| Full (factory default) | The whole vocabulary |
| Reduced | Rotations and cascades are replaced by simple opacity transitions |

Reduced is also selected automatically when Android's accessibility setting to reduce motion is on.

## Rules

- Every duration and spring parameter is a Brise Token. No animation has a time written by hand, so the rhythm of the whole system is tuned in one place.
- Every animation is interruptible: a touch during an animation is answered at once.
- Smoothness is an acceptance criterion. An animation that drops frames on the reference device is a bug, not polish. The measured threshold is set in the test strategy.
- Each animation is tuned on a real device, not only on the emulator.

## Other motions

| Where | What moves |
|---|---|
| Action center | Slides down from the top of the screen, and back up on closing |
| Quick controls | On expanding, the ones beyond the first row arrive as the Tiles do, and what is below follows the rows |
| The Pivot title | Shrinks with the scroll, following the finger, until it reaches the Pivot size, while the icons of the sections fade; all of it returns only when the content is back at its top. Reduced: it changes at once |
| Starting the phone | The mark loads and assembles itself, the name rises below it, and the lock screen appears (see [Brand](../brand.md)) |
| Lock screen | Follows the finger upwards; released past a third of the way it leaves, otherwise it settles back |
| A notification arriving | The band turns down from the top edge, like the Turnstile. When it is replaced, only its content turns |
| Dismissing a notification | The card, or the whole group of an app, leaves to the side it was swiped to |
| Closing an app in multitasking | The card leaves upwards |
| Toggle | The thumb settles with a slight overshoot |

## Token values

These are the values in the prototype. The maintainer watched them there and accepted them for the first version. They are tuned further on a real device.

| Token | Value | Used by |
|---|---|---|
| Tilt | 120 ms | Pressing any component |
| Flip | 280 ms | A Tile's content changing; a card leaving |
| Panel | 280 ms | The action center; the lock screen settling |
| Turnstile | 320 ms | A screen turning; each Tile arriving |
| Shrink | 320 ms | Entering and leaving multitasking |
| Feather step | 40 ms | The delay between one item and the next |
| Hold | 450 ms | How long a press lasts before it becomes a hold |
| Rest | 80 ms | How long a dragged Tile is over the same place before the others make room |
| Notification | 5000 ms | How long an arriving notification stays, in either Motion Level |
| Loading | 1800 ms | One loop of the loading mark |
| Loading step | 180 ms | The delay between one module of the loading mark and the next |
| Boot mark | 1800 ms | The mark assembling itself |
| Boot name | 2500 ms | From the start of the boot sequence until the name is in place |
| Boot rest | 700 ms | The finished mark and name, before the lock screen |
| Turnstile angle | 70° | How far a screen or Tile turns |
| Arrival distance | 72 | How far a card travels when it arrives |
| Standard easing | 0.2, 0.8, 0.2, 1 | Almost everything |
| Turn easing | 0.4, 0, 0.2, 1 | The loading mark |
| Settle easing | 0.34, 1.56, 0.64, 1 | Movements that overshoot and settle |

## Starting the phone

The loading mark turns for as long as the system takes to start. When the system is ready, the mark turns away, assembles itself, and the name rises below it; the finished mark rests, and the lock screen follows. The name appears only then, so it closes the start. `tools/brand/boot_animation.py` renders this as Android's boot animation.

Once the system is ready, all that is left is waited for, so it takes 2 s: 0.4 s to turn away, 1.2 s for the mark and the name, and 0.4 s of rest. It was 4.1 s until the maintainer chose the shorter one on 2027-01-01. Android also lets the loading mark finish its turn first, which takes up to 1.8 s.

## Curves

The prototype uses easing curves. Spring physics, which the rhythm of Brise calls for, comes with the Compose implementation.

## Open

- Fine-tuning the values above on a real device.
