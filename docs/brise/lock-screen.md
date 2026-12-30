# Lock screen

The lock screen is the wallpaper with a few lines of type at the bottom left, as in Windows Phone. It answers what a glance at a phone is for, and nothing else.

| Line | Role |
|---|---|
| The time | Display, at one and a half times its size |
| The weekday and date | Title |
| The next event | Caption, two lines |
| One icon and a count per app with notifications | Title |

- The status bar stays visible. The action center does not open while the phone is locked.
- Swiping up unlocks. The screen follows the finger: past a third of the way it unlocks, otherwise it settles back.
- Unlocking onto the Tile Grid plays the arrival of the Tiles (see [Motion](./motion.md)).
- The counts come from the notifications, the same source as the Derived Tiles.

## Open

- The PIN, pattern, and biometric step between the swipe and the system.
- Whether notification content is shown on the lock screen, and how that follows the per-app setting for sensitive content.
- Which app supplies the detail line (the next event today), and whether the user chooses it, as in Windows Phone.
- Media controls on the lock screen while something is playing.
