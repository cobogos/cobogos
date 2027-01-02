# Lock screen

The lock screen is the wallpaper with a few lines of type at the bottom left, as in Windows Phone. It answers what a glance at a phone is for, and nothing else.

| Line | Role |
|---|---|
| The time | Display, at one and a half times its size |
| The weekday and date, and the current temperature when an app supplies it | Title |
| The next event of today. An event of the whole day has no time to say, and is left out | Caption, two lines |
| One icon and a count per app with notifications | Title |

- The status bar stays visible. The action center does not open while the phone is locked.
- Swiping up unlocks, or asks for what unlocks it. The screen follows the finger: past a third of the way it goes on, otherwise it settles back. A quick flick goes on from anywhere. A finger that rests for more than a second before it lets go is taken by Android for an accident, and the screen settles back.
- The picture is darkened from the bottom, where the words are, and a little at the top, behind the status bar. The words are light in both themes, whatever the picture.
- Unlocking onto the Tile Grid plays the arrival of the Tiles (see [Motion](./motion.md)).
- The counts come from the notifications, the same source as the Derived Tiles. The text of a notification is never shown here: it is read after unlocking.
- The detail line is always the next event of the calendar. Letting the user choose which app supplies it, as in Windows Phone, is [deferred](../deferred.md), and is where this is heading.
- While something is playing, media controls appear. They leave with it.

## Unlocking

After the swipe, the same wallpaper stays, darker, and one thing is asked. The title says what. Emergency is always at the bottom, above the keyboard when there is one.

| Method | How it looks |
|---|---|
| Swipe | Nothing is asked |
| PIN | A block for each digit, centered, which becomes solid as it is typed, over the [keypad](./components.md#keypad) of Phone without the letters. The last digit is the answer: there is no OK. Where the phone does not know how many digits there are, only the blocks typed are shown, and OK takes the empty place beside the zero |
| Pattern | A wall of nine blocks, like a cobogó. The ones the finger passes take the Accent, and a line joins them |
| Password | One field and Unlock, in the middle of what the keyboard of the phone leaves free, so that it neither hides them nor pushes them against the title |

A fingerprint or a face goes with a PIN, a pattern, or a password, never alone, and saves asking for it.

| By | How it looks |
|---|---|
| Fingerprint | A block with a fingerprint at the bottom center, where a sensor under the glass is. Touching it goes straight in. With the sensor on a button or on the back, the block is not drawn |
| Face | The same block looks by itself. Once it knows who it is, it takes the Accent and an open lock. The lock screen stays, to be read, until the swipe |

- Wrong: the blocks shake once, and the line under the title says so in words. From two tries left on, it says how many.
- After five wrong tries, the keys leave and the time to wait is the only thing on the screen: in seconds up to a minute, and as a clock past it. How long is up to Android, which makes each new wrong try wait longer: 1 minute after the fifth, 5 after the sixth, 15 after the seventh.
- Back returns to the lock screen.

All of this is in the prototype, where nothing is checked for real: any four digits open it, except 0000.

## In the image

The lock screen, the swipe, the PIN, the pattern, and the password are built, in the [fork of `frameworks/base`](https://github.com/cobogos/android_frameworks_base): `LockScreen.kt`, `Unlock.kt`, and `UnlockWall.kt`, in `packages/SystemUI/src/org/cobogos/systemui`. They change how the views of Android are drawn, and not how what is typed or drawn is checked. The fingerprint, the face, and the PIN of the SIM card are still the screens of Android.

- Android answers on the last digit only for a PIN of six digits or more, and only when the user turns that on. It shows the number of blocks only for a PIN of six. A PIN of four always needs OK, which the maintainer decided to keep on 2027-01-02: to answer on the last digit, the phone would have to tell whoever holds it how many digits there are.
- A wrong pattern leaves the wall at once, instead of staying to be read for two seconds as in Android. One of fewer than four blocks is not counted as a try: the wall only shakes.
- With the option of Android that hides the pattern, no block lights and no line is drawn.
- During the wait the keyboard leaves, and it comes back with the field.
- The lock screen stays upright, so Android's layouts for a phone on its side are turned off.

### What it costs

Measured on the emulator on 2027-01-02, as the work of the main thread of SystemUI in each frame. On a phone it was not measured, and neither was the same screen of Android, to compare.

| While | Average | Longest frame |
|---|---|---|
| A PIN is typed, and the phone opens | 1.3 ms | 12.4 ms, when the screen of the PIN opens |
| A pattern is drawn, and the phone opens | 1.1 ms | 20.8 ms, when the phone opens: the cards are measured again |
| A password is typed, and the phone opens | 1.2 ms | 19.2 ms, when the screen wakes |

No frame passes the limit of 8 ms while the finger draws or types. Four do in each of the last two, all when one screen gives way to another.

## Open

- Where the sensor is on each phone, and what a fingerprint that is not recognized shows on the lock screen itself.
- The PIN of the SIM card, the restart that asks for the password even with a fingerprint, and more than one user.
- Which app supplies the temperature. The vanilla image has no weather app, and without one the line shows only the date.
- How the media controls are drawn: the prototype does not have them yet.
