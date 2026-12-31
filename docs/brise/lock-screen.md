# Lock screen

The lock screen is the wallpaper with a few lines of type at the bottom left, as in Windows Phone. It answers what a glance at a phone is for, and nothing else.

| Line | Role |
|---|---|
| The time | Display, at one and a half times its size |
| The weekday and date, and the current temperature when an app supplies it | Title |
| The next event | Caption, two lines |
| One icon and a count per app with notifications | Title |

- The status bar stays visible. The action center does not open while the phone is locked.
- Swiping up unlocks, or asks for what unlocks it. The screen follows the finger: past a third of the way it goes on, otherwise it settles back.
- The picture is darkened from the bottom, where the words are, and a little at the top, behind the status bar. The words are light in both themes, whatever the picture.
- Unlocking onto the Tile Grid plays the arrival of the Tiles (see [Motion](./motion.md)).
- The counts come from the notifications, the same source as the Derived Tiles. The text of a notification is never shown here: it is read after unlocking.
- The detail line is always the next event of the calendar. Letting the user choose which app supplies it, as in Windows Phone, is [deferred](../deferred.md), and is where this is heading.
- While something is playing, media controls appear. They leave with it.

## Unlocking

After the swipe, the same wallpaper stays, darker, and one thing is asked. The title says what. Emergency call is always at the bottom.

| Method | How it looks |
|---|---|
| Swipe | Nothing is asked |
| PIN | A block for each digit, centered, which becomes solid as it is typed, over the [keypad](./components.md#keypad) of Phone without the letters. The last digit is the answer: there is no OK |
| Pattern | A wall of nine blocks, like a cobogó. The ones the finger passes take the Accent, and a line joins them |
| Password | One field and Unlock, in the middle of what the keyboard of the phone leaves free, so that it neither hides them nor pushes them against the title |

A fingerprint or a face goes with a PIN, a pattern, or a password, never alone, and saves asking for it.

| By | How it looks |
|---|---|
| Fingerprint | A block with a fingerprint at the bottom center, where a sensor under the glass is. Touching it goes straight in. With the sensor on a button or on the back, the block is not drawn |
| Face | The same block looks by itself. Once it knows who it is, it takes the Accent and an open lock. The lock screen stays, to be read, until the swipe |

- Wrong: the blocks shake once, and the line under the title says so in words. From two tries left on, it says how many.
- After five wrong tries, the keys leave and the seconds to wait are the only thing on the screen.
- Back returns to the lock screen.

All of this is in the prototype, where nothing is checked for real: any four digits open it, except 0000. Android has its own screens for it until they are Brise.

## Open

- A PIN of a length the phone does not know in advance, which needs an OK, and a PIN of six digits.
- Hiding the line of the pattern, as Android offers.
- Where the sensor is on each phone, and what a fingerprint that is not recognized shows on the lock screen itself.
- The PIN of the SIM card, the restart that asks for the password even with a fingerprint, and more than one user.
- The keyboard, which is not drawn in Brise.
- Which app supplies the temperature. The vanilla image has no weather app, and without one the line shows only the date.
- How the media controls are drawn: the prototype does not have them yet.
