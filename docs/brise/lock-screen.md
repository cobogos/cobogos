# Lock screen

The lock screen is the wallpaper with a few lines of type at the bottom left, as in Windows Phone. It answers what a glance at a phone is for, and nothing else.

| Line | Role |
|---|---|
| The time | Display, at one and a half times its size |
| The weekday and date, and the current temperature when an app supplies it | Title |
| The next event | Caption, two lines |
| One icon and a count per app with notifications | Title |

- The status bar stays visible. The action center does not open while the phone is locked.
- Swiping up unlocks. The screen follows the finger: past a third of the way it unlocks, otherwise it settles back.
- Unlocking onto the Tile Grid plays the arrival of the Tiles (see [Motion](./motion.md)).
- The counts come from the notifications, the same source as the Derived Tiles. The text of a notification is never shown here: it is read after unlocking.
- The detail line is always the next event of the calendar. Letting the user choose which app supplies it, as in Windows Phone, is [deferred](../deferred.md), and is where this is heading.
- While something is playing, media controls appear. They leave with it.

## Open

- The PIN, pattern, and biometric step between the swipe and the system.
- Which app supplies the temperature. The vanilla image has no weather app, and without one the line shows only the date.
- How the media controls are drawn: the prototype does not have them yet.
