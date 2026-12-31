# Status bar, action center, and notifications

These three sit over every other surface of the system.

## Status bar

Discreet, as in Windows Phone. The clock is always visible, at the right, with the hour in Semibold and the rest in Light. Signal, Wi-Fi, and battery sit at the left, followed by what is out of the ordinary, such as do not disturb. In airplane mode the plane takes the place of the signal. The icons are [their own set](./icons.md#status-bar-icons).

Swiping down from the status bar, or tapping it, opens the action center. Swiping up on the action center, the back action, or the home action closes it.

The status bar has no background of its own: it sits over whatever is on screen, so the wallpaper of Home runs behind it.

**It can always be read.** Its icons and its clock are dark over what is light and light over what is dark:

- Over the wallpaper, what decides is the band of the picture behind the bar, not the whole picture and not the theme. Over a mixed band, the color that is read over more of it wins.
- When the Tiles scroll up behind it, it is light, as the text of the Tiles is.
- On the lock screen it is light, and the picture is darkened a little behind it.
- On a page with a surface of its own, such as the App List, it follows the theme.

## Action center

One screen, opened by one swipe, as in Windows Phone 8.1 and Windows 10 Mobile. It is not split into two stages as in current Android.

- A row of four quick controls at the top, which expands to show all of them.
- The notifications below.
- "Clear all" in the Command Bar at the bottom, where Brise puts actions.

The background is opaque from the factory. Action Center Transparency, in Personalization, lets the app behind show through it. Its slider goes from 0% to 100% of what stays legible: at 100% the background is still 86% opaque, because with less the secondary text of the light theme falls under a contrast of 4.5 over a black app. The user is never told of that limit. It is one background for the controls and the notifications, with no blur.

A quick control is a Small tile: on, it takes the Accent; off, it is neutral. The action center therefore uses the same component as the Tile Grid, not a new one.

Putting the quick controls at the bottom, near the thumb, was considered and not chosen: the row at the top is what people recognize.

## Notifications

- Each is a card with a title and one line of text.
- Cards are grouped by app, under a heading with the app's icon and name. A card does not repeat the name, nor say when it came. On the lock screen, and when a notification appears at the top of the screen, there is no heading, so the card says both.
- Swiping a card sideways dismisses it. Swiping an app's heading sideways dismisses all of that app's notifications.
- A card whose notification has actions (reply, mark as read) carries an arrow at its right that shows or hides them, as a row of buttons below the text. When the action center opens, the first card with actions is already expanded, so it is plain that cards have them.
- Marking as read dismisses the notification.
- A reply is written on the card itself: a field and a send button take the place of the actions, and the card moves to the middle of the list. Once the reply is sent the card leaves, as when it is marked as read. The back action leaves the reply and brings the actions back.
- Tapping a card opens the app.
- With nothing to show, the list is one line of text.

Notifications and Tiles are two views of the same thing. A Derived Tile takes its count from the app's notifications: dismissing one lowers the count on the Tile, and with none left the Tile falls back to the Icon template.

### Quick controls

| Position | Control |
|---|---|
| 1 | Wi-Fi |
| 2 | Bluetooth |
| 3 | Do not disturb |
| 4 | Torch |
| On expanding | Mobile data, airplane mode, rotation, location, battery saver, hotspot, dark or light theme |

- The first four are the factory row.
- The user changes the order by holding a control and dragging it, the same gesture as on the Tile Grid. Holding one and letting go without moving opens its page in Settings.
- Below the controls sits a brightness slider, and at the end of the row a shortcut to Settings.

## Open

- How the card stays in view above the keyboard. The prototype draws no keyboard.
- What the status bar shows on the lock screen and inside a full-screen app.
